package vn.glass.keyboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Phân loại và tìm sticker.
 *
 * - Sticker có sẵn chia theo nhân vật (Bao, Mướp, Mặt tròn), từ khoá ở [BUILTIN_TAGS].
 * - Sticker của tôi: mỗi file có tên bộ (tên file ZIP, hoặc "Của tôi") và từ khoá
 *   (lấy từ tên ảnh, từ file JSON đi kèm trong ZIP nếu có, hoặc do bạn tự đặt trong app cài đặt).
 *   Lưu ở filesDir/sticker_meta.json — chỉ trong máy.
 * - "Gần đây": các sticker vừa gửi (tối đa 16).
 */
object StickerLibrary {
    const val RECENT = "Gần đây"
    const val MINE = "Của tôi"
    private const val MAX_RECENT = 16

    class Pack(val name: String, val items: List<StickerStore.Item>)

    /** Từ khoá cho sticker có sẵn (theo Sticker.type). Gõ có dấu hay không dấu đều khớp. */
    val BUILTIN_TAGS: Map<String, List<String>> = mapOf(
        "happy" to listOf("chào", "hello", "hi", "vui"),
        "love" to listOf("yêu", "thương", "love", "tim"),
        "wink" to listOf("ok", "oke", "nha", "được"),
        "laugh" to listOf("hihi", "haha", "cười", "vui"),
        "thanks" to listOf("cảm ơn", "cám ơn", "thanks", "thank"),
        "sad" to listOf("buồn", "khóc", "sad"),
        "sleep" to listOf("ngủ", "ngủ ngon", "good night", "mệt"),
        "wow" to listOf("wow", "ồ", "ngạc nhiên", "trời"),
        "bao_hello" to listOf("chào", "xin chào", "hello", "hi", "chào nha"),
        "bao_love" to listOf("thương", "yêu", "love", "tim"),
        "bao_thanks" to listOf("cảm ơn", "cám ơn", "thanks", "thank"),
        "bao_haha" to listOf("haha", "hihi", "cười", "vui"),
        "bao_pout" to listOf("dỗi", "hờn", "giận", "hứ"),
        "bao_cry" to listOf("huhu", "khóc", "buồn", "sad"),
        "bao_shy" to listOf("ngại", "ngại quá", "mắc cỡ", "xấu hổ"),
        "bao_hungry" to listOf("đói", "ăn", "cơm", "đói bụng"),
        "muop_ok" to listOf("ok", "oke", "được", "đồng ý"),
        "muop_great" to listOf("tuyệt", "đỉnh", "giỏi", "xịn", "wow"),
        "muop_wait" to listOf("chờ", "đợi", "chờ xíu", "xíu"),
        "muop_what" to listOf("hả", "gì", "sao", "what"),
        "muop_angry" to listOf("giận", "tức", "bực", "cáu"),
        "muop_sleepy" to listOf("buồn ngủ", "ngủ", "mệt", "ngáp"),
        "muop_love" to listOf("yêu", "yêu nè", "thương", "love"),
        "muop_bye" to listOf("bye", "bai", "tạm biệt", "bye bye"),
    )

    /** Từ tiếng Anh hay gặp trong tên file sticker → thêm từ tiếng Việt để gõ tiếng Việt vẫn tìm ra. */
    private val EN_VI: Map<String, List<String>> = mapOf(
        "cry" to listOf("khóc", "huhu", "buồn"), "crying" to listOf("khóc", "huhu"),
        "sad" to listOf("buồn"), "happy" to listOf("vui"), "smile" to listOf("cười", "vui"),
        "laugh" to listOf("cười", "haha"), "lol" to listOf("haha", "cười"),
        "love" to listOf("yêu", "thương"), "heart" to listOf("tim", "yêu"), "kiss" to listOf("hôn"),
        "angry" to listOf("giận", "tức"), "mad" to listOf("giận", "tức"),
        "sleep" to listOf("ngủ"), "sleepy" to listOf("buồn ngủ", "ngủ"), "tired" to listOf("mệt"),
        "thanks" to listOf("cảm ơn"), "thank" to listOf("cảm ơn"), "sorry" to listOf("xin lỗi"),
        "hello" to listOf("chào"), "hi" to listOf("chào"), "bye" to listOf("tạm biệt", "bye"),
        "ok" to listOf("ok", "được"), "yes" to listOf("có", "đúng"), "no" to listOf("không"),
        "eat" to listOf("ăn"), "food" to listOf("ăn", "đói"), "hungry" to listOf("đói"),
        "shy" to listOf("ngại"), "wow" to listOf("wow", "ngạc nhiên"), "surprise" to listOf("ngạc nhiên"),
        "scared" to listOf("sợ"), "fear" to listOf("sợ"), "cute" to listOf("dễ thương"),
        "wait" to listOf("chờ", "đợi"), "think" to listOf("nghĩ"), "dance" to listOf("nhảy"),
        "good" to listOf("tốt", "giỏi"), "great" to listOf("tuyệt"), "cool" to listOf("ngầu"),
    )

