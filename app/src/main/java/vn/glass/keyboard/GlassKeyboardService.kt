package vn.glass.keyboard

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.InsetDrawable
import android.inputmethodservice.InputMethodService
import android.media.AudioManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

/** Dịch vụ bàn phím (IME): nhận phím từ KeyboardPanel, ghép Telex/VNI và gửi chữ vào ô nhập. */
class GlassKeyboardService : InputMethodService(), KeyboardPanel.Actions {

    private lateinit var prefs: Prefs
    private lateinit var words: Suggestions
    private var panel: KeyboardPanel? = null
    private val raw = StringBuilder()
    private var method = VietComposer.Method.TELEX
    private var vietnamese = true
    private var allowLearning = true
    private var vibrator: Vibrator? = null
    private var audio: AudioManager? = null
    private var clipboard: ClipboardManager? = null
    private lateinit var clips: ClipHistory
    private val worker = java.util.concurrent.Executors.newSingleThreadExecutor()
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener {
        if (prefs.clipHistory) clipboard?.let { clips.capture(it) }
        val p = panel
        if (p != null && p.keys.panel == KeysView.Panel.CLIP) showClipTray()
    }
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        words = Suggestions(this)
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        clips = ClipHistory(this)
        clipboard = (getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).also {
            it.addPrimaryClipChangedListener(clipListener)
        }
        vibrator = if (Build.VERSION.SDK_INT >= 31) {
            (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager).defaultVibrator
        } else {
            @Suppress("DEPRECATION") getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }
    }

    override fun onCreateInputView(): View {
        window.window?.setBackgroundDrawable(ColorDrawable(0))
        val p = KeyboardPanel(this, this)
        p.setOnApplyWindowInsetsListener { _, insets ->
            val bottom = if (Build.VERSION.SDK_INT >= 30) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                @Suppress("DEPRECATION") insets.systemWindowInsetBottom
            }
            p.setBottomInset(bottom)
            insets
        }
        panel = p
        return p
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onDestroy() {
        clipboard?.removePrimaryClipChangedListener(clipListener)
        panel?.stopTilt()
        clips.clear()
        RecentShots.clearCache(this)
        worker.shutdownNow()
        super.onDestroy()
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        raw.clear()
        method = if (prefs.vni) VietComposer.Method.VNI else VietComposer.Method.TELEX
        vietnamese = prefs.vietnamese
        val variation = info.inputType and InputType.TYPE_MASK_VARIATION
        val isPassword = variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
            variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD ||
            variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        val noLearning = (info.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING) != 0
        allowLearning = prefs.learnWords && !isPassword && !noLearning
        val p = panel ?: return
        p.keys.passwordField = isPassword
        p.applySettings(prefs)
        p.keys.enterLabel = enterLabel(info)
        p.keys.suggestions = emptyList()
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) p.keys.showKeys(KeysView.Layer.NUM)
        else if (!restarting) p.keys.showKeys(KeysView.Layer.ABC)
        updateAutoShift()
        lastBlurTop = -1; applyWindowBlur()
        if (!restarting) p.slideIn()
        p.startTilt()
        deliverPendingImage()
        offerFreshScreenshot()
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        currentInputConnection?.finishComposingText()
        raw.clear()
        words.save()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        panel?.wallpaper?.animate = prefs.fullMotion
        panel?.startTilt()
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        panel?.wallpaper?.animate = false // dừng nền chuyển động khi ẩn để tiết kiệm pin
        panel?.stopTilt()                 // ngừng đọc cảm biến nghiêng
    }

    override fun onComputeInsets(outInsets: InputMethodService.Insets) {
        super.onComputeInsets(outInsets)
        val p = panel ?: return
        if (!p.isShown || p.height == 0) return
        val loc = IntArray(2)
        p.getLocationInWindow(loc)
        val top = loc[1] + p.topExtra
        outInsets.contentTopInsets = top
        outInsets.visibleTopInsets = top
        outInsets.touchableInsets = InputMethodService.Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(0, top, p.width, loc[1] + p.height)
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int, newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        selStart = newSelStart; selEnd = newSelEnd
        // người dùng đặt con trỏ chỗ khác → bỏ từ đang ghép
        if (raw.isNotEmpty() && (candidatesStart < 0 || newSelStart != newSelEnd || newSelEnd != candidatesEnd)) {
            raw.clear()
            currentInputConnection?.finishComposingText()
            clearSuggestions()
        }
        if (raw.isEmpty()) updateAutoShift()
    }

    // ---------------- di chuyển con trỏ bằng phím cách ----------------

    private var lastSpaceAt = 0L

    // ---------------- vuốt từ ⌫ để xoá theo từ ----------------

    private var delBase = -1                 // vị trí con trỏ lúc bắt đầu vuốt
    private var delText: CharSequence = ""   // chữ phía trước con trỏ lúc bắt đầu vuốt
    private var delCount = 0                 // số ký tự đang chọn để xoá

    override fun onDeleteSwipe(words: Int) {
        val ic = currentInputConnection ?: return
        if (delBase < 0 && delCount == 0 && delText.isEmpty()) {
            if (raw.isNotEmpty()) commitWord()
            clearSuggestions()
            delText = ic.getTextBeforeCursor(500, 0) ?: ""
            delBase = maxOf(selStart, selEnd)
        }
        delCount = TextOps.wordsBackLength(delText, words)
        // tô chọn phần sẽ xoá để thấy trước; vuốt ngược lại thì bỏ chọn
        if (delBase >= 0) ic.setSelection(delBase - delCount, delBase)
    }

    override fun onDeleteSwipeEnd() {
        val ic = currentInputConnection
        if (ic != null && delCount > 0) {
            if (delBase >= 0) ic.commitText("", 1) else ic.deleteSurroundingText(delCount, 0)
        }
        delBase = -1; delText = ""; delCount = 0
        updateAutoShift()
    }

    private var selStart = -1
    private var selEnd = -1

    override fun onCursor(dx: Int, dy: Int) {
        val ic = currentInputConnection ?: return
        if (raw.isNotEmpty()) { commitWord(); }
        clearSuggestions()
        if (dy != 0) {
            val code = if (dy < 0) android.view.KeyEvent.KEYCODE_DPAD_UP else android.view.KeyEvent.KEYCODE_DPAD_DOWN
            repeat(kotlin.math.abs(dy)) { sendDownUpKeyEvents(code) }
        }
        if (dx == 0) return
        val pos = if (dx < 0) minOf(selStart, selEnd) else maxOf(selStart, selEnd)
        if (pos < 0) {
            // không biết vị trí con trỏ (vài app) → gửi phím mũi tên
            val code = if (dx < 0) android.view.KeyEvent.KEYCODE_DPAD_LEFT else android.view.KeyEvent.KEYCODE_DPAD_RIGHT
            repeat(kotlin.math.abs(dx)) { sendDownUpKeyEvents(code) }
            return
        }
        val n = cursorSteps(ic, dx)
        if (n == 0) return
        val np = if (dx < 0) pos - n else pos + n
        ic.setSelection(np, np)
        selStart = np; selEnd = np
    }

    /** Số đơn vị UTF-16 cần dời cho |dx| ký tự, không cắt đôi emoji (cặp surrogate), dừng ở đầu/cuối ô. */
    private fun cursorSteps(ic: android.view.inputmethod.InputConnection, dx: Int): Int {
        val want = kotlin.math.abs(dx)
        val t = (if (dx < 0) ic.getTextBeforeCursor(want * 2 + 2, 0) else ic.getTextAfterCursor(want * 2 + 2, 0))?.toString() ?: return 0
        var units = 0; var chars = 0
        if (dx < 0) {
            var i = t.length
            while (chars < want && i > 0) {
                val step = if (i >= 2 && Character.isLowSurrogate(t[i - 1]) && Character.isHighSurrogate(t[i - 2])) 2 else 1
                i -= step; units += step; chars++
            }
        } else {
            var i = 0
            while (chars < want && i < t.length) {
                val step = if (i + 1 < t.length && Character.isHighSurrogate(t[i]) && Character.isLowSurrogate(t[i + 1])) 2 else 1
                i += step; units += step; chars++
            }
        }
        return units
    }

    // ---------------- gõ chữ ----------------

    private fun word(): String =
        if (vietnamese) VietComposer.compose(raw, method) else raw.toString()

    private fun isWordKey(code: String): Boolean {
        if (code.length != 1) return false
        val ch = code[0]
        if (ch in 'a'..'z' || ch in 'A'..'Z') return true
        return vietnamese && method == VietComposer.Method.VNI && raw.isNotEmpty() && ch in '0'..'9'
    }

    private fun showComposing() {
        val ic = currentInputConnection ?: return
        ic.setComposingText(word(), 1)
        panel?.keys?.suggestions = words.suggest(word())
        updateStickerSuggestions()
    }

    private fun clearSuggestions() {
        panel?.keys?.suggestions = emptyList()
        stickerSuggest = emptyList()
        panel?.keys?.stickerSuggestions = emptyList()
    }

    /** Ô ảnh trên thanh gợi ý: sticker khớp chữ đang gõ, hoặc ảnh chụp màn hình vừa chụp. */
    private sealed class BarPick {
        data class Sticker(val item: StickerStore.Item) : BarPick()
        data class Emoji(val e: String) : BarPick()
        class Shot(val shot: RecentShots.Shot) : BarPick()
    }
    private var stickerSuggest: List<BarPick> = emptyList()

    /** Tìm sticker khớp 1–2 từ cuối trước con trỏ (gồm cả từ đang ghép). */
    private fun updateStickerSuggestions() {
        val keys = panel?.keys ?: return
        if (!prefs.stickerSuggest || !allowLearning) {
            if (stickerSuggest.isNotEmpty()) { stickerSuggest = emptyList(); keys.stickerSuggestions = emptyList() }
            return
        }
        val before = currentInputConnection?.getTextBeforeCursor(48, 0)?.toString() ?: ""
        val toks = before.split(Regex("\\s+")).map { it.trim { ch -> !ch.isLetterOrDigit() } }.filter { it.isNotEmpty() }
        val prev = toks.getOrElse(toks.size - 2) { "" }
        val found = if (toks.isEmpty()) emptyList() else StickerLibrary.search(this, prev, toks.last(), 2)
        val emo = if (toks.isEmpty()) emptyList() else EmojiData.suggest(prev, toks.last(), 4 - found.size)
        val picks = found.map { BarPick.Sticker(it) } + emo.map { BarPick.Emoji(it) }
        if (picks == stickerSuggest) return
        stickerSuggest = picks
        keys.stickerSuggestions = found.map { thumbOf(it) } + emo.map { KeysView.Thumb(null, it) }
    }

    private fun thumbOf(item: StickerStore.Item): KeysView.Thumb = when (item) {
        is StickerStore.Item.Builtin -> KeysView.Thumb(Stickers.bitmap(item.index), null, "GIF")
        is StickerStore.Item.Mine -> KeysView.Thumb(null, null,
            if (item.file.extension.equals("gif", true)) "GIF" else null) { StickerStore.thumb(item.file, 160) }
    }

    override fun onStickerSuggestion(index: Int, from: android.graphics.RectF) {
        when (val pick = stickerSuggest.getOrNull(index) ?: return) {
            is BarPick.Shot -> { clearSuggestions(); sendShot(pick.shot) }
            is BarPick.Emoji -> {
                // giữ chữ vừa gõ, thêm emoji phía sau: "yêu ❤️"
                if (raw.isNotEmpty()) commitWord(" ")
                clearSuggestions()
                currentInputConnection?.commitText(pick.e, 1)
                EmojiData.recordUse(this, pick.e)
            }
            is BarPick.Sticker -> {
                // bỏ từ vừa gõ (đã có sticker thay lời) — chỉ khi từ đó còn đang ghép
                if (raw.isNotEmpty()) { raw.clear(); currentInputConnection?.setComposingText("", 1); currentInputConnection?.finishComposingText() }
                clearSuggestions()
                sendSticker(pick.item)
            }
        }
    }

    /** Chốt từ đang ghép (kèm ký tự theo sau nếu có). */
    private fun commitWord(suffix: String = "") {
        val ic = currentInputConnection ?: return
        val w = word()
        raw.clear()
        if (w.isNotEmpty() || suffix.isNotEmpty()) ic.commitText(w + suffix, 1)
        if (w.isNotEmpty() && allowLearning && vietnamese) words.learn(w)
        clearSuggestions()
        if (w.isNotEmpty()) updateStickerSuggestions()   // vẫn gợi ý sticker sau khi bấm cách, vd. "cảm ơn "
    }

    override fun onKey(code: String) {
        val ic = currentInputConnection ?: return
        when (code) {
            "DEL" -> {
                if (raw.isNotEmpty()) {
                    raw.deleteCharAt(raw.length - 1)
                    if (raw.isEmpty()) { ic.setComposingText("", 1); ic.finishComposingText(); clearSuggestions() }
                    else showComposing()
                } else {
                    val sel = ic.getSelectedText(0)
                    if (!sel.isNullOrEmpty()) ic.commitText("", 1)
                    else {
                        // tiếng Việt: chữ có dấu thanh thì xoá dấu trước ("cử" → "cư" → "c"), như gõ ngược lại
                        val prev = ic.getTextBeforeCursor(1, 0)
                        val bare = if (vietnamese && prev?.length == 1) VietComposer.removeTone(prev[0]) else null
                        if (bare != null) {
                            ic.beginBatchEdit()
                            ic.deleteSurroundingText(1, 0)
                            ic.commitText(bare.toString(), 1)
                            ic.endBatchEdit()
                        } else sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DEL)
                    }
                }
            }
            "SPACE" -> {
                val now = android.os.SystemClock.uptimeMillis()
                if (raw.isEmpty() && prefs.doubleSpacePeriod && now - lastSpaceAt < 700 &&
                    TextOps.doubleSpaceToPeriod(ic.getTextBeforeCursor(2, 0))) {
                    ic.deleteSurroundingText(1, 0)
                    ic.commitText(". ", 1)
                    clearSuggestions()
                    lastSpaceAt = 0
                } else {
                    commitWord(" ")
                    lastSpaceAt = now
                }
            }
            "ENTER" -> { commitWord(); performEnter() }
            else -> {
                if (isWordKey(code)) { raw.append(code); showComposing() } else commitWord(code)
                panel?.keys?.consumeShift()
            }
        }
        if (raw.isEmpty()) updateAutoShift()
    }

    private fun performEnter() {
        val info = currentInputEditorInfo ?: return
        val ic = currentInputConnection ?: return
        val action = info.imeOptions and EditorInfo.IME_MASK_ACTION
        val noAction = (info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (noAction || action == EditorInfo.IME_ACTION_NONE || action == EditorInfo.IME_ACTION_UNSPECIFIED) {
            ic.commitText("\n", 1)
        } else {
            ic.performEditorAction(action)
        }
    }

    private fun enterLabel(info: EditorInfo): String {
        if ((info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return "↵"
        return when (info.imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_GO -> "Đi"
            EditorInfo.IME_ACTION_SEARCH -> "Tìm"
            EditorInfo.IME_ACTION_SEND -> "Gửi"
            EditorInfo.IME_ACTION_NEXT -> "Tiếp"
            EditorInfo.IME_ACTION_DONE -> "Xong"
            EditorInfo.IME_ACTION_PREVIOUS -> "Trước"
            else -> "↵"
        }
    }

    /** Tự viết hoa đầu câu nếu ô nhập yêu cầu. */
    private fun updateAutoShift() {
        val p = panel ?: return
        if (p.keys.caps || p.keys.layer != KeysView.Layer.ABC) return
        val info = currentInputEditorInfo ?: return
        val ic = currentInputConnection ?: return
        val want = info.inputType != InputType.TYPE_NULL && ic.getCursorCapsMode(info.inputType) != 0
        p.keys.setShift(want)
    }

    override fun onSuggestion(word: String) {
        val ic = currentInputConnection ?: return
        raw.clear()
        ic.commitText("$word ", 1)
        if (allowLearning) words.learn(word)
        clearSuggestions()
    }

    override fun onEmoji(emoji: String) {
        commitWord()
        currentInputConnection?.commitText(emoji, 1)
        EmojiData.recordUse(this, emoji)
    }

    private var emojiGroups: List<EmojiData.Group> = emptyList()
    private var lastEmojiGroup: String? = null

    override fun onEmojiTab(index: Int) {
        val g = emojiGroups.getOrNull(index) ?: return
        lastEmojiGroup = g.name
        panel?.keys?.emojiTab = index
        panel?.keys?.emojis = g.items
    }

    override fun onToggleLanguage() {
        commitWord()
        vietnamese = !vietnamese
        prefs.vietnamese = vietnamese
        panel?.keys?.vietnamese = vietnamese
        clearSuggestions()
    }

    // ---------------- sticker, ảnh, bộ nhớ tạm ----------------

    private var stickerItems: List<StickerStore.Item> = emptyList()
    private var stickerPacks: List<StickerLibrary.Pack> = emptyList()
    private var lastPackName: String? = null

    private fun loadStickerTab(i: Int) {
        val p = panel ?: return
        val pack = stickerPacks.getOrNull(i) ?: return
        lastPackName = pack.name
        stickerItems = pack.items
        p.keys.stickerTab = i
        p.keys.stickerThumbs = stickerItems.map { thumbOf(it) } +
            KeysView.Thumb(null, "＋ Thêm sticker / ZIP")   // ô cuối: mở app để nhập sticker
    }

    override fun onStickerTab(index: Int) = loadStickerTab(index)

    private fun sendSticker(item: StickerStore.Item) {
        commitWord()
        clearSuggestions()
        when (item) {
            is StickerStore.Item.Builtin -> {
                val label = "Sticker ${Stickers.ALL[item.index].label}"
                if (accepts("image/gif")) sendImage(StickerStore.builtinGif(this, item.index), "image/gif", label)
                else sendImage(Stickers.pngFile(this, item.index), "image/png", label)
            }
            is StickerStore.Item.Mine -> sendImage(item.file, StickerStore.mimeOf(item.file), "Sticker")
        }
        StickerLibrary.recordUse(this, item)
    }

    override fun onPanelOpened(panel: KeysView.Panel) {
        val p = this.panel ?: return
        when (panel) {
            KeysView.Panel.STICKER -> {
                stickerPacks = StickerLibrary.packs(this)
                // mở lại đúng bộ lần trước (nếu còn), không thì bộ đầu tiên (Gần đây nếu có)
                val tab = stickerPacks.indexOfFirst { it.name == lastPackName }.coerceAtLeast(0)
                p.keys.stickerTab = tab
                p.keys.stickerTabs = stickerPacks.map { it.name }
                loadStickerTab(tab)
                // chuẩn bị sẵn GIF của sticker tự vẽ (mã hoá mất chút thời gian)
                worker.execute { Stickers.ALL.indices.forEach { runCatching { StickerStore.builtinGif(this, it) } } }
            }
            KeysView.Panel.EMOJI -> {
                emojiGroups = EmojiData.tabs(this)
                // mở lại nhóm lần trước; lần đầu: Gần đây nếu có, không thì Mặt cười
                val tab = emojiGroups.indexOfFirst { it.name == lastEmojiGroup }.coerceAtLeast(0)
                p.keys.emojiTab = tab
                p.keys.emojiTabs = emojiGroups.map { it.name }
                onEmojiTab(tab)
            }
            KeysView.Panel.CLIP -> {
                if (prefs.clipHistory) clipboard?.let { clips.capture(it) }
                showClipTray()
                // ảnh chụp màn hình đọc ở luồng nền rồi hiện thêm
                if (prefs.screenshots && RecentShots.hasAccess(this)) worker.execute {
                    val found = RecentShots.latest(this)
                    // chép + thu nhỏ trước ở luồng nền để khay không bị giật khi vẽ
                    found.forEach { sh -> RecentShots.copy(this, sh)?.let { StickerStore.thumb(it, 200) } }
                    main.post { shots = found; if (this.panel?.keys?.panel == KeysView.Panel.CLIP) showClipTray() }
                }
            }
            else -> {}
        }
    }

    override fun onSticker(index: Int) {
        if (index == stickerItems.size) { openStickerImport(); return }
        sendSticker(stickerItems.getOrNull(index) ?: return)
    }

    // ---------------- khay 📋: chọn ảnh, ảnh chụp màn hình, bộ nhớ tạm ----------------

    private sealed class ClipCell {
        object Pick : ClipCell()
        object EnableShots : ClipCell()
        class Shot(val shot: RecentShots.Shot) : ClipCell()
        class Entry(val index: Int) : ClipCell()
    }
    private var clipCells: List<ClipCell> = emptyList()
    private var shots: List<RecentShots.Shot> = emptyList()

    private fun showClipTray() {
        val p = panel ?: return
        if (!prefs.screenshots || !RecentShots.hasAccess(this)) shots = emptyList()
        val cells = ArrayList<ClipCell>()
        cells += ClipCell.Pick
        if (prefs.screenshots && !RecentShots.hasAccess(this)) cells += ClipCell.EnableShots
        shots.forEach { cells += ClipCell.Shot(it) }
        clips.entries.indices.forEach { cells += ClipCell.Entry(it) }
        clipCells = cells
        val entryThumbs = clips.thumbs()
        p.keys.clipThumbs = cells.map { c ->
            when (c) {
                ClipCell.Pick -> KeysView.Thumb(null, "🖼  Chọn ảnh trong máy…")
                ClipCell.EnableShots -> KeysView.Thumb(null, "📷  Hiện ảnh chụp màn hình: chạm để cho phép")
                is ClipCell.Shot -> KeysView.Thumb(null, null, if (c.shot.ageSec < 120) "Mới chụp" else "Ảnh chụp") {
                    RecentShots.copy(this, c.shot)?.let { StickerStore.thumb(it, 200) }
                }
                is ClipCell.Entry -> entryThumbs[c.index]
            }
        }
    }

    override fun onClip(index: Int) {
        when (val c = clipCells.getOrNull(index) ?: return) {
            ClipCell.Pick -> pickImage()
            ClipCell.EnableShots -> openSettings("shots")
            is ClipCell.Shot -> sendShot(c.shot)
            is ClipCell.Entry -> {
                val e = clips.entries.getOrNull(c.index) ?: return
                commitWord()
                if (e.file != null) sendImage(e.file, e.mime ?: "image/png", "Ảnh")
                else if (e.text != null) currentInputConnection?.commitText(e.text, 1)
            }
        }
    }

    private var sentShotId = -1L

    private fun sendShot(s: RecentShots.Shot) {
        commitWord()
        val f = RecentShots.copy(this, s) ?: run { toast("Không đọc được ảnh này"); return }
        sentShotId = s.id
        sendImage(f, RecentShots.mimeOf(f), "Ảnh chụp màn hình")
    }

    /** Mở trình chọn ảnh của hệ thống; ảnh chọn xong được dán khi quay lại ô chat. */
    private fun pickImage() {
        commitWord()
        startActivity(Intent(this, PickImageActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION))
    }

    private fun deliverPendingImage() {
        val p = takePending() ?: return
        // đợi ô chat nhận lại tiêu điểm rồi mới gửi
        main.postDelayed({ if (p.first.exists()) sendImage(p.first, p.second, "Ảnh") }, 350)
    }

    /** Vừa chụp màn hình (≤ 2 phút) → hiện ảnh đó trên thanh gợi ý để dán bằng một chạm. */
    private fun offerFreshScreenshot() {
        if (!prefs.screenshots || !RecentShots.hasAccess(this)) return
        worker.execute {
            val s = RecentShots.latest(this, 1, 120).firstOrNull() ?: return@execute
            if (s.id == sentShotId) return@execute
            val f = RecentShots.copy(this, s) ?: return@execute
            val bmp = StickerStore.thumb(f, 200) ?: return@execute
            main.post {
                val keys = panel?.keys ?: return@post
                if (raw.isNotEmpty() || stickerSuggest.isNotEmpty()) return@post
                stickerSuggest = listOf(BarPick.Shot(s))
                keys.stickerSuggestions = listOf(KeysView.Thumb(bmp, null, "Mới"))
            }
        }
    }

    override fun onTrayLongPress(panel: KeysView.Panel, index: Int) {
        when (panel) {
            KeysView.Panel.CLIP -> {
                val c = clipCells.getOrNull(index)
                val file = when (c) {
                    is ClipCell.Shot -> RecentShots.copy(this, c.shot)
                    is ClipCell.Entry -> clips.entries.getOrNull(c.index)?.file
                    else -> return
                }
                if (file != null) {
                    val f = StickerStore.importFile(this, file)
                    if (f != null) StickerLibrary.register(this, listOf(f), StickerLibrary.MINE)
                    toast(if (f != null) "Đã lưu ảnh vào Sticker của tôi" else "Không lưu được ảnh này")
                } else if (c is ClipCell.Entry) {
                    clips.remove(c.index)
                    showClipTray()
                    toast("Đã xoá khỏi bộ nhớ tạm")
                }
            }
            KeysView.Panel.STICKER -> toast("Thêm hoặc xoá sticker trong app Bàn phím kính lỏng")
            else -> {}
        }
    }

    private fun openStickerImport() = openSettings("zip")

    /** Mở app cài đặt: "zip" = nhập sticker ZIP, "shots" = xin quyền đọc ảnh chụp màn hình. */
    private fun openSettings(what: String) {
        requestHideSelf(0)
        startActivity(Intent(this, SettingsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra(SettingsActivity.EXTRA_IMPORT, what))
    }

    private fun accepts(mime: String): Boolean {
        val info = currentInputEditorInfo ?: return false
        return EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes(mime, it) }
    }

    /**
     * Gửi ảnh thẳng vào ô chat bằng Commit Content API. App không nhận kiểu ảnh này nhưng nhận PNG
     * thì đổi sang PNG (GIF lấy khung đầu); không nhận ảnh nào thì chép vào bộ nhớ tạm và báo Toast.
     */
    private fun sendImage(file: File, mime: String, label: String) {
        val info = currentInputEditorInfo
        val ic = currentInputConnection
        var f = file; var m = mime
        if (info != null && ic != null) {
            if (!accepts(m) && accepts("image/png")) {
                toPng(file)?.let { f = it; m = "image/png" }
            }
            if (accepts(m)) {
                val uri = FileProvider.getUriForFile(this, "$packageName.stickers", f)
                val content = InputContentInfoCompat(uri, ClipDescription(label, arrayOf(m)), null)
                var flags = 0
                if (Build.VERSION.SDK_INT >= 25) flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                else grantUriPermission(info.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (InputConnectionCompat.commitContent(ic, info, content, flags, null)) return
            }
        }
        // App không nhận ảnh từ bàn phím → chép ảnh vào bộ nhớ tạm
        val uri = FileProvider.getUriForFile(this, "$packageName.stickers", file)
        clipboard?.setPrimaryClip(ClipData.newUri(contentResolver, label, uri))
        Toast.makeText(this, getString(R.string.sticker_copied), Toast.LENGTH_SHORT).show()
    }

    private fun toPng(src: File): File? = runCatching {
        val b = android.graphics.BitmapFactory.decodeFile(src.path) ?: return null
        val dir = File(cacheDir, "clip").apply { mkdirs() }
        val out = File(dir, "conv_${src.nameWithoutExtension}.png")
        java.io.FileOutputStream(out).use { b.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        out
    }.getOrNull()

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    // ---------------- phản hồi ----------------

    override fun onFeedback(view: View) {
        if (prefs.vibrate) {
            val v = vibrator
            if (v != null && v.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= 29) v.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
                else v.vibrate(VibrationEffect.createOneShot(12, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                view.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP)
            }
        }
        if (prefs.sound) {
            // tiếng riêng cho xoá / cách / Enter như bàn phím hệ thống
            val fx = when ((view as? KeysView)?.pressedCode) {
                "DEL" -> AudioManager.FX_KEYPRESS_DELETE
                "SPACE" -> AudioManager.FX_KEYPRESS_SPACEBAR
                "ENTER" -> AudioManager.FX_KEYPRESS_RETURN
                else -> AudioManager.FX_KEYPRESS_STANDARD
            }
            audio?.playSoundEffect(fx, Prefs.SOUND_LEVELS[prefs.soundLevel.coerceIn(0, Prefs.SOUND_LEVELS.size - 1)])
        }
    }

    /** Thử làm mờ app phía sau (cross-window blur, API 31+). Máy không hỗ trợ thì bỏ qua. */
    private var blurLayoutHooked = false
    private var lastBlurTop = -1

    /**
     * Làm mờ app phía sau (cross-window blur, API 31+), chỉ khi người dùng bật công tắc thử nghiệm.
     * v0.8.6–v0.8.7 tự bật cho chế độ Trong suốt và gọi lại liên tục khi bàn phím chưa đo xong → có máy
     * mờ cả màn hình và không hiện bàn phím. Giờ: chưa đo xong thì tắt mờ, chờ lần bố cục kế tiếp.
     */
    private fun applyWindowBlur() {
        if (Build.VERSION.SDK_INT < 31) return
        val w = window.window ?: return
        val p = panel ?: return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val mode = Prefs.MODES[prefs.glassMode.coerceIn(0, 2)]
        if (!blurLayoutHooked) {
            blurLayoutHooked = true
            p.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
                val l = IntArray(2); v.getLocationInWindow(l)
                if (v.height > 0 && l[1] + (v as KeyboardPanel).topExtra != lastBlurTop) v.post { applyWindowBlur() }
            }
        }
        val loc = IntArray(2); p.getLocationInWindow(loc)
        val on = prefs.blurBehind && wm.isCrossWindowBlurEnabled && p.height > 0 && p.isShown
        p.wallpaper.frostedBehind = on
        if (on) {
            val r = 28 * resources.displayMetrics.density
            val shape = GradientDrawable().apply {
                setColor(0x01000000)
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            // cửa sổ bàn phím cao hơn phần nhìn thấy: tính vùng mờ từ đúng vị trí bàn phím
            val blurTop = loc[1] + p.topExtra
            if (blurTop == lastBlurTop) return
            lastBlurTop = blurTop
            w.setBackgroundDrawable(InsetDrawable(shape, 0, blurTop, 0, 0))
            w.setBackgroundBlurRadius((mode.blurDp * 2 * resources.displayMetrics.density).toInt())
        } else {
            if (lastBlurTop == -2) return
            lastBlurTop = -2
            w.setBackgroundBlurRadius(0)
            w.setBackgroundDrawable(ColorDrawable(0))
        }
    }

    companion object {
        @Volatile private var pending: Triple<File, String, Long>? = null

        /** Ảnh chọn từ PickImageActivity, chờ dán khi ô chat nhận lại bàn phím (hết hạn sau 2 phút). */
        fun pendingImage(f: File, mime: String) { pending = Triple(f, mime, System.currentTimeMillis()) }

        private fun takePending(): Pair<File, String>? {
            val p = pending ?: return null
            pending = null
            return if (System.currentTimeMillis() - p.third < 120_000) p.first to p.second else null
        }
    }
}
