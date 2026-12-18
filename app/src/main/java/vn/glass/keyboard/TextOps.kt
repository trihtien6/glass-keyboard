package vn.glass.keyboard

/** Phép tính trên chữ, tách riêng để test không cần ô nhập thật. */
object TextOps {
    /** Số đơn vị UTF-16 cần xoá để bỏ [n] từ cuối của [before] (gồm khoảng trắng phía sau mỗi từ). */
    fun wordsBackLength(before: CharSequence, n: Int): Int {
        var i = before.length
        repeat(n) {
            while (i > 0 && before[i - 1].isWhitespace()) i--
            while (i > 0 && !before[i - 1].isWhitespace()) i--
        }
        return before.length - i
    }

    /** Hai dấu cách liên tiếp sau chữ/số → đổi dấu cách trước thành ". ". */
    fun doubleSpaceToPeriod(before: CharSequence?): Boolean =
        before != null && before.length >= 2 && before[before.length - 1] == ' ' &&
            before[before.length - 2].let { it.isLetterOrDigit() || it == ')' || it == '"' }

    private const val VI_MARKED = "àáảãạăằắẳẵặâầấẩẫậèéẻẽẹêềếểễệìíỉĩịòóỏõọôồốổỗộơờớởỡợùúủũụưừứửữựỳýỷỹỵđ"
    private val VI_FINALS = setOf("", "c", "ch", "m", "n", "ng", "nh", "p", "t")

    /**
     * Từ có dấu tiếng Việt nhưng phụ âm cuối không thể có trong tiếng Việt ("hétd", "cưar") → gõ nhầm,
     * không học vào gợi ý. Từ không dấu (tiếng Anh, tên riêng) thì không xét.
     */
    fun isVietTypo(word: String): Boolean {
        val w = word.lowercase()
        if (w.none { it in VI_MARKED }) return false
        val lastVowel = w.indexOfLast { it in VI_MARKED || it in "aeiouy" }
        if (lastVowel < 0) return true
        return w.substring(lastVowel + 1).replace("đ", "d") !in VI_FINALS
    }

    /** Hàng trên q..p giữ lâu ra số 1..0. */
    val TOP_ROW_DIGITS: Map<String, String> = "qwertyuiop".mapIndexed { i, c -> c.toString() to ((i + 1) % 10).toString() }.toMap()
}
