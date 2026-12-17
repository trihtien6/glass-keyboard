package vn.glass.keyboard

/**
 * Bộ ghép chữ tiếng Việt (Telex / VNI), chuyển nguyên văn từ hàm compose() trong bản demo web.
 * Nhận chuỗi phím thô của một từ và trả về chữ đã ghép dấu. Không phụ thuộc Android để unit test được.
 */
object VietComposer {

    enum class Method { TELEX, VNI }

    private const val NONE = ' '

    private val TONE_TABLE = mapOf(
        'a' to "aáàảãạ", 'â' to "âấầẩẫậ", 'ă' to "ăắằẳẵặ", 'e' to "eéèẻẽẹ", 'ê' to "êếềểễệ",
        'i' to "iíìỉĩị", 'o' to "oóòỏõọ", 'ô' to "ôốồổỗộ", 'ơ' to "ơớờởỡợ", 'u' to "uúùủũụ",
        'ư' to "ưứừửữự", 'y' to "yýỳỷỹỵ",
    )
    private val TELEX_TONE = mapOf('s' to 1, 'f' to 2, 'r' to 3, 'x' to 4, 'j' to 5)
    private val VNI_TONE = mapOf('1' to 1, '2' to 2, '3' to 3, '4' to 4, '5' to 5)

    private fun modOf(c: Char, m: Char): Char? = when (c) {
        'a' -> when (m) { '^' -> 'â'; '(' -> 'ă'; else -> null }
        'e' -> if (m == '^') 'ê' else null
        'o' -> when (m) { '^' -> 'ô'; '+' -> 'ơ'; else -> null }
        'u' -> if (m == '+') 'ư' else null
        'd' -> if (m == 'd') 'đ' else null
        else -> null
    }

    private fun isV(c: Char) = c in "aeiouy"

    private class L(val c: Char, val up: Boolean, var m: Char = NONE)

    fun compose(raw: CharSequence, method: Method = Method.TELEX): String =
        if (method == Method.VNI) composeVni(raw) else composeTelex(raw)

    private fun MutableList<L>.vowels(): List<Int> = indices.filter { isV(this[it].c) }

    private fun MutableList<L>.addKey(k: Char) = add(L(k.lowercaseChar(), k != k.lowercaseChar()))

    private fun composeTelex(raw: CharSequence): String {
        val l = mutableListOf<L>()
        var tone = 0
        for (k in raw) {
            val kl = k.lowercaseChar()
            val v = l.vowels()
            val t = TELEX_TONE[kl]
            if (t != null && v.isNotEmpty() && !(l.size == 1 && !isV(l[0].c))) {
                if (tone == t) { tone = 0; l.addKey(k) } else tone = t
                continue
            }
            if (kl == 'z' && tone != 0) { tone = 0; continue }
            if (kl == 'a' || kl == 'e' || kl == 'o') {
                val i = v.lastOrNull { l[it].c == kl }
                if (i != null && l[i].m != '^') { l[i].m = '^'; continue }
                if (i != null && l[i].m == '^') { l[i].m = NONE; l.addKey(k); continue }
                l.addKey(k); continue
            }
            if (kl == 'w') {
                val iu = uoIndex(l, v)
                if (iu != null && l[iu + 1].m != '+') { l[iu].m = '+'; l[iu + 1].m = '+'; continue }
                val i = v.lastOrNull { l[it].c in "aou" }
                if (i != null) {
                    val want = if (l[i].c == 'a') '(' else '+'
                    if (l[i].m == want) {
                        l[i].m = NONE
                        if (iu != null) l[iu].m = NONE
                        l.addKey(k); continue
                    }
                    l[i].m = want; continue
                }
                l.add(L('u', k != 'w', '+')); continue
            }
            if (kl == 'd' && l.size == 1 && l[0].c == 'd' && l[0].m == NONE) { l[0].m = 'd'; continue }
            l.addKey(k)
        }
        return finish(l, tone)
    }

