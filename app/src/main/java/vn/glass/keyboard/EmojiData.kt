package vn.glass.keyboard

import android.content.Context
import android.graphics.Paint
import org.json.JSONArray

/**
 * Emoji theo nhóm (assets/emoji.txt, sinh bởi tools/emoji_data.py từ dữ liệu Unicode 15.1)
 * + nhóm "Gần đây". Emoji máy không vẽ được (Android cũ) bị lọc bỏ để không hiện ô vuông trống.
 */
object EmojiData {
    const val RECENT = "Gần đây"
    private const val MAX_RECENT = 40

    class Group(val name: String, val items: List<String>)

    @Volatile private var groups: List<Group>? = null
    private val toneMap = HashMap<String, List<String>>()

    /** 5 biến thể màu da của emoji (rỗng nếu emoji không có màu da). */
    fun tones(ctx: Context, e: String): List<String> { groups(ctx); return toneMap[e] ?: emptyList() }

    fun groups(ctx: Context): List<Group> {
        groups?.let { return it }
        synchronized(this) {
            groups?.let { return it }
            val paint = Paint()
            val out = ArrayList<Group>()
            runCatching {
                var name: String? = null
                ctx.assets.open("emoji.txt").bufferedReader().forEachLine { line ->
                    when {
                        line.startsWith("#") || line.isBlank() -> {}
                        line.startsWith("~") -> {
                            val p = line.substring(1).trim().split(' ').filter { it.isNotEmpty() }
                            if (p.size == 6 && p.drop(1).all { paint.hasGlyph(it) }) toneMap[p[0]] = p.drop(1)
                        }
                        line.startsWith("@") -> name = line.substring(1).trim()
                        name != null -> {
                            val items = line.trim().split(' ').filter { it.isNotEmpty() && paint.hasGlyph(it) }
                            if (items.isNotEmpty()) out += Group(name!!, items)
                        }
                    }
                }
            }
            if (out.isEmpty()) out += Group("Mặt cười", Stickers.EMOJI)   // phòng khi thiếu file
            groups = out
            return out
        }
    }

    /** Các tab: Gần đây (nếu có) + các nhóm. */
    fun tabs(ctx: Context): List<Group> {
        val r = recent(ctx)
        return if (r.isEmpty()) groups(ctx) else listOf(Group(RECENT, r)) + groups(ctx)
    }

    // ---------------- gợi ý emoji theo chữ đang gõ ----------------

