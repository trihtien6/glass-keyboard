package vn.glass.keyboard

/** Các theme bàn phím: màu nền gradient, bốn đốm màu trôi, và chữ sáng/tối. */
data class KeyboardTheme(
    val name: String,
    /** 3 màu gradient nền (trên-trái → dưới-phải). */
    val base: IntArray,
    /** 4 đốm màu trôi phía sau lớp kính. */
    val blobs: IntArray,
    /** Theme sáng: chữ tối, kính trắng đục hơn. */
    val light: Boolean = false,
) {
    val textColor: Int get() = if (light) 0xFF1E1A33.toInt() else 0xFFFFFFFF.toInt()

    companion object {
        private fun c(v: Long) = v.toInt()

        val ALL = listOf(
            KeyboardTheme("Tím đêm",
                intArrayOf(c(0xFF2B0F5E), c(0xFF120A2E), c(0xFF3A0F2A)),
                intArrayOf(c(0xFFFF5A36), c(0xFF7B5CFF), c(0xFF00C2FF), c(0xFFFFD23F))),
            KeyboardTheme("Hoàng hôn",
                intArrayOf(c(0xFF4A1530), c(0xFF2A0F24), c(0xFF5A2A10)),
                intArrayOf(c(0xFFFF7A1A), c(0xFFFF3D7F), c(0xFFFFD23F), c(0xFFFF9EC4))),
            KeyboardTheme("Đại dương",
                intArrayOf(c(0xFF062A4A), c(0xFF041528), c(0xFF0A3A3A)),
                intArrayOf(c(0xFF00C2FF), c(0xFF2FBF71), c(0xFF5868E0), c(0xFF7EE0FF))),
            KeyboardTheme("Rừng xanh",
                intArrayOf(c(0xFF0F3A24), c(0xFF08200F), c(0xFF2A3A0A)),
                intArrayOf(c(0xFF2FBF71), c(0xFF9CF0B5), c(0xFFFFD23F), c(0xFF00C2FF))),
            KeyboardTheme("Kẹo hồng",
                intArrayOf(c(0xFF5A1A4A), c(0xFF2A0A2E), c(0xFF4A1A5A)),
                intArrayOf(c(0xFFFF9EC4), c(0xFFC3A6FF), c(0xFFFF4F8B), c(0xFF7EE0FF))),
            KeyboardTheme("Sáng",
                intArrayOf(c(0xFFE9ECF7), c(0xFFF6F7FB), c(0xFFE4E0F5)),
                intArrayOf(c(0xFFFF9A7A), c(0xFFA99CFF), c(0xFF7AD7FF), c(0xFFFFE27A)), light = true),
            KeyboardTheme("Đen tuyền",
                intArrayOf(c(0xFF000000), c(0xFF05050A), c(0xFF0A0A12)),
                intArrayOf(c(0xFF3A2A6A), c(0xFF1A3A5A), c(0xFF4A1A3A), c(0xFF2A2A3A))),
        )

        fun get(i: Int) = ALL[i.coerceIn(0, ALL.size - 1)]
    }
}
