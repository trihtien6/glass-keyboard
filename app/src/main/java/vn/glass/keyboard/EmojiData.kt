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