    /** Từ khoá tiếng Việt (và vài từ tiếng Anh hay dùng) → emoji. Gõ có dấu hay không dấu đều khớp. */
    private val KEYWORDS: Map<String, String> = mapOf(
        "cười" to "😄 😂 🤣 😆", "haha" to "😂 🤣 😆", "hihi" to "😁 😆 🤭", "hehe" to "😁 😅", "lol" to "😂 🤣",
        "vui" to "😄 😊 🥳", "hạnh phúc" to "🥰 😊 ☺️", "buồn" to "😢 😞 😔", "khóc" to "😭 😢 🥲", "huhu" to "😭 😢",
        "giận" to "😠 😡 🤬", "tức" to "😤 😡", "bực" to "😤 😒", "dỗi" to "😤 😒 🙄", "sợ" to "😨 😱 😰",
        "ngạc nhiên" to "😮 😲 😯", "wow" to "😮 🤩 😲", "trời" to "😱 🙀 😮", "hả" to "😮 🤨 ❓",         "ngại" to "😳 🙈 😅", "xấu hổ" to "😳 🙈", "mắc cỡ" to "😳 🙈", "ngầu" to "😎 🕶️", "cool" to "😎 🆒",
        "mệt" to "😩 😫 🥱", "ngủ" to "😴 💤 🛌", "buồn ngủ" to "🥱 😴", "ngủ ngon" to "😴 🌙 💤", "chán" to "😑 🙄 😒",
        "nghĩ" to "🤔 💭", "suy nghĩ" to "🤔 💭", "im lặng" to "🤫 🤐", "bí mật" to "🤫 🤐", "ốm" to "🤒 🤧 😷", "bệnh" to "🤒 😷",
        "yêu" to "❤️ 😍 🥰", "thương" to "🥰 ❤️ 🤗", "love" to "❤️ 😍 💕", "tim" to "❤️ 💖 💕", "hôn" to "😘 💋 😚",
        "nhớ" to "🥺 💭 ❤️", "ôm" to "🤗 🫂", "crush" to "😍 💘", "thích" to "😍 👍 💕", "đẹp" to "😍 ✨ 💯",
        "dễ thương" to "🥰 🤗 😊", "cute" to "🥰 😊", "xinh" to "😍 ✨", "đẹp trai" to "😎 😍",
        "ok" to "👌 👍", "oke" to "👌 👍", "đồng ý" to "👍 🤝", "sai" to "❌ 🙅",
        "đúng" to "✅ 👍 💯", "chuẩn" to "💯 👌", "tuyệt" to "👏 🤩 💯", "giỏi" to "👏 💯 🏆", "đỉnh" to "🔥 💯 🤩",
        "xịn" to "🔥 💎", "vỗ tay" to "👏", "cố lên" to "💪 🔥", "cố gắng" to "💪", "mạnh" to "💪",
        "cảm ơn" to "🙏 ❤️ 🥰", "cám ơn" to "🙏 ❤️", "thanks" to "🙏 ❤️", "xin lỗi" to "🙏 😔 🥺", "sorry" to "🙏 😔",
        "chào" to "👋 😊", "hello" to "👋 😊", "hi" to "👋", "tạm biệt" to "👋 😢", "bye" to "👋 😘",
        "chúc mừng" to "🎉 🥳 🎊", "sinh nhật" to "🎂 🎉 🎁", "quà" to "🎁", "tiệc" to "🥳 🎉 🍻", "tết" to "🧧 🎆 🌸",
        "năm mới" to "🎆 🎊 🧧", "giáng sinh" to "🎄 🎅 🎁", "noel" to "🎄 🎅", "trung thu" to "🥮 🏮 🌕",
        "ăn" to "🍚 😋 🍜", "đói" to "😋 🍜 🍚", "ngon" to "😋 🤤", "cơm" to "🍚 🍛", "phở" to "🍜", "bún" to "🍜",
        "bánh mì" to "🥖", "bánh" to "🍰 🥐", "trà sữa" to "🧋", "cà phê" to "☕", "cafe" to "☕", "bia" to "🍺 🍻",
        "nhậu" to "🍻 🍺", "uống" to "🥤 🍹", "pizza" to "🍕", "kem" to "🍦", "trái cây" to "🍉 🍎 🍊", "gà" to "🍗 🐔",
        "mèo" to "🐱 😺 🐈", "chó" to "🐶 🐕", "cá" to "🐟 🐠", "heo" to "🐷", "lợn" to "🐷", "gấu" to "🐻", "thỏ" to "🐰",
        "hoa" to "🌸 🌹 🌺", "cây" to "🌳 🌱", "nắng" to "☀️ 😎", "mưa" to "🌧️ ☔", "lạnh" to "🥶 ❄️", "nóng" to "🥵 🔥",
        "trăng" to "🌙 🌕", "biển" to "🏖️ 🌊", "núi" to "⛰️ 🏔️", "lửa" to "🔥",
        "nhà" to "🏠", "trường" to "🏫", "học" to "📚 ✏️", "thi" to "📝 😰", "làm việc" to "💻 💼",         "tiền" to "💰 💸 🤑", "giàu" to "🤑 💰", "điện thoại" to "📱", "game" to "🎮", "chơi" to "🎮 🥳",
        "nhạc" to "🎵 🎧", "hát" to "🎤 🎶", "phim" to "🎬 🍿", "ảnh" to "📸", "chạy" to "🏃 💨",
        "xe" to "🛵 🚗", "máy bay" to "✈️", "du lịch" to "✈️ 🧳 🏖️", "bóng đá" to "⚽", "thể thao" to "⚽ 🏀",
        "gym" to "💪 🏋️", "đau" to "🤕 😣", "chết" to "💀 😵", "sốc" to "😱 😨", "hồi hộp" to "😬 😰",
        "may mắn" to "🍀 🤞", "cầu nguyện" to "🙏", "hy vọng" to "🤞 🙏", "bình tĩnh" to "😌 🧘", "nhanh" to "⚡ 💨",
        "chờ" to "⏳ 🕐", "đợi" to "⏳", "sáng" to "🌅 ☀️", "tối" to "🌙", "đêm" to "🌃 🌙", "trời ơi" to "🤦 😱",
        "facepalm" to "🤦", "nhún vai" to "🤷", "kệ" to "🤷 🙄",     )
    private class Kw(val exact: String, val plain: String, val emoji: List<String>)
    private val keyIndex: List<Kw> by lazy {
        KEYWORDS.map { (k, v) -> Kw(k.lowercase(), StickerLibrary.norm(k), v.split(' ').filter { it.isNotEmpty() }) }
    }

    /**
     * Emoji gợi ý cho từ đang gõ (prev = từ trước, để khớp cụm như "cảm ơn").
     * Gõ có dấu thì phải khớp đúng dấu ("tôi" không ra 🌙 của "tối"); gõ không dấu thì khớp bỏ dấu.
     */
    fun suggest(prev: String, word: String, limit: Int = 3): List<String> {
        if (StickerLibrary.norm(word).length < 2) return emptyList()
        fun Kw.match(t: String) = if (t.any { it.code > 127 }) exact == t.lowercase() else plain == StickerLibrary.norm(t)
        val phrase = if (prev.isNotBlank()) "$prev $word" else ""
        val hit = (if (phrase.isNotEmpty()) keyIndex.firstOrNull { it.match(phrase) } else null)
            ?: keyIndex.firstOrNull { it.match(word) }
            ?: prefixHit(word)
        return hit?.emoji?.take(limit) ?: emptyList()
    }

    /**
     * Gõ dở một từ khoá một chữ ("hah" → "haha"). Không gợi ý theo cụm nhiều chữ: gõ "máy" không được ra ✈️ của "máy bay".
     * Gõ có dấu thì tiền tố cũng phải đúng dấu.
     */
    private fun prefixHit(word: String): Kw? {
        val accented = word.any { it.code > 127 }
        val k = if (accented) word.lowercase() else StickerLibrary.norm(word)
        if (k.length < 3) return null
        return keyIndex.firstOrNull { kw ->
            ' ' !in kw.plain && (if (accented) kw.exact else kw.plain).let { it.length > k.length && it.startsWith(k) }
        }
    }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("emoji", Context.MODE_PRIVATE)

    fun recent(ctx: Context): List<String> = runCatching {
        val a = JSONArray(prefs(ctx).getString("recent", "[]"))
        (0 until a.length()).map { a.getString(it) }
    }.getOrDefault(emptyList())

    fun recordUse(ctx: Context, e: String) {
        val list = (listOf(e) + recent(ctx).filter { it != e }).take(MAX_RECENT)
        prefs(ctx).edit().putString("recent", JSONArray(list).toString()).apply()
    }
}
