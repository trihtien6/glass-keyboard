package vn.glass.keyboard

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

/**
 * Màn hình trong suốt mở trình chọn ảnh của hệ thống (không cần quyền đọc ảnh).
 * Ảnh chọn xong được chép vào cache rồi giao cho bàn phím dán vào ô chat khi bạn quay lại.
 */
class PickImageActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        val pick = if (Build.VERSION.SDK_INT >= 33) Intent(MediaStore.ACTION_PICK_IMAGES).apply { type = "image/*" }
        else Intent(Intent.ACTION_GET_CONTENT).apply { type = "image/*"; addCategory(Intent.CATEGORY_OPENABLE) }
        try {
            @Suppress("DEPRECATION") startActivityForResult(pick, 1)
        } catch (e: Exception) {
            Toast.makeText(this, "Máy không có trình chọn ảnh", Toast.LENGTH_SHORT).show()
            finish()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        val uri = data?.data
        if (resultCode == RESULT_OK && uri != null) {
            val mime = contentResolver.getType(uri) ?: "image/png"
            val ext = when (mime) { "image/jpeg" -> "jpg"; "image/webp" -> "webp"; "image/gif" -> "gif"; else -> "png" }
            val f = File(File(cacheDir, "clip").apply { mkdirs() }, "pick_${System.currentTimeMillis()}.$ext")
            val ok = runCatching {
                contentResolver.openInputStream(uri)?.use { i -> FileOutputStream(f).use { o -> i.copyTo(o) } } != null
            }.getOrDefault(false)
            if (ok && f.length() in 1..StickerStore.MAX_BYTES) GlassKeyboardService.pendingImage(f, mime)
            else { f.delete(); Toast.makeText(this, "Không đọc được ảnh này", Toast.LENGTH_SHORT).show() }
        }
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, 0)
    }
}
