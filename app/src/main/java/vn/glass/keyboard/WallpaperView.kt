package vn.glass.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import java.io.File
import kotlin.math.PI
import kotlin.math.max
import kotlin.math.sin

/**
 * Hình nền bàn phím: gradient tím với bốn đốm màu trôi chậm (giống .wall/.blob trong demo),
 * hoặc ảnh người dùng chọn. Lớp kính (làm mờ + khúc xạ) được áp lên view này bằng RenderEffect.
 */
class WallpaperView(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private val basePaint = Paint()
    private val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tintPaint = Paint()
    private var image: Bitmap? = null
    private val imgMatrix = Matrix()
    private val imgPaint = Paint(Paint.FILTER_BITMAP_FLAG)

    var animate = true
        set(v) { field = v; invalidate() }
    var tint = .14f
        set(v) { field = v; rebuildTint(); invalidate() }
    /** Khi bật làm mờ app phía sau thì nền vẽ mờ hơn để thấy app bên dưới. */
    var translucent = false
        set(v) { field = v; invalidate() }
    /** Nền trong suốt: chỉ phủ một lớp tối rất nhẹ để chữ trên thanh gợi ý vẫn đọc được. */
    var clear = false
    /** Hệ thống đang làm mờ app phía sau (cross-window blur). Không mờ được thì phủ tối đậm hơn để chữ app không lẫn vào phím. */
    var frostedBehind = false
        set(v) { if (v != field) { field = v; scrimPaint.shader = null; invalidate() } }
        set(v) { field = v; invalidate() }
    private val scrimPaint = Paint()
    private var scrimH = -1

    var theme: KeyboardTheme = KeyboardTheme.ALL[0]
        set(v) {
            field = v
            for (i in blobs.indices) blobs[i].color = v.blobs[i]
            rebuildBase(); rebuildTint(); invalidate()
        }

    private class Blob(val sizeDp: Float, val xFrac: Float, val yFrac: Float, var color: Int, val delay: Float) {
        var pulseAt = 0L
        // gradient bán kính 1 ở gốc, dựng lại chỉ khi đổi màu; mỗi khung chỉ phóng/dời bằng ma trận
        var shader: Shader? = null
        var shaderColor = 0
    }
    private val blobM = Matrix()

    // Toạ độ ước lượng từ demo, quy về khung bàn phím
    private val blobs = listOf(
        Blob(260f, .05f, .15f, 0xFFFF5A36.toInt(), 0f),
        Blob(220f, .92f, .30f, 0xFF7B5CFF.toInt(), 6f),
        Blob(240f, .35f, .85f, 0xFF00C2FF.toInt(), 11f),
        Blob(160f, .78f, .80f, 0xFFFFD23F.toInt(), 3f),
    )
    private val start = SystemClock.uptimeMillis()

    fun loadImage(prefs: Prefs) {
        image = null
        if (prefs.customWallpaper) {
            val f = File(context.filesDir, "wallpaper.jpg")
            if (f.exists()) image = runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull()
        }
        fitImage(); invalidate()
    }

    /** Đốm màu ngẫu nhiên phồng lên khi gõ phím (như demo). */
    fun pulse() {
        if (image != null) return
        blobs.random().pulseAt = SystemClock.uptimeMillis()
        postInvalidateOnAnimation()
    }

    /** Nền chỉ cao bằng phần phím (xem FxView.onMeasure) — không tự giãn ra cả màn hình. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(heightMeasureSpec) else 0
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), h)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        rebuildBase(); rebuildTint(); fitImage()
    }

    private fun rebuildBase() {
        if (height == 0) return
        basePaint.shader = LinearGradient(
            0f, 0f, width * .34f, height.toFloat(), theme.base, floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP,
        )
    }

    private fun rebuildTint() {
        if (height == 0) return
        // linear-gradient(180deg, rgba(255,255,255,tint+.06), rgba(20,16,40,tint+.12)); theme sáng thì phủ trắng đục
        val bottom = if (theme.light) Color.argb(((tint + .18f) * 255).toInt(), 255, 255, 255)
        else Color.argb(((tint + .12f) * 255).toInt(), 20, 16, 40)
        tintPaint.shader = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            Color.argb(((tint + .06f) * 255).toInt(), 255, 255, 255), bottom, Shader.TileMode.CLAMP,
        )
    }

    private fun fitImage() {
        val b = image ?: return
        if (width == 0) return
        val s = max(width / b.width.toFloat(), height / b.height.toFloat())
        imgMatrix.setScale(s, s)
        imgMatrix.postTranslate((width - b.width * s) / 2, (height - b.height * s) / 2)
    }

    override fun onDraw(c: Canvas) {
        if (clear) {
            if (scrimPaint.shader == null || scrimH != height) {
                scrimH = height
                scrimPaint.shader = LinearGradient(0f, 0f, 0f, height.toFloat(),
                    // có làm mờ: ~35–45% (mức Apple dùng cho kính trong trên nền sáng); không làm mờ: ~60–70%
                    if (frostedBehind) Color.argb(90, 10, 8, 20) else Color.argb(150, 10, 8, 20),
                    if (frostedBehind) Color.argb(115, 10, 8, 20) else Color.argb(178, 10, 8, 20), Shader.TileMode.CLAMP)
            }
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
            return
        }
        val alpha = if (translucent) 110 else 255
        val img = image
        if (img != null) {
            imgPaint.alpha = alpha
            c.drawBitmap(img, imgMatrix, imgPaint)
        } else {
            basePaint.alpha = alpha
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), basePaint)
            val now = SystemClock.uptimeMillis()
            val t = (now - start) / 1000f
            var busy = false
            for (b in blobs) {
                // drift 18s ease-in-out alternate: dịch (40,-60) và phóng 1.15
                val ph = if (animate) (sin(((t + b.delay) / 18f) * PI - PI / 2).toFloat() + 1f) / 2f else 0f
                var scale = 1f + .15f * ph
                val pe = now - b.pulseAt
                if (pe in 0..700) {
                    val x = pe / 700f
                    scale *= 1f + .25f * sin(x * PI).toFloat()
                    busy = true
                }
                val r = b.sizeDp * d / 2 * scale
                val cx = b.xFrac * width + 40 * d * ph
                val cy = b.yFrac * height - 60 * d * ph
                if (b.shader == null || b.shaderColor != b.color) {
                    b.shader = RadialGradient(0f, 0f, 1f,
                        intArrayOf(withAlpha(b.color, .75f), withAlpha(b.color, .35f), Color.TRANSPARENT),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                    b.shaderColor = b.color
                }
                val rr = r * 1.35f
                blobM.setScale(rr, rr); blobM.postTranslate(cx, cy)
                b.shader!!.setLocalMatrix(blobM)
                blobPaint.shader = b.shader; blobPaint.alpha = alpha
                c.drawCircle(cx, cy, rr, blobPaint)
            }
            if (animate || busy) postInvalidateOnAnimation()
        }
        c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), tintPaint)
    }

    private fun withAlpha(c: Int, a: Float) = Color.argb((a * 255).toInt().coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))
}