    // ---------------- metadata của Sticker của tôi ----------------

    private class Meta(var pack: String, var tags: List<String>)

    private var meta: HashMap<String, Meta>? = null

    private fun metaFile(ctx: Context) = File(ctx.filesDir, "sticker_meta.json")

    @Synchronized
    private fun metaMap(ctx: Context): HashMap<String, Meta> {
        meta?.let { return it }
        val m = HashMap<String, Meta>()
        runCatching {
            val o = JSONObject(metaFile(ctx).readText())
            for (k in o.keys()) {
                val e = o.getJSONObject(k)
                m[k] = Meta(e.optString("p", MINE), e.optString("t").split('|').filter { it.isNotBlank() })
            }
        }
        meta = m
        return m
    }

    @Synchronized
    private fun saveMeta(ctx: Context) {
        val m = meta ?: return
        val dir = StickerStore.userDir(ctx)
        m.keys.retainAll { File(dir, it).exists() }
        val o = JSONObject()
        for ((k, v) in m) o.put(k, JSONObject().put("p", v.pack).put("t", v.tags.joinToString("|")))
        val tmp = File(ctx.filesDir, "sticker_meta.json.tmp")
        tmp.writeText(o.toString())
        tmp.renameTo(metaFile(ctx))
        dropIndex()
    }

    /** Ghi bộ + từ khoá cho các file vừa nhập. tagsByFile: tên file trong máy → từ khoá thêm. */
    @Synchronized
    fun register(ctx: Context, files: List<File>, pack: String, extraTags: Map<String, List<String>> = emptyMap()) {
        if (files.isEmpty()) return
        val m = metaMap(ctx)
        for (f in files) m[f.name] = Meta(pack.ifBlank { MINE }, (extraTags[f.name] ?: emptyList()).map { it.lowercase().trim() }.filter { it.isNotEmpty() }.distinct())
        saveMeta(ctx)
    }

    fun packOf(ctx: Context, f: File): String = metaMap(ctx)[f.name]?.pack ?: MINE

    /** Từ khoá người dùng tự đặt / lấy từ JSON (không gồm từ đoán từ tên file). */
    fun customTags(ctx: Context, f: File): List<String> = metaMap(ctx)[f.name]?.tags ?: emptyList()

    @Synchronized
    fun setTags(ctx: Context, f: File, tags: List<String>) {
        val m = metaMap(ctx)
        val e = m.getOrPut(f.name) { Meta(MINE, emptyList()) }
        e.tags = tags.map { it.lowercase().trim() }.filter { it.isNotEmpty() }.distinct()
        saveMeta(ctx)
    }

    @Synchronized
    fun renamePack(ctx: Context, from: String, to: String) {
        val name = to.trim().take(30).ifEmpty { return }
        val m = metaMap(ctx)
        for (f in StickerStore.mine(ctx)) if (packOf(ctx, f) == from) m.getOrPut(f.name) { Meta(MINE, emptyList()) }.pack = name
        saveMeta(ctx)
    }

    @Synchronized
    fun deletePack(ctx: Context, name: String): Int {
        var n = 0
        for (f in StickerStore.mine(ctx)) if (packOf(ctx, f) == name && f.delete()) n++
        saveMeta(ctx)
        forgetMissing(ctx)
        return n
    }

    @Synchronized
    fun clearAll(ctx: Context) {
        meta = HashMap(); metaFile(ctx).delete(); dropIndex()
        prefs(ctx).edit().remove("recent").apply()
    }

    /** Tên bộ của Sticker của tôi, theo thứ tự xuất hiện (mới nhất trước), kèm số lượng. */
    fun minePacks(ctx: Context): List<Pair<String, Int>> =
        StickerStore.mine(ctx).groupingBy { packOf(ctx, it) }.eachCount().toList()

    // ---------------- các tab trong khay ----------------

    fun builtinPack(i: Int): String {
        val t = Stickers.ALL[i].type
        return when {
            t.startsWith("bao_") -> "Bao"
            t.startsWith("muop_") -> "Mướp"
            else -> "Mặt tròn"
        }
    }

