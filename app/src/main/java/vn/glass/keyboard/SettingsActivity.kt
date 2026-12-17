package vn.glass.keyboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.inputmethod.InputMethodManager
import android.app.AlertDialog
import android.widget.Button
import android.widget.HorizontalScrollView
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.io.File
import java.io.FileOutputStream

/** Màn hình cài đặt: hướng dẫn bật bàn phím, chọn mức kính, hình nền, âm thanh, rung, kiểu gõ, ô gõ thử. */
class SettingsActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var status: TextView
    private lateinit var modeRow: ViewGroup
    private lateinit var methodRow: ViewGroup
    private lateinit var wallRow: ViewGroup
    private lateinit var themeRow: ViewGroup
    private lateinit var stickerInfo: TextView
    private var stickerCard: LinearLayout? = null
    private var packList: LinearLayout? = null
    private var shotSwitch: Switch? = null
    private var shotInfo: TextView? = null
    private var scrollView: ScrollView? = null
    private val d by lazy { resources.displayMetrics.density }
    private fun dp(v: Int) = (v * d).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(32))
        }
        val scroll = ScrollView(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF2B0F5E.toInt(), 0xFF120A2E.toInt(), 0xFF3A0F2A.toInt()),
            )
            isFillViewport = true
            addView(col)
        }
        // Android 15+ vẽ tràn viền: chừa chỗ cho thanh trạng thái / điều hướng / bàn phím
        scroll.setOnApplyWindowInsetsListener { v, ins ->
            if (Build.VERSION.SDK_INT >= 30) {
                val b = ins.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(b.left, b.top, b.right, b.bottom)
            } else {
                @Suppress("DEPRECATION")
                v.setPadding(ins.systemWindowInsetLeft, ins.systemWindowInsetTop, ins.systemWindowInsetRight, ins.systemWindowInsetBottom)
            }
            ins
        }
        setContentView(scroll)

        col.addView(text("Bàn phím kính lỏng", 30, bold = true).apply { setPadding(0, dp(8), 0, dp(4)) })
        col.addView(text("Gõ tiếng Việt Telex/VNI, sticker và emoji, hiệu ứng kính lỏng.", 15, alpha = .75f))

        // --- Bật bàn phím ---
        val setup = card(col, "1. Bật bàn phím")
        status = text("", 14, alpha = .8f)
        setup.addView(status)
        setup.addView(text("Mở Cài đặt › Bàn phím (Phương thức nhập), bật \"Bàn phím kính lỏng\". Android sẽ cảnh báo bàn phím có thể ghi lại chữ gõ — app này không xin quyền Internet và không gửi dữ liệu đi đâu.", 14, alpha = .7f))
        setup.addView(pill("Mở cài đặt bàn phím", true) { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) })
        setup.addView(text("2. Chọn bàn phím đang dùng", 15, bold = true).apply { setPadding(0, dp(12), 0, 0) })
        setup.addView(pill("Chọn bàn phím", false) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })

        // --- Gõ thử ---
        val tryCard = card(col, "Gõ thử")
        tryCard.addView(text("Ví dụ: xin chaof → xin chào, tooi ddi hocj → tôi đi học", 14, alpha = .7f))
        tryCard.addView(EditText(this).apply {
            hint = "Nhắn tin…"
            setHintTextColor(0x88FFFFFF.toInt()); setTextColor(Color.WHITE)
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
            minHeight = dp(52)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            background = roundRect(0x24FFFFFF, 0x4DFFFFFF, 22)
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(10) }
        })

        // --- Mức kính ---
        val glass = card(col, "Mức kính")
        glass.addView(text("Thật: mờ ít, khúc xạ mạnh. Tự nhiên: cân bằng. Mềm: mờ nhiều, dịu mắt. Khúc xạ AGSL cần Android 13+.", 14, alpha = .7f))
        modeRow = row(); glass.addView(modeRow)

        // --- Hình nền ---
        val themes = card(col, "Theme")
        themes.addView(text("Màu nền và chữ của bàn phím. Theme \"Sáng\" dùng chữ tối.", 14, alpha = .7f))
        themeRow = row()
        themes.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(themeRow)
        })

        val stickers = card(col, "Sticker của tôi")
        stickerCard = stickers
        scrollView = scroll
        stickers.addView(text("Thêm ảnh PNG / GIF / WebP từ máy, hoặc cả bộ sticker trong một file .zip. " +
            "Trong bàn phím: khay Sticker để gửi; khay Bộ nhớ (📋) chứa chữ và ảnh bạn vừa sao chép — chạm để dán thẳng vào chat, " +
            "nhấn giữ ảnh để lưu thành sticker.", 14, alpha = .7f))
        stickerInfo = text("", 14, alpha = .85f)
        stickers.addView(stickerInfo)
        val sRow = row()
        sRow.addView(pill("Thêm ảnh…", true) {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }, REQ_STICKERS)
        })
        sRow.addView(pill("Nhập file ZIP…", false) { pickZip() })
        stickers.addView(HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false; addView(sRow) })
        stickers.addView(text("Các bộ sticker (mỗi file ZIP là một bộ, hiện thành một tab trong khay):", 14, alpha = .7f))
        packList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        stickers.addView(packList)
        stickers.addView(switch("Gợi ý sticker khi gõ (vd. gõ \"cảm ơn\", \"haha\", \"đói\")", prefs.stickerSuggest) { prefs.stickerSuggest = it })
        stickers.addView(text("Từ khoá lấy từ tên ảnh và file .json trong ZIP (nếu có). Ví dụ ảnh tên cry.png sẽ hiện khi gõ \"khóc\" hoặc \"huhu\".", 13, alpha = .6f))
        shotSwitch = switch("Hiện ảnh chụp màn hình mới trong khay 📋 để dán ngay", prefs.screenshots) { on ->
            prefs.screenshots = on
            if (on && !RecentShots.hasFullAccess(this)) askPhotos()
            refresh()
        }
        stickers.addView(shotSwitch)
        shotInfo = text("", 13, alpha = .6f)
        stickers.addView(shotInfo)
        stickers.addView(pill("Xoá tất cả sticker của tôi", false) {
            AlertDialog.Builder(this)
                .setTitle("Xoá tất cả sticker của tôi?")
                .setMessage("Các sticker bạn đã thêm sẽ bị xoá khỏi bàn phím. ${Stickers.ALL.size} sticker có sẵn vẫn còn.")
                .setNegativeButton("Huỷ", null)
                .setPositiveButton("Xoá") { _, _ -> StickerStore.deleteAllMine(this); refresh() }
                .show()
        })

        val wall = card(col, "Hình nền bàn phím")
        wallRow = row(); wall.addView(wallRow)

        // --- Kiểu gõ ---
        val typing = card(col, "Kiểu gõ")
        methodRow = row(); typing.addView(methodRow)
        typing.addView(text("Telex: aa→â aw→ă ee→ê oo→ô ow→ơ uw/w→ư dd→đ; dấu s f r x j, z xoá dấu.\nVNI: 1 sắc 2 huyền 3 hỏi 4 ngã 5 nặng, 6 mũ, 7 móc, 8 trăng, 9 đ, 0 xoá dấu.", 13, alpha = .7f))

        // --- Phím (giống Gboard) ---
        val keysCard = card(col, "Phím")
        keysCard.addView(switch("Hàng số — luôn hiện 1…0 phía trên hàng chữ", prefs.numberRow) { prefs.numberRow = it })
        keysCard.addView(switch("Hàng số cho mật khẩu — tự hiện khi nhập mật khẩu", prefs.numberRowPassword) { prefs.numberRowPassword = it })
        keysCard.addView(switch("Phím biểu tượng cảm xúc ☺ cạnh phím 123", prefs.emojiKey) { prefs.emojiKey = it })
        keysCard.addView(switch("Phím dấu phẩy", prefs.commaKey) { prefs.commaKey = it })
        keysCard.addView(switch("Phím dấu chấm", prefs.periodKey) { prefs.periodKey = it })

        // --- Tuỳ chọn ---
        val opts = card(col, "Âm thanh, rung, hiệu ứng")
        opts.addView(switch("Âm thanh khi gõ", prefs.sound) { prefs.sound = it })
        val soundRow = row()
        fun fillSound() {
            soundRow.removeAllViews()
            soundRow.addView(text("Âm lượng:", 14, alpha = .7f))
            Prefs.SOUND_LEVEL_NAMES.forEachIndexed { i, n -> soundRow.addView(pill(n, prefs.soundLevel == i) { prefs.soundLevel = i; fillSound() }) }
        }
        fillSound(); opts.addView(soundRow)
        opts.addView(switch("Rung phản hồi", prefs.vibrate) { prefs.vibrate = it })
        val hRow = row()
        fun fillHeight() {
            hRow.removeAllViews()
            hRow.addView(text("Chiều cao phím:", 14, alpha = .7f))
            Prefs.KEY_HEIGHT_NAMES.forEachIndexed { i, n -> hRow.addView(pill(n, prefs.keyHeight == i) { prefs.keyHeight = i; fillHeight() }) }
        }
        fillHeight(); opts.addView(hRow)
        opts.addView(switch("Tia sáng khi gõ", prefs.sparks) { prefs.sparks = it })
        opts.addView(switch("Vệt sáng chạy theo độ nghiêng máy", prefs.tiltShine) { prefs.tiltShine = it })
        opts.addView(switch("Chuyển động đầy đủ (tắt để tiết kiệm pin)", prefs.fullMotion) { prefs.fullMotion = it })
        opts.addView(switch("Làm mờ app phía sau (thử nghiệm, Android 12+)", prefs.blurBehind) { prefs.blurBehind = it })
        opts.addView(switch("Học từ mới để gợi ý (chỉ lưu trong máy)", prefs.learnWords) { prefs.learnWords = it })
        opts.addView(switch("Gõ hai dấu cách thành dấu chấm", prefs.doubleSpacePeriod) { prefs.doubleSpacePeriod = it })
        opts.addView(text("Mẹo: giữ q…p để gõ số 1…0 · giữ phím cách rồi kéo để dời con trỏ · vuốt trái từ ⌫ để xoá theo từ (vuốt ngược lại để huỷ).", 13, alpha = .6f))
        opts.addView(switch("Lưu lịch sử bộ nhớ tạm (chỉ khi bàn phím đang chạy, không lưu mật khẩu)", prefs.clipHistory) { prefs.clipHistory = it })
        opts.addView(pill("Xoá các từ đã học", false) {
            Suggestions.clearLearned(this); toast("Đã xoá từ đã học")
        })

        val about = card(col, "Giới thiệu")
        about.addView(text("Mã nguồn tự viết (giấy phép MIT). Tham khảo ý tưởng từ HeliBoard (GPL-3.0), QWEA0/Liquid-Glass-Android và Kyant0/AndroidLiquidGlass (Apache-2.0) — không chép mã. Sticker là nhân vật tự vẽ. Không có quyền Internet, không thu thập dữ liệu gõ. Quyền Ảnh (tuỳ chọn) chỉ để hiện ảnh chụp màn hình trong khay 📋.", 13, alpha = .65f))

        refresh()
        handleImportIntent(intent)
    }

    override fun onResume() { super.onResume(); refresh() }
    override fun onWindowFocusChanged(hasFocus: Boolean) { super.onWindowFocusChanged(hasFocus); if (hasFocus) refresh() }

    private fun refresh() {
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        val selected = current.startsWith("$packageName/")
        status.text = when {
            selected -> "✓ Đã bật và đang dùng"
            enabled -> "✓ Đã bật — hãy bấm \"Chọn bàn phím\""
            else -> "Chưa bật"
        }
        modeRow.removeAllViews()
        Prefs.MODES.forEachIndexed { i, m ->
            modeRow.addView(pill("Kính: ${m.name}", prefs.glassMode == i) { prefs.glassMode = i; refresh() })
        }
        methodRow.removeAllViews()
        methodRow.addView(pill("Telex", !prefs.vni) { prefs.vni = false; refresh() })
        methodRow.addView(pill("VNI", prefs.vni) { prefs.vni = true; refresh() })
        themeRow.removeAllViews()
        KeyboardTheme.ALL.forEachIndexed { i, t -> themeRow.addView(themePill(t, prefs.theme == i) { prefs.theme = i; refresh() }) }
        stickerInfo.text = "Đang có ${StickerStore.mine(this).size} sticker của bạn + ${Stickers.ALL.size} sticker GIF có sẵn (Bao, Mướp, Mặt tròn)."
        refreshPacks()
        shotInfo?.text = when {
            !prefs.screenshots -> "Đang tắt. Vẫn dán được ảnh bất kỳ bằng ô \"Chọn ảnh trong máy…\" trong khay 📋."
            RecentShots.hasFullAccess(this) -> "✓ Đã cho phép. Chụp màn hình xong mở bàn phím: ảnh vừa chụp hiện trên thanh gợi ý, chạm là dán. Ảnh chỉ đọc trong máy, không gửi đi đâu."
            RecentShots.hasPartialAccess(this) -> "Bạn chỉ cho phép vài ảnh nên ảnh chụp mới sẽ không tự hiện. Chạm lại công tắc và chọn \"Cho phép tất cả\"."
            else -> "Cần quyền Ảnh để thấy ảnh chụp mới (Android không tự đưa ảnh chụp màn hình vào bộ nhớ tạm). Tắt rồi bật lại công tắc để cấp quyền."
        }
        wallRow.removeAllViews()
        val clear = prefs.transparentBg
        wallRow.addView(pill("Trong suốt", clear) { prefs.transparentBg = true; refresh() })
        wallRow.addView(pill("Gradient động", !clear && !prefs.customWallpaper) { prefs.transparentBg = false; prefs.customWallpaper = false; refresh() })
        wallRow.addView(pill(if (prefs.customWallpaper) "Đổi ảnh…" else "Chọn ảnh…", !clear && prefs.customWallpaper) {
            @Suppress("DEPRECATION")
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
            }, REQ_IMAGE)
        })
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION") super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || data == null) return
        when (requestCode) {
            REQ_IMAGE -> data.data?.let { saveWallpaper(it) }
            REQ_STICKERS -> {
                val uris = ArrayList<Uri>()
                data.clipData?.let { cd -> for (i in 0 until cd.itemCount) uris += cd.getItemAt(i).uri }
                if (uris.isEmpty()) data.data?.let { uris += it }
                inBackground("Đang thêm sticker…") { uris.count { StickerStore.importUri(this, it) != null } }
            }
            REQ_ZIP -> data.data?.let { uri ->
                inBackground("Đang nhập sticker từ ZIP…") { StickerStore.importZip(this, uri) }
            }
        }
    }

    /** Thu nhỏ ảnh và lưu bản sao riêng của app (không cần quyền đọc bộ nhớ). */
    private fun saveWallpaper(uri: Uri) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (bounds.outWidth / sample > 2000 || bounds.outHeight / sample > 2000) sample *= 2
            val bmp = contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
            } ?: throw IllegalStateException("decode")
            FileOutputStream(File(filesDir, "wallpaper.jpg")).use { bmp.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            prefs.customWallpaper = true; prefs.transparentBg = false
            prefs.wallpaperStamp = System.currentTimeMillis()
            toast("Đã đặt hình nền bàn phím")
        } catch (e: Exception) {
            toast("Không mở được ảnh này")
        }
        refresh()
    }

    // ---------------- dựng giao diện ----------------

    private fun text(s: String, sp: Int, bold: Boolean = false, alpha: Float = 1f) = TextView(this).apply {
        text = s
        setTextColor(Color.WHITE); this.alpha = alpha
        setTextSize(TypedValue.COMPLEX_UNIT_SP, sp.toFloat())
        if (bold) typeface = Typeface.create("sans-serif", Typeface.BOLD)
        setLineSpacing(0f, 1.25f)
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun roundRect(fill: Int, stroke: Int, r: Int) = GradientDrawable().apply {
        setColor(fill); cornerRadius = dp(r).toFloat(); setStroke(dp(1), stroke)
    }

    private fun card(parent: LinearLayout, title: String): LinearLayout {
        val c = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(14), dp(18), dp(16))
            background = roundRect(0x14FFFFFF, 0x26FFFFFF, 24)
        }
        c.addView(text(title, 17, bold = true))
        parent.addView(c, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dp(16) })
        return c
    }

    /** Hàng nút tự xuống dòng khi không đủ chỗ (trước đây nút cuối bị bóp méo thành một vệt dọc). */
    private fun row(): ViewGroup = FlowRow(this, dp(8), dp(6)).apply { setPadding(0, dp(6), 0, dp(4)) }

    /** Nút bo tròn như .modes button trong demo: chọn = cam #ff5a36. */
    private fun pill(label: String, on: Boolean, click: () -> Unit) = Button(this).apply {
        text = label; isAllCaps = false
        setTextColor(Color.WHITE)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        minHeight = dp(44); minimumHeight = dp(44)
        setPadding(dp(16), 0, dp(16), 0)
        stateListAnimator = null
        background = if (on) roundRect(0xFFFF5A36.toInt(), 0xFFFF5A36.toInt(), 999) else roundRect(0x1FFFFFFF, 0x40FFFFFF, 999)
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, dp(6), dp(8), 0)
        }
        setOnClickListener { animate().scaleX(.92f).scaleY(.92f).setDuration(80).withEndAction { animate().scaleX(1f).scaleY(1f).setDuration(220).start() }.start(); click() }
    }

    @Suppress("DEPRECATION")
    private fun switch(label: String, value: Boolean, change: (Boolean) -> Unit) = Switch(this).apply {
        text = label; isChecked = value
        setTextColor(Color.WHITE); setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        minHeight = dp(48)
        setOnCheckedChangeListener { _, b -> change(b) }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun pickZip() {
        @Suppress("DEPRECATION")
        startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream"))
        }, REQ_ZIP)
    }

    /** Mở từ ô "＋ Thêm sticker" trong bàn phím: cuộn tới mục sticker và mở trình chọn ZIP. */
    private fun handleImportIntent(i: Intent?) {
        val what = i?.getStringExtra(EXTRA_IMPORT) ?: return
        i.removeExtra(EXTRA_IMPORT)
        val card = stickerCard ?: return
        scrollView?.post { scrollView?.smoothScrollTo(0, card.top - dp(12)) }
        when (what) {
            "zip" -> card.postDelayed({ pickZip() }, 350)
            "shots" -> card.postDelayed({
                prefs.screenshots = true; shotSwitch?.isChecked = true
                if (!RecentShots.hasFullAccess(this)) askPhotos() else refresh()
            }, 350)
        }
    }

    /** Danh sách bộ sticker của tôi: tên · số lượng, nút Đổi tên / Xoá. */
    private fun refreshPacks() {
        val list = packList ?: return
        list.removeAllViews()
        val packs = StickerLibrary.minePacks(this)
        if (packs.isEmpty()) { list.addView(text("Chưa có bộ nào.", 13, alpha = .5f)); return }
        for ((name, n) in packs) {
            list.addView(text("$name · $n sticker", 15, bold = true))
            val r = row()
            r.addView(pill("Đổi tên", false) {
                val input = EditText(this).apply { setText(name); setSelection(name.length); isSingleLine = true }
                AlertDialog.Builder(this).setTitle("Đổi tên bộ").setView(input)
                    .setNegativeButton("Huỷ", null)
                    .setPositiveButton("Lưu") { _, _ -> StickerLibrary.renamePack(this, name, input.text.toString()); refresh() }
                    .show()
            })
            r.addView(pill("Xoá bộ", false) {
                AlertDialog.Builder(this).setTitle("Xoá bộ \"$name\"?")
                    .setMessage("$n sticker trong bộ này sẽ bị xoá khỏi bàn phím.")
                    .setNegativeButton("Huỷ", null)
                    .setPositiveButton("Xoá") { _, _ -> StickerLibrary.deletePack(this, name); refresh() }
                    .show()
            })
            list.addView(r)
        }
    }

    private fun askPhotos() = requestPermissions(RecentShots.permissions(), REQ_PHOTOS)

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode != REQ_PHOTOS) return
        toast(when {
            RecentShots.hasFullAccess(this) -> "Đã cho phép. Ảnh chụp màn hình mới sẽ hiện trong bàn phím."
            RecentShots.hasPartialAccess(this) -> "Chỉ được đọc vài ảnh đã chọn"
            else -> "Chưa cho phép đọc ảnh"
        })
        refresh()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleImportIntent(intent)
    }

    /** Nhập sticker ở luồng nền (zip vài trăm ảnh mất vài giây), xong thì báo số lượng. */
    private fun inBackground(msg: String, work: () -> Int) {
        toast(msg)
        Thread {
            val n = runCatching(work).getOrDefault(0)
            runOnUiThread {
                toast(if (n > 0) "Đã thêm $n sticker" else "Không tìm thấy ảnh dùng được")
                refresh()
            }
        }.start()
    }

    /** Nút chọn theme: nền là gradient của theme, viền cam khi đang chọn. */
    private fun themePill(t: KeyboardTheme, on: Boolean, click: () -> Unit) = Button(this).apply {
        text = t.name; isAllCaps = false
        setTextColor(t.textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
        minHeight = dp(52); minimumHeight = dp(52); minWidth = dp(96)
        setPadding(dp(16), 0, dp(16), 0)
        stateListAnimator = null
        background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(t.base[0], t.blobs[1], t.blobs[0])).apply {
            cornerRadius = dp(18).toFloat()
            setStroke(if (on) dp(3) else dp(1), if (on) 0xFFFF5A36.toInt() else 0x40FFFFFF)
        }
        layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply {
            setMargins(0, dp(6), dp(8), 0)
        }
        setOnClickListener { click() }
    }

    companion object {
        const val EXTRA_IMPORT = "import"
        private const val REQ_IMAGE = 7
        private const val REQ_STICKERS = 8
        private const val REQ_PHOTOS = 10
        private const val REQ_ZIP = 9
    }
}

