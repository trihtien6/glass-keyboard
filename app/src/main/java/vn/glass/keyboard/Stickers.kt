package vn.glass.keyboard

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.graphics.PathParser
import java.io.File
import java.io.FileOutputStream

/**
 * Tám nhân vật sticker tự vẽ, chép nguyên các hình SVG (viewBox 120×120) trong bản demo index.html,
 * vẽ lại bằng Canvas và xuất ra PNG để gửi qua Commit Content API.
 */
object Stickers {
    /** Kiểu chuyển động khi xuất GIF (xem StickerStore.builtinGif). */
    enum class Anim { WOB, WAVE, BOUNCE, SHAKE, PULSE, FLOAT }

    class Sticker(
        val c1: Int, val c2: Int, val type: String, val label: String,
        val anim: Anim = Anim.WOB,
        /** Vẽ thân + mặt (hệ toạ độ 120×120); null = kiểu mặt tròn của demo. */
        val art: ((Canvas) -> Unit)? = null,
    )

    /** 8 sticker mặt tròn của demo + bộ Bao & Mướp (StickerArt). */
    val ALL: List<Sticker> by lazy { DEMO + StickerArt.ALL }

    private val DEMO = listOf(
        Sticker(0xFFFFB347.toInt(), 0xFFFF7A1A.toInt(), "happy", "Chào!"),
        Sticker(0xFF7EE0FF.toInt(), 0xFF2FA8FF.toInt(), "love", "Yêu"),
        Sticker(0xFFC3A6FF.toInt(), 0xFF7B5CFF.toInt(), "wink", "Ok nha"),
        Sticker(0xFFFFD23F.toInt(), 0xFFF2A900.toInt(), "laugh", "Hihi"),
        Sticker(0xFF9CF0B5.toInt(), 0xFF2FBF71.toInt(), "thanks", "Cảm ơn"),
        Sticker(0xFFFF9EC4.toInt(), 0xFFFF4F8B.toInt(), "sad", "Buồn"),
        Sticker(0xFFB8C4FF.toInt(), 0xFF5868E0.toInt(), "sleep", "Ngủ ngon"),
        Sticker(0xFFFFC2A8.toInt(), 0xFFFF6A3D.toInt(), "wow", "Wow"),
    )

    private const val INK = 0xFF2A1A3A.toInt()
    private val cache = HashMap<Int, Bitmap>()

    @Synchronized private fun cached(key: Int, make: () -> Bitmap): Bitmap = cache.getOrPut(key, make)

    private fun p(d: String): Path = PathParser.createPathFromPathData(d)

    fun bitmap(i: Int, size: Int = 360): Bitmap = cached(i * 10000 + size) {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        c.scale(size / 120f, size / 120f)
        draw(c, ALL[i])
        b
    }

