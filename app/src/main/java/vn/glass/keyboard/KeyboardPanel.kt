package vn.glass.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Outline
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import android.view.View
import android.view.ViewOutlineProvider
import android.view.animation.PathInterpolator
import android.widget.FrameLayout

/**
 * Toàn bộ khung bàn phím:
 *  FrameLayout (có dải trong suốt phía trên để bong bóng phím hàng đầu không bị cắt)
 *   ├─ sheet (bo góc trên 28dp)
 *   │    └─ glass: WallpaperView (làm mờ + khúc xạ mép phím) + KeysView   ← giọt kính khúc xạ cả lớp này
 *   └─ FxView (giọt kính, tia sáng, bong bóng, vệt sáng)
 */
@SuppressLint("ViewConstructor")
class KeyboardPanel(context: Context, private val actions: Actions) : FrameLayout(context), KeysView.Host {

    interface Actions {
        fun onKey(code: String)
        fun onCursor(dx: Int, dy: Int)
        fun onDeleteSwipe(words: Int)
        fun onDeleteSwipeEnd()
        fun onSuggestion(word: String)
        fun onSticker(index: Int)
        fun onStickerTab(index: Int)
        fun onEmojiTab(index: Int)
        fun onStickerSuggestion(index: Int, from: RectF)
        fun onEmoji(emoji: String)
        fun onClip(index: Int)
        fun onTrayLongPress(panel: KeysView.Panel, index: Int)
        fun onPanelOpened(panel: KeysView.Panel)
        fun onToggleLanguage()
        fun onFeedback(view: View)
    }

    private val d = resources.displayMetrics.density
    val topExtra = (24 * d).toInt()
    private val radius = 28 * d

    val wallpaper = WallpaperView(context)
    val keys = KeysView(context, this)
    private val glass = FrameLayout(context)
    val sheet = FrameLayout(context)
    val fx = FxView(context)

    private var mode = Prefs.MODES[1]
    private var fullMotion = true
    private var mapRefractor: Any? = null
    private var lensRefractor: Any? = null
    private var lensEffectOn = false

    init {
        clipChildren = false
        glass.addView(wallpaper, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        glass.addView(keys, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        sheet.addView(glass, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        sheet.outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height + radius.toInt(), radius)
            }
        }
        sheet.clipToOutline = true
        sheet.elevation = 0f
        addView(sheet, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT).apply { topMargin = topExtra })
        addView(fx, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        fx.onLensChanged = { updateLensEffect() }
        // viền trên sáng (border-top trắng .45) vẽ bằng FxView qua panelRect; nền phím nằm trong sheet
        mapRefractor = GlassEffect.newRefractor()
        lensRefractor = GlassEffect.newRefractor()
    }

    fun applySettings(prefs: Prefs) {
        mode = Prefs.MODES[prefs.glassMode.coerceIn(0, 2)]
        // tôn trọng "Xoá hiệu ứng chuyển động" của hệ thống (Reduce Motion)
        val sysAnim = runCatching {
            android.provider.Settings.Global.getFloat(context.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }.getOrDefault(1f)
        fullMotion = prefs.fullMotion && sysAnim > 0f
        val theme = KeyboardTheme.get(prefs.theme)
        keys.light = theme.light
        val clear = prefs.transparentBg
        keys.clear = clear
        wallpaper.clear = clear
        keys.keyAlpha = mode.key + if (theme.light) .22f else 0f
        wallpaper.theme = theme
        keys.fullMotion = fullMotion
        keys.vietnamese = prefs.vietnamese
        keys.keyOptions = KeysView.KeyOptions(prefs.numberRow, prefs.numberRowPassword, prefs.emojiKey, prefs.commaKey, prefs.periodKey)
        keys.heightScale = Prefs.KEY_HEIGHTS[prefs.keyHeight.coerceIn(0, Prefs.KEY_HEIGHTS.size - 1)]
        fx.fullMotion = fullMotion
        fx.sparksOn = prefs.sparks
        tiltWanted = prefs.tiltShine
        wallpaper.tint = mode.tint
        wallpaper.animate = fullMotion
        wallpaper.translucent = prefs.blurBehind
        wallpaper.loadImage(prefs)
        updateWallpaperEffect()
    }

    /**
     * Chiều cao bàn phím = dải trong suốt + chiều cao phím. Android đưa vào AT_MOST cả màn hình;
     * nếu để các lớp MATCH_PARENT tự đo thì bàn phím phình ra che hết app.
     */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val ws = MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY)
        keys.measure(ws, MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
        val kh = keys.measuredHeight
        sheet.measure(ws, MeasureSpec.makeMeasureSpec(kh, MeasureSpec.EXACTLY))
        val total = topExtra + kh
        fx.measure(ws, MeasureSpec.makeMeasureSpec(total, MeasureSpec.EXACTLY))
        setMeasuredDimension(width, total)
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        fx.panelRect.set(0f, sheet.top.toFloat(), width.toFloat(), sheet.bottom.toFloat())
        fx.panelRadius = radius
    }

