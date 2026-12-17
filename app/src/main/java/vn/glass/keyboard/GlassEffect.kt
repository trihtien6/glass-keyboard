package vn.glass.keyboard

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Hiệu ứng kính lỏng.
 * - API 33+: AGSL RuntimeShader khúc xạ theo SDF (mép phím cong như thấu kính, giọt kính theo ngón tay),
 *   có tán sắc (tách kênh R/B), nối sau lớp làm mờ.
 * - API 31–32: chỉ RenderEffect làm mờ.
 * - Thấp hơn: không hiệu ứng, nền trong suốt đơn giản.
 */
object GlassEffect {
    private const val TAG = "GlassEffect"

    private const val AGSL = """
uniform shader content;
uniform shader dmap;
uniform float uMapScale;
uniform float uMapAmt;
uniform float3 uLens;
uniform float4 uLensT;
uniform float uLensOn;
uniform float uLensAmt;
uniform float uDisp;

half4 main(float2 p) {
    float2 off = float2(0.0, 0.0);
    float rim = 0.0;
    if (uMapAmt > 0.0) {
        half4 m = dmap.eval(p * uMapScale);
        off += (float2(m.r, m.g) - 0.5) * 2.0 * uMapAmt;
        rim = float(m.b);
    }
    if (uLensOn > 0.001) {
        float2 d = p - uLens.xy;
        float2 l = float2(d.x * uLensT.x + d.y * uLensT.y, -d.x * uLensT.y + d.y * uLensT.x);
        l = l / uLensT.zw;
        float r = length(l) / uLens.z;
        if (r < 1.0) {
            float k = pow(r, 1.6);
            off -= (d / uLens.z) * k * uLensAmt * uLensOn;
            // viền sáng theo hướng ánh sáng (trên-trái sáng hơn, dưới-phải tối hơn) như kính thật
            float lit = 0.6 + 0.4 * clamp(-(d.x + d.y) / (uLens.z * 1.4142), -1.0, 1.0);
            rim += smoothstep(0.82, 1.0, r) * 0.35 * lit * uLensOn;
        }
    }
    half4 c;
    if (uDisp > 0.0 && (abs(off.x) + abs(off.y)) > 0.01) {
        half4 g = content.eval(p + off);
        half r = content.eval(p + off * (1.0 + uDisp)).r;
        half b = content.eval(p + off * (1.0 - uDisp)).b;
        c = half4(r, g.g, b, g.a);
    } else {
        c = content.eval(p + off);
    }
    c.rgb = c.rgb + half3(rim * 0.45) * c.a;
    return c;
}
"""

    val supported get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
    private var broken = false

    @RequiresApi(33)
    class Refractor {
        val shader = RuntimeShader(AGSL)
        private var mapBitmap: Bitmap? = null

        init {
            val dummy = Bitmap.createBitmap(1, 1, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF808080.toInt()) }
            shader.setInputShader("dmap", BitmapShader(dummy, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
            setMap(0f, 1f)
            setLens(0f, 0f, 1f, 0f, 1f, 1f, 0f, 0f)
            shader.setFloatUniform("uDisp", 0f)
        }

        fun setMap(amt: Float, scale: Float) {
            shader.setFloatUniform("uMapAmt", amt)
            shader.setFloatUniform("uMapScale", scale)
        }

        fun setMapBitmap(b: Bitmap) {
            mapBitmap = b
            shader.setInputShader("dmap", BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP))
        }

        fun setLens(x: Float, y: Float, r: Float, angle: Float, sx: Float, sy: Float, on: Float, amt: Float) {
            shader.setFloatUniform("uLens", x, y, r)
            shader.setFloatUniform("uLensT", kotlin.math.cos(angle), kotlin.math.sin(angle), sx, sy)
            shader.setFloatUniform("uLensOn", on)
            shader.setFloatUniform("uLensAmt", amt)
        }

        fun setDispersion(d: Float) = shader.setFloatUniform("uDisp", d)

        fun effect(blurPx: Float): RenderEffect {
            val refract = RenderEffect.createRuntimeShaderEffect(shader, "content")
            return if (blurPx > 0.5f) RenderEffect.createChainEffect(
                refract, frosted(blurPx),
            ) else refract
        }
    }

    /**
     * Kính mờ kiểu Liquid Glass: làm mờ rồi tăng độ rực màu ~1,4× (blur(24px) saturate(1.4) trong
     * hướng dẫn của apple-design-skill) để màu phía sau không bị xám đục.
     */
    @RequiresApi(31)
    fun frosted(blurPx: Float): RenderEffect {
        val sat = android.graphics.ColorMatrix().apply { setSaturation(1.4f) }
        return RenderEffect.createColorFilterEffect(android.graphics.ColorMatrixColorFilter(sat),
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP))
    }

    /** Tạo bộ khúc xạ; nếu máy không biên dịch được shader thì trả null và dùng làm mờ thường. */
    fun newRefractor(): Any? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || broken) return null
        return try {
            Refractor()
        } catch (t: Throwable) {
            Log.w(TAG, "AGSL không chạy được, chuyển sang làm mờ", t)
            broken = true
            null
        }
    }

    /**
     * Bản đồ dịch chuyển cho mép các phím (độ phân giải = kích thước × scale).
     * R,G = hướng dịch chuyển (0.5 = đứng yên), B = độ sáng viền. Alpha luôn 255 để tránh nhân trước alpha.
     */
    fun buildKeyMap(w: Int, h: Int, scale: Float, keys: List<RectF>, radius: Float, bevel: Float): Bitmap {
        val mw = max(1, (w * scale).toInt()); val mh = max(1, (h * scale).toInt())
        val px = IntArray(mw * mh) { 0xFF808080.toInt() }
        val r = radius * scale; val bv = max(1f, bevel * scale)
        for (k in keys) {
            val l = k.left * scale; val t = k.top * scale; val rr = k.right * scale; val b = k.bottom * scale
            val cx = (l + rr) / 2; val cy = (t + b) / 2
            val hx = (rr - l) / 2; val hy = (b - t) / 2
            val rad = min(r, min(hx, hy))
            for (y in max(0, t.toInt())..min(mh - 1, b.toInt())) {
                for (x in max(0, l.toInt())..min(mw - 1, rr.toInt())) {
                    val dx = x + .5f - cx; val dy = y + .5f - cy
                    val qx = abs(dx) - (hx - rad); val qy = abs(dy) - (hy - rad)
                    val ox = max(qx, 0f); val oy = max(qy, 0f)
                    val outer = sqrt(ox * ox + oy * oy)
                    val sd = outer + min(max(qx, qy), 0f) - rad
                    if (sd > 0f || sd < -bv) continue
                    var nx: Float; var ny: Float
                    if (outer > 0f) { nx = ox / outer; ny = oy / outer } else if (qx > qy) { nx = 1f; ny = 0f } else { nx = 0f; ny = 1f }
                    if (dx < 0) nx = -nx
                    if (dy < 0) ny = -ny
                    val tt = 1f + sd / bv            // 0 ở trong, 1 ở mép
                    val f = tt * tt
                    val rx = (128 + nx * f * 127).toInt().coerceIn(0, 255)
                    val gy = (128 + ny * f * 127).toInt().coerceIn(0, 255)
                    val light = ((-nx * .55f - ny * .85f).coerceAtLeast(0f) * f * f * 255).toInt().coerceIn(0, 255)
                    px[y * mw + x] = (0xFF shl 24) or (rx shl 16) or (gy shl 8) or light
                }
            }
        }
        return Bitmap.createBitmap(px, mw, mh, Bitmap.Config.ARGB_8888)
    }
}
