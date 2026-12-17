package vn.glass.keyboard

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.SystemClock
import android.view.View
import android.view.animation.PathInterpolator
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Lớp hiệu ứng vẽ trên cùng, không nhận chạm: giọt kính theo ngón tay, bong bóng phóng to phím,
 * tia sáng bắn ra, vệt sáng lướt qua mặt kính. Phủ cả vùng trong suốt phía trên bàn phím.
 */
class FxView(context: Context) : View(context) {
    private val d = resources.displayMetrics.density
    private fun dp(v: Float) = v * d

    /** Vùng bàn phím (toạ độ của view này) để cắt vệt sáng theo góc bo. */
    val panelRect = RectF()
    var panelRadius = dp(28f)
    var fullMotion = true
    var sparksOn = true

    /** Độ nghiêng máy (-1…1, -1…1); null = không theo nghiêng, dùng vệt sáng lướt định kỳ. */
    var tilt: FloatArray? = null
        set(v) { field = v; invalidate() }
    private var sheen: Shader? = null
    private var sheenW = 0f
    private val sheenM = android.graphics.Matrix()
    /** Tỉ lệ hiệu ứng theo cỡ phím: 1 khi màn hình dọc, nhỏ hơn khi xoay ngang (phím thấp hơn). */
    var scale = 1f

    // ---- giọt kính ----
    var lensX = 0f; private set
    var lensY = 0f; private set
    var lensAngle = 0f; private set
    var lensStretch = 0f; private set
    private var lensHeld = false
    private var lensChangedAt = 0L
    /** Giọt kính dưới ngón tay (trước 42dp, thu nhỏ để không che chữ). */
    val lensRadius get() = dp(34f) * scale
    /** 0..1, phóng từ .3 lên 1 bằng lò xo (scale .35s cubic-bezier(.3,1.6,.5,1)). */
    var lensAmount = 0f; private set

    // ---- bong bóng phím ----
    private var popupText: String? = null
    private val popupRect = RectF()
    private val popupKey = RectF()
    val popupShown get() = popupText != null

    private class Spark(val x: Float, val y: Float, val dx: Float, val dy: Float, val size: Float, val start: Long, val dur: Long)
    private val sparks = ArrayList<Spark>()

    private val start = SystemClock.uptimeMillis()
    private val spring = PathInterpolator(.3f, 1.6f, .5f, 1f)
    private val sparkEase = PathInterpolator(.2f, .8f, .3f, 1f)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val clip = Path()

