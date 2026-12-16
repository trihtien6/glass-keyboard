package vn.glass.keyboard

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import java.io.File
import java.io.FileOutputStream

/**
 * Ảnh chụp màn hình mới nhất trong máy, để dán thẳng vào chat từ khay 📋.
 *
 * Android không đưa ảnh chụp màn hình vào bộ nhớ tạm, nên bàn phím đọc thư mục ảnh chụp màn hình
 * (chỉ khi bạn cho phép quyền Ảnh trong app cài đặt). Chỉ đọc trong máy, không gửi đi đâu.
 */
object RecentShots {
    class Shot(val id: Long, val uri: Uri, val addedSec: Long, val mime: String) {
        val ageSec get() = System.currentTimeMillis() / 1000 - addedSec
    }

    /** Quyền cần xin, theo phiên bản Android. */
    fun permissions(): Array<String> = when {
        Build.VERSION.SDK_INT >= 34 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)
        Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        else -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    private fun granted(ctx: Context, p: String) = ctx.checkSelfPermission(p) == PackageManager.PERMISSION_GRANTED

    /** Được đọc toàn bộ ảnh (ảnh chụp mới sẽ tự hiện). */
    fun hasFullAccess(ctx: Context): Boolean = when {
        Build.VERSION.SDK_INT >= 33 -> granted(ctx, Manifest.permission.READ_MEDIA_IMAGES)
        else -> granted(ctx, Manifest.permission.READ_EXTERNAL_STORAGE)
    }

    /** Android 14+: chỉ được đọc vài ảnh bạn đã chọn. */
    fun hasPartialAccess(ctx: Context): Boolean =
        Build.VERSION.SDK_INT >= 34 && !hasFullAccess(ctx) && granted(ctx, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED)

    fun hasAccess(ctx: Context) = hasFullAccess(ctx) || hasPartialAccess(ctx)

    /** Ảnh chụp màn hình trong [maxAgeSec] giây gần đây, mới nhất trước. */
    fun latest(ctx: Context, limit: Int = 8, maxAgeSec: Long = 3 * 24 * 3600): List<Shot> {
        if (!hasAccess(ctx)) return emptyList()
        val out = ArrayList<Shot>()
        val since = System.currentTimeMillis() / 1000 - maxAgeSec
        val where = if (Build.VERSION.SDK_INT >= 29)
            "(${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?) AND ${MediaStore.MediaColumns.DATE_ADDED} >= ?"
        else
            "(${MediaStore.MediaColumns.DATA} LIKE ? OR ${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?) AND ${MediaStore.MediaColumns.DATE_ADDED} >= ?"
        val args = arrayOf("%screenshot%", "screenshot%", since.toString())
        val proj = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED, MediaStore.MediaColumns.MIME_TYPE)
        val base = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        runCatching {
            ctx.contentResolver.query(base, proj, where, args, "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { c ->
                while (c.moveToNext() && out.size < limit) {
                    val id = c.getLong(0)
                    out += Shot(id, ContentUris.withAppendedId(base, id), c.getLong(1), c.getString(2) ?: "image/png")
                }
            }
        }
        return out
    }

    /** Chép ảnh vào cache/clip để FileProvider chia sẻ cho app chat (dùng lại nếu đã chép). */
    fun copy(ctx: Context, s: Shot): File? {
        val ext = when (s.mime) { "image/jpeg" -> "jpg"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "png" }
        val f = File(File(ctx.cacheDir, "clip").apply { mkdirs() }, "shot_${s.id}.$ext")
        if (f.exists() && f.length() > 0) return f
        val ok = runCatching {
            ctx.contentResolver.openInputStream(s.uri)?.use { i -> FileOutputStream(f).use { o -> i.copyTo(o) } } != null
        }.getOrDefault(false)
        if (ok && f.length() in 1..StickerStore.MAX_BYTES) return f
        f.delete(); return null
    }

    fun mimeOf(f: File) = StickerStore.mimeOf(f)

    /** Xoá các bản chép tạm (khi bàn phím tắt). */
    fun clearCache(ctx: Context) {
        File(ctx.cacheDir, "clip").listFiles()?.filter { it.name.startsWith("shot_") || it.name.startsWith("pick_") }?.forEach { it.delete() }
    }
}
