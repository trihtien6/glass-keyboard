package vn.glass.keyboard

import android.content.Context
import android.content.SharedPreferences

/** Các tuỳ chọn người dùng, chia sẻ giữa màn hình cài đặt và dịch vụ bàn phím. */
class Prefs(context: Context) {
    val sp: SharedPreferences = context.getSharedPreferences("glass_prefs", Context.MODE_PRIVATE)

    /** 0 = Thật, 1 = Tự nhiên, 2 = Mềm (giống ba nút trong demo). */
    var glassMode: Int
        get() = sp.getInt(K_GLASS, 1)
        set(v) = sp.edit().putInt(K_GLASS, v).apply()
    var vni: Boolean
        get() = sp.getBoolean(K_VNI, false)
        set(v) = sp.edit().putBoolean(K_VNI, v).apply()
    var vietnamese: Boolean
        get() = sp.getBoolean(K_VN, true)
        set(v) = sp.edit().putBoolean(K_VN, v).apply()
    // ---- tuỳ chọn phím (giống mục "Lựa chọn ưu tiên → Phím" của Gboard) ----
    var numberRow: Boolean
        get() = sp.getBoolean("number_row", false)
        set(v) = sp.edit().putBoolean("number_row", v).apply()
    var numberRowPassword: Boolean
        get() = sp.getBoolean("number_row_pw", true)
        set(v) = sp.edit().putBoolean("number_row_pw", v).apply()
    var emojiKey: Boolean
        get() = sp.getBoolean("emoji_key", false)
        set(v) = sp.edit().putBoolean("emoji_key", v).apply()
    var commaKey: Boolean
        get() = sp.getBoolean("comma_key", true)
        set(v) = sp.edit().putBoolean("comma_key", v).apply()
    var periodKey: Boolean
        get() = sp.getBoolean("period_key", true)
        set(v) = sp.edit().putBoolean("period_key", v).apply()

    /** Vệt sáng trên kính chạy theo độ nghiêng máy. */
    var tiltShine: Boolean
        get() = sp.getBoolean("tilt_shine", true)
        set(v) = sp.edit().putBoolean("tilt_shine", v).apply()

    /** Âm lượng tiếng bấm phím: 0 nhỏ, 1 vừa, 2 to. */
    var soundLevel: Int
        get() = sp.getInt("sound_level", 1)
        set(v) = sp.edit().putInt("sound_level", v).apply()
    /** Chiều cao phím: chỉ số trong [KEY_HEIGHTS] (2 = mặc định). */
    var keyHeight: Int
        get() = sp.getInt("key_height", 2)
        set(v) = sp.edit().putInt("key_height", v).apply()
    var sound: Boolean
        get() = sp.getBoolean(K_SOUND, false)
        set(v) = sp.edit().putBoolean(K_SOUND, v).apply()
    var vibrate: Boolean
        get() = sp.getBoolean(K_VIB, true)
        set(v) = sp.edit().putBoolean(K_VIB, v).apply()
    var sparks: Boolean
        get() = sp.getBoolean(K_SPARKS, true)
        set(v) = sp.edit().putBoolean(K_SPARKS, v).apply()
    /** Tắt = chế độ tiết kiệm pin: bỏ nền chuyển động, vệt sáng, giọt kính, rung thạch. */
    var fullMotion: Boolean
        get() = sp.getBoolean(K_MOTION, true)
        set(v) = sp.edit().putBoolean(K_MOTION, v).apply()
    var blurBehind: Boolean
        get() = sp.getBoolean(K_BEHIND, false)
        set(v) = sp.edit().putBoolean(K_BEHIND, v).apply()
    var learnWords: Boolean
        get() = sp.getBoolean(K_LEARN, true)
        set(v) = sp.edit().putBoolean(K_LEARN, v).apply()
    /** Có ảnh nền riêng (lưu trong filesDir/wallpaper.jpg) hay dùng gradient động. */
    var customWallpaper: Boolean
        get() = sp.getBoolean(K_WALL, false)
        set(v) = sp.edit().putBoolean(K_WALL, v).apply()
    /** Nền trong suốt: không vẽ nền riêng, thấy app phía sau; phím dạng kính tối. */
    var transparentBg: Boolean
        get() = sp.getBoolean("transparent_bg", false)
        set(v) = sp.edit().putBoolean("transparent_bg", v).apply()
    var theme: Int
        get() = sp.getInt(K_THEME, 0)
        set(v) = sp.edit().putInt(K_THEME, v).apply()
    /** Lưu lịch sử bộ nhớ tạm (chỉ trong RAM khi bàn phím chạy) để dán lại chữ / ảnh. */
    var clipHistory: Boolean
        get() = sp.getBoolean(K_CLIP, true)
        set(v) = sp.edit().putBoolean(K_CLIP, v).apply()
    /** Gợi ý sticker trên thanh gợi ý khi chữ đang gõ khớp từ khoá. */
    var stickerSuggest: Boolean
        get() = sp.getBoolean("sticker_suggest", true)
        set(v) = sp.edit().putBoolean("sticker_suggest", v).apply()
    /** Hiện ảnh chụp màn hình mới trong khay 📋 và trên thanh gợi ý (cần quyền Ảnh). */
    var screenshots: Boolean
        get() = sp.getBoolean("screenshots", true)
        set(v) = sp.edit().putBoolean("screenshots", v).apply()
    /** Gõ hai dấu cách liền nhau thành ". " (rồi viết hoa câu sau). */
    var doubleSpacePeriod: Boolean
        get() = sp.getBoolean("double_space", true)
        set(v) = sp.edit().putBoolean("double_space", v).apply()
    var wallpaperStamp: Long
        get() = sp.getLong(K_WALL_STAMP, 0)
        set(v) = sp.edit().putLong(K_WALL_STAMP, v).apply()

    companion object {
        const val K_GLASS = "glass"; const val K_VNI = "vni"; const val K_VN = "vn"
        val KEY_HEIGHTS = floatArrayOf(.84f, .92f, 1f, 1.08f, 1.16f)
        val KEY_HEIGHT_NAMES = listOf("Thấp", "Hơi thấp", "Vừa", "Hơi cao", "Cao")
        val SOUND_LEVELS = floatArrayOf(.15f, .45f, .9f)
        val SOUND_LEVEL_NAMES = listOf("Nhỏ", "Vừa", "To")
        const val K_SOUND = "sound"; const val K_VIB = "vibrate"; const val K_SPARKS = "sparks"
        const val K_MOTION = "motion"; const val K_BEHIND = "blur_behind"; const val K_LEARN = "learn"
        const val K_WALL = "wallpaper"; const val K_WALL_STAMP = "wallpaper_stamp"
        const val K_THEME = "theme"; const val K_CLIP = "clip_history"

        /** [tên, blur dp, tint, độ trắng phím, độ khúc xạ, tán sắc] — ba mức của demo. */
        val MODES = listOf(
            GlassMode("Thật", 8f, .06f, .10f, 1.0f, .14f),
            GlassMode("Tự nhiên", 22f, .14f, .13f, .65f, .08f),
            GlassMode("Mềm", 40f, .24f, .16f, .35f, .03f),
        )
    }
}

data class GlassMode(
    val name: String, val blurDp: Float, val tint: Float, val key: Float,
    val refraction: Float, val dispersion: Float,
)
