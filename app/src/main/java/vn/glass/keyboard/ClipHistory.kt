package vn.glass.keyboard

import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File
import java.io.FileOutputStream

/**
 * Lịch sử bộ nhớ tạm của bàn phím: chữ và ảnh bạn đã sao chép (ví dụ "Sao chép hình ảnh" trong Chrome).
 * Chỉ giữ trong bộ nhớ khi bàn phím đang chạy (ảnh chép tạm vào cache/clip), không gửi đi đâu,
 * bỏ qua nội dung được đánh dấu nhạy cảm (mật khẩu).
 */
class ClipHistory(private val ctx: Context) {

    class Entry(val text: String?, val file: File?, val mime: String?, val source: String) {
        val isImage get() = file != null
    }

    private val items = ArrayList<Entry>()
    val entries: List<Entry> get() = items
    private val dir = File(ctx.cacheDir, "clip").apply { mkdirs() }
    private var lastSource: String? = null

    /** Đọc bộ nhớ tạm hiện tại và thêm vào đầu danh sách (nếu mới). */
    fun capture(cm: ClipboardManager) {
        val clip = try { cm.primaryClip } catch (e: SecurityException) { null } ?: return
        if (clip.itemCount == 0) return
        val desc = clip.description
        if (Build.VERSION.SDK_INT >= 33 && desc.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE) == true) return
        val item = clip.getItemAt(0)
        val uri = item.uri
        if (uri != null) {
            if (uri.authority == "${ctx.packageName}.stickers") return   // ảnh do chính bàn phím chép
            val key = "uri:$uri"
            if (key == lastSource) return
            val mime = runCatching { ctx.contentResolver.getType(uri) }.getOrNull() ?: desc.takeIf { it.mimeTypeCount > 0 }?.getMimeType(0)
            if (mime != null && mime.startsWith("image/")) {
                val ext = when (mime) { "image/gif" -> "gif"; "image/webp" -> "webp"; "image/jpeg" -> "jpg"; else -> "png" }
                val f = File(dir, "clip_${System.currentTimeMillis()}.$ext")
                val ok = runCatching {
                    ctx.contentResolver.openInputStream(uri)?.use { i -> FileOutputStream(f).use { o -> i.copyTo(o) } } != null
                }.onFailure { Log.w("ClipHistory", "không đọc được ảnh", it) }.getOrDefault(false)
                if (ok && f.length() in 1..StickerStore.MAX_BYTES) {
                    lastSource = key
                    add(Entry(null, f, mime, key))
                    return
                }
                f.delete()
            }
        }
        val text = item.text?.toString() ?: return
        if (text.isBlank()) return
        val t = if (text.length > 5000) text.substring(0, 5000) else text
        val key = "text:$t"
        if (key == lastSource) return
        lastSource = key
        items.removeAll { it.source == key }
        add(Entry(t, null, null, key))
    }

    private fun add(e: Entry) {
        items.add(0, e)
        while (items.size > 30) items.removeAt(items.size - 1).file?.delete()
    }

    fun remove(i: Int) { items.getOrNull(i)?.let { items.removeAt(i); it.file?.delete() } }

    fun clear() { items.forEach { it.file?.delete() }; items.clear(); lastSource = null }

    fun thumbs(): List<KeysView.Thumb> = items.map {
        if (it.file != null) KeysView.Thumb(StickerStore.thumb(it.file, 200), null, if (it.mime == "image/gif") "GIF" else "Ảnh")
        else KeysView.Thumb(null, it.text)
    }
}
