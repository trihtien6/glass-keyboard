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
    private val actions = object : KeyboardPanel.Actions {
        override fun onKey(code: String) { typed += code }
        override fun onSuggestion(word: String) {}
        override fun onSticker(index: Int) {}
        override fun onEmoji(emoji: String) {}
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
        assertTrue("bàn phím cao ${hDp}dp", hDp in 250f..380f)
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
        keys.showKeys(KeysView.Layer.NUM); layout(panel); draw(panel)
        keys.showKeys(KeysView.Layer.SYM); layout(panel); draw(panel)
        keys.suggestions = listOf("chào", "chưa", "cho"); draw(panel)
        panel.slideIn()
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
    }

    @Test fun stickersRender() {
        for (i in Stickers.ALL.indices) assertNotNull(Stickers.bitmap(i, 120))
    }
}