    /** Các tab: Gần đây (nếu có), các bộ của tôi (mới nhập trước), rồi Bao, Mướp, Mặt tròn. */
    fun packs(ctx: Context): List<Pack> {
        val out = ArrayList<Pack>()
        val recent = recent(ctx)
        if (recent.isNotEmpty()) out += Pack(RECENT, recent)
        val mine = LinkedHashMap<String, MutableList<StickerStore.Item>>()
        for (f in StickerStore.mine(ctx)) mine.getOrPut(packOf(ctx, f)) { ArrayList() } += StickerStore.Item.Mine(f)
        for ((name, items) in mine) out += Pack(name, items)
        val builtin = LinkedHashMap<String, MutableList<StickerStore.Item>>()
        for (i in Stickers.ALL.indices) builtin.getOrPut(builtinPack(i)) { ArrayList() } += StickerStore.Item.Builtin(i)
        // Bao, Mướp trước, Mặt tròn sau
        for (name in listOf("Bao", "Mướp", "Mặt tròn")) builtin[name]?.let { out += Pack(name, it) }
        return out
    }

    // ---------------- gần đây ----------------

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("stickers", Context.MODE_PRIVATE)

    fun keyOf(item: StickerStore.Item): String = when (item) {
        is StickerStore.Item.Builtin -> "b:" + Stickers.ALL[item.index].type
        is StickerStore.Item.Mine -> "m:" + item.file.name
    }

    private fun itemOf(ctx: Context, key: String): StickerStore.Item? = when {
        key.startsWith("b:") -> Stickers.ALL.indexOfFirst { it.type == key.substring(2) }.takeIf { it >= 0 }?.let { StickerStore.Item.Builtin(it) }
        key.startsWith("m:") -> File(StickerStore.userDir(ctx), key.substring(2)).takeIf { it.exists() }?.let { StickerStore.Item.Mine(it) }
        else -> null
    }

    private fun recentKeys(ctx: Context): List<String> = runCatching {
        val a = JSONArray(prefs(ctx).getString("recent", "[]"))
        (0 until a.length()).map { a.getString(it) }
    }.getOrDefault(emptyList())

    fun recent(ctx: Context): List<StickerStore.Item> = recentKeys(ctx).mapNotNull { itemOf(ctx, it) }

    fun recordUse(ctx: Context, item: StickerStore.Item) {
        val k = keyOf(item)
        val list = (listOf(k) + recentKeys(ctx).filter { it != k }).take(MAX_RECENT)
        prefs(ctx).edit().putString("recent", JSONArray(list).toString()).apply()
    }

    private fun forgetMissing(ctx: Context) {
        val keep = recentKeys(ctx).filter { itemOf(ctx, it) != null }
        prefs(ctx).edit().putString("recent", JSONArray(keep).toString()).apply()
    }

    // ---------------- tìm theo chữ đang gõ ----------------

    /** Chuẩn hoá để so khớp: chữ thường, bỏ dấu. */
    fun norm(s: String): String = VietComposer.strip(s.lowercase()).trim()

    /** Đoán từ khoá từ tên file: "z_123_0004_chiikawa_cry_01.png" → [chiikawa, cry, khóc, huhu, buồn]. */
    fun tagsFromName(name: String): List<String> {
        var base = name.substringBeforeLast('.')
        base = base.replace(Regex("^z_\\d+_\\d+_"), "").replace(Regex("^s_\\d+(_\\d+)?"), "")
        val words = base.replace(Regex("([a-z])([A-Z])"), "$1 $2")
            .split(Regex("[^\\p{L}\\p{N}]+")).map { it.lowercase() }
            .filter { it.length >= 2 && !it.all(Char::isDigit) }
        return (words + words.flatMap { EN_VI[it] ?: emptyList() }).distinct()
    }

    fun tagsOf(ctx: Context, item: StickerStore.Item): List<String> = when (item) {
        is StickerStore.Item.Builtin -> (BUILTIN_TAGS[Stickers.ALL[item.index].type] ?: emptyList()) + Stickers.ALL[item.index].label.lowercase()
        is StickerStore.Item.Mine -> customTags(ctx, item.file) + tagsFromName(item.file.name)
    }

