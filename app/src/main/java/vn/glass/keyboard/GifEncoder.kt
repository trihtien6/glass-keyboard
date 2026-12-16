package vn.glass.keyboard

import java.io.ByteArrayOutputStream

/**
 * Bộ mã hoá GIF động tối giản (không phụ thuộc Android, test được trên JVM).
 * Bảng màu cố định 6×7×6 (252 màu) + màu 0 trong suốt; nén LZW theo chuẩn GIF89a, lặp vô hạn.
 */
class GifEncoder(private val width: Int, private val height: Int) {
    private val frames = ArrayList<Pair<ByteArray, Int>>()

    /** argb: điểm ảnh ARGB (như Bitmap.getPixels), delayCs: thời gian khung tính bằng 1/100 giây. */
    fun addFrame(argb: IntArray, delayCs: Int) {
        require(argb.size == width * height)
        val idx = ByteArray(argb.size)
        for (i in argb.indices) idx[i] = indexOf(argb[i]).toByte()
        frames += idx to delayCs
    }

    fun encode(): ByteArray {
        val out = ByteArrayOutputStream()
        out.write("GIF89a".toByteArray(Charsets.US_ASCII))
        out.short(width); out.short(height)
        out.write(0xF7); out.write(0); out.write(0)      // bảng màu toàn cục 256 màu
        for (i in 0 until 256) {
            val c = paletteColor(i)
            out.write((c shr 16) and 0xFF); out.write((c shr 8) and 0xFF); out.write(c and 0xFF)
        }
        // NETSCAPE2.0: lặp vô hạn
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))
        for ((idx, delay) in frames) {
            // Graphic Control Extension: xoá về nền (disposal 2), màu 0 trong suốt
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x09))
            out.short(delay); out.write(0); out.write(0)
            out.write(0x2C); out.short(0); out.short(0); out.short(width); out.short(height); out.write(0)
            out.write(8)
            val data = lzw(idx)
            var p = 0
            while (p < data.size) {
                val n = minOf(255, data.size - p)
                out.write(n); out.write(data, p, n); p += n
            }
            out.write(0)
        }
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun ByteArrayOutputStream.short(v: Int) { write(v and 0xFF); write((v shr 8) and 0xFF) }

    companion object {
        fun indexOf(argb: Int): Int {
            if ((argb ushr 24) < 128) return 0
            val r = (((argb shr 16) and 0xFF) * 5 + 127) / 255
            val g = (((argb shr 8) and 0xFF) * 6 + 127) / 255
            val b = ((argb and 0xFF) * 5 + 127) / 255
            return 1 + r * 42 + g * 6 + b
        }

        /** Màu RGB của ô bảng màu i (0 = trong suốt, hiển thị như đen). */
        fun paletteColor(i: Int): Int {
            if (i == 0 || i > 252) return 0
            val v = i - 1
            val r = v / 42 * 255 / 5
            val g = v % 42 / 6 * 255 / 6
            val b = v % 6 * 255 / 5
            return (r shl 16) or (g shl 8) or b
        }

        /** Nén LZW (cỡ mã tối thiểu 8), theo cách làm của omggif. */
        fun lzw(index: ByteArray): ByteArray {
            val out = ByteArrayOutputStream()
            val clear = 256; val eoi = 257
            var codeSize = 9
            var next = eoi + 1
            val table = HashMap<Int, Int>()
            var acc = 0; var bits = 0
            fun emit(code: Int) {
                acc = acc or (code shl bits); bits += codeSize
                while (bits >= 8) { out.write(acc and 0xFF); acc = acc ushr 8; bits -= 8 }
            }
            emit(clear)
            if (index.isEmpty()) { emit(eoi); if (bits > 0) out.write(acc and 0xFF); return out.toByteArray() }
            var prefix = index[0].toInt() and 0xFF
            for (i in 1 until index.size) {
                val k = index[i].toInt() and 0xFF
                val key = (prefix shl 8) or k
                val c = table[key]
                if (c != null) { prefix = c; continue }
                emit(prefix)
                if (next == 4096) {
                    emit(clear)
                    next = eoi + 1; codeSize = 9; table.clear()
                } else {
                    if (next >= (1 shl codeSize)) codeSize++
                    table[key] = next++
                }
                prefix = k
            }
            emit(prefix)
            emit(eoi)
            if (bits > 0) out.write(acc and 0xFF)
            return out.toByteArray()
        }
    }
}
