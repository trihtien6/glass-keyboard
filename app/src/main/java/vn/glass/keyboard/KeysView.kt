package vn.glass.keyboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.animation.PathInterpolator
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Thanh trên (Sticker / Emoji / gợi ý / VN), các hàng phím và khay sticker-emoji.
 * Bố cục và số đo lấy theo CSS của bản demo (đơn vị px của demo = dp).
 */
@SuppressLint("ViewConstructor")
class KeysView(context: Context, private val host: Host) : View(context) {

    interface Host {
        fun onKey(code: String)
        /** Giữ phím cách rồi vuốt: dời con trỏ dx ký tự ngang, dy dòng dọc. */
        fun onCursor(dx: Int, dy: Int)
        /** Vuốt trái từ ⌫: chọn [words] từ cuối để xoá (0 = huỷ chọn). */
        fun onDeleteSwipe(words: Int)
        /** Nhấc tay sau khi vuốt từ ⌫: xoá phần đã chọn. */
        fun onDeleteSwipeEnd()
        fun onSuggestion(word: String)
        fun onSticker(index: Int, from: RectF)
        /** Chọn tab bộ sticker trong khay. */
        fun onStickerTab(index: Int)
        /** Chọn nhóm emoji. */
        fun onEmojiTab(index: Int)
        /** Chạm sticker gợi ý trên thanh (theo chữ đang gõ). */
        fun onStickerSuggestion(index: Int, from: RectF)
        fun onEmoji(emoji: String)
        /** Chạm một mục trong khay bộ nhớ tạm (dán chữ / ảnh). */
        fun onClip(index: Int)
        /** Nhấn giữ một ô trong khay sticker / bộ nhớ tạm. */
        fun onTrayLongPress(panel: Panel, index: Int)
        /** Khay vừa mở: để dịch vụ nạp lại danh sách sticker / bộ nhớ tạm. */
        fun onPanelOpened(panel: Panel)
        fun onToggleLanguage()
        /** Phím vừa được bấm (toạ độ trong view này) để vẽ bong bóng, tia sáng, rung thạch. */
        fun onKeyPressed(key: RectF, label: String?, isChar: Boolean)
        fun onFinger(x: Float, y: Float, down: Boolean)
        fun onLayoutChanged()
    }

    enum class Panel { KEYS, EMOJI, STICKER, CLIP }

    /** Một ô trong khay: ảnh (sticker / ảnh đã chép) hoặc chữ, kèm nhãn nhỏ như "GIF". */
    class Thumb(
        private val initial: Bitmap?, val text: String?, val badge: String? = null,
        private val loader: (() -> Bitmap?)? = null,
    ) {
        /** Ảnh được giải mã khi ô lần đầu hiện ra (khay có thể có hàng trăm sticker). */
        val bitmap: Bitmap? by lazy { initial ?: runCatching { loader?.invoke() }.getOrNull() }
    }
    enum class Layer { ABC, NUM, SYM }

    private val d = resources.displayMetrics.density
    private fun dp(v: Float) = v * d

    // ---- số đo (dp) theo demo ----
    // Màn hình ngang (hoặc thấp) dùng bộ số đo gọn: phím thấp hơn, rộng hơn, khay nhiều cột hơn,
    // để bàn phím chỉ chiếm khoảng nửa chiều cao thay vì gần hết màn hình.
    var padTop = dp(10f); private set
    private val padSide = dp(6f)
    private var padBottom = dp(12f)
    private var barH = dp(36f); private var barGap = dp(6f)
    private var bodyH = dp(216f); private var rowH = dp(46f); private var rowGap = dp(9f)
    private val keyGap = dp(6f); private var maxKey = dp(42f); var keyRadius = dp(14f); private set
    private var trayH = dp(168f); private var tbH = dp(42f)
    /** true khi đang dùng bố cục gọn cho màn hình ngang. */
    var compact = false; private set

    /** Hệ số chiều cao phím (cài đặt "Chiều cao phím"); chỉ giãn hàng phím, không đổi bề ngang. */
    var heightScale = 1f
        set(v) {
            if (v == field) return
            field = v
            applyMetrics(compact)
            if (width > 0) { layoutBar(); layoutKeys() }
            requestLayout(); invalidate()
        }

    /** Tuỳ chọn phím: hàng số, phím emoji, phím phẩy/chấm. */
    data class KeyOptions(
        val numberRow: Boolean = false, val numberRowPassword: Boolean = true,
        val emojiKey: Boolean = false, val comma: Boolean = true, val period: Boolean = true,
    )
    var keyOptions = KeyOptions()
        set(v) { if (v == field) return; field = v; optionsChanged() }
    /** Ô đang nhập là mật khẩu (để bật "Hàng số cho mật khẩu"). */
    var passwordField = false
        set(v) { if (v == field) return; field = v; optionsChanged() }
    val numberRowShown get() = keyOptions.numberRow || (passwordField && keyOptions.numberRowPassword)
    private var numRowH = 0f

    private fun optionsChanged() {
        applyMetrics(compact)
        buildKeys()
        requestLayout(); invalidate()
    }

    /** Mã phím vừa chạm (để chọn tiếng bấm phù hợp); null với khay/thanh gợi ý. */
    var pressedCode: String? = null

    private fun applyMetrics(c: Boolean) {
        compact = c
        if (c) {
            padTop = dp(4f); padBottom = dp(4f); barH = dp(28f); barGap = dp(4f)
            rowH = dp(32f); rowGap = dp(4f); bodyH = rowH * 4 + rowGap * 3 + dp(4f)
            maxKey = dp(72f); keyRadius = dp(11f)
            tbH = dp(32f); trayH = bodyH - tbH - dp(6f)
        } else {
            padTop = dp(10f); padBottom = dp(12f); barH = dp(36f); barGap = dp(6f)
            rowH = dp(46f); rowGap = dp(9f); bodyH = dp(216f)
            maxKey = dp(42f); keyRadius = dp(14f)
            tbH = dp(42f); trayH = dp(168f)
        }
        if (heightScale != 1f) {
            // máy ngang ít chỗ: chỉ cho giãn một nửa
            val s = if (c) 1f + (heightScale - 1f) / 2 else heightScale
            rowH *= s; rowGap *= s
            if (c) { bodyH = rowH * 4 + rowGap * 3 + dp(4f); trayH = bodyH - tbH - dp(6f) }
            else { bodyH = dp(216f) * s; trayH = dp(168f) * s }
        }
        numRowH = 0f
        if (numberRowShown) {
            // hàng số thấp hơn hàng chữ; khay sticker/emoji cũng cao thêm tương ứng
            numRowH = rowH * .78f
            bodyH += numRowH + rowGap; trayH += numRowH + rowGap
        }
    }

    private fun wantCompact(): Boolean {
        val cfg = resources.configuration
        return cfg.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
    }
    var bottomInset = 0
        set(v) { field = v; requestLayout() }

