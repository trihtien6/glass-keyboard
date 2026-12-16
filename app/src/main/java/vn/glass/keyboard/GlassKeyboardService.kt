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

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        words = Suggestions(this)
        audio = getSystemService(Context.AUDIO_SERVICE) as AudioManager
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
        p.applySettings(prefs)
        p.keys.enterLabel = enterLabel(info)
        p.keys.suggestions = emptyList()
        val cls = info.inputType and InputType.TYPE_MASK_CLASS
        if (cls == InputType.TYPE_CLASS_NUMBER || cls == InputType.TYPE_CLASS_PHONE) p.keys.showKeys(KeysView.Layer.NUM)
        else if (!restarting) p.keys.showKeys(KeysView.Layer.ABC)
        updateAutoShift()
        applyWindowBlur()
        if (!restarting) p.slideIn()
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
    }

    override fun onWindowHidden() {
        super.onWindowHidden()
        panel?.wallpaper?.animate = false // dừng nền chuyển động khi ẩn để tiết kiệm pin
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
        // người dùng đặt con trỏ chỗ khác → bỏ từ đang ghép
        if (raw.isNotEmpty() && (candidatesStart < 0 || newSelStart != newSelEnd || newSelEnd != candidatesEnd)) {
            raw.clear()
            currentInputConnection?.finishComposingText()
            panel?.keys?.suggestions = emptyList()
        }
        if (raw.isEmpty()) updateAutoShift()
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
    }

    /** Chốt từ đang ghép (kèm ký tự theo sau nếu có). */
    private fun commitWord(suffix: String = "") {
        val ic = currentInputConnection ?: return
        val w = word()
        raw.clear()
        if (w.isNotEmpty() || suffix.isNotEmpty()) ic.commitText(w + suffix, 1)
        if (w.isNotEmpty() && allowLearning && vietnamese) words.learn(w)
        panel?.keys?.suggestions = emptyList()
    }

    override fun onKey(code: String) {
        val ic = currentInputConnection ?: return
        when (code) {
            "DEL" -> {
                if (raw.isNotEmpty()) {
                    raw.deleteCharAt(raw.length - 1)
                    if (raw.isEmpty()) { ic.setComposingText("", 1); ic.finishComposingText(); panel?.keys?.suggestions = emptyList() }
                    else showComposing()
                } else {
                    val sel = ic.getSelectedText(0)
                    if (!sel.isNullOrEmpty()) ic.commitText("", 1)
                    else sendDownUpKeyEvents(android.view.KeyEvent.KEYCODE_DEL)
                }
            }
            "SPACE" -> commitWord(" ")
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
        panel?.keys?.suggestions = emptyList()
    }

    override fun onEmoji(emoji: String) {
        commitWord()
        currentInputConnection?.commitText(emoji, 1)
    }

    override fun onToggleLanguage() {
        commitWord()
        vietnamese = !vietnamese
        prefs.vietnamese = vietnamese
        panel?.keys?.vietnamese = vietnamese
        panel?.keys?.suggestions = emptyList()
    }

    // ---------------- sticker ----------------

    override fun onSticker(index: Int) {
        commitWord()
        val info = currentInputEditorInfo
        val ic = currentInputConnection
        val file = Stickers.pngFile(this, index)
        val uri = FileProvider.getUriForFile(this, "$packageName.stickers", file)
        if (info != null && ic != null) {
            val accepts = EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes("image/png", it) }
            if (accepts) {
                val content = InputContentInfoCompat(
                    uri, ClipDescription("Sticker ${Stickers.ALL[index].label}", arrayOf("image/png")), null,
                )
                var flags = 0
                if (Build.VERSION.SDK_INT >= 25) flags = flags or InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
                else grantUriPermission(info.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (InputConnectionCompat.commitContent(ic, info, content, flags, null)) return
            }
        }
        // App không nhận ảnh từ bàn phím → chép ảnh vào bộ nhớ tạm
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newUri(contentResolver, "Sticker", uri))
        Toast.makeText(this, getString(R.string.sticker_copied), Toast.LENGTH_SHORT).show()
    }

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
        if (prefs.sound) audio?.playSoundEffect(AudioManager.FX_KEYPRESS_STANDARD, -1f)
    }

    /** Thử làm mờ app phía sau (cross-window blur, API 31+). Máy không hỗ trợ thì bỏ qua. */
    private fun applyWindowBlur() {
        if (Build.VERSION.SDK_INT < 31) return
        val w = window.window ?: return
        val p = panel ?: return
        val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val mode = Prefs.MODES[prefs.glassMode.coerceIn(0, 2)]
        if (prefs.blurBehind && wm.isCrossWindowBlurEnabled) {
            val r = 28 * resources.displayMetrics.density
            val shape = GradientDrawable().apply {
                setColor(0x01000000)
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
            w.setBackgroundDrawable(InsetDrawable(shape, 0, p.topExtra, 0, 0))
            w.setBackgroundBlurRadius((mode.blurDp * 2 * resources.displayMetrics.density).toInt())
        } else {
            w.setBackgroundBlurRadius(0)
            w.setBackgroundDrawable(ColorDrawable(0))
        }
    }
}
