package vn.glass.keyboard

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Dựng bàn phím thật trong Robolectric để bắt lỗi crash khi mở (thứ tự khởi tạo, vẽ, chạm). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class KeyboardSmokeTest {

    private val typed = ArrayList<String>()
    private var cursor = 0
    private var cursorRows = 0
    private val actions = object : KeyboardPanel.Actions {
        override fun onKey(code: String) { typed += code }
        override fun onCursor(dx: Int, dy: Int) { cursor += dx; cursorRows += dy }
        override fun onDeleteSwipe(words: Int) { typed += "delw$words" }
        override fun onDeleteSwipeEnd() { typed += "delend" }
        override fun onSuggestion(word: String) {}
        override fun onSticker(index: Int) {}
        override fun onStickerTab(index: Int) { typed += "tab$index" }
        override fun onEmojiTab(index: Int) { typed += "etab$index" }
        override fun onStickerSuggestion(index: Int, from: android.graphics.RectF) { typed += "ssug$index" }
        override fun onEmoji(emoji: String) {}
        override fun onClip(index: Int) {}
        override fun onTrayLongPress(panel: KeysView.Panel, index: Int) {}
        override fun onPanelOpened(panel: KeysView.Panel) {}
        override fun onToggleLanguage() {}
        override fun onFeedback(view: View) {}
    }

    /** Đo như cửa sổ bàn phím thật: rộng cố định, cao tối đa cả màn hình (AT_MOST). */
    private fun layout(v: View, w: Int = 1080, screenH: Int = 2400) {
        v.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(screenH, View.MeasureSpec.AT_MOST))
        v.layout(0, 0, v.measuredWidth, v.measuredHeight)
        assertKeyboardHeight(v)
    }

    /** Bàn phím ~24dp dải trong suốt + ~280dp phím; không được chiếm cả màn hình (lỗi "che tầm nhìn"). */
    private fun assertKeyboardHeight(v: View) {
        val dp = v.resources.displayMetrics.density
        val hDp = v.measuredHeight / dp
        val land = v.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
        if (land) assertTrue("bàn phím ngang cao ${hDp}dp", hDp in 180f..240f)
        else assertTrue("bàn phím cao ${hDp}dp", hDp in 250f..380f)
        if (v is KeyboardPanel) {
            assertEquals(v.keys.measuredHeight, v.wallpaper.height)
            assertEquals(v.keys.measuredHeight, v.sheet.height)
            assertEquals(v.height, v.fx.height)
        }
    }

    private fun draw(v: View) {
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(b))
    }

    private fun tap(v: View, x: Float, y: Float) {
        val t = SystemClock.uptimeMillis()
        v.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0))
        v.dispatchTouchEvent(MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_MOVE, x + 3, y, 0))
        v.dispatchTouchEvent(MotionEvent.obtain(t, t + 80, MotionEvent.ACTION_UP, x + 3, y, 0))
    }

    @Test fun panelBuildsDrawsAndTypes() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        draw(panel)

        val keys = panel.keys
        val rects = keys.keyRects()
        assertEquals(33, rects.size)
        // bấm phím đầu tiên (q) trên toạ độ của KeysView
        val q = rects[0]
        tap(keys, q.centerX(), q.centerY())
        assertEquals("q", typed.last())
        draw(panel)

        keys.setPanel(KeysView.Panel.STICKER); layout(panel); draw(panel)
        keys.setPanel(KeysView.Panel.EMOJI); layout(panel); draw(panel)
        keys.setPanel(KeysView.Panel.CLIP); layout(panel); draw(panel)   // khay trống
        val img = Bitmap.createBitmap(40, 30, Bitmap.Config.ARGB_8888)
        keys.clipThumbs = listOf(
            KeysView.Thumb(null, "Xin chào, đây là một đoạn chữ rất dài đã sao chép để thử cắt dòng trong khay"),
            KeysView.Thumb(img, null, "Ảnh"),
        )
        keys.stickerThumbs = List(40) { i -> KeysView.Thumb(null, null, if (i % 3 == 0) "GIF" else null) { img } }
        draw(panel)
        keys.setPanel(KeysView.Panel.STICKER)
        keys.stickerTabs = listOf("Gần đây", "Một bộ sticker có tên rất rất dài từ file ZIP", "Bao", "Mướp", "Mặt tròn")
        layout(panel); draw(panel)
        // vuốt hàng tab sang trái rồi chạm tab "Bao" không được crash; chạm tab thứ 2 thì báo về
        val dp = keys.resources.displayMetrics.density
        val tabY = keys.padTop + 36 * dp + 6 * dp + 15 * dp
        tap(keys, 160 * dp, tabY)
        assertTrue("chạm tab không báo về: $typed", typed.any { it.startsWith("tab") })
        keys.showKeys(KeysView.Layer.NUM); layout(panel); draw(panel)
        keys.showKeys(KeysView.Layer.SYM); layout(panel); draw(panel)
        keys.suggestions = listOf("chào", "chưa", "cho"); draw(panel)
        keys.stickerSuggestions = List(3) { KeysView.Thumb(img, null, "GIF") }; draw(panel)
        keys.suggestions = emptyList(); keys.stickerSuggestions = emptyList(); draw(panel)
        panel.slideIn()
    }

    /** Màn hình ngang (như iQOO Neo 10 xoay ngang ~711×320dp): bàn phím gọn, phím rộng ra hai bên. */
    @Test @Config(qualifiers = "w711dp-h320dp-land")
    fun landscapeIsCompact() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        val dp = ctx.resources.displayMetrics.density
        layout(panel, w = (711 * dp).toInt(), screenH = (320 * dp).toInt())
        draw(panel)
        val keys = panel.keys
        assertTrue(keys.compact)
        // phần phím nhìn thấy chiếm không quá ~60% chiều cao màn hình (dải 24dp phía trên trong suốt)
        assertTrue("cao ${keys.measuredHeight / dp}dp", keys.measuredHeight / dp <= 320 * .6f)
        // hàng q..p trải rộng: phím chữ to hơn 42dp (giới hạn của màn hình dọc)
        val q = keys.keyRects()[0]
        assertTrue("phím q rộng ${q.width() / dp}dp", q.width() / dp > 50f)
        val p = keys.keyRects()[9]
        assertTrue("hàng phím chưa trải rộng", (p.right - q.left) / dp > 600f)
        tap(keys, q.centerX(), q.centerY())
        assertEquals("q", typed.last())
        for (pn in listOf(KeysView.Panel.STICKER, KeysView.Panel.EMOJI, KeysView.Panel.CLIP)) {
            keys.setPanel(pn); layout(panel, w = (711 * dp).toInt(), screenH = (320 * dp).toInt()); draw(panel)
        }
        // hiệu ứng thu nhỏ theo phím ngang
        assertTrue(panel.fx.lensRadius < 42 * dp * .8f)
        keys.stickerThumbs = List(30) { KeysView.Thumb(Bitmap.createBitmap(20, 20, Bitmap.Config.ARGB_8888), null) }
        keys.setPanel(KeysView.Panel.STICKER); draw(panel)
    }

    /** Bong bóng chữ biến mất khi ngón tay kéo khỏi phím vừa bấm. */
    @Test fun popupHidesWhenFingerLeavesKey() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val fx = FxView(ctx)
        fx.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(800, View.MeasureSpec.EXACTLY))
        fx.layout(0, 0, 1080, 800)
        val key = android.graphics.RectF(100f, 400f, 200f, 500f)
        fx.finger(150f, 450f, true)
        fx.showPopup(key, "q")
        fx.finger(160f, 455f, true)
        assertTrue(fx.popupShown)
        fx.finger(600f, 450f, true)
        assertTrue(!fx.popupShown)
        draw(fx)
    }

    /** Nền trong suốt: không vẽ nền, phím kính tối, vẫn gõ và mở khay được. */
    @Test fun transparentBackground() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = Prefs(ctx)
        prefs.transparentBg = true
        try {
            val panel = KeyboardPanel(ctx, actions)
            panel.applySettings(prefs)
            layout(panel)
            assertTrue(panel.keys.clear && panel.wallpaper.clear)
            // nền gần như trong suốt: điểm giữa nền phía trên hàng phím đầu có alpha thấp
            val b = Bitmap.createBitmap(panel.wallpaper.width, panel.wallpaper.height, Bitmap.Config.ARGB_8888)
            panel.wallpaper.draw(Canvas(b))
            assertTrue("nền đục alpha=${android.graphics.Color.alpha(b.getPixel(b.width / 2, 2))}", android.graphics.Color.alpha(b.getPixel(b.width / 2, 2)) < 80)
            draw(panel)
            panel.keys.suggestions = listOf("chào", "cho"); draw(panel)
            panel.keys.setPanel(KeysView.Panel.STICKER); layout(panel); draw(panel)
            panel.keys.setPanel(KeysView.Panel.CLIP); layout(panel); draw(panel)
            for (i in KeyboardTheme.ALL.indices) { prefs.theme = i; panel.applySettings(prefs); draw(panel) }
        } finally { prefs.transparentBg = false; prefs.theme = 0 }
    }

    /** Chạm phím cách gõ dấu cách; giữ rồi vuốt ngang thì dời con trỏ, không gõ dấu cách. */
    @Test fun spaceBarTrackpad() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        val dp = keys.resources.displayMetrics.density
        val space = keys.keyRects().maxByOrNull { it.width() }!!
        val x0 = space.centerX() - 60 * dp; val y0 = space.centerY()

        tap(keys, x0, y0)
        assertEquals("SPACE", typed.last())

        typed.clear()
        val t = SystemClock.uptimeMillis()
        fun ev(a: Int, x: Float, dt: Long) = keys.dispatchTouchEvent(MotionEvent.obtain(t, t + dt, a, x, y0, 0))
        ev(MotionEvent.ACTION_DOWN, x0, 0)
        ev(MotionEvent.ACTION_MOVE, x0 + 20 * dp, 30)      // vào chế độ con trỏ
        assertTrue(keys.cursorMode)
        draw(panel)                                        // phím mờ, phím cách hiện ◀ ▶
        ev(MotionEvent.ACTION_MOVE, x0 + 20 * dp + 46 * dp, 60)
        assertEquals(5, cursor)
        // giọt kính đi theo ngón tay dọc phím cách
        assertEquals(x0 + 66 * dp, panel.fx.lensX, 2f)
        ev(MotionEvent.ACTION_MOVE, x0 + 28 * dp, 90)               // lùi 37dp ≈ 4 ký tự
        assertEquals(1, cursor)                            // vuốt ngược lại thì lùi
        ev(MotionEvent.ACTION_UP, x0 + 30 * dp, 120)
        assertTrue(!keys.cursorMode)
        assertTrue("không được gõ dấu cách khi đang dời con trỏ: $typed", "SPACE" !in typed)
        assertEquals(0, cursorRows)
    }

    /** Emoji đủ các nhóm Unicode, có tab Gần đây, khay emoji có tab và cuộn được. */
    @Test fun emojiGroupsAndRecent() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val raw = ctx.assets.open("emoji.txt").bufferedReader().readLines()
        val names = raw.filter { it.startsWith("@") }.map { it.substring(1) }
        assertEquals(9, names.size)
        val total = raw.filter { !it.startsWith("@") && !it.startsWith("#") }.sumOf { it.split(' ').count(String::isNotEmpty) }
        assertTrue("chỉ có $total emoji", total > 1800)
        assertTrue(EmojiData.groups(ctx).isNotEmpty())

        EmojiData.recordUse(ctx, "😂"); EmojiData.recordUse(ctx, "🥰"); EmojiData.recordUse(ctx, "😂")
        assertEquals(listOf("😂", "🥰"), EmojiData.recent(ctx))
        assertEquals(EmojiData.RECENT, EmojiData.tabs(ctx)[0].name)

        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        keys.setPanel(KeysView.Panel.EMOJI)
        keys.emojiTabs = listOf("Gần đây") + names
        keys.emojis = raw[2].split(' ')               // nhóm Mặt cười, nhiều emoji → phải cuộn
        layout(panel); draw(panel)
        val dp = keys.resources.displayMetrics.density
        tap(keys, 150 * dp, keys.padTop + 36 * dp + 6 * dp + 15 * dp)
        assertTrue("chạm tab emoji không báo về: $typed", typed.any { it.startsWith("etab") })
    }

    /** Lỗi v0.6.1–v0.7.0: bấm Emoji/Sticker/Bộ nhớ dưới khay gõ ra chữ "EMO", "STK", "CLIP". */
    @Test fun trayButtonsDoNotTypeText() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        keys.setPanel(KeysView.Panel.STICKER); layout(panel)
        typed.clear()
        val btns = keys.keyRects()            // ABC, EMO, STK, CLIP, DEL
        assertEquals(5, btns.size)
        tap(keys, btns[1].centerX(), btns[1].centerY())    // Emoji
        assertEquals(KeysView.Panel.EMOJI, keys.panel)
        tap(keys, btns[3].centerX(), btns[3].centerY())    // Bộ nhớ
        assertEquals(KeysView.Panel.CLIP, keys.panel)
        tap(keys, btns[2].centerX(), btns[2].centerY())    // Sticker
        assertEquals(KeysView.Panel.STICKER, keys.panel)
        assertTrue("nút khay gõ ra chữ: $typed", typed.none { it in setOf("EMO", "STK", "CLIP") })
    }

    @Test fun emojiSuggestions() {
        assertTrue(EmojiData.suggest("", "yêu").contains("❤️"))
        assertTrue(EmojiData.suggest("cảm", "ơn").contains("🙏"))
        assertTrue(EmojiData.suggest("", "haha").isNotEmpty())
        assertTrue(EmojiData.suggest("", "yeu").contains("❤️"))         // không dấu vẫn ra
        assertEquals(emptyList<String>(), EmojiData.suggest("", "tôi")) // có dấu thì phải đúng dấu (không ra 🌙 của "tối")
        assertEquals(emptyList<String>(), EmojiData.suggest("", "a"))
        // lỗi trong video: gõ "máy" ra ✈️ (tiền tố của "máy bay")
        assertEquals(emptyList<String>(), EmojiData.suggest("", "máy"))
        assertEquals(emptyList<String>(), EmojiData.suggest("hết", "máy"))
        assertTrue(EmojiData.suggest("máy", "bay").contains("✈️"))
        assertTrue(EmojiData.suggest("", "hah").isNotEmpty())   // tiền tố một chữ vẫn gợi ý
    }

    /** Nhấn giữ 👍 mở bảng 5 màu da, chạm một màu thì gửi emoji đó. */
    @Test fun emojiSkinTonePicker() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val raw = ctx.assets.open("emoji.txt").bufferedReader().readLines()
        val toneLine = raw.first { it.startsWith("~👍") }.substring(1).split(' ')
        assertEquals(6, toneLine.size)
        val sent = ArrayList<String>()
        val acts = object : KeyboardPanel.Actions by actions { override fun onEmoji(emoji: String) { sent += emoji } }
        val panel = KeyboardPanel(ctx, acts)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        keys.setPanel(KeysView.Panel.EMOJI)
        keys.emojis = listOf("😀", "👍", "🍜")
        layout(panel); draw(panel)
        // bảng màu da cần EmojiData đọc được dấu màu da (Robolectric có thể không vẽ được emoji → bỏ qua phần chạm)
        if (EmojiData.tones(ctx, "👍").isEmpty()) return
        val dp = keys.resources.displayMetrics.density
        // ô thứ 2 (👍): khay bắt đầu ở padTop+36+6dp, lề trái 6+4dp, 8 cột cách 8dp
        val innerL = 10 * dp; val innerW = keys.width - 20 * dp
        val cw = (innerW - 7 * 8 * dp) / 8
        val cx = innerL + cw + 8 * dp + cw / 2; val cy = keys.padTop + 42 * dp + 4 * dp + cw / 2
        val t = SystemClock.uptimeMillis()
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, cx, cy, 0))
        org.robolectric.shadows.ShadowLooper.idleMainLooper(500, java.util.concurrent.TimeUnit.MILLISECONDS)
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t + 500, MotionEvent.ACTION_UP, cx, cy, 0))
        assertTrue("không mở bảng màu da", keys.tonesShown)
        assertTrue("nhấn giữ không được gửi emoji: $sent", sent.isEmpty())
        draw(panel)
    }

    @Test fun textOps() {
        assertEquals(4, TextOps.wordsBackLength("xin chào", 1))
        assertEquals(6, TextOps.wordsBackLength("xin chào  ", 1))
        assertEquals(8, TextOps.wordsBackLength("xin chào", 2))
        assertEquals(8, TextOps.wordsBackLength("xin chào", 5))
        assertTrue(TextOps.doubleSpaceToPeriod("chào "))
        assertTrue(!TextOps.doubleSpaceToPeriod("chào. "))
        assertTrue(!TextOps.doubleSpaceToPeriod(" "))
        // từ gõ nhầm không được học vào gợi ý (thấy "hétd" trên thanh gợi ý trong video)
        assertTrue(TextOps.isVietTypo("hétd"))
        assertTrue(TextOps.isVietTypo("cưar"))
        for (ok in listOf("hết", "máy", "những", "người", "thích", "học", "đẹp", "hello", "ok", "Việt", "khuya"))
            assertTrue("$ok bị coi là gõ nhầm", !TextOps.isVietTypo(ok))
        assertEquals("1", TextOps.TOP_ROW_DIGITS["q"]); assertEquals("0", TextOps.TOP_ROW_DIGITS["p"])
    }

    /** Giữ q → bỏ chữ q vừa gõ, gõ 1. */
    @Test fun holdTopRowForDigit() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        val q = keys.keyRects()[0]
        typed.clear()
        val t = SystemClock.uptimeMillis()
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, q.centerX(), q.centerY(), 0))
        org.robolectric.shadows.ShadowLooper.idleMainLooper(450, java.util.concurrent.TimeUnit.MILLISECONDS)
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t + 450, MotionEvent.ACTION_UP, q.centerX(), q.centerY(), 0))
        assertEquals(listOf("q", "DEL", "1"), typed.map { it.lowercase().let { c -> if (c == "del") "DEL" else c } })
    }

    /** Vuốt trái từ ⌫ chọn số từ cần xoá, nhấc tay thì xoá. */
    @Test fun swipeDeleteWords() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        val rects = keys.keyRects()
        // ⌫ là phím phải nhất của hàng thứ 3
        val row3 = rects.map { it.centerY() }.distinct().sorted()[2]
        val del = rects.filter { it.centerY() == row3 }.maxBy { it.right }
        val dp = keys.resources.displayMetrics.density
        typed.clear()
        val t = SystemClock.uptimeMillis()
        val y = del.centerY(); val x0 = del.centerX()
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x0, y, 0))
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t + 50, MotionEvent.ACTION_MOVE, x0 - 30 * dp, y, 0))
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t + 100, MotionEvent.ACTION_MOVE, x0 - 60 * dp, y, 0))
        draw(panel)
        keys.dispatchTouchEvent(MotionEvent.obtain(t, t + 150, MotionEvent.ACTION_UP, x0 - 60 * dp, y, 0))
        assertEquals(listOf("DEL", "delw1", "delw2", "delend"), typed)
    }

    /** Mọi mức "Chiều cao phím" đều vừa màn hình và phím cao dần theo mức. */
    @Test fun keyHeightSetting() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = Prefs(ctx)
        var lastRow = 0f
        try {
            for (i in Prefs.KEY_HEIGHTS.indices) {
                prefs.keyHeight = i
                val panel = KeyboardPanel(ctx, actions)
                panel.applySettings(prefs)
                layout(panel)       // kiểm tra luôn tổng chiều cao bàn phím
                val rowH = panel.keys.keyRects()[0].height()
                assertTrue("mức $i: phím cao ${rowH}px, mức trước ${lastRow}px", rowH > lastRow)
                lastRow = rowH
                draw(panel)
            }
        } finally { prefs.keyHeight = 2 }
    }

    /** Hàng số, phím emoji, bỏ phím phẩy/chấm. */
    @Test fun keyOptions() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        val keys = panel.keys
        val baseH = keys.measuredHeight
        val baseCount = keys.keyRects().size

        keys.keyOptions = KeysView.KeyOptions(numberRow = true)
        layout(panel); draw(panel)
        assertEquals(baseCount + 10, keys.keyRects().size)
        assertTrue("hàng số phải làm bàn phím cao hơn", keys.measuredHeight > baseH)
        val one = keys.keyRects()[0]
        typed.clear(); tap(keys, one.centerX(), one.centerY())
        assertEquals(listOf("1"), typed)
        // bàn số giữ nguyên chiều cao (không nhảy khi đổi lớp)
        keys.showKeys(KeysView.Layer.NUM); layout(panel)
        val numH = keys.measuredHeight
        keys.showKeys(KeysView.Layer.ABC); layout(panel)
        assertEquals(numH, keys.measuredHeight)

        // ô mật khẩu tự hiện hàng số
        keys.keyOptions = KeysView.KeyOptions()
        keys.passwordField = true; layout(panel)
        assertEquals(baseCount + 10, keys.keyRects().size)
        keys.passwordField = false; layout(panel)
        assertEquals(baseCount, keys.keyRects().size)

        // phím emoji thêm 1, bỏ phẩy + chấm bớt 2
        keys.keyOptions = KeysView.KeyOptions(emojiKey = true, comma = false, period = false)
        layout(panel); draw(panel)
        assertEquals(baseCount - 1, keys.keyRects().size)
        val bottom = keys.keyRects().last { true }.let { last -> keys.keyRects().filter { it.centerY() == last.centerY() } }
        tap(keys, bottom[1].centerX(), bottom[1].centerY())   // ☺ cạnh 123
        assertEquals(KeysView.Panel.EMOJI, keys.panel)
    }

    /** Vệt sáng theo độ nghiêng: vẽ được ở mọi góc, bật/tắt cảm biến không lỗi kể cả máy không có cảm biến. */
    @Test fun tiltShine() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val panel = KeyboardPanel(ctx, actions)
        panel.applySettings(Prefs(ctx))
        layout(panel)
        for (t in listOf(floatArrayOf(-1f, 1f), floatArrayOf(0f, .5f), floatArrayOf(1f, 0f))) {
            panel.fx.tilt = t
            draw(panel)
        }
        panel.startTilt(); panel.stopTilt(); panel.startTilt(); panel.stopTilt()
        panel.fx.tilt = null
        draw(panel)
    }

    @Test fun allThemesDraw() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val prefs = Prefs(ctx)
        for (i in KeyboardTheme.ALL.indices) {
            prefs.theme = i
            val panel = KeyboardPanel(ctx, actions)
            panel.applySettings(prefs)
            layout(panel); draw(panel)
            assertEquals(KeyboardTheme.ALL[i].light, panel.keys.light)
        }
        prefs.theme = 0
    }

    @Test fun builtinStickerGif() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val f = StickerStore.builtinGif(ctx, 0, 60)
        val head = f.readBytes().copyOfRange(0, 6).toString(Charsets.US_ASCII)
        assertEquals("GIF89a", head)
        assertEquals(Stickers.ALL.size, StickerStore.items(ctx).size - StickerStore.mine(ctx).size)
        assertEquals(24, Stickers.ALL.size)   // 8 mặt tròn + 8 Bao + 8 Mướp
        // mỗi kiểu chuyển động đều xuất được GIF
        for (a in Stickers.Anim.values()) {
            val i = Stickers.ALL.indexOfFirst { it.anim == a }
            assertTrue("thiếu sticker kiểu $a", i >= 0)
            val g = StickerStore.builtinGif(ctx, i, 48)
            assertEquals("GIF89a", g.readBytes().copyOfRange(0, 6).toString(Charsets.US_ASCII))
        }
        assertEquals(Stickers.ALL.size, Stickers.ALL.map { it.type }.toSet().size) // tên file không trùng
    }

    @Test fun clipboardHistoryKeepsTextNewestFirst() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
        val h = ClipHistory(ctx)
        cm.setPrimaryClip(android.content.ClipData.newPlainText("a", "tin thứ nhất")); h.capture(cm)
        cm.setPrimaryClip(android.content.ClipData.newPlainText("b", "tin thứ hai")); h.capture(cm)
        h.capture(cm) // trùng thì không thêm
        assertEquals(2, h.entries.size)
        assertEquals("tin thứ hai", h.entries[0].text)
        assertEquals(2, h.thumbs().size)
        h.remove(0)
        assertEquals("tin thứ nhất", h.entries[0].text)
    }

    @Test fun serviceCreatesInputView() {
        val service = Robolectric.buildService(GlassKeyboardService::class.java).create().get()
        val view = service.onCreateInputView()
        assertNotNull(view)
        layout(view)
        draw(view)
        val info = EditorInfo().apply { inputType = android.text.InputType.TYPE_CLASS_TEXT; imeOptions = EditorInfo.IME_ACTION_SEND }
        service.onStartInputView(info, false)
        draw(view)
        // khay 📋 luôn có ô "Chọn ảnh", thêm ô xin quyền khi chưa cho phép đọc ảnh
        val keys = (view as KeyboardPanel).keys
        keys.setPanel(KeysView.Panel.CLIP); layout(view); draw(view)
        // có quyền ảnh nhưng không có ảnh nào → không crash, vẫn vẽ được
        org.robolectric.Shadows.shadowOf(service.application).grantPermissions(*RecentShots.permissions())
        assertTrue(RecentShots.hasAccess(service))
        assertEquals(0, RecentShots.latest(service).size)
        keys.setPanel(KeysView.Panel.STICKER); layout(view); draw(view)
    }

    @Test fun stickersRender() {
        for (i in Stickers.ALL.indices) assertNotNull(Stickers.bitmap(i, 120))
    }
}