    /** VNI: 1-5 dấu, 0 xoá dấu, 6 mũ (â ê ô), 7 móc (ơ ư, uo→ươ), 8 trăng (ă), 9 đ. */
    private fun composeVni(raw: CharSequence): String {
        val l = mutableListOf<L>()
        var tone = 0
        for (k in raw) {
            val v = l.vowels()
            val t = VNI_TONE[k]
            if (t != null && v.isNotEmpty()) {
                if (tone == t) { tone = 0; l.addKey(k) } else tone = t
                continue
            }
            if (k == '0' && tone != 0) { tone = 0; continue }
            if (k == '6') {
                val i = v.lastOrNull { l[it].c in "aeo" }
                if (i != null) { if (l[i].m == '^') { l[i].m = NONE; l.addKey(k) } else l[i].m = '^'; continue }
            }
            if (k == '7') {
                val iu = uoIndex(l, v)
                if (iu != null && l[iu + 1].m != '+') { l[iu].m = '+'; l[iu + 1].m = '+'; continue }
                val i = v.lastOrNull { l[it].c in "ou" }
                if (i != null) {
                    if (l[i].m == '+') { l[i].m = NONE; if (iu != null) l[iu].m = NONE; l.addKey(k) } else l[i].m = '+'
                    continue
                }
            }
            if (k == '8') {
                val i = v.lastOrNull { l[it].c == 'a' }
                if (i != null) { if (l[i].m == '(') { l[i].m = NONE; l.addKey(k) } else l[i].m = '('; continue }
            }
            if (k == '9') {
                val i = l.indexOfFirst { it.c == 'd' }
                if (i >= 0) { if (l[i].m == 'd') { l[i].m = NONE; l.addKey(k) } else l[i].m = 'd'; continue }
            }
            l.addKey(k)
        }
        return finish(l, tone)
    }

    private fun uoIndex(l: List<L>, v: List<Int>): Int? {
        for (n in v.indices) {
            val i = v[n]
            if (l[i].c == 'u' && n + 1 < v.size && v[n + 1] == i + 1 && l[i + 1].c == 'o') return i
        }
        return null
    }

    private fun finish(l: List<L>, tone: Int): String {
        val base = CharArray(l.size) { modOf(l[it].c, l[it].m) ?: l[it].c }
        if (tone != 0) {
            val v = l.indices.filter { isV(l[it].c) }.toMutableList()
            if (v.size > 1 && l[0].c == 'q' && v[0] == 1) v.removeAt(0)
            if (v.size > 1 && l[0].c == 'g' && l[1].c == 'i' && v[0] == 1) v.removeAt(0)
            val mods = v.filter { l[it].m != NONE }
            val p: Int? = when {
                mods.isNotEmpty() -> mods.last()
                v.size == 1 -> v[0]
                v.isNotEmpty() && v.last() < l.size - 1 -> v.last()
                v.size == 3 -> v[1]
                v.size == 2 -> {
                    val pr = "${base[v[0]]}${base[v[1]]}"
                    if (pr == "oa" || pr == "oe" || pr == "uy") v[1] else v[0]
                }
                else -> null
            }
            if (p != null) TONE_TABLE[base[p]]?.let { base[p] = it[tone] }
        }
        val sb = StringBuilder(l.size)
        for (i in l.indices) sb.append(if (l[i].up) base[i].uppercaseChar() else base[i])
        return sb.toString()
    }

    /**
     * Bỏ dấu thanh của một chữ cái: 'ử' → 'ư', 'Á' → 'A'. Trả null nếu chữ không có dấu thanh.
     * Dùng cho phím xoá: xoá bớt dấu trước rồi mới xoá chữ.
     */
    fun removeTone(c: Char): Char? {
        val low = c.lowercaseChar()
        for ((base, row) in TONE_TABLE) {
            val i = row.indexOf(low)
            if (i > 0) return if (c != low) base.uppercaseChar() else base
        }
        return null
    }

    /** Bỏ dấu để so khớp gợi ý ("đuong" khớp "đường"). */
    fun strip(s: String): String =
        java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "").replace('đ', 'd').replace('Đ', 'D')
}
