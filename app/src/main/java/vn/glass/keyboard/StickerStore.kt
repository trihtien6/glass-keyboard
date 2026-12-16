package vn.glass.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.net.Uri
import android.webkit.MimeTypeMap
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos

/**
 * Kho sticker: sticker tự vẽ (gửi dạng GIF động) + "Sticker của tôi" — ảnh PNG/WebP/GIF/JPG
 * bạn thêm từ máy hoặc lưu từ bộ nhớ tạm. Tất cả nằm trong bộ nhớ riêng của app.
 */
object StickerStore {
    const val MAX_BYTES = 12L * 1024 * 1024

    sealed class Item {
        data class Builtin(val index: Int) : Item()
        data class Mine(val file: File) : Item()
    }

    fun userDir(ctx: Context) = File(ctx.filesDir, "my_stickers").apply { mkdirs() }

    fun mine(ctx: Context): List<File> =
        userDir(ctx).listFiles()?.filter { it.isFile && it.length() > 0 }?.sortedByDescending { it.lastModified() } ?: emptyList()

    fun items(ctx: Context): List<Item> =
        Stickers.ALL.indices.map { Item.Builtin(it) } + mine(ctx).map { Item.Mine(it) }

    fun mimeOf(f: File): String = when (f.extension.lowercase()) {
        "gif" -> "image/gif"; "webp" -> "image/webp"; "jpg", "jpeg" -> "image/jpeg"; else -> "image/png"
    }