    // ---------------- hiệu ứng kính ----------------

    private fun updateWallpaperEffect() {
        val blurPx = mode.blurDp * d
        if (wallpaper.clear) { wallpaper.setRenderEffect(null); return }   // nền trong suốt: không có gì để làm mờ / khúc xạ
        if (Build.VERSION.SDK_INT >= 33) {
            val r = mapRefractor as? GlassEffect.Refractor
            if (r != null && keys.width > 0) {
                val scale = .5f
                val map = GlassEffect.buildKeyMap(keys.width, keys.height, scale, keys.keyRects(), keys.keyRadius, 10 * d)
                r.setMapBitmap(map)
                r.setMap(9 * d * mode.refraction, scale)
                r.setDispersion(mode.dispersion)
                wallpaper.setRenderEffect(r.effect(blurPx))
                return
            }
        }
        if (Build.VERSION.SDK_INT >= 31) {
            wallpaper.setRenderEffect(GlassEffect.frosted(blurPx))
        }
    }

    private fun updateLensEffect() {
        if (Build.VERSION.SDK_INT < 33) return
        val r = lensRefractor as? GlassEffect.Refractor ?: return
        val amt = fx.lensAmount
        if (amt <= .01f || !fullMotion) {
            if (lensEffectOn) { glass.setRenderEffect(null); lensEffectOn = false }
            return
        }
        val oy = sheet.top + sheet.translationY
        r.setLens(
            fx.lensX, fx.lensY - oy, fx.lensRadius * amt, fx.lensAngle,
            1f + fx.lensStretch, 1f - fx.lensStretch * .6f, 1f, 21.6f * d * (.6f + mode.refraction * .6f),
        )
        r.setDispersion(mode.dispersion + .04f)
        glass.setRenderEffect(r.effect(0f))
        lensEffectOn = true
    }

    // ---------------- chuyển động ----------------

    /** Bàn phím trượt lên khi mở: 0,35s cubic-bezier(.32,.72,0,1) như sheet của iOS, không nảy. */
    // ---------------- vệt sáng theo độ nghiêng ----------------

    private val tiltSensor by lazy { TiltSensor(context) { x, y -> fx.tilt = floatArrayOf(x, y) } }
    private var tiltWanted = false

    /** Bật/tắt theo cài đặt; chỉ đọc cảm biến khi bàn phím đang hiện. */
    fun startTilt() { if (tiltWanted && fullMotion) tiltSensor.start() else stopTilt() }
    fun stopTilt() { tiltSensor.stop(); if (!tiltWanted || !fullMotion) fx.tilt = null }

    fun slideIn() {
        if (!fullMotion) { sheet.translationY = 0f; return }
        sheet.post {
            sheet.translationY = sheet.height.toFloat()
            sheet.animate().translationY(0f).setDuration(350).setInterpolator(PathInterpolator(.32f, .72f, 0f, 1f)).start()
        }
    }


    // ---------------- KeysView.Host ----------------

    override fun onKey(code: String) = actions.onKey(code)
    override fun onSuggestion(word: String) = actions.onSuggestion(word)
    override fun onEmoji(emoji: String) = actions.onEmoji(emoji)
    override fun onClip(index: Int) = actions.onClip(index)
    override fun onTrayLongPress(panel: KeysView.Panel, index: Int) = actions.onTrayLongPress(panel, index)
    override fun onPanelOpened(panel: KeysView.Panel) = actions.onPanelOpened(panel)
    override fun onToggleLanguage() = actions.onToggleLanguage()
    override fun onSticker(index: Int, from: RectF) = actions.onSticker(index)
    override fun onStickerTab(index: Int) = actions.onStickerTab(index)
    override fun onEmojiTab(index: Int) = actions.onEmojiTab(index)
    override fun onCursor(dx: Int, dy: Int) = actions.onCursor(dx, dy)
    override fun onDeleteSwipe(words: Int) = actions.onDeleteSwipe(words)
    override fun onDeleteSwipeEnd() = actions.onDeleteSwipeEnd()
    override fun onStickerSuggestion(index: Int, from: RectF) = actions.onStickerSuggestion(index, from)

    override fun onKeyPressed(key: RectF, label: String?, isChar: Boolean) {
        val oy = sheet.top + sheet.translationY
        val r = RectF(key).apply { offset(0f, oy) }
        fx.showPopup(if (isChar) r else null, if (isChar) label else null)
        fx.burst(r.centerX(), r.centerY())
        wallpaper.pulse()
        actions.onFeedback(keys)
    }

    override fun onFinger(x: Float, y: Float, down: Boolean) {
        val oy = sheet.top + sheet.translationY
        fx.finger(x, y + oy, down)
        if (!down) fx.showPopup(null, null)
    }

    override fun onLayoutChanged() {
        fx.scale = if (keys.compact) .7f else 1f
        post { updateWallpaperEffect() }
    }

    fun setBottomInset(px: Int) { keys.bottomInset = px }
}