    /** Ghi PNG vào cache/stickers để FileProvider chia sẻ. */
    fun pngFile(context: Context, i: Int): File {
        val dir = File(context.cacheDir, "stickers").apply { mkdirs() }
        val f = File(dir, "sticker_${ALL[i].type}.png")
        if (!f.exists() || f.length() == 0L) {
            FileOutputStream(f).use { bitmap(i, 512).compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        return f
    }

    fun draw(c: Canvas, s: Sticker) {
        val art = s.art
        if (art != null) { art(c); drawLabel(c, s); return }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        // Thân: radialGradient cx 35% cy 30% r 75% (theo hộp bao của hình), viền trắng 4
        val body = p("M60 12c26 0 46 18 46 44 0 28-18 46-46 46S14 86 14 58c0-26 20-46 46-46z")
        fill.shader = RadialGradient(
            14f + .35f * 92f, 12f + .30f * 90f, .75f * 91f,
            intArrayOf(Color.argb(230, 255, 255, 255), s.c1, s.c2), floatArrayOf(0f, .25f, 1f), Shader.TileMode.CLAMP,
        )
        c.drawPath(body, fill)
        fill.shader = null
        stroke.color = Color.WHITE; stroke.strokeWidth = 4f
        c.drawPath(body, stroke)
        // Vệt bóng
        c.save(); c.rotate(-25f, 40f, 30f)
        fill.color = Color.argb(140, 255, 255, 255)
        c.drawOval(RectF(28f, 24f, 52f, 36f), fill)
        c.restore()
        // Má hồng
        fill.color = Color.argb(115, 0xFF, 0x7A, 0xA8)
        c.drawCircle(38f, 70f, 6f, fill); c.drawCircle(82f, 70f, 6f, fill)

        fill.color = INK
        stroke.color = INK; stroke.strokeWidth = 4f
        when (s.type) {
            "happy", "thanks" -> c.drawPath(p("M42 58q6-8 12 0M66 58q6-8 12 0"), stroke)
            "love" -> {
                fill.color = 0xFFFF2D6B.toInt()
                c.drawPath(p("M48 52c-4-6-12-1-6 5l6 6 6-6c6-6-2-11-6-5zM72 52c-4-6-12-1-6 5l6 6 6-6c6-6-2-11-6-5z"), fill)
                fill.color = INK
            }
            "wink" -> { c.drawCircle(48f, 56f, 5f, fill); c.drawPath(p("M66 57h12"), stroke) }
            "laugh" -> c.drawPath(p("M42 54l10 5-10 5M78 54l-10 5 10 5"), stroke)
            "sad" -> {
                c.drawCircle(48f, 57f, 5f, fill); c.drawCircle(72f, 57f, 5f, fill)
                fill.color = 0xFF4FC3FF.toInt(); c.drawPath(p("M80 62q4 8 0 12q-4-4 0-12"), fill); fill.color = INK
            }
            "sleep" -> {
                c.drawPath(p("M42 58h12M66 58h12"), stroke)
                val t = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; typeface = Typeface.DEFAULT_BOLD }
                t.textSize = 16f; c.drawText("z", 84f, 40f, t)
                t.textSize = 12f; c.drawText("z", 94f, 30f, t)
            }
            "wow" -> {
                val w = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
                stroke.strokeWidth = 3f
                for (x in floatArrayOf(48f, 72f)) {
                    c.drawCircle(x, 56f, 6f, w); c.drawCircle(x, 56f, 6f, stroke); c.drawCircle(x, 56f, 2.5f, fill)
                }
                stroke.strokeWidth = 4f
            }
        }
        // Miệng
        when (s.type) {
            "sad" -> c.drawPath(p("M52 76q8-6 16 0"), stroke)
            "wow" -> c.drawOval(RectF(54f, 68f, 66f, 84f), fill)
            "sleep" -> { stroke.strokeWidth = 3f; c.drawPath(p("M55 75q5 3 10 0"), stroke) }
            "laugh" -> c.drawPath(p("M46 70q14 18 28 0z"), fill)
            else -> c.drawPath(p("M48 70q12 12 24 0"), stroke)
        }
        drawLabel(c, s)
    }

    /** Nhãn chữ trên nền trắng, nghiêng -6° (giống demo). */
    private fun drawLabel(c: Canvas, s: Sticker) {
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save(); c.rotate(-6f, 60f, 104f)
        val w = s.label.length * 10.4f + 16f
        fill.color = Color.WHITE
        c.drawRoundRect(RectF(60f - w / 2, 92f, 60f + w / 2, 116f), 12f, 12f, fill)
        val t = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = s.c2; textSize = 15f; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        c.drawText(s.label, 60f, 109f, t)
        c.restore()
    }

    val EMOJI = ("😀 😂 🥰 😍 😘 😎 🤩 🥳 😅 😭 😡 😴 🤔 🙄 😇 🤗 👍 👏 🙏 💪 👋 🤝 ❤️ 🧡 💛 💚 💙 💜 🔥 ✨ 🎉 🌸 🍜 ☕ 🧋 🍰 🐶 🐱 🐼 🌙 " +
        "😊 😉 😋 😜 🤭 😢 😤 🥺 😱 🤯 👌 ✌️ 🤞 🙌 💯 💖 💔 🌹 🌈 ⭐ 🍀 🎁 🎂 🍕 🍓 🍉 🐰 🐻 🐷 🐸").split(" ")
}