    private fun extOf(mime: String?): String? = when (mime?.lowercase()) {
        "image/gif" -> "gif"; "image/webp" -> "webp"; "image/jpeg", "image/jpg" -> "jpg"; "image/png" -> "png"
        else -> mime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }?.takeIf { it in setOf("gif", "webp", "jpg", "png") }
    }

    // ---------------- ảnh thu nhỏ ----------------

    private val thumbs = HashMap<String, Bitmap>()

    @Synchronized
    fun thumb(f: File, size: Int = 240): Bitmap? {
        val key = "${f.path}:${f.lastModified()}:$size"
        thumbs[key]?.let { return it }
        val b = decodeSampled(f, size) ?: return null
        if (thumbs.size > 160) thumbs.clear()
        thumbs[key] = b
        return b
    }

    /** Giải mã ảnh thu nhỏ (với GIF lấy khung đầu). */
    fun decodeSampled(f: File, size: Int): Bitmap? = runCatching {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        var s = 1
        while (o.outWidth / (s * 2) >= size && o.outHeight / (s * 2) >= size) s *= 2
        BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s })
    }.getOrNull()

    // ---------------- thêm sticker ----------------

    /** Chép ảnh từ Uri (bộ chọn ảnh, bộ nhớ tạm) vào "Sticker của tôi". Trả null nếu không phải ảnh dùng được. */
    fun importUri(ctx: Context, uri: Uri, mimeHint: String? = null): File? = runCatching {
        val mime = ctx.contentResolver.getType(uri) ?: mimeHint
        val ext = extOf(mime) ?: "png"
        val out = File(userDir(ctx), "s_${System.currentTimeMillis()}_${(Math.random() * 1000).toInt()}.$ext")
        ctx.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(out).use { o -> copyLimited(input, o) }
        } ?: return null
        validate(out)
    }.getOrNull()

    fun importFile(ctx: Context, src: File): File? = runCatching {
        val out = File(userDir(ctx), "s_${System.currentTimeMillis()}.${src.extension.ifEmpty { "png" }}")
        src.copyTo(out, overwrite = true)
        validate(out)
    }.getOrNull()

    private fun validate(f: File): File? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(f.path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) { f.delete(); return null }
        return f
    }

    private fun copyLimited(input: java.io.InputStream, out: java.io.OutputStream, limit: Long = MAX_BYTES) {
        val buf = ByteArray(64 * 1024)
        var total = 0L
        while (true) {
            val n = input.read(buf)
            if (n < 0) break
            total += n
            if (total > limit) throw IllegalStateException("ảnh quá lớn")
            out.write(buf, 0, n)
        }
    }

    /**
     * Nhập mọi ảnh PNG/GIF/WebP/JPG trong một file ZIP (ví dụ bộ sticker bạn tải về) thành một bộ riêng,
     * đặt tên theo tên file ZIP. Từ khoá lấy từ tên ảnh và từ file JSON trong ZIP (nếu có).
     * Tên file trong máy do app tự đặt (không dùng đường dẫn trong zip), giới hạn số lượng và dung lượng.
     */
    fun importZip(ctx: Context, uri: Uri, maxFiles: Int = 1000): Int {
        val stamp = System.currentTimeMillis()
        val saved = ArrayList<File>()
        val origName = HashMap<String, String>()          // tên trong máy → tên ảnh gốc (chữ thường)
        val jsonTags = HashMap<String, List<String>>()
        ctx.contentResolver.openInputStream(uri)?.use { raw ->
            java.util.zip.ZipInputStream(raw.buffered()).use { zip ->
                while (saved.size < maxFiles) {
                    val e = zip.nextEntry ?: break
                    if (e.isDirectory) continue
                    val leaf = e.name.substringAfterLast('/')
                    if (leaf.startsWith(".") || e.name.contains("__MACOSX")) continue
                    val ext = leaf.substringAfterLast('.', "").lowercase()
                    if (ext == "json") {
                        val bytes = runCatching { java.io.ByteArrayOutputStream().also { copyLimited(zip, it, 2L * 1024 * 1024) }.toByteArray() }.getOrNull()
                        if (bytes != null) jsonTags += StickerLibrary.parseTagJson(String(bytes, Charsets.UTF_8))
                        continue
                    }
                    if (ext !in setOf("png", "gif", "webp", "jpg", "jpeg")) continue
                    val base = leaf.substringBeforeLast('.').filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(40)
                    val out = File(userDir(ctx), "z_${stamp}_${"%04d".format(saved.size)}_$base.$ext")
                    val ok = runCatching { FileOutputStream(out).use { o -> copyLimited(zip, o) }; true }.getOrDefault(false)
                    if (ok && validate(out) != null) {
                        out.setLastModified(stamp - saved.size)   // giữ thứ tự trong zip
                        saved += out
                        origName[out.name] = leaf.lowercase()
                    } else out.delete()
                }
            }
        }
        val tags = saved.associate { f -> f.name to (jsonTags[origName[f.name]] ?: emptyList()) }
        StickerLibrary.register(ctx, saved, packName(ctx, uri), tags)
        return saved.size
    }

    /** Tên bộ = tên file ZIP bỏ đuôi, "-" "_" thành khoảng trắng. */
    fun packName(ctx: Context, uri: Uri): String {
        val name = runCatching {
            ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull() ?: uri.lastPathSegment?.substringAfterLast('/') ?: ""
        return name.substringBeforeLast('.').replace(Regex("[_\\-]+"), " ").trim().take(30)
            .ifEmpty { StickerLibrary.MINE }
    }

    fun deleteAllMine(ctx: Context) {
        userDir(ctx).listFiles()?.forEach { it.delete() }
        StickerLibrary.clearAll(ctx)
    }

    // ---------------- GIF động cho sticker tự vẽ ----------------

    /** Thời gian một khung (1/100 giây) cho cả vòng chuyển động. */
    private fun frameDelay(a: Stickers.Anim, frames: Int): Int {
        val loopCs = when (a) {
            Stickers.Anim.WOB, Stickers.Anim.FLOAT -> 260
            Stickers.Anim.WAVE -> 140
            Stickers.Anim.BOUNCE -> 100
            Stickers.Anim.SHAKE -> 64
            Stickers.Anim.PULSE -> 120
        }
        return (loopCs / frames).coerceAtLeast(2)
    }

    /** Biến đổi khung hình ở thời điểm t ∈ [0,1) — giống CSS trong docs/stickers-preview.html. */
    fun applyAnim(c: Canvas, a: Stickers.Anim, t: Float) {
        val wave = cos(2 * PI * t).toFloat()            // 1 → -1 → 1
        val sinW = kotlin.math.sin(2 * PI * t).toFloat()
        when (a) {
            Stickers.Anim.WOB -> { c.translate(0f, -4f * (1 - wave) / 2); c.rotate(-4f * wave, 60f, 108f) }
            Stickers.Anim.WAVE -> c.rotate(-7f * wave, 60f, 108f)
            Stickers.Anim.BOUNCE -> {
                val up = (1 - wave) / 2                          // 0 ở đáy, 1 ở đỉnh
                c.translate(0f, -8f * up)
                c.scale(1f + .04f * (1 - up), 1f - .06f * (1 - up), 60f, 104f)
            }
            Stickers.Anim.SHAKE -> { c.translate(3f * sinW, 0f); c.rotate(2f * sinW, 60f, 100f) }
            Stickers.Anim.PULSE -> { val s = 1f + .08f * (1 - wave) / 2; c.scale(s, s, 60f, 64f) }
            Stickers.Anim.FLOAT -> {
                val up = (1 - wave) / 2
                c.translate(0f, -3f * up); c.scale(1f + .02f * up, 1f - .02f * up, 60f, 104f)
            }
        }
    }

    /**
     * Sticker tự vẽ dạng GIF: lắc lư như CSS `wob` của demo
     * (2.6s: xoay -4° ↔ 4°, nhún lên 4px, tâm xoay 50% 90%).
     */
    fun builtinGif(ctx: Context, i: Int, size: Int = 240): File {
        val dir = File(ctx.cacheDir, "stickers").apply { mkdirs() }
        val f = File(dir, "sticker_${Stickers.ALL[i].type}.gif")
        if (f.exists() && f.length() > 0) return f
        synchronized(this) {
            if (f.exists() && f.length() > 0) return f
            val frames = 16   // 16 khung cho mọi kiểu chuyển động
            val enc = GifEncoder(size, size)
            val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val px = IntArray(size * size)
            val c = Canvas(bmp)
            val st = Stickers.ALL[i]
            for (k in 0 until frames) {
                val t = k / frames.toFloat()
                bmp.eraseColor(0)
                c.save()
                c.scale(size / 120f, size / 120f)
                applyAnim(c, st.anim, t)
                Stickers.draw(c, st)
                c.restore()
                bmp.getPixels(px, 0, size, 0, 0, size, size)
                enc.addFrame(px, frameDelay(st.anim, frames))
            }
            bmp.recycle()
            val tmp = File(dir, f.name + ".tmp")
            tmp.writeBytes(enc.encode())
            tmp.renameTo(f)
        }
        return f
    }
}
