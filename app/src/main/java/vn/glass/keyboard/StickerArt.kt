package vn.glass.keyboard

import android.graphics.Canvas

// TỰ SINH bởi tools/sticker_art.py — sửa hình trong script rồi chạy lại, đừng sửa tay.
/** Bộ sticker tự vẽ: Bao (bánh bao) và Mướp (mèo mướp), mỗi nhân vật 8 cảm xúc. */
object StickerArt {
    private val G_BAO = Svg.Radial(46f, 44f, 72f, intArrayOf(0xFFFFFFFF.toInt(), 0xFFFFF4E0.toInt(), 0xFFF0D3A6.toInt()))
    private val G_CAT = Svg.Radial(46f, 54f, 70f, intArrayOf(0xFFFFE3B8.toInt(), 0xFFFFB45C.toInt(), 0xFFEE8420.toInt()))

    val ALL: List<Stickers.Sticker> = listOf(
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFC0703A.toInt(), "bao_hello", "Chào nha", Stickers.Anim.WAVE) { c -> bao_hello(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE0457B.toInt(), "bao_love", "Thương", Stickers.Anim.PULSE) { c -> bao_love(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFF2FA36B.toInt(), "bao_thanks", "Cảm ơn", Stickers.Anim.BOUNCE) { c -> bao_thanks(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE08A00.toInt(), "bao_haha", "Haha", Stickers.Anim.SHAKE) { c -> bao_haha(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFD94A3A.toInt(), "bao_pout", "Dỗi", Stickers.Anim.SHAKE) { c -> bao_pout(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFF3D7BD9.toInt(), "bao_cry", "Huhu", Stickers.Anim.WOB) { c -> bao_cry(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE0457B.toInt(), "bao_shy", "Ngại quá", Stickers.Anim.WOB) { c -> bao_shy(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFC0703A.toInt(), "bao_hungry", "Đói", Stickers.Anim.BOUNCE) { c -> bao_hungry(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE06A10.toInt(), "muop_ok", "Ok!", Stickers.Anim.BOUNCE) { c -> muop_ok(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE0A000.toInt(), "muop_great", "Tuyệt!", Stickers.Anim.PULSE) { c -> muop_great(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFF7B5CFF.toInt(), "muop_wait", "Chờ xíu", Stickers.Anim.WOB) { c -> muop_wait(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFF5868E0.toInt(), "muop_what", "Hả?", Stickers.Anim.SHAKE) { c -> muop_what(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFD94A3A.toInt(), "muop_angry", "Giận", Stickers.Anim.SHAKE) { c -> muop_angry(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFF5868E0.toInt(), "muop_sleepy", "Buồn ngủ", Stickers.Anim.FLOAT) { c -> muop_sleepy(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE0457B.toInt(), "muop_love", "Yêu nè", Stickers.Anim.PULSE) { c -> muop_love(c) },
        Stickers.Sticker(0xFFFFFFFF.toInt(), 0xFFE06A10.toInt(), "muop_bye", "Bye bye", Stickers.Anim.WAVE) { c -> muop_bye(c) },
    )

    private fun bao_hello(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 46f, 68f, 4.5f, 0xFF4A2E22.toInt(), null, 0f)
        Svg.circle(c, 74f, 68f, 4.5f, 0xFF4A2E22.toInt(), null, 0f)
        Svg.circle(c, 47.5f, 66.4f, 1.5f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 75.5f, 66.4f, 1.5f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.p(c, "M53 77 Q60 88 67 77Z", 0xFF7A3B2E.toInt(), 0xFF4A2E22.toInt(), 2f)
        Svg.ellipseG(c, 104f, 58f, 7f, 9f, G_BAO, 0xFF8A5A3C.toInt(), 2.5f, 30f)
    }

    private fun bao_love(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M46 73.4 C36.4 66.8 41.2 59.6 46 65 C50.8 59.6 55.6 66.8 46 73.4Z", 0xFFFF4D5E.toInt(), null, 0f)
        Svg.p(c, "M74 73.4 C64.4 66.8 69.2 59.6 74 65 C78.8 59.6 83.6 66.8 74 73.4Z", 0xFFFF4D5E.toInt(), null, 0f)
        Svg.p(c, "M53 78 Q60 85 67 78", null, 0xFF4A2E22.toInt(), 3f)
        Svg.p(c, "M96 31.4 C86.4 24.8 91.2 17.6 96 23 C100.8 17.6 105.6 24.8 96 31.4Z", 0xFFFF6F91.toInt(), null, 0f)
        Svg.p(c, "M22 35.6 C15.6 31.2 18.8 26.4 22 30 C25.2 26.4 28.4 31.2 22 35.6Z", 0xFFFF9EC4.toInt(), null, 0f)
    }

    private fun bao_thanks(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M41 70 Q46 64 51 70 M69 70 Q74 64 79 70", null, 0xFF4A2E22.toInt(), 3.2f)
        Svg.p(c, "M55 79 Q60 83 65 79", null, 0xFF4A2E22.toInt(), 3f)
        Svg.p(c, "M98 23 Q99.4 28.6 105 30 Q99.4 31.4 98 37 Q96.6 31.4 91 30 Q96.6 28.6 98 23Z", 0xFFFFD23F.toInt(), null, 0f)
        Svg.p(c, "M20 35 Q21 39 25 40 Q21 41 20 45 Q19 41 15 40 Q19 39 20 35Z", 0xFFFFD23F.toInt(), null, 0f)
    }

    private fun bao_haha(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M41 62 L51 67 L41 72 M79 62 L69 67 L79 72", null, 0xFF4A2E22.toInt(), 3.4f)
        Svg.p(c, "M48 75 Q60 96 72 75Z", 0xFF7A3B2E.toInt(), 0xFF4A2E22.toInt(), 2f)
        Svg.ellipse(c, 60f, 86f, 6f, 3.5f, 0xFFFF8FA3.toInt(), null, 0f, 0f)
        Svg.p(c, "M30 64 Q26 70 30 73 Q34 70 30 64Z", 0xFF6EC6FF.toInt(), null, 0f)
        Svg.p(c, "M90 64 Q86 70 90 73 Q94 70 90 64Z", 0xFF6EC6FF.toInt(), null, 0f)
    }

    private fun bao_pout(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M39 60 L52 65 M81 60 L68 65", null, 0xFF4A2E22.toInt(), 3.4f)
        Svg.circle(c, 47f, 70f, 3.8f, 0xFF4A2E22.toInt(), null, 0f)
        Svg.circle(c, 73f, 70f, 3.8f, 0xFF4A2E22.toInt(), null, 0f)
        Svg.circle(c, 33f, 79f, 8f, 0x59FF4D5E.toInt(), null, 0f)
        Svg.circle(c, 87f, 79f, 8f, 0x59FF4D5E.toInt(), null, 0f)
        Svg.p(c, "M53 84 Q60 78 67 84", null, 0xFF4A2E22.toInt(), 3f)
        Svg.p(c, "M90 24 Q96 30 102 24 M90 36 Q96 30 102 36", null, 0xFFFF4D5E.toInt(), 3.2f)
    }

    private fun bao_cry(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M40 66 Q46 71 52 66 M68 66 Q74 71 80 66", null, 0xFF4A2E22.toInt(), 3.2f)
        Svg.p(c, "M44 72 Q40 84 45 94 M76 72 Q80 84 75 94", null, 0xFF6EC6FF.toInt(), 4.5f)
        Svg.p(c, "M51 83 Q60 75 69 83 Q60 89 51 83Z", 0xFF7A3B2E.toInt(), 0xFF4A2E22.toInt(), 2f)
    }

    private fun bao_shy(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M41 70 Q46 73 51 70 M69 70 Q74 73 79 70", null, 0xFF4A2E22.toInt(), 3f)
        Svg.ellipse(c, 35f, 79f, 9f, 6f, 0xB2FF8FA3.toInt(), null, 0f, 0f)
        Svg.ellipse(c, 85f, 79f, 9f, 6f, 0xB2FF8FA3.toInt(), null, 0f, 0f)
        Svg.p(c, "M30 80 L33 76 M35 81 L38 77 M80 80 L83 76 M85 81 L88 77", null, 0xFFE05A7A.toInt(), 1.6f)
        Svg.p(c, "M56 81 Q60 84 64 81", null, 0xFF4A2E22.toInt(), 2.6f)
    }

    private fun bao_hungry(c: Canvas) {
        Svg.pg(c, "M50 36 Q54 22 60 20 Q66 22 70 36", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.pg(c, "M18 90 C12 66 28 34 60 32 C92 34 108 66 102 90 C98 104 22 104 18 90Z", G_BAO, 0xFF8A5A3C.toInt(), 3f)
        Svg.p(c, "M55 33 Q58 26 60 23 M65 33 Q62 26 60 23", null, 0xFFC79A70.toInt(), 2f)
        Svg.ellipse(c, 40f, 50f, 10f, 5f, 0xB2FFFFFF.toInt(), null, 0f, -30f)
        Svg.circle(c, 35f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 85f, 78f, 6f, 0x8CFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 46f, 67f, 6.5f, 0xFF4A2E22.toInt(), null, 0f)
        Svg.circle(c, 74f, 67f, 6.5f, 0xFF4A2E22.toInt(), null, 0f)
        Svg.circle(c, 48.5f, 64.5f, 2.4f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 76.5f, 64.5f, 2.4f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 44.5f, 69.5f, 1.2f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 72.5f, 69.5f, 1.2f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.ellipse(c, 60f, 81f, 5f, 4f, 0xFF7A3B2E.toInt(), 0xFF4A2E22.toInt(), 2f, 0f)
        Svg.p(c, "M66 84 Q69 92 66 96 Q62 92 66 84Z", 0xFF6EC6FF.toInt(), null, 0f)
        Svg.p(c, "M86 30 L110 30 Q110 44 98 44 Q86 44 86 30Z", 0xFFFFFFFF.toInt(), 0xFF8A5A3C.toInt(), 2.5f)
        Svg.p(c, "M93 26 Q91 20 94 15 M99 26 Q97 19 100 13 M105 26 Q103 20 106 15", null, 0xFFC79A70.toInt(), 2f)
    }

    private fun muop_ok(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.p(c, "M40 67 Q45 62 50 67", null, 0xFF5A2E0E.toInt(), 3.2f)
        Svg.circle(c, 75f, 67f, 4.8f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.circle(c, 76.6f, 65.2f, 1.6f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.p(c, "M54 82 Q57 85 60 82 Q63 85 66 82", null, 0xFF5A2E0E.toInt(), 2.4f)
        Svg.ellipseG(c, 103f, 52f, 8f, 10f, G_CAT, 0xFF5A2E0E.toInt(), 2.5f, 15f)
        Svg.circle(c, 99.5f, 48f, 1.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 106.5f, 48f, 1.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 103f, 53.5f, 2.8f, 0xFFFF8FA3.toInt(), null, 0f)
    }

    private fun muop_great(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.p(c, "M45.0 60.0 L46.9 64.5 L51.7 64.8 L48.0 68.0 L49.1 72.7 L45.0 70.2 L40.9 72.7 L42.0 68.0 L38.3 64.8 L43.1 64.5Z", 0xFFFFD23F.toInt(), 0xFF5A2E0E.toInt(), 1.6f)
        Svg.p(c, "M75.0 60.0 L76.9 64.5 L81.7 64.8 L78.0 68.0 L79.1 72.7 L75.0 70.2 L70.9 72.7 L72.0 68.0 L68.3 64.8 L73.1 64.5Z", 0xFFFFD23F.toInt(), 0xFF5A2E0E.toInt(), 1.6f)
        Svg.p(c, "M53 82 Q60 92 67 82Z", 0xFF8A2E1E.toInt(), 0xFF5A2E0E.toInt(), 2f)
        Svg.p(c, "M16 28 Q17.2 32.8 22 34 Q17.2 35.2 16 40 Q14.8 35.2 10 34 Q14.8 32.8 16 28Z", 0xFFFFFFFF.toInt(), null, 0f)
        Svg.p(c, "M106 29 Q107.4 34.6 113 36 Q107.4 37.4 106 43 Q104.6 37.4 99 36 Q104.6 34.6 106 29Z", 0xFFFFFFFF.toInt(), null, 0f)
        Svg.p(c, "M60 7 Q61 11 65 12 Q61 13 60 17 Q59 13 55 12 Q59 11 60 7Z", 0xFFFFD23F.toInt(), null, 0f)
    }

    private fun muop_wait(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 45f, 67f, 4.8f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.circle(c, 75f, 67f, 4.8f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.circle(c, 47.5f, 64.5f, 1.8f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 77.5f, 64.5f, 1.8f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.p(c, "M56 83 L64 83", null, 0xFF5A2E0E.toInt(), 2.6f)
        Svg.circle(c, 92f, 22f, 3f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 102f, 22f, 3f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.circle(c, 112f, 22f, 3f, 0xFFFFFFFF.toInt(), null, 0f)
        Svg.ellipseG(c, 18f, 52f, 8f, 10f, G_CAT, 0xFF5A2E0E.toInt(), 2.5f, -20f)
        Svg.circle(c, 14.5f, 48f, 1.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 21.5f, 48f, 1.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 18f, 53.5f, 2.8f, 0xFFFF8FA3.toInt(), null, 0f)
    }

    private fun muop_what(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 45f, 66f, 7f, 0xFFFFFFFF.toInt(), 0xFF5A2E0E.toInt(), 2.2f)
        Svg.circle(c, 75f, 66f, 7f, 0xFFFFFFFF.toInt(), 0xFF5A2E0E.toInt(), 2.2f)
        Svg.circle(c, 45f, 66f, 2.6f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.circle(c, 75f, 66f, 2.6f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.ellipse(c, 60f, 85f, 3.5f, 4f, 0xFF8A2E1E.toInt(), 0xFF5A2E0E.toInt(), 1.6f, 0f)
        Svg.text(c, 98f, 36f, 28f, 0xFFFFFFFF.toInt(), "?")
    }

    private fun muop_angry(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.p(c, "M37 58 L51 64 M83 58 L69 64", null, 0xFF5A2E0E.toInt(), 3.6f)
        Svg.circle(c, 46f, 68f, 4f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.circle(c, 74f, 68f, 4f, 0xFF5A2E0E.toInt(), null, 0f)
        Svg.p(c, "M52 86 L55 82 L58 86 L60 82 L62 86 L65 82 L68 86", 0xFFFFFFFF.toInt(), 0xFF5A2E0E.toInt(), 2f)
        Svg.circle(c, 34f, 80f, 7f, 0x59FF4D5E.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 7f, 0x59FF4D5E.toInt(), null, 0f)
        Svg.p(c, "M14 34 Q10 26 16 22 Q22 18 24 26 Q30 24 30 32 Q28 38 20 36Z", 0xD9FFFFFF.toInt(), null, 0f)
        Svg.p(c, "M98 30 Q94 22 100 18 Q106 14 108 22 Q114 20 114 28 Q112 34 104 32Z", 0xD9FFFFFF.toInt(), null, 0f)
    }

    private fun muop_sleepy(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.p(c, "M39 68 L51 68 M69 68 L81 68", null, 0xFF5A2E0E.toInt(), 3.2f)
        Svg.p(c, "M56 83 Q60 86 64 83", null, 0xFF5A2E0E.toInt(), 2.4f)
        Svg.circle(c, 70f, 76f, 6.5f, 0x99BDE8FF.toInt(), 0xFF6EC6FF.toInt(), 1.6f)
        Svg.text(c, 92f, 36f, 18f, 0xFFFFFFFF.toInt(), "z")
        Svg.text(c, 102f, 24f, 14f, 0xFFFFFFFF.toInt(), "z")
        Svg.text(c, 110f, 14f, 10f, 0xFFFFFFFF.toInt(), "z")
    }

    private fun muop_love(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.p(c, "M45 72.85 C34.6 65.7 39.8 57.9 45 63.75 C50.2 57.9 55.4 65.7 45 72.85Z", 0xFFFF4D5E.toInt(), null, 0f)
        Svg.p(c, "M75 72.85 C64.6 65.7 69.8 57.9 75 63.75 C80.2 57.9 85.4 65.7 75 72.85Z", 0xFFFF4D5E.toInt(), null, 0f)
        Svg.p(c, "M54 82 Q57 85 60 82 Q63 85 66 82", null, 0xFF5A2E0E.toInt(), 2.4f)
        Svg.p(c, "M20 35.4 C10.4 28.8 15.2 21.6 20 27 C24.8 21.6 29.6 28.8 20 35.4Z", 0xFFFF6F91.toInt(), null, 0f)
        Svg.p(c, "M102 28.3 C90.8 20.6 96.4 12.2 102 18.5 C107.6 12.2 113.2 20.6 102 28.3Z", 0xFFFF6F91.toInt(), null, 0f)
        Svg.p(c, "M60 13.6 C53.6 9.2 56.8 4.4 60 8 C63.2 4.4 66.4 9.2 60 13.6Z", 0xFFFF9EC4.toInt(), null, 0f)
    }

    private fun muop_bye(c: Canvas) {
        Svg.p(c, "M96 94 C116 92 120 70 106 62", null, 0xFFEE8420.toInt(), 9f)
        Svg.p(c, "M108 66 C112 64 109 60 105 61", null, 0xFFB85E10.toInt(), 7f)
        Svg.pg(c, "M27 64 L31 28 L54 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.pg(c, "M93 64 L89 28 L66 50Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M33 54 L34 37 L45 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M87 54 L86 37 L75 48Z", 0xCCFF8FA3.toInt(), null, 0f)
        Svg.pg(c, "M16 98 C14 66 30 44 60 44 C90 44 106 66 104 98Z", G_CAT, 0xFF5A2E0E.toInt(), 3f)
        Svg.p(c, "M55 48 L60 57 L65 48 M17 78 L27 76 M16 87 L26 86 M103 78 L93 76 M104 87 L94 86", null, 0xFFC2640E.toInt(), 3f)
        Svg.ellipse(c, 40f, 58f, 9f, 4.5f, 0x8CFFFFFF.toInt(), null, 0f, -25f)
        Svg.ellipse(c, 60f, 82f, 15f, 9.5f, 0xFFFFF4E6.toInt(), null, 0f, 0f)
        Svg.p(c, "M57 76 L63 76 L60 79.5Z", 0xFFFF8FA3.toInt(), 0xFF5A2E0E.toInt(), 1f)
        Svg.p(c, "M44 81 L30 78 M44 85 L30 87 M76 81 L90 78 M76 85 L90 87", null, 0xFF5A2E0E.toInt(), 1.4f)
        Svg.circle(c, 34f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.circle(c, 86f, 80f, 5.5f, 0x80FF8FA3.toInt(), null, 0f)
        Svg.p(c, "M40 69 Q45 63 50 69 M70 69 Q75 63 80 69", null, 0xFF5A2E0E.toInt(), 3.2f)
        Svg.p(c, "M54 82 Q57 85 60 82 Q63 85 66 82", null, 0xFF5A2E0E.toInt(), 2.4f)
        Svg.ellipseG(c, 104f, 48f, 8f, 10f, G_CAT, 0xFF5A2E0E.toInt(), 2.5f, 25f)
        Svg.circle(c, 100.5f, 44f, 1.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 107.5f, 44f, 1.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.circle(c, 104f, 49.5f, 2.8f, 0xFFFF8FA3.toInt(), null, 0f)
        Svg.p(c, "M112 34 Q117 40 114 46 M116 28 Q124 38 119 48", null, 0xFFFFFFFF.toInt(), 2f)
    }
}