    /**
     * Sticker khớp với chữ vừa gõ. `prev` là từ đứng trước (để khớp cụm như "cảm ơn"), `word` là từ đang gõ.
     * Điểm: cả cụm trùng từ khoá 4, từ trùng hẳn 3, từ là phần đầu của từ khoá 1 (cần ≥ 2 chữ).
     */
    fun search(ctx: Context, prev: String, word: String, limit: Int = 6): List<StickerStore.Item> {
        val w = norm(word)
        if (w.length < 2) return emptyList()
        val phrase = if (prev.isNotBlank()) norm(prev) + " " + w else ""
        val recentRank = recentKeys(ctx).withIndex().associate { it.value to it.index }
        val scored = ArrayList<Triple<StickerStore.Item, Int, Int>>()
        for ((item, tags) in index(ctx)) {
            var best = 0
            for (n in tags) {
                val s = when {
                    phrase.isNotEmpty() && n == phrase -> 4
                    n == w -> 3
                    n.split(' ').any { it == w } -> 2
                    w.length >= 2 && n.startsWith(w) -> 1
                    else -> 0
                }
                if (s > best) best = s
            }
            if (best > 0) scored += Triple(item, best, recentRank[keyOf(item)] ?: Int.MAX_VALUE)
        }
        return scored.sortedWith(compareByDescending<Triple<StickerStore.Item, Int, Int>> { it.second }.thenBy { it.third })
            .take(limit).map { it.first }
    }

    // Chỉ mục (sticker → từ khoá đã chuẩn hoá), dựng lại khi thư mục sticker hoặc metadata đổi.
    private var indexCache: List<Pair<StickerStore.Item, List<String>>>? = null
    private var indexStamp = ""

    @Synchronized
    private fun index(ctx: Context): List<Pair<StickerStore.Item, List<String>>> {
        val dir = StickerStore.userDir(ctx)
        val stamp = "${dir.lastModified()}:${dir.list()?.size}:${metaFile(ctx).lastModified()}"
        indexCache?.let { if (stamp == indexStamp) return it }
        val all = StickerStore.mine(ctx).map { StickerStore.Item.Mine(it) } + Stickers.ALL.indices.map { StickerStore.Item.Builtin(it) }
        val built = all.map { it to tagsOf(ctx, it).map(::norm).distinct() }
        indexCache = built; indexStamp = stamp
        return built
    }

    @Synchronized private fun dropIndex() { indexCache = null }

    // ---------------- JSON đi kèm ZIP ----------------

    /**
     * Đọc từ khoá từ file JSON trong ZIP (nếu có). Hỗ trợ các dạng hay gặp:
     * [{"file": "a.png", "tags": ["vui"]}], {"stickers": [...]}, {"a.png": ["vui", "cười"]}, {"a.png": "vui cười"}.
     * Trả về: tên ảnh gốc (không đường dẫn, chữ thường) → từ khoá.
     */
    fun parseTagJson(text: String): Map<String, List<String>> {
        val out = HashMap<String, List<String>>()
        fun fileKey(s: String) = s.substringAfterLast('/').lowercase()
        fun strings(v: Any?): List<String> = when (v) {
            is JSONArray -> (0 until v.length()).flatMap { strings(v.opt(it)) }
            is String -> v.split(',', ';', '|').map { it.trim() }.filter { it.isNotEmpty() && it.length <= 30 }
            else -> emptyList()
        }
        fun fromObj(o: JSONObject) {
            val f = listOf("file", "filename", "path", "image", "src", "url").firstNotNullOfOrNull { o.optString(it).takeIf { s -> s.isNotEmpty() } } ?: return
            val tags = listOf("tags", "keywords", "emoji", "emojis", "name", "title", "label", "description", "alt")
                .flatMap { strings(o.opt(it)) }
            if (tags.isNotEmpty()) out[fileKey(f)] = tags.distinct().take(12)
        }
        fun walk(v: Any?) {
            when (v) {
                is JSONArray -> for (i in 0 until v.length()) walk(v.opt(i))
                is JSONObject -> {
                    if (listOf("file", "filename", "path", "image", "src").any { v.has(it) }) { fromObj(v); return }
                    for (k in v.keys()) {
                        val x = v.opt(k)
                        if (Regex("\\.(png|gif|webp|jpe?g)$", RegexOption.IGNORE_CASE).containsMatchIn(k)) {
                            val tags = strings(x).ifEmpty { if (x is JSONObject) listOf("tags", "keywords", "name").flatMap { strings(x.opt(it)) } else emptyList() }
                            if (tags.isNotEmpty()) out[fileKey(k)] = tags.distinct().take(12)
                        } else walk(x)
                    }
                }
            }
        }
        runCatching { walk(if (text.trimStart().startsWith("[")) JSONArray(text) else JSONObject(text)) }
        return out
    }
}
