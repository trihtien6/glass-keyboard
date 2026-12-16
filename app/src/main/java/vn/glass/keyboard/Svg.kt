package vn.glass.keyboard

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.PathParser

/** Vẽ vài phần tử SVG cơ bản lên Canvas (dùng cho sticker sinh từ tools/sticker_art.py). */
object Svg {
    class Radial(val cx: Float, val cy: Float, val r: Float, val colors: IntArray) {
        val shader: Shader by lazy {
            RadialGradient(cx, cy, r, colors, floatArrayOf(0f, .3f, 1f), Shader.TileMode.CLAMP)
        }
    }

    private val paths = HashMap<String, Path>()

    @Synchronized
    private fun path(d: String): Path = paths.getOrPut(d) { PathParser.createPathFromPathData(d) }

    private fun fillPaint(color: Int?, g: Radial?) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        if (g != null) shader = g.shader else if (color != null) color.also { this.color = it }
    }

    private fun strokePaint(color: Int, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = w; this.color = color
        strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
    }

    private fun shape(c: Canvas, fill: Int?, g: Radial?, stroke: Int?, w: Float, draw: (Paint) -> Unit) {
        if (fill != null || g != null) draw(fillPaint(fill, g))
        if (stroke != null && w > 0f) draw(strokePaint(stroke, w))
    }

    fun p(c: Canvas, d: String, fill: Int?, stroke: Int?, w: Float) = shape(c, fill, null, stroke, w) { c.drawPath(path(d), it) }
    fun pg(c: Canvas, d: String, g: Radial, stroke: Int?, w: Float) = shape(c, null, g, stroke, w) { c.drawPath(path(d), it) }

    fun circle(c: Canvas, cx: Float, cy: Float, r: Float, fill: Int?, stroke: Int?, w: Float) =
        shape(c, fill, null, stroke, w) { c.drawCircle(cx, cy, r, it) }
    fun circleG(c: Canvas, cx: Float, cy: Float, r: Float, g: Radial, stroke: Int?, w: Float) =
        shape(c, null, g, stroke, w) { c.drawCircle(cx, cy, r, it) }

    fun ellipse(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, fill: Int?, stroke: Int?, w: Float, rot: Float) =
        rotated(c, rot, cx, cy) { shape(c, fill, null, stroke, w) { p -> c.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), p) } }
    fun ellipseG(c: Canvas, cx: Float, cy: Float, rx: Float, ry: Float, g: Radial, stroke: Int?, w: Float, rot: Float) =
        rotated(c, rot, cx, cy) { shape(c, null, g, stroke, w) { p -> c.drawOval(RectF(cx - rx, cy - ry, cx + rx, cy + ry), p) } }

    fun text(c: Canvas, x: Float, y: Float, size: Float, color: Int, s: String) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = 0x33000000
        c.drawText(s, x, y, p)
        p.style = Paint.Style.FILL; p.color = color
        c.drawText(s, x, y, p)
    }

    private inline fun rotated(c: Canvas, rot: Float, cx: Float, cy: Float, block: () -> Unit) {
        if (rot == 0f) { block(); return }
        c.save(); c.rotate(rot, cx, cy); block(); c.restore()
    }
}
