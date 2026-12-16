package vn.glass.keyboard

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.ByteArrayInputStream
import javax.imageio.ImageIO
import kotlin.random.Random

/** Mã hoá GIF rồi giải mã lại bằng ImageIO của JDK để chắc chắn file hợp lệ. */
class GifEncoderTest {

    private fun decodeFrames(bytes: ByteArray): List<java.awt.image.BufferedImage> {
        val reader = ImageIO.getImageReadersByFormatName("gif").next()
        reader.input = ImageIO.createImageInputStream(ByteArrayInputStream(bytes))
        val n = reader.getNumImages(true)
        return (0 until n).map { reader.read(it) }
    }

    @Test fun roundTripPaletteColorsAndTransparency() {
        val w = 97; val h = 61
        val rnd = Random(7)
        // ảnh nhiễu (nhiều mã LZW, vượt 4096 để thử xoá bảng) + vùng trong suốt
        val px = IntArray(w * h) { i ->
            if (i % 13 == 0) 0x00000000
            else (0xFF shl 24) or GifEncoder.paletteColor(1 + rnd.nextInt(252))
        }
        val flat = IntArray(w * h) { 0xFFFF5A36.toInt() }
        val enc = GifEncoder(w, h)
        enc.addFrame(px, 10)
        enc.addFrame(flat, 20)
        val frames = decodeFrames(enc.encode())
        assertEquals(2, frames.size)
        for (y in 0 until h) for (x in 0 until w) {
            val src = px[y * w + x]
            val got = frames[0].getRGB(x, y)
            if ((src ushr 24) == 0) assertEquals("alpha @$x,$y", 0, got ushr 24)
            else assertEquals("màu @$x,$y", src, got)
        }
        val want = (0xFF shl 24) or GifEncoder.paletteColor(GifEncoder.indexOf(0xFFFF5A36.toInt()))
        assertEquals(want, frames[1].getRGB(w / 2, h / 2))
    }

    @Test fun largeFrameWithTableResets() {
        val w = 300; val h = 300
        val rnd = Random(1)
        val px = IntArray(w * h) { (0xFF shl 24) or GifEncoder.paletteColor(1 + rnd.nextInt(252)) }
        val enc = GifEncoder(w, h)
        enc.addFrame(px, 5)
        val f = decodeFrames(enc.encode())[0]
        assertEquals(px[w * h - 1], f.getRGB(w - 1, h - 1))
        assertEquals(px[12345], f.getRGB(12345 % w, 12345 / w))
    }
}
