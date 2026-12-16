package vn.glass.keyboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Mã hoá GIF rồi giải mã lại bằng một bộ giải mã GIF độc lập viết trong test
 * (unit test Android không dùng được javax.imageio của JDK).
 */
class GifEncoderTest {

    private class Frame(val delay: Int, val transparent: Int, val index: IntArray)

    /** Bộ giải mã GIF tối giản: đọc bảng màu toàn cục, GCE và giải nén LZW từng khung. */
    private fun decode(b: ByteArray): Pair<IntArray, List<Frame>> {
        var p = 0
        fun u8() = b[p++].toInt() and 0xFF
        fun u16() = u8() or (u8() shl 8)
        assertEquals("GIF89a", String(b, 0, 6, Charsets.US_ASCII)); p = 6
        val w = u16(); val h = u16(); val packed = u8(); u8(); u8()
        val gctSize = if (packed and 0x80 != 0) 2 shl (packed and 7) else 0
        val palette = IntArray(gctSize) { (u8() shl 16) or (u8() shl 8) or u8() }
        val frames = ArrayList<Frame>()
        var delay = 0; var transparent = -1
        while (true) {
            when (u8()) {
                0x3B -> return palette to frames
                0x21 -> {
                    val label = u8()
                    if (label == 0xF9) {
                        u8(); val flags = u8(); delay = u16(); val t = u8(); u8()
                        transparent = if (flags and 1 != 0) t else -1
                    } else {
                        while (true) { val n = u8(); if (n == 0) break; p += n }
                    }
                }
                0x2C -> {
                    u16(); u16(); assertEquals(w, u16()); assertEquals(h, u16()); u8()
                    val min = u8()
                    val data = java.io.ByteArrayOutputStream()
                    while (true) { val n = u8(); if (n == 0) break; data.write(b, p, n); p += n }
                    frames += Frame(delay, transparent, lzwDecode(data.toByteArray(), min, w * h))
                }
                else -> error("khối lạ ở $p")
            }
        }
    }

    private fun lzwDecode(data: ByteArray, min: Int, count: Int): IntArray {
        val clear = 1 shl min; val eoi = clear + 1
        val prefix = IntArray(4096); val suffix = IntArray(4096); val first = IntArray(4096)
        for (i in 0 until clear) { suffix[i] = i; first[i] = i; prefix[i] = -1 }
        var size = min + 1; var next = eoi + 1; var prev = -1
        val out = IntArray(count); var o = 0
        var acc = 0; var bits = 0; var pos = 0
        val stack = IntArray(4097)
        fun emitCode(code: Int) {
            var sp = 0; var c = code
            while (c >= 0) { stack[sp++] = suffix[c]; c = prefix[c] }
            while (sp > 0 && o < count) out[o++] = stack[--sp]
        }
        while (true) {
            while (bits < size && pos < data.size) { acc = acc or ((data[pos++].toInt() and 0xFF) shl bits); bits += 8 }
            if (bits < size) break
            val code = acc and ((1 shl size) - 1); acc = acc ushr size; bits -= size
            if (code == clear) { size = min + 1; next = eoi + 1; prev = -1; continue }
            if (code == eoi) break
            if (prev < 0) { emitCode(code); prev = code; continue }
            if (code < next) {
                emitCode(code)
                if (next < 4096) { prefix[next] = prev; suffix[next] = first[code]; first[next] = first[prev]; next++ }
            } else {
                // trường hợp KwKwK
                prefix[next] = prev; suffix[next] = first[prev]; first[next] = first[prev]; next++
                emitCode(code)
            }
            if (next == (1 shl size) && size < 12) size++
            prev = code
        }
        assertEquals("số điểm ảnh", count, o)
        return out
    }

    @Test fun roundTripPaletteColorsAndTransparency() {
        val w = 97; val h = 61
        val rnd = Random(7)
        val px = IntArray(w * h) { i ->
            if (i % 13 == 0) 0x00000000
            else (0xFF shl 24) or GifEncoder.paletteColor(1 + rnd.nextInt(252))
        }
        val flat = IntArray(w * h) { 0xFFFF5A36.toInt() }
        val enc = GifEncoder(w, h)
        enc.addFrame(px, 10)
        enc.addFrame(flat, 20)
        val (palette, frames) = decode(enc.encode())
        assertEquals(256, palette.size)
        assertEquals(2, frames.size)
        assertEquals(10, frames[0].delay); assertEquals(20, frames[1].delay)
        assertEquals(0, frames[0].transparent)
        for (i in px.indices) {
            val idx = frames[0].index[i]
            if ((px[i] ushr 24) == 0) assertEquals("trong suốt @$i", 0, idx)
            else assertEquals("màu @$i", px[i] and 0xFFFFFF, palette[idx])
        }
        assertTrue(frames[1].index.all { it == GifEncoder.indexOf(0xFFFF5A36.toInt()) })
    }

    @Test fun largeFrameWithTableResets() {
        val w = 300; val h = 300
        val rnd = Random(1)
        val idx = IntArray(w * h) { 1 + rnd.nextInt(252) }
        val enc = GifEncoder(w, h)
        enc.addFrame(IntArray(w * h) { (0xFF shl 24) or GifEncoder.paletteColor(idx[it]) }, 5)
        val (_, frames) = decode(enc.encode())
        assertTrue(idx.contentEquals(frames[0].index))
    }

    @Test fun paletteRoundTrip() {
        for (i in 1..252) assertEquals(i, GifEncoder.indexOf((0xFF shl 24) or GifEncoder.paletteColor(i)))
    }
}
