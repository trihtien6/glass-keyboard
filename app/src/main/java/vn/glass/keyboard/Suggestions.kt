package vn.glass.keyboard

import android.content.Context
import org.json.JSONObject

/**
 * Gợi ý từ: từ điển tiếng Việt cơ bản (assets/vi_words.txt) + từ người dùng đã gõ.
 * Từ đã học chỉ lưu trong máy (SharedPreferences riêng của app), không gửi đi đâu.
 */
class Suggestions(private val context: Context) {
    private val base: List<String> by lazy {
        runCatching {
            context.assets.open("vi_words.txt").bufferedReader().readLines()
                .map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.distinct()
        }.getOrDefault(emptyList())
    }
    private val baseStripped by lazy { base.map { VietComposer.strip(it).lowercase() } }
    private val sp = context.getSharedPreferences("learned_words", Context.MODE_PRIVATE)
    private val learned: MutableMap<String, Int> by lazy {
        val m = HashMap<String, Int>()
        runCatching {
            val o = JSONObject(sp.getString("w", "{}")!!)
            o.keys().forEach { if (!TextOps.isVietTypo(it)) m[it] = o.getInt(it) }   // bỏ từ gõ nhầm đã lỡ học
        }
        m
    }
    private var dirty = 0

    fun suggest(word: String, limit: Int = 3): List<String> {
        if (word.isEmpty()) return emptyList()
        val lw = word.lowercase()
        val sw = VietComposer.strip(lw)
        val out = LinkedHashSet<String>()
        learned.entries.asSequence()
            .filter { it.key != lw && (it.key.startsWith(lw) || VietComposer.strip(it.key).startsWith(sw)) }
            .sortedByDescending { it.value }.take(limit).forEach { out += it.key }
        for (i in base.indices) {
            if (out.size >= limit) break
            val d = base[i]
            if (d != lw && (d.startsWith(lw) || baseStripped[i].startsWith(sw))) out += d
        }
        val upper = word.first().isUpperCase()
        return out.take(limit).map { if (upper) it.replaceFirstChar { c -> c.uppercaseChar() } else it }
    }

    fun learn(word: String) {
        val w = word.lowercase().trim()
        if (w.length < 2 || w.length > 24 || w.any { !it.isLetter() } || TextOps.isVietTypo(w)) return
        learned[w] = (learned[w] ?: 0) + 1
        if (learned.size > 3000) learned.entries.minByOrNull { it.value }?.let { learned.remove(it.key) }
        if (++dirty >= 5) save()
    }

    fun save() {
        if (dirty == 0) return
        dirty = 0
        sp.edit().putString("w", JSONObject(learned as Map<*, *>).toString()).apply()
    }

    companion object {
        fun clearLearned(context: Context) =
            context.getSharedPreferences("learned_words", Context.MODE_PRIVATE).edit().clear().apply()
    }
}