    // ---- trạng thái ----
    var panel = Panel.KEYS; private set
    var layer = Layer.ABC; private set
    var shift = false; private set
    var caps = false; private set
    var vietnamese = true
        set(v) { field = v; relabel(); invalidate() }
    var enterLabel = "↵"
        set(v) { field = v; relabel(); invalidate() }
    var suggestions: List<String> = emptyList()
        set(v) { field = v; layoutBar(); invalidate() }
    var keyAlpha = .13f
        set(v) { field = v; rebuildShaders(); invalidate() }
    var fullMotion = true
    /** Theme sáng: chữ tối, không đổ bóng chữ. */
    /** Nền trong suốt: phím kính tối, thanh gợi ý có nền để đọc được trên mọi app. */
    var clear = false
        set(v) { field = v; if (width > 0) rebuildShaders(); invalidate() }
    var light = false
        set(v) { field = v; invalidate() }
    private val ink get() = if (light && !clear) 0xFF1E1A33.toInt() else Color.WHITE
    private fun black(a: Float) = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), 12, 10, 22)
    var stickerThumbs: List<Thumb> = emptyList()
        set(v) { field = v; if (panel == Panel.STICKER && width > 0) layoutTray(); invalidate() }
    /** Tên các bộ sticker (tab trên khay) và tab đang chọn. */
    var stickerTabs: List<String> = emptyList()
        set(v) { field = v; if (width > 0) layoutTabs(); invalidate() }
    var stickerTab = 0
        set(v) { field = v; invalidate() }
    /** Nhóm emoji (tab) và emoji của nhóm đang chọn. */
    var emojiTabs: List<String> = emptyList()
        set(v) { field = v; if (width > 0 && panel == Panel.EMOJI) layoutKeys(); invalidate() }   // dựng lại vùng tab + khay
    var emojiTab = 0
        set(v) { field = v; invalidate() }
    var emojis: List<String> = Stickers.EMOJI
        set(v) { field = v; if (panel == Panel.EMOJI && width > 0) layoutTray(); invalidate() }
    private val tabNames get() = if (panel == Panel.EMOJI) emojiTabs else stickerTabs
    private var tabSel: Int
        get() = if (panel == Panel.EMOJI) emojiTab else stickerTab
        set(v) { if (panel == Panel.EMOJI) emojiTab = v else stickerTab = v }
    private val hasTabs get() = panel == Panel.STICKER || (panel == Panel.EMOJI && emojiTabs.isNotEmpty())
    /** Sticker gợi ý theo chữ đang gõ, hiện trên thanh gợi ý. */
    var stickerSuggestions: List<Thumb> = emptyList()
        set(v) { field = v; layoutBar(); invalidate() }
    var clipThumbs: List<Thumb> = emptyList()
        set(v) { field = v; if (panel == Panel.CLIP && width > 0) layoutTray(); invalidate() }

    class Key(val code: String, val flex: Float, val fn: Boolean, val space: Boolean) {
        var label = code
        val rect = RectF()
        var fill: Shader? = null
        var edge: Shader? = null
        var downAt = 0L
        var upAt = 0L
        var down = false
        val ripples = ArrayList<FloatArray>() // x, y, startTime
    }

    private class BarItem(val id: String, val text: String, val plain: Boolean, val idx: Int = -1) { val rect = RectF() }

    private var keys = ArrayList<Key>()
    private var barItems = ArrayList<BarItem>()
    private var bodyTop = 0f
    private val trayRect = RectF()
    private val tabRect = RectF()
    private val tabH = dp(30f)
    private val tabCells = ArrayList<RectF>()
    private var tabScroll = 0f
    private var tabContentW = 0f
    private var tabTouching = false
    private var tabScrolling = false
    private var tabDownX = 0f
    private var tabDownScroll = 0f
    private var trayScroll = 0f
    private var trayContentH = 0f
    private val trayCells = ArrayList<RectF>()
    private val trayPressAt = HashMap<Int, Long>()
    private var switchedAt = 0L
    private var trayOpenedAt = 0L
    private var fingerX = -1f
    private var fingerY = -1f
    private var lastShiftTap = 0L

    // ---- giữ phím cách để di chuyển con trỏ ----
    private var spaceKey: Key? = null
    private var spaceAnchorX = 0f
    private var spaceAnchorY = 0f
    /** Đang ở chế độ di chuyển con trỏ (phím khác mờ đi, phím cách hiện ◀ ▶). */
    var cursorMode = false; private set
    private val cursorStepX get() = dp(9f)
    private val cursorStepY get() = rowH + rowGap
    private val cursorHold = Runnable { if (spaceKey != null && !cursorMode) enterCursorMode() }

    private fun enterCursorMode() {
        cursorMode = true
        spaceKey?.let { spaceAnchorX = fingerX.takeIf { it >= 0 } ?: spaceAnchorX; spaceAnchorY = fingerY.takeIf { it >= 0 } ?: spaceAnchorY }
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
        invalidate()
    }

    /** Vuốt khi giữ phím cách: mỗi ~9dp ngang = 1 ký tự, mỗi hàng phím dọc = 1 dòng. */
    private fun cursorDrag(x: Float, y: Float) {
        val sx = ((x - spaceAnchorX) / cursorStepX).toInt()
        val sy = ((y - spaceAnchorY) / cursorStepY).toInt()
        if (sx != 0 || sy != 0) {
            spaceAnchorX += sx * cursorStepX
            spaceAnchorY += sy * cursorStepY
            host.onCursor(sx, sy)
            performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    // ---- bút vẽ ----
    private val keyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    // vệt sáng theo ngón tay: dựng một lần ở gốc toạ độ, mỗi khung chỉ dời ma trận
    private val fingerGlow by lazy { RadialGradient(0f, 0f, dp(260f), intArrayOf(white(.22f), Color.TRANSPARENT), floatArrayOf(0f, .6f), Shader.TileMode.CLAMP) }
    private val glowM = android.graphics.Matrix()
    private val tmpRect = RectF()
    private val emojiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    private val clip = Path()

    private val spring = PathInterpolator(.3f, 1.6f, .5f, 1f)
    private val boingIn = PathInterpolator(.3f, 1.7f, .5f, 1f)
    private val easeOut = PathInterpolator(0f, 0f, .58f, 1f)

    private val repeatHandler = Handler(Looper.getMainLooper())
    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop

    // =================== bố cục ===================

    private val ABC = listOf(
        listOf("q", "w", "e", "r", "t", "y", "u", "i", "o", "p"),
        listOf("a", "s", "d", "f", "g", "h", "j", "k", "l"),
        listOf("SHIFT", "z", "x", "c", "v", "b", "n", "m", "DEL"),
        listOf("NUM", ",", "SPACE", ".", "ENTER"),
    )
    private val NUM = listOf(
        listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"),
        listOf("-", "/", ":", ";", "(", ")", "đ", "&", "@", "\""),
        listOf("SYM", ".", ",", "?", "!", "'", "DEL"),
        listOf("ABC", ",", "SPACE", ".", "ENTER"),
    )
    private val SYM = listOf(
        listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "="),
        listOf("_", "\\", "|", "~", "<", ">", "₫", "$", "€", "•"),
        listOf("NUM", ".", ",", "?", "!", "'", "DEL"),
        listOf("ABC", ",", "SPACE", ".", "ENTER"),
    )
    private val FN = setOf("SHIFT", "DEL", "NUM", "SYM", "ABC", "ENTER")

    private var rows: List<List<Key>> = emptyList()

    private fun buildKeys() {
        keys.clear()
        if (panel == Panel.KEYS) {
            val base = when (layer) { Layer.ABC -> ABC; Layer.NUM -> NUM; Layer.SYM -> SYM }
            val o = keyOptions
            var src = base.mapIndexed { i, r ->
                if (i != base.size - 1) r
                else r.filter { (it != "," || o.comma) && (it != "." || o.period) }
                    .let { if (o.emojiKey) listOf(it[0], "EMO") + it.drop(1) else it }
            }
            if (layer == Layer.ABC && numberRowShown) src = listOf(NUM[0]) + src
            rows = src.map { r ->
                r.map { c ->
                    val space = c == "SPACE"
                    Key(c, if (space) 5f else if (c in FN) 1.5f else 1f, c in FN, space).also { keys += it }
                }
            }
        } else {
            val r = listOf(
                Key("ABC", 1f, true, false), Key("EMO", 1.7f, false, true),
                Key("STK", 1.7f, false, true), Key("CLIP", 1.7f, false, true), Key("DEL", 1f, true, false),
            )
            rows = listOf(r); keys.addAll(r)
        }
        relabel()
        if (width > 0) layoutKeys()
    }

    private fun relabel() {
        val up = shift || caps
        for (k in keys) k.label = when (k.code) {
            "SPACE" -> if (vietnamese) "Tiếng Việt" else "English"
            "SHIFT" -> if (caps) "⇪" else "⇧"
            "DEL" -> "⌫"; "NUM" -> "123"; "SYM" -> "#+="; "ABC" -> "ABC"
            "ENTER" -> enterLabel; "EMO" -> if (panel == Panel.KEYS) "☺" else "Emoji"; "STK" -> "Sticker"; "CLIP" -> "Bộ nhớ"
            else -> if (layer == Layer.ABC && up) k.code.uppercase() else k.code
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val c = wantCompact()
        if (c != compact) {
            applyMetrics(c)
            if (width > 0) { layoutBar(); layoutKeys() }
        }
        val h = padTop + barH + barGap + bodyH + padBottom + bottomInset
        setMeasuredDimension(w, h.toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        layoutBar(); layoutKeys()
    }

    private fun layoutKeys() {
        bodyTop = padTop + barH + barGap
        val left = padSide; val right = width - padSide
        if (panel == Panel.KEYS) {
            var y = bodyTop + dp(2f)
            val extra = if (numRowH > 0f) numRowH + rowGap else 0f
            if (rows.size == 5) {
                // hàng số thấp phía trên, 4 hàng chữ như cũ
                layoutRow(rows[0], left, right, y, numRowH, true); y += numRowH + rowGap
                for (r in rows.drop(1)) { layoutRow(r, left, right, y, rowH, true); y += rowH + rowGap }
            } else {
                // bàn số/ký hiệu: giãn đều 4 hàng cho kín chỗ của hàng số
                val h = rowH + extra / 4
                for (r in rows) { layoutRow(r, left, right, y, h, true); y += h + rowGap }
            }
        } else {
            if (hasTabs) {
                tabRect.set(left, bodyTop, right, bodyTop + tabH)
                trayRect.set(left, bodyTop + tabH + dp(4f), right, bodyTop + trayH)
                layoutTabs()
            } else {
                tabRect.setEmpty()
                trayRect.set(left, bodyTop, right, bodyTop + trayH)
            }
            layoutRow(rows[0], left, right, bodyTop + trayH + dp(6f), tbH, false)
            layoutTray()
        }
        rebuildShaders()
        host.onLayoutChanged()
    }

    /** Chia chiều ngang như CSS flex: phím chữ flex 1 tối đa 42dp, phím chức năng 1.5, phím cách 5, căn giữa. */
    private fun layoutRow(r: List<Key>, left: Float, right: Float, y: Float, h: Float, capKeys: Boolean) {
        val avail = right - left - keyGap * (r.size - 1)
        val widths = FloatArray(r.size)
        val frozen = BooleanArray(r.size)
        var remaining = avail
        repeat(r.size) {
            var grow = 0f
            for (i in r.indices) if (!frozen[i]) grow += r[i].flex
            if (grow == 0f) return@repeat
            var changed = false
            for (i in r.indices) if (!frozen[i]) {
                val w = remaining * r[i].flex / grow
                val capped = capKeys && !r[i].fn && !r[i].space && w > maxKey
                widths[i] = if (capped) maxKey else w
                if (capped) { frozen[i] = true; remaining -= maxKey; changed = true }
            }
            if (!changed) return@repeat
        }
        val total = widths.sum() + keyGap * (r.size - 1)
        var x = left + (right - left - total) / 2
        for (i in r.indices) {
            r[i].rect.set(x, y, x + widths[i], y + h)
            x += widths[i] + keyGap
        }
    }

    private fun layoutTray() {
        trayCells.clear()
        val pad = dp(4f)
        val inner = RectF(trayRect.left + pad, trayRect.top + pad, trayRect.right - pad, trayRect.bottom - pad)
        if (panel == Panel.CLIP) {
            val cols = if (compact) (inner.width() / dp(220f)).toInt().coerceIn(2, 4) else 2
            val g = dp(8f); val ch = if (compact) dp(56f) else dp(64f)
            val cw = (inner.width() - g) / cols
            for (i in clipThumbs.indices) {
                val cx = inner.left + (i % cols) * (cw + g); val cy = inner.top + (i / cols) * (ch + g)
                trayCells += RectF(cx, cy, cx + cw, cy + ch)
            }
        } else if (panel == Panel.STICKER) {
            val cols = if (compact) (inner.width() / dp(84f)).toInt().coerceIn(4, 10) else 4
            val gx = dp(10f); val gy = dp(4f); val ch = if (compact) dp(70f) else dp(78f)
            val cw = (inner.width() - gx * (cols - 1)) / cols
            for (i in stickerThumbs.indices) {
                val cx = inner.left + (i % cols) * (cw + gx); val cy = inner.top + (i / cols) * (ch + gy)
                trayCells += RectF(cx, cy, cx + cw, cy + ch)
            }
        } else {
            val cols = if (compact) (inner.width() / dp(46f)).toInt().coerceIn(8, 16) else 8
            val g = dp(8f)
            val cw = (inner.width() - g * (cols - 1)) / cols
            for (i in emojis.indices) {
                val cx = inner.left + (i % cols) * (cw + g); val cy = inner.top + (i / cols) * (cw + g)
                trayCells += RectF(cx, cy, cx + cw, cy + cw)
            }
        }
        trayContentH = (trayCells.maxOfOrNull { it.bottom } ?: 0f) - trayRect.top + pad
        trayScroll = 0f
    }

    /** Hàng tab bộ sticker: các viên thuốc nằm ngang, vuốt ngang để cuộn. */
    private fun layoutTabs() {
        tabCells.clear()
        textPaint.textSize = dp(13f)
        var x = tabRect.left + dp(2f)
        val padH = dp(12f); val gap = dp(6f)
        for (t in tabNames) {
            val w = min(textPaint.measureText(t) + padH * 2, dp(150f))
            tabCells += RectF(x, tabRect.top + dp(2f), x + w, tabRect.bottom - dp(2f))
            x += w + gap
        }
        tabContentW = x - tabRect.left
        val maxScroll = max(0f, tabContentW - tabRect.width())
        // giữ tab đang chọn trong tầm nhìn
        tabCells.getOrNull(tabSel)?.let { r ->
            if (r.right - tabScroll > tabRect.right) tabScroll = r.right - tabRect.right + dp(24f)
            if (r.left - tabScroll < tabRect.left) tabScroll = r.left - tabRect.left - dp(24f)
        }
        tabScroll = tabScroll.coerceIn(0f, maxScroll)
    }

    private fun layoutBar() {
        if (width == 0) return
        barItems.clear()
        textPaint.textSize = dp(14f)
        val y0 = padTop; val y1 = padTop + barH
        var x = padSide + dp(2f)
        val gap = dp(6f); val padH = dp(12f)
        fun add(id: String, text: String, plain: Boolean, atRight: Boolean = false): BarItem {
            val w = textPaint.measureText(text) + padH * 2
            return BarItem(id, text, plain).also {
                if (!atRight) { it.rect.set(x, y0, x + w, y1); x += w + gap }
                barItems += it
            }
        }
        add("STK", "Sticker", false)
        add("EMO", "Emoji", false)
        val lang = BarItem("LANG", if (vietnamese) "VN" else "EN", false)
        val lw = textPaint.measureText("VN") + padH * 2
        lang.rect.set(width - padSide - dp(2f) - lw, y0, width - padSide - dp(2f), y1)
        // nút bộ nhớ tạm cạnh VN
        val clipBtn = BarItem("CLIP", "📋", false)
        val cw = textPaint.measureText("📋") + padH * 1.4f
        clipBtn.rect.set(lang.rect.left - gap - cw, y0, lang.rect.left - gap, y1)
        barItems += clipBtn
        // sticker gợi ý: các ô vuông sát nút 📋, tối đa 3
        var limit = clipBtn.rect.left - gap
        val sq = barH
        val nStk = min(stickerSuggestions.size, max(0, ((limit - x) / (sq + gap)).toInt() - 1).coerceAtMost(4))
        for (k in nStk - 1 downTo 0) {
            val b = BarItem("SSUG", "", false, k)
            b.rect.set(limit - sq, y0, limit, y1)
            barItems += b
            limit -= sq + gap
        }
        for (s in suggestions) {
            val w = textPaint.measureText(s) + padH * 2
            if (x + w > limit) break
            add("SUG", s, true)
        }
        barItems += lang
    }

    private fun rebuildShaders() {
        for (k in keys) {
            val r = k.rect
            if (clear) {
                // kính tối: trên sáng hơn một chút, dưới đậm hơn; viền sáng chéo mảnh
                // phím đục hơn nền để chữ app phía sau không lẫn vào chữ trên phím
                val a = if (k.fn) .52f else .42f
                k.fill = LinearGradient(r.left, r.top, r.left, r.bottom,
                    intArrayOf(black(a - .08f), black(a), black(a + .06f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
                k.edge = LinearGradient(r.left, r.top, r.right, r.bottom, white(.6f), white(.14f), Shader.TileMode.CLAMP)
                continue
            }
            val a = if (k.fn) .06f else keyAlpha
            // linear-gradient(160deg, key+.14, key 45%, key-.04)
            val dx = r.width() * .17f; val dy = r.height()
            k.fill = LinearGradient(
                r.left + r.width() / 2 - dx, r.top, r.left + r.width() / 2 + dx, r.top + dy,
                intArrayOf(white(a + .14f), white(a), white(max(0f, a - .04f))), floatArrayOf(0f, .45f, 1f),
                Shader.TileMode.CLAMP,
            )
            k.edge = LinearGradient(r.left, r.top, r.right, r.bottom, white(.55f), white(.12f), Shader.TileMode.CLAMP)
        }
    }

    private fun white(a: Float) = Color.argb((a.coerceIn(0f, 1f) * 255).toInt(), 255, 255, 255)

    /** Hình chữ nhật các phím (cho bản đồ khúc xạ của lớp kính). */
    fun keyRects(): List<RectF> = keys.map { RectF(it.rect) }

    // =================== trạng thái công khai ===================

    fun setPanel(p: Panel) {
        toneOptions = emptyList()
        panel = if (panel == p) Panel.KEYS else p
        if (panel != Panel.KEYS) trayOpenedAt = SystemClock.uptimeMillis()
        switchedAt = SystemClock.uptimeMillis()
        if (panel != Panel.KEYS) host.onPanelOpened(panel)
        buildKeys(); invalidate()
    }

    fun showKeys(l: Layer = layer) {
        layer = l; panel = Panel.KEYS
        switchedAt = SystemClock.uptimeMillis()
        buildKeys(); invalidate()
    }

    fun setShift(on: Boolean, capsLock: Boolean = false) {
        if (shift == on && caps == capsLock) return
        shift = on; caps = capsLock
        relabel(); invalidate()
    }

    /** Sau khi gõ một chữ: nhả shift nếu không khoá caps. */
    fun consumeShift() { if (shift && !caps) setShift(false) }

    private fun tapShift() {
        val now = SystemClock.uptimeMillis()
        when {
            caps -> setShift(false, false)
            shift && now - lastShiftTap < 350 -> setShift(true, true)
            else -> setShift(!shift, false)
        }
        lastShiftTap = now
    }

    // =================== cảm ứng ===================

    // ---- giữ phím hàng trên ra số ----
    private var holdKey: Key? = null
    private val holdDigit = Runnable {
        val k = holdKey ?: return@Runnable
        val d = TextOps.TOP_ROW_DIGITS[k.code] ?: return@Runnable
        if (!k.down || fingerX < 0 || !k.rect.contains(fingerX, fingerY)) return@Runnable
        holdKey = null
        host.onKey("DEL")          // bỏ chữ vừa gõ khi chạm
        host.onKey(d)
        host.onKeyPressed(k.rect, d, true)
        performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
    }

    // ---- vuốt từ ⌫ để xoá theo từ ----
    private var delKey: Key? = null
    private var delDownX = 0f
    private var delSwiping = false
    private var delWords = 0

    private var repeatKey: Key? = null
    private val repeatRunnable = object : Runnable {
        override fun run() {
            if (repeatKey == null) return
            host.onKey("DEL"); repeatHandler.postDelayed(this, 70)
        }
    }
    private var trayDownY = 0f
    private var trayScrolling = false
    private var trayDownScroll = 0f
    private var trayTouching = false
    private var barDown: BarItem? = null
    private var longFired = false
    private val longPress = Runnable {
        val i = trayIndexAt(fingerX, fingerY)
        if (trayTouching && !trayScrolling && i >= 0) {
            if (panel == Panel.EMOJI) {
                // nhấn giữ emoji có màu da → bảng chọn 5 màu da
                val base = emojis.getOrNull(i) ?: return@Runnable
                val t = EmojiData.tones(context, base)
                if (t.isEmpty()) return@Runnable
                longFired = true
                showTones(i, listOf(base) + t)
                performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
                return@Runnable
            }
            longFired = true
            trayPressAt[i] = SystemClock.uptimeMillis()
            host.onTrayLongPress(panel, i)
            performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS)
            invalidate()
        }
    }

    // ---- bảng chọn màu da ----
    private var toneOptions: List<String> = emptyList()
    private val toneCells = ArrayList<RectF>()
    private val toneBox = RectF()
    val tonesShown get() = toneOptions.isNotEmpty()

    private fun showTones(i: Int, opts: List<String>) {
        val cell = RectF(trayCells[i]).apply { offset(0f, -trayScroll) }
        val s = max(cell.width(), dp(40f)); val pad = dp(6f)
        val w = s * opts.size + pad * 2; val h = s + pad * 2
        var left = cell.centerX() - w / 2
        left = left.coerceIn(trayRect.left, max(trayRect.left, trayRect.right - w))
        var top = cell.top - h - dp(4f)
        if (top < trayRect.top) top = cell.bottom + dp(4f)
        top = top.coerceIn(trayRect.top, max(trayRect.top, trayRect.bottom - h))
        toneBox.set(left, top, left + w, top + h)
        toneCells.clear()
        for (k in opts.indices) toneCells += RectF(left + pad + k * s, top + pad, left + pad + (k + 1) * s, top + pad + s)
        toneOptions = opts
        invalidate()
    }

    /** Chạm khi đang mở bảng màu da: chọn một màu (gửi emoji) hoặc chạm chỗ khác để đóng. */
    private fun toneTap(x: Float, y: Float): Boolean {
        if (toneOptions.isEmpty()) return false
        val k = toneCells.indexOfFirst { it.contains(x, y) }
        val chosen = toneOptions.getOrNull(k)
        toneOptions = emptyList(); invalidate()
        if (chosen != null) {
            host.onEmoji(chosen)
            host.onKeyPressed(RectF(toneCells[k]), null, false)
        }
        return true
    }

    private fun drawTones(c: Canvas) {
        if (toneOptions.isEmpty()) return
        keyPaint.shader = null; keyPaint.color = Color.argb(235, 30, 24, 52)
        keyPaint.setShadowLayer(dp(10f), 0f, dp(4f), Color.argb(90, 0, 0, 0))
        c.drawRoundRect(toneBox, dp(16f), dp(16f), keyPaint)
        keyPaint.clearShadowLayer()
        strokePaint.shader = null; strokePaint.strokeWidth = dp(1f); strokePaint.color = white(.35f)
        c.drawRoundRect(toneBox, dp(16f), dp(16f), strokePaint)
        emojiPaint.alpha = 255
        for ((k, r) in toneCells.withIndex()) {
            emojiPaint.textSize = r.height() * .62f
            c.drawText(toneOptions[k], r.centerX(), r.centerY() - (emojiPaint.descent() + emojiPaint.ascent()) / 2, emojiPaint)
        }
    }

    private fun trayIndexAt(x: Float, y: Float): Int {
        val yy = y + trayScroll
        return trayCells.indexOfFirst { it.contains(x, yy) }
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(e: MotionEvent): Boolean {
        val i = e.actionIndex
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> pointerDown(e.getX(i), e.getY(i))
            MotionEvent.ACTION_MOVE -> {
                val x = e.getX(0); val y = e.getY(0)
                fingerX = x; fingerY = y
                if (delKey != null) {
                    val pull = delDownX - x
                    if (!delSwiping && pull > dp(20f)) {
                        delSwiping = true
                        repeatKey = null; repeatHandler.removeCallbacks(repeatRunnable)
                    }
                    if (delSwiping) {
                        val n = if (pull <= dp(20f)) 0 else ((pull - dp(20f)) / dp(28f)).toInt() + 1
                        if (n != delWords) {
                            delWords = n
                            host.onDeleteSwipe(n)
                            performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        }
                        host.onFinger(x, y, true)
                        invalidate()
                        return true
                    }
                }
                if (spaceKey != null) {
                    // vuốt ngang đủ xa thì vào chế độ con trỏ ngay, không cần chờ giữ
                    if (!cursorMode && abs(x - spaceAnchorX) > dp(16f)) { repeatHandler.removeCallbacks(cursorHold); enterCursorMode() }
                    if (cursorMode) cursorDrag(x, y)
                    // giọt kính trượt theo ngón tay dọc thanh phím cách (như tay nắm), không đứng yên chỗ bắt đầu
                    spaceKey?.rect?.let { r ->
                        val lx = if (cursorMode) x.coerceIn(r.left + r.height() / 2, r.right - r.height() / 2) else x
                        val ly = if (cursorMode) r.centerY() else y
                        host.onFinger(lx, ly, true)
                    }
                    invalidate()
                    return true
                }
                if (tabTouching) {
                    if (!tabScrolling && abs(x - tabDownX) > touchSlop) tabScrolling = true
                    if (tabScrolling) tabScroll = (tabDownScroll - (x - tabDownX)).coerceIn(0f, max(0f, tabContentW - tabRect.width()))
                } else if (trayTouching) {
                    if (!trayScrolling && abs(y - trayDownY) > touchSlop) { trayScrolling = true; repeatHandler.removeCallbacks(longPress) }
                    if (trayScrolling) {
                        trayScroll = (trayDownScroll - (y - trayDownY)).coerceIn(0f, max(0f, trayContentH - trayRect.height()))
                    }
                } else if (e.pointerCount == 1) {
                    host.onFinger(x, y, true)
                    // phím chữ dưới ngón tay sáng lên khi kéo
                    val under = keyAt(x, y)
                    for (k in keys) if (k.down && k !== under && k.code != "DEL") release(k)
                    if (under != null && !under.down && under.code.length == 1) { under.down = true; under.downAt = SystemClock.uptimeMillis() }
                }
                invalidate()
            }
            MotionEvent.ACTION_POINTER_UP -> {
                keyAt(e.getX(i), e.getY(i))?.let { if (it.down) release(it) }
                invalidate()
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                repeatHandler.removeCallbacks(longPress)
                repeatHandler.removeCallbacks(cursorHold)
                repeatHandler.removeCallbacks(holdDigit); holdKey = null
                if (delSwiping) host.onDeleteSwipeEnd()
                delKey = null; delSwiping = false; delWords = 0
                spaceKey?.let { sk ->
                    // chạm nhanh (không vào chế độ con trỏ) → gõ dấu cách khi nhấc tay
                    if (!cursorMode && e.actionMasked == MotionEvent.ACTION_UP) host.onKey(sk.code)
                    spaceKey = null
                    if (cursorMode) { cursorMode = false; invalidate() }
                }
                if (trayTouching && !trayScrolling && !longFired && e.actionMasked == MotionEvent.ACTION_UP) trayTap(e.x, e.y)
                if (tabTouching && !tabScrolling && e.actionMasked == MotionEvent.ACTION_UP) {
                    val t = tabCells.indexOfFirst { it.contains(e.x + tabScroll, e.y) }
                    if (t >= 0 && t != tabSel) {
                        tabSel = t
                        trayOpenedAt = SystemClock.uptimeMillis()
                        if (panel == Panel.EMOJI) host.onEmojiTab(t) else host.onStickerTab(t)
                        host.onKeyPressed(RectF(tabCells[t]).apply { offset(-tabScroll, 0f) }, null, false)
                    }
                }
                tabTouching = false; tabScrolling = false
                longFired = false
                barDown?.let { if (it.rect.contains(e.x, e.y) && e.actionMasked == MotionEvent.ACTION_UP) barTap(it) }
                barDown = null
                trayTouching = false; trayScrolling = false
                for (k in keys) if (k.down) release(k)
                repeatKey = null; repeatHandler.removeCallbacks(repeatRunnable)
                host.onFinger(e.x, e.y, false)
                fingerX = -1f
                invalidate()
            }
        }
        return true
    }

    private fun pointerDown(x: Float, y: Float) {
        fingerX = x; fingerY = y
        if (toneTap(x, y)) return
        if (y < padTop + barH + barGap / 2) {
            barDown = barItems.firstOrNull { it.rect.contains(x, y) || (abs(it.rect.centerX() - x) < it.rect.width() / 2 + dp(3f) && y < it.rect.bottom + dp(4f)) }
            invalidate(); return
        }
        if (hasTabs && tabRect.contains(x, y)) {
            tabTouching = true; tabScrolling = false; tabDownX = x; tabDownScroll = tabScroll
            return
        }
        if (panel != Panel.KEYS && trayRect.contains(x, y)) {
            trayTouching = true; trayDownY = y; trayDownScroll = trayScroll; trayScrolling = false
            longFired = false
            repeatHandler.postDelayed(longPress, if (panel == Panel.EMOJI) 380 else 500)
            return
        }
        val k = keyAt(x, y) ?: return
        val now = SystemClock.uptimeMillis()
        k.down = true; k.downAt = now
        k.ripples += floatArrayOf(x, y, now.toFloat())
        if (k.ripples.size > 4) k.ripples.removeAt(0)
        host.onFinger(x, y, true)
        val isChar = !k.fn && !k.space && k.code.length <= 2
        pressedCode = k.code
        host.onKeyPressed(k.rect, if (isChar) k.label else null, isChar)
        pressedCode = null
        // chỉ đúng phím cách (các nút Emoji/Sticker/Bộ nhớ dưới khay cũng là "phím rộng" nhưng không được bắt)
        if (k.code == "SPACE" && spaceKey == null) {
            // phím cách: gõ khi nhấc tay; giữ 0,35s hoặc vuốt ngang thì thành bàn rê con trỏ
            spaceKey = k; spaceAnchorX = x; spaceAnchorY = y; cursorMode = false
            repeatHandler.postDelayed(cursorHold, 350)
            invalidate(); return
        }
        press(k)
        if (k.code == "DEL") {
            repeatKey = k; repeatHandler.postDelayed(repeatRunnable, 450)
            delKey = k; delDownX = x; delSwiping = false; delWords = 0
        }
        if (layer == Layer.ABC && TextOps.TOP_ROW_DIGITS.containsKey(k.code)) {
            holdKey = k; repeatHandler.removeCallbacks(holdDigit); repeatHandler.postDelayed(holdDigit, 380)
        }
        invalidate()
    }

    private fun press(k: Key) {
        when (k.code) {
            "SHIFT" -> tapShift()
            "NUM" -> showKeys(Layer.NUM)
            "SYM" -> showKeys(Layer.SYM)
            "ABC" -> showKeys(Layer.ABC)
            "EMO" -> { panel = Panel.KEYS; setPanel(Panel.EMOJI) }
            "STK" -> { panel = Panel.KEYS; setPanel(Panel.STICKER) }
            "CLIP" -> { panel = Panel.KEYS; setPanel(Panel.CLIP) }
            else -> {
                val code = if (layer == Layer.ABC && (shift || caps) && k.code.length == 1) k.code.uppercase() else k.code
                host.onKey(code)
            }
        }
    }

    private fun release(k: Key) {
        k.down = false; k.upAt = SystemClock.uptimeMillis()
    }

    private fun keyAt(x: Float, y: Float): Key? {
        // vùng chạm mở rộng nửa khe hở giữa các phím
        val gx = keyGap / 2 + 1; val gy = rowGap / 2 + 1
        return keys.firstOrNull { x >= it.rect.left - gx && x <= it.rect.right + gx && y >= it.rect.top - gy && y <= it.rect.bottom + gy }
    }

    private fun barTap(b: BarItem) {
        when (b.id) {
            "STK" -> setPanel(Panel.STICKER)
            "EMO" -> setPanel(Panel.EMOJI)
            "CLIP" -> setPanel(Panel.CLIP)
            "LANG" -> host.onToggleLanguage()
            "SUG" -> host.onSuggestion(b.text)
            "SSUG" -> host.onStickerSuggestion(b.idx, RectF(b.rect))
        }
        host.onKeyPressed(b.rect, null, false)
    }

    private fun trayTap(x: Float, y: Float) {
        val i = trayIndexAt(x, y)
        if (i < 0) return
        trayPressAt[i] = SystemClock.uptimeMillis()
        val r = RectF(trayCells[i]).apply { offset(0f, -trayScroll) }
        when (panel) {
            Panel.STICKER -> host.onSticker(i, r)
            Panel.CLIP -> host.onClip(i)
            else -> emojis.getOrNull(i)?.let { host.onEmoji(it) }
        }
        host.onKeyPressed(r, null, false)
    }

    // =================== vẽ ===================

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        var animating = false

        // ánh sáng theo ngón tay (kb::before): radial 260dp trắng .22
        if (fingerX >= 0 && fullMotion) {
            glowM.setTranslate(fingerX, fingerY); fingerGlow.setLocalMatrix(glowM)
            glowPaint.shader = fingerGlow
            c.drawRect(0f, 0f, width.toFloat(), height.toFloat(), glowPaint)
        }

        drawBar(c)

        // hiện dần khi đổi lớp phím (fadeup .3s)
        val sw = now - switchedAt
        val fade = if (sw < 300 && fullMotion) spring.getInterpolation(sw / 300f) else 1f
        if (fade < 1f) animating = true
        c.save()
        if (fade < 1f) {
            val cx = width / 2f; val cy = bodyTop + bodyH / 2
            c.translate(0f, dp(14f) * (1 - fade))
            val s = .96f + .04f * fade
            c.scale(s, s, cx, cy)
        }
        val alpha = (fade.coerceIn(0f, 1f) * 255).toInt()
        if (hasTabs) drawTabs(c, alpha)
        if (panel != Panel.KEYS) animating = drawTray(c, now, alpha) or animating
        if (panel == Panel.EMOJI) drawTones(c)
        for (k in keys) {
            val a = if (cursorMode && k.code != "SPACE") alpha * 30 / 100 else alpha
            animating = drawKey(c, k, now, a) or animating
        }
        c.restore()

        if (animating) postInvalidateOnAnimation()
    }

    private fun drawBar(c: Canvas) {
        textPaint.textSize = dp(14f)
        textPaint.setShadowLayer(0f, 0f, 0f, 0)
        for (b in barItems) {
            val pressed = b === barDown ||
                (b.id == "STK" && panel == Panel.STICKER) || (b.id == "EMO" && panel == Panel.EMOJI) ||
                (b.id == "CLIP" && panel == Panel.CLIP) ||
                (b.id == "LANG" && vietnamese)
            if (!b.plain || b === barDown || (clear && b.id == "SUG")) {
                keyPaint.shader = null; keyPaint.color = if (clear && !pressed) black(.34f) else white(if (pressed) .32f else .10f)
                c.drawRoundRect(b.rect, dp(18f), dp(18f), keyPaint)
                strokePaint.shader = null; strokePaint.strokeWidth = dp(1f); strokePaint.color = white(if (pressed) .6f else .2f)
                c.drawRoundRect(b.rect, dp(18f), dp(18f), strokePaint)
            }
            if (b.id == "SSUG") {
                val th = stickerSuggestions.getOrNull(b.idx)
                if (th != null && th.bitmap == null && th.text != null) {
                    emojiPaint.textSize = b.rect.height() * .62f; emojiPaint.alpha = 255
                    c.drawText(th.text, b.rect.centerX(), b.rect.centerY() - (emojiPaint.descent() + emojiPaint.ascent()) / 2, emojiPaint)
                    continue
                }
                th?.bitmap?.let { bmp ->
                    val side = b.rect.height() - dp(4f)
                    val sc = side / max(bmp.width, bmp.height)
                    val bw = bmp.width * sc; val bh = bmp.height * sc
                    emojiPaint.alpha = 255
                    c.drawBitmap(bmp, null, RectF(b.rect.centerX() - bw / 2, b.rect.centerY() - bh / 2, b.rect.centerX() + bw / 2, b.rect.centerY() + bh / 2), emojiPaint)
                }
                continue
            }
            textPaint.color = ink
            c.drawText(b.text, b.rect.centerX(), b.rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
        }
    }

    private fun drawTabs(c: Canvas, alpha: Int) {
        if (tabCells.isEmpty()) return
        c.save()
        c.clipRect(tabRect)
        c.translate(-tabScroll, 0f)
        textPaint.textSize = dp(13f)
        for ((i, r) in tabCells.withIndex()) {
            val sel = i == tabSel
            keyPaint.shader = null
            keyPaint.color = if (clear) (if (sel) white(.34f) else black(.34f))
                else if (sel) white(if (light) .85f else .34f) else white(if (light) .35f else .08f)
            keyPaint.alpha = alpha * Color.alpha(keyPaint.color) / 255
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, keyPaint)
            strokePaint.shader = null; strokePaint.strokeWidth = dp(1f); strokePaint.color = white(if (sel) .7f else .2f)
            c.drawRoundRect(r, r.height() / 2, r.height() / 2, strokePaint)
            textPaint.color = ink; textPaint.alpha = if (sel) alpha else alpha * 3 / 4
            val label = tabNames.getOrNull(i) ?: continue
            val shown = if (textPaint.measureText(label) > r.width() - dp(16f))
                label.take(textPaint.breakText(label, true, r.width() - dp(16f) - textPaint.measureText("…"), null).coerceAtLeast(1)) + "…" else label
            c.drawText(shown, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
        }
        c.restore()
    }

    private fun drawKey(c: Canvas, k: Key, now: Long, alpha: Int): Boolean {
        var anim = false
        val r = k.rect
        // lún xuống .88 khi bấm, nảy lò xo (.88 → 1.1 → 1) khi thả
        var s = 1f
        if (k.down) {
            s = 1f - .12f * min(1f, (now - k.downAt) / 120f); anim = s > .881f
        } else if (fullMotion && now - k.upAt < 450) {
            val t = (now - k.upAt) / 450f
            s = if (t < .45f) .88f + .22f * boingIn.getInterpolation(t / .45f) else 1.1f - .1f * easeOut.getInterpolation((t - .45f) / .55f)
            anim = true
        }
        c.save()
        c.scale(s, s, r.centerX(), r.centerY())
        val selected = (k.code == "SHIFT" && (shift || caps)) ||
            (k.code == "EMO" && panel == Panel.EMOJI) || (k.code == "STK" && panel == Panel.STICKER) ||
            (k.code == "CLIP" && panel == Panel.CLIP)

        // nền phím + bóng đổ / phát sáng
        if (k.down) {
            keyPaint.shader = null; keyPaint.color = white(.5f)
            keyPaint.setShadowLayer(dp(11f), 0f, 0f, white(.55f))
        } else if (selected) {
            keyPaint.shader = null; keyPaint.color = white(if (k.code == "SHIFT") .75f else .45f)
            keyPaint.setShadowLayer(dp(3f), 0f, dp(2f), Color.argb(38, 0, 0, 0))
        } else {
            keyPaint.shader = k.fill
            keyPaint.setShadowLayer(dp(3f), 0f, dp(2f), Color.argb(38, 0, 0, 0))
        }
        keyPaint.alpha = alpha * Color.alpha(if (keyPaint.shader == null) keyPaint.color else Color.WHITE) / 255
        c.drawRoundRect(r, keyRadius, keyRadius, keyPaint)
        keyPaint.clearShadowLayer()

        // viền 1dp trắng .22 + viền sáng chéo (inset highlight)
        strokePaint.shader = null; strokePaint.strokeWidth = dp(1f); strokePaint.color = white(.22f * alpha / 255)
        c.drawRoundRect(r, keyRadius, keyRadius, strokePaint)
        strokePaint.shader = k.edge; strokePaint.alpha = alpha
        tmpRect.set(r); tmpRect.inset(dp(1f), dp(1f))
        c.drawRoundRect(tmpRect, keyRadius - dp(1f), keyRadius - dp(1f), strokePaint)
        strokePaint.shader = null
        if (k.down) {
            strokePaint.strokeWidth = dp(6f); strokePaint.color = white(.25f)
            tmpRect.set(r); tmpRect.inset(dp(3f), dp(3f))
            c.drawRoundRect(tmpRect, keyRadius - dp(3f), keyRadius - dp(3f), strokePaint)
        }

        // gợn sóng: vòng tròn trắng .55 phóng ×4 rồi tan trong .5s
        if (k.ripples.isNotEmpty()) {
            clip.reset(); clip.addRoundRect(r, keyRadius, keyRadius, Path.Direction.CW)
            c.save(); c.clipPath(clip)
            val size = max(r.width(), r.height())
            val it = k.ripples.iterator()
            while (it.hasNext()) {
                val rp = it.next()
                val t = (now - rp[2].toLong()) / 500f
                if (t >= 1f) { it.remove(); continue }
                val e = easeOut.getInterpolation(t)
                glowPaint.shader = null
                glowPaint.color = white(.55f * (1 - e))
                c.drawCircle(rp[0], rp[1], size / 2 * 4 * e, glowPaint)
                anim = true
            }
            c.restore()
        }

        // nhãn
        val dark = selected && k.code == "SHIFT" || (selected && panel != Panel.KEYS)
        textPaint.textSize = if (k.fn || k.space || k.label.length > 2) dp(15f) else dp(20f)
        if (k.code == "DEL" || k.code == "SHIFT") textPaint.textSize = dp(19f)
        textPaint.color = if (dark) 0xFF2A1050.toInt() else ink
        textPaint.alpha = alpha
        if (!dark && (!light || clear)) textPaint.setShadowLayer(dp(if (clear) 3f else 2f), 0f, dp(1f), Color.argb(if (clear) 150 else 64, 0, 0, 0)) else textPaint.clearShadowLayer()
        val label = when {
            k.code == "SPACE" && cursorMode -> "◀   di chuyển con trỏ   ▶"
            k.code == "DEL" && delSwiping -> if (delWords > 0) "−$delWords từ" else "huỷ"
            else -> k.label
        }
        c.drawText(label, r.centerX(), r.centerY() - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
        textPaint.clearShadowLayer()
        // số nhỏ góc phải trên hàng q…p (giữ phím để gõ số), như Gboard
        if (layer == Layer.ABC && !numberRowShown && r.width() > dp(24f)) TextOps.TOP_ROW_DIGITS[k.code]?.let { d ->
            val ts = textPaint.textSize
            textPaint.textSize = min(dp(10f), r.height() * .26f)
            textPaint.alpha = (alpha * .55f).toInt()
            c.drawText(d, r.right - dp(6f), r.top + dp(3f) - textPaint.ascent(), textPaint)
            textPaint.textSize = ts; textPaint.alpha = alpha
        }
        c.restore()
        return anim
    }

    private fun drawTray(c: Canvas, now: Long, alpha: Int): Boolean {
        var anim = false
        c.save()
        c.clipRect(trayRect)
        c.translate(0f, -trayScroll)
        val opened = now - trayOpenedAt
        for (i in trayCells.indices) {
            val r = trayCells[i]
            if (r.bottom < trayRect.top + trayScroll || r.top > trayRect.bottom + trayScroll) continue
            // bật ra lần lượt: trễ 35ms mỗi ô, scale .2 → 1, trượt lên 30dp
            val delay = min(i, 24) * 35L
            var t = ((opened - delay) / 500f).coerceIn(0f, 1f)
            if (!fullMotion) t = 1f
            if (t < 1f) anim = true
            val e = spring.getInterpolation(t)
            var s = .2f + .8f * e
            var ty = dp(30f) * (1 - e)
            val pa = trayPressAt[i]
            if (pa != null) {
                val pt = (now - pa) / 400f
                if (pt < 1f) {
                    anim = true
                    s *= if (panel == Panel.STICKER) {
                        if (pt < .3f) 1f - .2f * (pt / .3f) else .8f + .2f * spring.getInterpolation((pt - .3f) / .7f)
                    } else 1f + .5f * sin(pt * Math.PI).toFloat()
                    if (panel == Panel.EMOJI) ty -= dp(10f) * sin(pt * Math.PI).toFloat()
                } else trayPressAt.remove(i)
            }
            c.save()
            c.translate(0f, ty)
            c.scale(s, s, r.centerX(), r.centerY())
            val a = (alpha * min(1f, t * 2f)).toInt()
            if (panel == Panel.STICKER) {
                val th = stickerThumbs.getOrNull(i)
                val bmp = th?.bitmap
                if (bmp != null) {
                    val side = min(r.width(), r.height()) - dp(4f)
                    val sc = side / max(bmp.width, bmp.height)
                    val bw = bmp.width * sc; val bh = bmp.height * sc
                    val dst = RectF(r.centerX() - bw / 2, r.centerY() - bh / 2, r.centerX() + bw / 2, r.centerY() + bh / 2)
                    emojiPaint.alpha = a
                    c.drawBitmap(bmp, null, dst, emojiPaint)
                } else if (th?.text != null) {
                    drawClipCell(c, th, r, a)   // ô "＋ Thêm sticker"
                }
                th?.badge?.let { drawBadge(c, it, r, a) }
            } else if (panel == Panel.CLIP) {
                drawClipCell(c, clipThumbs.getOrNull(i), r, a)
            } else {
                emojiPaint.textSize = dp(26f); emojiPaint.alpha = a
                c.drawText(emojis.getOrElse(i) { "" }, r.centerX(), r.centerY() - (emojiPaint.descent() + emojiPaint.ascent()) / 2, emojiPaint)
            }
            c.restore()
        }
        if (trayCells.isEmpty() && (panel == Panel.CLIP || panel == Panel.STICKER)) {
            textPaint.textSize = dp(14f); textPaint.color = ink; textPaint.alpha = (alpha * .75f).toInt()
            val msg = if (panel == Panel.CLIP) "Chưa có gì. Sao chép chữ hoặc ảnh rồi mở lại khay này."
            else "Chưa có sticker trong bộ này."
            // tự xuống dòng cho vừa khay (trước đây chữ dài bị tràn ra hai bên)
            val lines = wrap(msg, trayRect.width() - dp(32f), 3)
            var y = trayRect.centerY() + trayScroll - (lines.size - 1) * textPaint.fontSpacing / 2 -
                (textPaint.descent() + textPaint.ascent()) / 2
            for (ln in lines) { c.drawText(ln, trayRect.centerX(), y, textPaint); y += textPaint.fontSpacing }
        }
        c.restore()
        return anim
    }

    private fun drawBadge(c: Canvas, text: String, r: RectF, a: Int) {
        textPaint.textSize = dp(10f)
        val w = textPaint.measureText(text) + dp(8f)
        val b = RectF(r.right - w - dp(2f), r.top + dp(2f), r.right - dp(2f), r.top + dp(16f))
        keyPaint.shader = null; keyPaint.color = 0xCC2A1050.toInt(); keyPaint.alpha = a * 204 / 255
        c.drawRoundRect(b, dp(7f), dp(7f), keyPaint)
        textPaint.color = Color.WHITE; textPaint.alpha = a
        c.drawText(text, b.centerX(), b.centerY() - (textPaint.descent() + textPaint.ascent()) / 2, textPaint)
    }

    private fun drawClipCell(c: Canvas, th: Thumb?, r: RectF, a: Int) {
        keyPaint.shader = null; keyPaint.color = if (clear) black(.34f) else white(if (light) .55f else .14f); keyPaint.alpha = a * Color.alpha(keyPaint.color) / 255
        c.drawRoundRect(r, dp(14f), dp(14f), keyPaint)
        strokePaint.shader = null; strokePaint.strokeWidth = dp(1f); strokePaint.color = white(.25f)
        c.drawRoundRect(r, dp(14f), dp(14f), strokePaint)
        th ?: return
        val bmp = th.bitmap
        if (bmp != null) {
            clip.reset(); clip.addRoundRect(r, dp(14f), dp(14f), Path.Direction.CW)
            c.save(); c.clipPath(clip)
            val sc = max(r.width() / bmp.width, r.height() / bmp.height)
            val bw = bmp.width * sc; val bh = bmp.height * sc
            emojiPaint.alpha = a
            c.drawBitmap(bmp, null, RectF(r.centerX() - bw / 2, r.centerY() - bh / 2, r.centerX() + bw / 2, r.centerY() + bh / 2), emojiPaint)
            c.restore()
        } else if (th.text != null) {
            textPaint.textSize = dp(13f); textPaint.color = ink; textPaint.alpha = a
            textPaint.textAlign = Paint.Align.LEFT
            val pad = dp(10f)
            val lines = wrap(th.text.replace('\n', ' '), r.width() - pad * 2, 2)
            var y = r.top + pad - textPaint.ascent()
            for (ln in lines) { c.drawText(ln, r.left + pad, y, textPaint); y += textPaint.fontSpacing }
            textPaint.textAlign = Paint.Align.CENTER
        }
        th.badge?.let { drawBadge(c, it, r, a) }
    }

    /** Cắt chữ thành tối đa n dòng vừa chiều rộng, dòng cuối thêm "…". */
    private fun wrap(t: String, w: Float, n: Int): List<String> {
        val out = ArrayList<String>()
        var rest = t.trim()
        while (rest.isNotEmpty() && out.size < n) {
            var cnt = textPaint.breakText(rest, true, w, null).coerceAtLeast(1)
            if (out.size == n - 1 && cnt < rest.length) {
                cnt = textPaint.breakText(rest, true, w - textPaint.measureText("…"), null).coerceAtLeast(1)
                out += rest.substring(0, cnt) + "…"; break
            }
            out += rest.substring(0, cnt); rest = rest.substring(cnt).trimStart()
        }
        return out
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        repeatHandler.removeCallbacksAndMessages(null)
    }

    // Kotlin khởi tạo thuộc tính theo thứ tự khai báo: khối init phải nằm SAU mọi thuộc tính
    // (ABC/NUM/SYM, rows...), nếu không buildKeys() gặp null và bàn phím crash khi mở.
    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        buildKeys()
    }
}