    // Gradient dựng một lần rồi chỉ đổi vị trí/độ mờ (trước đây tạo 4–5 gradient mới mỗi khung hình).
    private var lensShaders: Array<Shader>? = null
    private var lensShaderR = 0f
    private fun lensShaders(r: Float): Array<Shader> {
        lensShaders?.let { if (r == lensShaderR) return it }
        val a = arrayOf<Shader>(
            RadialGradient(0f, dp(8f), r * 1.3f, intArrayOf(Color.argb(50, 0, 0, 0), Color.TRANSPARENT), null, Shader.TileMode.CLAMP),
            RadialGradient(-r * .4f, -r * .5f, r * 1.2f, intArrayOf(Color.argb(140, 255, 255, 255), Color.argb(20, 255, 255, 255), Color.TRANSPARENT),
                floatArrayOf(0f, .35f, .6f), Shader.TileMode.CLAMP),
            RadialGradient(r * .4f, r * .6f, r * .8f, intArrayOf(Color.argb(64, 255, 255, 255), Color.TRANSPARENT), floatArrayOf(0f, .5f), Shader.TileMode.CLAMP),
            RadialGradient(0f, 0f, r, intArrayOf(Color.TRANSPARENT, Color.argb(115, 255, 255, 255)), floatArrayOf(.72f, 1f), Shader.TileMode.CLAMP),
        )
        lensShaders = a; lensShaderR = r
        return a
    }
    /** Chấm sáng tia lửa: gradient bán kính 1 ở gốc, phóng/dời bằng ma trận. */
    private val sparkGlow = RadialGradient(0f, 0f, 1f, intArrayOf(Color.argb(204, 255, 255, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
    private val sparkM = android.graphics.Matrix()

    var onLensChanged: (() -> Unit)? = null

    init {
        isClickable = false; isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /**
     * Lớp phủ không được tự đòi chiều cao: Android cho cửa sổ bàn phím tối đa cả màn hình (AT_MOST),
     * nếu lấy hết thì bàn phím che toàn bộ app. Trả 0, FrameLayout cha sẽ đo lại đúng bằng chiều cao phím.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val h = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.EXACTLY) MeasureSpec.getSize(heightMeasureSpec) else 0
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), h)
    }

    fun finger(x: Float, y: Float, down: Boolean) {
        if (!fullMotion) { lensHeld = false; return }
        if (down) {
            if (!lensHeld) { lensX = x; lensY = y; lensHeld = true; lensChangedAt = SystemClock.uptimeMillis() }
            val dx = x - lensX; val dy = y - lensY
            // kéo giãn theo tốc độ nhưng làm mượt và giới hạn, để vuốt nhanh không bị méo dài
            val target = min(hypot(dx, dy) / dp(40f), .3f)
            lensStretch += (target - lensStretch) * .35f
            if (hypot(dx, dy) > dp(1f)) lensAngle = atan2(dy, dx)
            lensX = x; lensY = y
            // ngón tay rời phím vừa bấm → bỏ bong bóng chữ (tránh "q" nằm lại khi kéo sang phím khác)
            if (popupText != null && !popupKey.isEmpty) {
                val m = dp(6f)
                if (x < popupKey.left - m || x > popupKey.right + m || y < popupKey.top - m || y > popupKey.bottom + m) {
                    popupText = null
                }
            }
        } else if (lensHeld) {
            lensHeld = false; lensChangedAt = SystemClock.uptimeMillis()
        }
        postInvalidateOnAnimation()
    }

    fun showPopup(key: RectF?, label: String?) {
        popupText = label
        if (key != null && label != null) {
            val s = .35f + .65f * scale            // bong bóng thu ít hơn giọt kính để chữ vẫn dễ đọc
            val w = dp(52f) * s; val h = dp(64f) * s
            val top = key.top - dp(70f) * s
            popupRect.set(key.centerX() - w / 2, top, key.centerX() + w / 2, top + h)
            popupKey.set(key)
        } else popupKey.setEmpty()
        invalidate()
    }

    fun burst(cx: Float, cy: Float) {
        if (!sparksOn) return
        val now = SystemClock.uptimeMillis()
        repeat(7) {
            val a = Random.nextFloat() * 2 * PI.toFloat()
            val dist = dp(24f + Random.nextFloat() * 30f) * scale
            sparks += Spark(cx, cy, cos(a) * dist, sin(a) * dist - dp(12f), .4f + Random.nextFloat() * .8f, now, 450L + Random.nextLong(250))
        }
        postInvalidateOnAnimation()
    }

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        var anim = false

        val tl = tilt
        if (fullMotion && panelRect.width() > 0 && tl != null) {
            // vệt sáng đứng yên theo "nguồn sáng" ngoài đời: nghiêng máy thì vệt trượt ngược lại trên mặt kính
            val bandW = panelRect.width() * 1.6f
            if (sheen == null || sheenW != bandW) {
                val ang = (105 - 90) * PI.toFloat() / 180
                sheen = LinearGradient(0f, 0f, bandW * cos(ang), bandW * sin(ang),
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.WHITE, Color.TRANSPARENT, Color.TRANSPARENT),
                    floatArrayOf(0f, .36f, .5f, .64f, 1f), Shader.TileMode.CLAMP)
                sheenW = bandW
            }
            val pos = .5f + tl[0] * .55f                    // 0 = mép trái, 1 = mép phải
            val x0 = panelRect.left + panelRect.width() * pos - bandW / 2
            sheenM.setTranslate(x0, panelRect.top - (1f - tl[1].coerceIn(0f, 1f)) * panelRect.height() * .5f)
            sheen!!.setLocalMatrix(sheenM)
            clip.reset(); clip.addRoundRect(panelRect, floatArrayOf(panelRadius, panelRadius, panelRadius, panelRadius, 0f, 0f, 0f, 0f), Path.Direction.CW)
            c.save(); c.clipPath(clip)
            paint.shader = sheen
            paint.alpha = (30 + 26 * tl[1].coerceIn(0f, 1f)).toInt()   // dựng máy sáng hơn, đặt phẳng dịu hơn
            c.drawRect(panelRect, paint)
            paint.shader = null; paint.alpha = 255
            c.restore()
        } else
        // vệt sáng lướt qua mặt kính: chu kỳ 7s, chạy trong 30% cuối
        if (fullMotion && panelRect.width() > 0) {
            val cyc = ((now - start) % 7000L) / 7000f
            if (cyc > .7f) {
                val t = (cyc - .7f) / .3f
                val e = t * t * (3 - 2 * t)
                val bandW = panelRect.width() * 2.5f
                // background-position 150% → -60%
                val pos = 1.5f + (-.6f - 1.5f) * e
                val x0 = panelRect.left + (panelRect.width() - bandW) * pos
                clip.reset(); clip.addRoundRect(panelRect, floatArrayOf(panelRadius, panelRadius, panelRadius, panelRadius, 0f, 0f, 0f, 0f), Path.Direction.CW)
                c.save(); c.clipPath(clip)
                val ang = (105 - 90) * PI.toFloat() / 180
                paint.shader = LinearGradient(
                    x0, panelRect.top, x0 + bandW * cos(ang), panelRect.top + bandW * sin(ang),
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb(56, 255, 255, 255), Color.TRANSPARENT, Color.TRANSPARENT),
                    floatArrayOf(0f, .35f, .5f, .65f, 1f), Shader.TileMode.CLAMP,
                )
                c.drawRect(panelRect, paint)
                paint.shader = null
                c.restore()
                anim = true
            } else {
                // ngủ tới lần lướt kế tiếp, khỏi vẽ liên tục cho đỡ tốn pin
                postInvalidateDelayed(((.7f - cyc) * 7000).toLong() + 16)
            }
        }

        // giọt kính
        val lt = ((now - lensChangedAt) / 350f).coerceIn(0f, 1f)
        lensAmount = if (lensHeld) .3f + .7f * spring.getInterpolation(lt) else (1f - (now - lensChangedAt) / 250f).coerceIn(0f, 1f) * (if (lensAmount > 0) 1f else 0f)
        if (lt < 1f || (!lensHeld && lensAmount > 0f)) anim = true
        if (lensAmount > 0.01f) {
            onLensChanged?.invoke()
            val r = lensRadius
            c.save()
            c.translate(lensX, lensY)
            c.rotate(lensAngle * 180 / PI.toFloat())
            c.scale(lensAmount * (1 + lensStretch), lensAmount * (1 - lensStretch * .6f))
            val op = if (lensHeld) min(1f, lt * 1.4f) else lensAmount
            // bóng đổ + viền trắng .7 + phát sáng trong
            val sh = lensShaders(r)
            paint.alpha = (255 * op).toInt().coerceIn(0, 255)
            paint.shader = sh[0]; c.drawCircle(0f, dp(8f), r * 1.3f, paint)
            paint.shader = sh[1]; c.drawCircle(0f, 0f, r, paint)
            paint.shader = sh[2]; c.drawCircle(0f, 0f, r, paint)
            paint.shader = sh[3]; c.drawCircle(0f, 0f, r, paint)
            paint.shader = null; paint.alpha = 255
            stroke.strokeWidth = dp(1.5f); stroke.color = Color.argb((178 * op).toInt(), 255, 255, 255)
            c.drawCircle(0f, 0f, r - dp(.75f), stroke)
            c.restore()
        }

        // tia sáng
        val it = sparks.iterator()
        while (it.hasNext()) {
            val s = it.next()
            val t = (now - s.start).toFloat() / s.dur
            if (t >= 1f) { it.remove(); continue }
            val e = sparkEase.getInterpolation(t)
            val x = s.x + s.dx * e; val y = s.y + s.dy * e
            val rr = dp(3.5f) * s.size * (1 - e)
            val gr = rr * 3.2f + .1f
            sparkM.setScale(gr, gr); sparkM.postTranslate(x, y)
            sparkGlow.setLocalMatrix(sparkM)
            paint.shader = sparkGlow; paint.alpha = (255 * (1 - e)).toInt()
            c.drawCircle(x, y, gr, paint)
            paint.alpha = 255
            paint.shader = null; paint.color = Color.argb((255 * (1 - e)).toInt(), 255, 255, 255)
            c.drawCircle(x, y, rr, paint)
            anim = true
        }

        // bong bóng phóng to phím
        popupText?.let { label ->
            paint.color = Color.argb(89, 255, 255, 255)
            paint.setShadowLayer(dp(10f), 0f, dp(4f), Color.argb(50, 0, 0, 0))
            c.drawRoundRect(popupRect, dp(14f), dp(14f), paint)
            paint.clearShadowLayer()
            stroke.strokeWidth = dp(1f); stroke.color = Color.argb(140, 255, 255, 255)
            c.drawRoundRect(popupRect, dp(14f), dp(14f), stroke)
            text.textSize = dp(30f) * (.35f + .65f * scale)
            c.drawText(label, popupRect.centerX(), popupRect.centerY() - (text.descent() + text.ascent()) / 2, text)
        }

        if (anim) postInvalidateOnAnimation()
    }
}