/**
 * Xếp con theo hàng ngang, hết chỗ thì xuống dòng. Trong HorizontalScrollView (bề ngang không giới hạn)
 * thì xếp hết trên một hàng để cuộn ngang như cũ.
 */
class FlowRow(context: Context, private val hGap: Int, private val vGap: Int) : ViewGroup(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val mode = MeasureSpec.getMode(widthMeasureSpec)
        val maxW = if (mode == MeasureSpec.UNSPECIFIED) Int.MAX_VALUE else MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        var x = 0; var y = 0; var lineH = 0; var usedW = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (c.visibility == GONE) continue
            c.measure(MeasureSpec.makeMeasureSpec(if (maxW == Int.MAX_VALUE) 0 else maxW, if (maxW == Int.MAX_VALUE) MeasureSpec.UNSPECIFIED else MeasureSpec.AT_MOST),
                MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED))
            if (x > 0 && x + c.measuredWidth > maxW) { x = 0; y += lineH + vGap; lineH = 0 }
            x += c.measuredWidth + hGap
            usedW = maxOf(usedW, x - hGap)
            lineH = maxOf(lineH, c.measuredHeight)
        }
        val w = if (mode == MeasureSpec.EXACTLY) MeasureSpec.getSize(widthMeasureSpec) else usedW + paddingLeft + paddingRight
        setMeasuredDimension(resolveSize(w, widthMeasureSpec), resolveSize(y + lineH + paddingTop + paddingBottom, heightMeasureSpec))
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val maxW = r - l - paddingLeft - paddingRight
        var x = 0; var y = 0; var lineH = 0
        for (i in 0 until childCount) {
            val c = getChildAt(i)
            if (c.visibility == GONE) continue
            if (x > 0 && x + c.measuredWidth > maxW) { x = 0; y += lineH + vGap; lineH = 0 }
            c.layout(paddingLeft + x, paddingTop + y, paddingLeft + x + c.measuredWidth, paddingTop + y + c.measuredHeight)
            x += c.measuredWidth + hGap
            lineH = maxOf(lineH, c.measuredHeight)
        }
    }
}
