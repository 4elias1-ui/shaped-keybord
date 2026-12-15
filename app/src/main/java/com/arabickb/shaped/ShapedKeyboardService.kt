package com.arabickb.shaped

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.ExtractedTextRequest
import android.view.inputmethod.InputMethodManager
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ShapedKeyboardService : InputMethodService(), KeyboardView.Listener, ToolActions, ToolsActions {
    private val logical = StringBuilder()   // النص الأصلي المقروء للمقطع الحالي
    private var shown = ""                  // ما كتبناه فعلاً في الحقل (وضع المباشر)
    private var converting = true           // true = كتابة معكوسة (تحويل)، false = كتابة عادية
    private var deferred = false            // وضع الدفعة: لا نكتب في الحقل حتى الإدراج
    private var gameMode = false            // الحذف بضغطات Backspace (للألعاب)
    private var writer = false              // وضع الكاتب ☕
    private var rawField = false
    private var lastStamp = -1L
    private var panelMode = 0               // 0 كيبورد، 1 إيموجي، 2 حافظة، 3 أدوات، 4 حاسبة، 5 الوقت والتاريخ، 6 تدقيق الجملة
    private lateinit var prefs: SharedPreferences
    private lateinit var cfg: KbConfig
    private lateinit var pal: Palette
    private lateinit var keyboard: KeyboardView
    private lateinit var preview: TextView
    private lateinit var previewRow: LinearLayout
    private lateinit var chipMode: TextView
    private lateinit var actionPill: TextView
    private lateinit var lamp: LampButton
    private lateinit var btnEmoji: IconView
    private lateinit var btnClip: IconView
    private lateinit var btnTools: IconView
    private lateinit var btnEn: TextView
    private lateinit var btnAr: TextView
    private lateinit var suggestRow: LinearLayout
    private lateinit var writerBar: HorizontalScrollView
    private lateinit var writerBar2: HorizontalScrollView
    private lateinit var writerCounter: TextView
    private val sugViews = ArrayList<TextView>()
    private lateinit var suggester: Suggester
    private var rootView: BgLinearLayout? = null
    private var emojiPanel: EmojiPanel? = null
    private var clipPanel: ClipPanel? = null
    private var toolsPanel: ToolsPanel? = null
    private var calcPanel: CalcPanel? = null
    private var clockPanel: ClockPanel? = null
    private var correctionPanel: CorrectionPanel? = null
    private var proof: ProofCtx? = null
    private var lastProofSkip = ""
    private var synTarget: String? = null
    private var synSelected = false
    private var synList: List<String> = emptyList()
    private var synPage = 0
    private var sprintEnd = 0L
    private var sprintStartWords = 0

    private val clips = ArrayList<String>()
    private val pins = ArrayList<String>()
    private val phrases = ArrayList<String>()
    private var clipMgr: ClipboardManager? = null
    private val clipListener = ClipboardManager.OnPrimaryClipChangedListener { captureClip(fresh = true) }

    private val pairOpen = BooleanArray(3)
    private var lastFix: Pair<String, String>? = null
    private var spaceFromSuggestion = false  // المسافة التي أضفناها بعد اختيار اقتراح (لا تُحسب مسافة مزدوجة)
    private var enterActionCode = 0          // نوع إجراء الحقل لأيقونة Enter
    private var wCounterMode = 0             // وضع عدّاد الكاتب
    private var wLastWords = -1
    private var wSessionBase = -1
    private val uiHandler = Handler(Looper.getMainLooper())
    private val counterRunnable = Runnable { refreshCounter() }

    private class Sug(val text: String, val typed: Boolean, val syn: Boolean = false, val emoji: Boolean = false)

    /** موضع الجملة المراد تدقيقها: في المخزن المنطقي (الوضع المعكوس) أو في الحقل. */
    private class ProofCtx(val active: Boolean, val start: Int, val original: String, val trailing: String)

    private fun dp(v: Float) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate() {
        super.onCreate()
        prefs = getSharedPreferences("kb", Context.MODE_PRIVATE)
        suggester = Suggester(prefs, this).also { it.warmUp() }
        loadLists()
        clipMgr = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipMgr?.addPrimaryClipChangedListener(clipListener)
    }

    private fun readList(key: String): List<String> =
        (prefs.getString(key, "") ?: "").split("\u0001").filter { it.isNotEmpty() }

    private fun saveList(key: String, list: List<String>) {
        prefs.edit().putString(key, list.joinToString("\u0001")).apply()
    }

    private fun loadLists() {
        clips.clear(); clips.addAll(readList("clips"))
        pins.clear(); pins.addAll(readList("pins"))
        phrases.clear(); phrases.addAll(readList("phrases"))
    }

    private fun refreshPanels() {
        clipPanel?.setData(clips, pins, phrases)
    }

    override fun onDestroy() {
        clipMgr?.removePrimaryClipChangedListener(clipListener)
        uiHandler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }

    override fun onEvaluateFullscreenMode() = false

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        setInputView(onCreateInputView())
    }

    private fun loadPrefs() {
        cfg = KbConfig.load(prefs, this)
        pal = Palette.of(cfg)
        converting = prefs.getBoolean("convert", true)
        deferred = prefs.getBoolean("deferred", false)
        gameMode = prefs.getBoolean("game", false)
        writer = prefs.getBoolean("writer", false)
        lastStamp = prefs.getLong("stamp", 0L)
    }

    private fun withA(c: Int, a: Int) = (c and 0x00FFFFFF) or (a shl 24)

    private fun bg(color: Int, r: Int = 19) = GradientDrawable().apply { cornerRadius = dp(r.toFloat()).toFloat(); setColor(color) }

    private fun icon(label: String, w: Float, size: Float = 18f, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = size
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(pal.text)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, w)
    }

    /** زر أيقونة مرسومة للشريط العلوي (بدل الإيموجي النصية). */
    private fun iconBtn(ic: Ic, onClick: () -> Unit): IconView = IconView(this).apply {
        icon = ic
        tint = pal.text
        iconScale = if (cfg.phone || cfg.compactTop) 0.62f else 0.68f
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f)
    }

    private fun pill(label: String, onClick: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 14f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setPadding(dp(14f), 0, dp(14f), 0)
        setOnClickListener { onClick() }
    }

    private fun toast(t: String) {
        Toast.makeText(this, t, Toast.LENGTH_SHORT).show()
    }

    override fun onCreateInputView(): View {
        loadPrefs()
        panelMode = 0

        val root = BgLinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        root.applyBg(cfg, converting)
        rootView = root

        // ===== الشريط العلوي (أيقونات) =====
        val ph = cfg.phone
        val ts = if (ph) 16f else 18f
        val strip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg(withA(pal.key, 210), 22)
            setPadding(dp(4f), 0, dp(4f), 0)
        }
        strip.addView(iconBtn(Ic.GEAR) {
            startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        })

        // زر الكتابة المعكوسة: دائرة مجوفة بجانب الإعدادات (يمتلئ جوفها بالأخضر عند التشغيل)
        lamp = LampButton(this)
        lamp.style(withA(pal.func, 215), pal.text, pal.accent, withA(pal.hint, 255))
        lamp.setLit(converting, false)
        lamp.contentDescription = "الكتابة المعكوسة"
        val ringSize = dp(if (ph || cfg.compactTop) 28f else 32f)
        lamp.layoutParams = LinearLayout.LayoutParams(ringSize, ringSize).apply {
            setMargins(dp(6f), 0, dp(6f), 0)
        }
        lamp.setOnClickListener { setConverting(!converting) }
        lamp.setOnLongClickListener {
            toggleDeferred()
            toast(if (deferred) "وضع الدفعة: الكتابة في المعاينة ثم إدراج" else "الوضع المباشر")
            true
        }
        strip.addView(lamp)

        btnEmoji = iconBtn(Ic.EMOJI) { showPanel(if (panelMode == 1) 0 else 1) }
        strip.addView(btnEmoji)
        btnClip = iconBtn(Ic.CLIPBOARD) { showPanel(if (panelMode == 2) 0 else 2) }
        strip.addView(btnClip)
        btnTools = iconBtn(Ic.TOOLBOX) { showPanel(if (panelMode == 3 || panelMode == 4 || panelMode == 5) 0 else 3) }
        strip.addView(btnTools)

        strip.addView(iconBtn(Ic.GLOBE) {
            (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
        })
        btnEn = icon("En", 1f, if (ph) 15f else 16f) { showPanel(0); keyboard.showLanguage(true) }
        strip.addView(btnEn)
        btnAr = icon("ع", 1f, ts) { showPanel(0); keyboard.showLanguage(false) }
        // الضغط المطوّل على (ع) يفتح الحروف الإضافية (پ چ ژ گ ...)
        btnAr.setOnLongClickListener { showPanel(0); keyboard.toggleExtLayer(); true }
        strip.addView(btnAr)

        // ===== سطر المعاينة =====
        previewRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8f), 0, dp(8f), 0)
        }
        preview = TextView(this).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.START
            gravity = Gravity.CENTER_VERTICAL or Gravity.END
            textSize = 16f
            textDirection = View.TEXT_DIRECTION_ANY_RTL
            setPadding(dp(8f), 0, dp(8f), 0)
        }
        chipMode = pill("") { toggleDeferred() }
        actionPill = pill("") { onAction() }
        previewRow.addView(preview, LinearLayout.LayoutParams(0, dp(if (cfg.phone) 28f else 34f), 1f))
        previewRow.addView(chipMode, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30f)).apply { marginEnd = dp(6f) })
        previewRow.addView(actionPill, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30f)))

        // ===== شريط الكاتب ☕ =====
        fun wrow(): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8f), 0, dp(8f), 0)
        }
        val wbox = wrow()
        val wbox2 = wrow()
        fun wchipIn(box: LinearLayout, label: String, f: () -> Unit): TextView {
            val t = pill(label, f)
            t.setTextColor(pal.text)
            t.background = bg(withA(pal.func, 220), 15)
            box.addView(t, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30f)).apply { marginEnd = dp(5f) })
            return t
        }
        fun wchip(label: String, f: () -> Unit): TextView = wchipIn(wbox, label, f)
        fun wsep() {
            val v = View(this)
            v.setBackgroundColor(withA(pal.hint, 90))
            wbox.addView(v, LinearLayout.LayoutParams(dp(1f), dp(18f)).apply { marginStart = dp(2f); marginEnd = dp(7f) })
        }
        writerCounter = pill("") {
            wCounterMode = (wCounterMode + 1) % 4
            prefs.edit().putInt("w_cmode", wCounterMode).apply()
            refreshCounter()
        }
        writerCounter.setTextColor(pal.onAccent)
        writerCounter.background = bg(pal.accent, 15)
        wbox.addView(writerCounter, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(30f)).apply { marginEnd = dp(7f) })
        wchip("☕ ✕") { toggleWriter() }
        wsep()
        wchip("« »") { writerPair(0) }
        wchip("“ ”") { writerPair(1) }
        wchip("( )") { writerPair(2) }
        wchip("[ ]") { writerPair(3) }
        wsep()
        wchip("،") { onText("،") }
        wchip("؛") { onText("؛") }
        wchip("؟") { onText("؟") }
        wchip("!") { onText("!") }
        wchip(":") { onText(":") }
        wchip("…") { onText("…") }
        wchip("—") { onText("—") }
        wsep()
        wchip("¶ فقرة") { writerRaw("\n\n") }
        wchip("⇥ بادئة") { writerRaw("    ") }
        wchip("حوار") { writerDialogue() }
        wchip("* * *") { writerRaw("\n\n*  *  *\n\n") }
        wsep()
        wchip("↶") { undo() }
        wchip("↷") { redo() }
        wchip("◀") { moveCursor(KeyEvent.KEYCODE_DPAD_LEFT) }
        wchip("▶") { moveCursor(KeyEvent.KEYCODE_DPAD_RIGHT) }
        wchip("⌫ جملة") { writerDeleteSentence() }
        wsep()
        wchip("✓ تدقيق") { runProofread(false) }
        wchip("مرادفات") { showSynonyms() }
        wchip("＋ قاموسي") { addWordToDictionary() }
        wchip("⏱ سباق") { toggleSprint() }
        wchip("📊 تقرير") { toast(TextTools.writerReport(allText())) }
        wchip("✨ تنسيق المحدد") { tidySelection() }
        wchip("• قائمة") { val b = beforeText(); writerRaw(if (b.isEmpty() || b.endsWith("\n")) "• " else "\n• ") }
        wchip("💾 مسودة") { saveDraft() }
        wchip("📄 استرجاع") { restoreDraft() }
        wchip("⧉ نسخ الكل") { copyAll() }
        wchip("تشكيل") {
            val on = writerBar2.visibility != View.VISIBLE
            prefs.edit().putBoolean("w_row2", on).apply()
            writerBar2.visibility = if (on) View.VISIBLE else View.GONE
        }
        writerBar = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(wbox)
            visibility = if (writer) View.VISIBLE else View.GONE
        }
        // صف التشكيل (يُفتح من زر «تشكيل»)
        val marks = listOf(
            "ـَ" to "\u064E", "ـُ" to "\u064F", "ـِ" to "\u0650", "ـْ" to "\u0652", "ـّ" to "\u0651",
            "ـً" to "\u064B", "ـٌ" to "\u064C", "ـٍ" to "\u064D", "ـٰ" to "\u0670", "ـٓ" to "\u0653",
        )
        for ((lbl, ch) in marks) wchipIn(wbox2, lbl) { onText(ch) }
        wchipIn(wbox2, "ـ") { onText("\u0640") }
        wchipIn(wbox2, "ء") { onText("ء") }
        wchipIn(wbox2, "ّ+َ") { onText("\u0651\u064E") }
        writerBar2 = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            addView(wbox2)
            visibility = if (writer && prefs.getBoolean("w_row2", false)) View.VISIBLE else View.GONE
        }

        // ===== شريط اقتراح الكلمات =====
        suggestRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(8f), 0, dp(8f), dp(2f))
            visibility = if (cfg.suggest) View.VISIBLE else View.GONE
        }
        sugViews.clear()
        val nSug = if (cfg.sugCount in 3..6) cfg.sugCount else if (cfg.compactTop) 4 else if (cfg.phone) 3 else 5
        for (i in 0 until nSug) {
            val tv = TextView(this).apply {
                textSize = if (cfg.sugSize in 11..22) cfg.sugSize.toFloat() else if (cfg.phone) 15f else 17f
                gravity = Gravity.CENTER
                maxLines = 1
                setTextColor(pal.text)
                background = bg(withA(pal.key, 200), 14)
                textDirection = View.TEXT_DIRECTION_ANY_RTL
                setOnClickListener { (tag as? Sug)?.let { sg -> applySuggestion(sg) } }
                setOnLongClickListener { (tag as? Sug)?.let { sg -> onSugLong(sg) }; true }
            }
            sugViews.add(tv)
            val lp = LinearLayout.LayoutParams(0, dp(if (cfg.phone) 32f else 36f), 1f)
            lp.marginStart = dp(3f)
            lp.marginEnd = dp(3f)
            suggestRow.addView(tv, lp)
        }

        // ===== ترتيب الصفوف =====
        val topBox = FrameLayout(this)
        topBox.addView(strip, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg(withA(pal.key, 235), 22)
            visibility = View.GONE
        }
        val label = TextView(this).apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            textSize = 15f
            gravity = Gravity.CENTER
            setTextColor(pal.text)
            setPadding(dp(12f), 0, dp(12f), 0)
            setOnClickListener { onClipBarTap() }
        }
        val close = TextView(this).apply {
            text = "✕"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(pal.text)
            contentDescription = "إغلاق"
            setOnClickListener { closeClipBar() }
        }
        bar.addView(label, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        bar.addView(close, LinearLayout.LayoutParams(dp(44f), ViewGroup.LayoutParams.MATCH_PARENT))
        topBox.addView(bar, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        toolStrip = strip
        clipBar = bar
        clipBarText = label
        val wrap = ViewGroup.LayoutParams.WRAP_CONTENT
        val match = ViewGroup.LayoutParams.MATCH_PARENT
        if (cfg.compactTop) {
            // الوضع الأفقي: الأيقونات والاقتراحات في سطر واحد لتوفير الارتفاع
            val top = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            suggestRow.setPadding(0, 0, 0, 0)
            top.addView(topBox, LinearLayout.LayoutParams(0, dp(36f), 1f))
            top.addView(suggestRow, LinearLayout.LayoutParams(0, dp(36f), 1.2f).apply { marginStart = dp(6f) })
            root.addView(top, LinearLayout.LayoutParams(match, wrap).apply { setMargins(dp(6f), dp(3f), dp(6f), dp(3f)) })
            root.addView(previewRow, LinearLayout.LayoutParams(match, wrap))
            root.addView(writerBar, LinearLayout.LayoutParams(match, dp(36f)))
            root.addView(writerBar2, LinearLayout.LayoutParams(match, dp(36f)))
        } else {
            root.addView(
                topBox,
                LinearLayout.LayoutParams(match, dp(if (ph) 38f else 44f)).apply {
                    setMargins(dp(6f), dp(if (ph) 4f else 6f), dp(6f), dp(2f))
                },
            )
            root.addView(previewRow, LinearLayout.LayoutParams(match, wrap))
            root.addView(writerBar, LinearLayout.LayoutParams(match, dp(36f)))
            root.addView(writerBar2, LinearLayout.LayoutParams(match, dp(36f)))
            root.addView(suggestRow, LinearLayout.LayoutParams(match, wrap))
        }

        // ===== المحتوى: الكيبورد + اللوحات =====
        keyboard = KeyboardView(this, cfg).apply { listener = this@ShapedKeyboardService; enterAction = enterActionCode }
        val content = FrameLayout(this)
        content.addView(keyboard, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val ep = EmojiPanel(this, pal, prefs) { e -> onText(e) }
        ep.visibility = View.GONE
        content.addView(ep, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        emojiPanel = ep
        val cp = ClipPanel(this, pal, this)
        cp.visibility = View.GONE
        cp.setData(clips, pins, phrases)
        content.addView(cp, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        clipPanel = cp
        val tp = ToolsPanel(this, pal, this)
        tp.visibility = View.GONE
        content.addView(tp, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        toolsPanel = tp
        val calc = CalcPanel(this, pal, { digitStyle() }, { s -> onText(s) }, { showPanel(0) })
        calc.visibility = View.GONE
        content.addView(calc, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        calcPanel = calc
        val clock = ClockPanel(this, pal, { digitStyle() }, { k -> insertDate(k) }, { showPanel(3) })
        clock.visibility = View.GONE
        content.addView(clock, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        clockPanel = clock
        val corr = CorrectionPanel(this, pal, { c -> applyProofText(c) }, { cancelProof() })
        corr.visibility = View.GONE
        content.addView(corr, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        correctionPanel = corr
        root.addView(content, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, keyboard.heightPx()))

        updateUi()
        return root
    }

    private fun showPanel(mode: Int) {
        // فتح أي لوحة ينهي البحث؛ وفتح الحافظة من زرها يعرضها كاملة ما لم يكن بحث
        if (mode != 0) searching = false
        if (mode != 2) query.setLength(0)
        if (mode == 2) dismissChip()
        panelMode = mode
        keyboard.visibility = if (mode == 0) View.VISIBLE else View.INVISIBLE
        emojiPanel?.visibility = if (mode == 1) View.VISIBLE else View.GONE
        clipPanel?.visibility = if (mode == 2) View.VISIBLE else View.GONE
        toolsPanel?.visibility = if (mode == 3) View.VISIBLE else View.GONE
        calcPanel?.visibility = if (mode == 4) View.VISIBLE else View.GONE
        clockPanel?.visibility = if (mode == 5) View.VISIBLE else View.GONE
        correctionPanel?.visibility = if (mode == 6) View.VISIBLE else View.GONE
        if (mode == 2) refreshPanels()
        if (mode == 3) { toolsPanel?.reset(); toolsPanel?.refresh() }
        updateUi()
    }

    private fun mark(tv: TextView, on: Boolean) {
        tv.setTextColor(if (on) pal.onAccent else pal.text)
        tv.background = if (on) bg(pal.accent, 17) else null
    }

    private fun markIcon(v: IconView, on: Boolean) {
        v.tint = if (on) pal.onAccent else pal.text
        v.background = if (on) bg(pal.accent, 17) else null
    }

    override fun onLayerChanged() { updateUi() }

    private fun updateUi() {
        updateClipBar()
        lamp.setLit(converting)
        markIcon(btnEmoji, panelMode == 1)
        markIcon(btnClip, panelMode == 2)
        markIcon(btnTools, panelMode == 3 || panelMode == 4 || panelMode == 5)
        mark(btnEn, panelMode == 0 && keyboard.isEnglish())
        mark(btnAr, panelMode == 0 && !keyboard.isEnglish())
        chipMode.text = if (deferred) "دفعة" else "مباشر"
        chipMode.setTextColor(pal.text)
        chipMode.background = bg(withA(pal.func, 220), 15)
        actionPill.text = if (deferred) "إدراج" else "فصل"
        actionPill.setTextColor(if (deferred) pal.onAccent else pal.text)
        actionPill.background = bg(if (deferred) pal.accent else withA(pal.func, 220), 15)
        previewRow.visibility = if (cfg.previewRow || deferred) View.VISIBLE else View.GONE
        writerBar.visibility = if (writer) View.VISIBLE else View.GONE
        writerBar2.visibility = if (writer && prefs.getBoolean("w_row2", false)) View.VISIBLE else View.GONE
        val empty = logical.isEmpty()
        preview.setTextColor(if (empty) pal.hint else pal.text)
        preview.text = when {
            !empty -> logical.toString()
            rawField -> "هذا الحقل يستقبل نصاً عادياً"
            !converting -> "الكتابة العادية مفعّلة"
            deferred -> "اكتب ثم اضغط إدراج أو Enter"
            else -> "الكتابة المعكوسة مفعّلة — ما تكتبه يظهر هنا مقروءاً"
        }
        if (writer) {
            uiHandler.removeCallbacks(counterRunnable)
            uiHandler.postDelayed(counterRunnable, 350)
        }
        updateSuggestions()
    }

    override fun onWindowShown() {
        super.onWindowShown()
        applyNavBar()
    }

    /** يلوّن شريط التنقل تحت الكيبورد ويجعل أيقوناته واضحة عليه. */
    @Suppress("DEPRECATION")
    private fun applyNavBar() {
        val w = window?.window ?: return
        val color = when (cfg.navMode) {
            1 -> if (cfg.navColor != 0) cfg.navColor else rootView?.bottomColor() ?: return
            2 -> android.graphics.Color.WHITE
            else -> rootView?.bottomColor() ?: return
        } or (0xFF shl 24)
        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        w.navigationBarColor = color
        if (android.os.Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = false
        val light = android.graphics.Color.luminance(color) > 0.5f
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val flag = android.view.WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            w.insetsController?.setSystemBarsAppearance(if (light) flag else 0, flag)
        } else {
            val flag = View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            val old = w.decorView.systemUiVisibility
            w.decorView.systemUiVisibility = if (light) old or flag else old and flag.inv()
        }
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        resetSegment()
        lastFix = null
        pairOpen.fill(false)
        spaceFromSuggestion = false
        proof = null
        clearSyn()
        wLastWords = -1
        wSessionBase = -1
        wCounterMode = prefs.getInt("w_cmode", 0)
        // إن غيّر المستخدم الإعدادات نعيد بناء الواجهة
        if (prefs.getLong("stamp", 0L) != lastStamp) {
            suggester = Suggester(prefs, this).also { it.warmUp() }
            setInputView(onCreateInputView())
        }
        enterActionCode = computeEnterAction(info)
        keyboard.enterAction = enterActionCode
        val cls = info.inputType and EditorInfo.TYPE_MASK_CLASS
        val v = info.inputType and EditorInfo.TYPE_MASK_VARIATION
        val password = cls == EditorInfo.TYPE_CLASS_TEXT && (v == EditorInfo.TYPE_TEXT_VARIATION_PASSWORD ||
            v == EditorInfo.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD || v == EditorInfo.TYPE_TEXT_VARIATION_WEB_PASSWORD)
        val emailish = cls == EditorInfo.TYPE_CLASS_TEXT && (v == EditorInfo.TYPE_TEXT_VARIATION_EMAIL_ADDRESS ||
            v == EditorInfo.TYPE_TEXT_VARIATION_URI || v == EditorInfo.TYPE_TEXT_VARIATION_WEB_EMAIL_ADDRESS)
        rawField = (cls != EditorInfo.TYPE_CLASS_TEXT) || password || emailish
        passwordField = password || (cls == EditorInfo.TYPE_CLASS_NUMBER && v == EditorInfo.TYPE_NUMBER_VARIATION_PASSWORD)
        searching = false
        query.setLength(0)
        converting = prefs.getBoolean("convert", true)
        deferred = prefs.getBoolean("deferred", false)
        gameMode = prefs.getBoolean("game", false)
        writer = prefs.getBoolean("writer", false)
        loadLists()
        rootView?.applyBg(cfg, converting)
        applyNavBar()
        captureClip()
        // اختيار اللوحة المناسبة للحقل
        if (cls == EditorInfo.TYPE_CLASS_NUMBER || cls == EditorInfo.TYPE_CLASS_PHONE) keyboard.showNumbers()
        else if (emailish) keyboard.showLanguage(true)
        else keyboard.backToLetters()
        showPanel(0)
    }

    override fun onFinishInput() {
        super.onFinishInput()
        if (!deferred) resetSegment()
    }

    private fun active() = converting && !rawField

    private fun shapeFor(t: String): String =
        if (cfg.wrapLen > 0) ArabicShaper.shapeWrapped(t, cfg.wrapLen) else ArabicShaper.shape(t)

    private fun resetSegment() { logical.setLength(0); shown = "" }

    /** هل ما زال نص المقطع قبل المؤشر كما كتبناه؟ (إن حرّك المستخدم المؤشر نبدأ مقطعاً جديداً) */
    private fun segmentIntact(): Boolean {
        if (shown.isEmpty() || gameMode) return true
        val before = currentInputConnection?.getTextBeforeCursor(shown.length, 0) ?: return true
        return before.length != shown.length || before.toString() == shown
    }

    private fun deleteShown() {
        val ic = currentInputConnection ?: return
        if (shown.isEmpty()) return
        if (gameMode) repeat(shown.length) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }
        else ic.deleteSurroundingText(shown.length, 0)
        shown = ""
    }

    private fun refresh() {
        val ic = currentInputConnection ?: return
        val out = shapeFor(logical.toString())
        if (gameMode) {
            deleteShown()
            ic.commitText(out, 1)
        } else {
            ic.beginBatchEdit()
            deleteShown()
            ic.commitText(out, 1)
            ic.endBatchEdit()
        }
        shown = out
        updateUi()
    }

    // ===== الكلمات والاقتراحات =====
    private fun isWordChar(c: Char) = Character.isLetterOrDigit(c) || c in '\u064B'..'\u0652' || c == '\u0640'

    private fun wordAtEnd(s: CharSequence): String {
        var i = s.length
        while (i > 0 && isWordChar(s[i - 1])) i--
        return s.subSequence(i, s.length).toString()
    }

    private fun beforeText(): String =
        if (active()) logical.toString() else (currentInputConnection?.getTextBeforeCursor(80, 0)?.toString() ?: "")

    private fun currentWord(): String = wordAtEnd(beforeText())

    /** الكلمة التي قبل الكلمة الحالية (للتنبؤ بالكلمة التالية). */
    private fun prevWord(): String {
        val t = beforeText()
        val cur = wordAtEnd(t)
        val rest = t.substring(0, t.length - cur.length)
        if (rest.isEmpty() || !rest.last().isWhitespace()) return ""
        return wordAtEnd(rest.trimEnd())
    }

    /** الكلمة التي قبل الكلمة السابقة (للسياق الثلاثي)، ضمن الجملة نفسها. */
    private fun prevWord2(): String {
        val t = beforeText()
        val cur = wordAtEnd(t)
        val rest = t.substring(0, t.length - cur.length)
        if (rest.isEmpty() || !rest.last().isWhitespace()) return ""
        val r = rest.trimEnd()
        val p1 = wordAtEnd(r)
        if (p1.isEmpty()) return ""
        val r2 = r.substring(0, r.length - p1.length)
        if (r2.isEmpty() || !r2.last().isWhitespace()) return ""
        return wordAtEnd(r2.trimEnd())
    }

    /** عند إنهاء كلمة بمسافة: تصحيح الخطأ الشائع، وتعلّم الكلمة وتتابعها. */
    private fun finishWord() {
        val w = wordAtEnd(logical)
        if (w.isEmpty()) return
        val prev = prevWord()
        val prev2 = prevWord2()
        var out = w
        val sc = suggester.expand(w)
        if (sc != null) {
            logical.setLength(logical.length - w.length)
            logical.append(sc)
            out = sc
            lastFix = Pair(w, sc)
        } else if (cfg.autoFix) {
            val f = suggester.fix(w)
            if (f != null) {
                logical.setLength(logical.length - w.length)
                logical.append(f)
                out = f
                lastFix = Pair(w, f)
            }
        }
        if (cfg.suggest && out.length >= 2) {
            suggester.learn(out)
            suggester.learnPair(prev, out)
            suggester.learnTriple(prev2, prev, out)
        }
    }

    /** أول حرف كبير تلقائياً في الإنجليزية: بداية الحقل أو بعد نقطة/علامة تعجب/استفهام. */
    private fun needsCap(): Boolean {
        if (!cfg.autoCap || gameMode || rawField || panelMode != 0 || !keyboard.isEnglish()) return false
        val t: String = if (deferred && active()) logical.toString()
        else (currentInputConnection?.getTextBeforeCursor(3, 0)?.toString() ?: return false)
        return t.isEmpty() || t.endsWith("\n") || (t.length >= 2 && t.endsWith(" ") && t[t.length - 2] in ".!?")
    }

    private fun updateSuggestions() {
        keyboard.autoShift(needsCap())
        if (!cfg.suggest) return
        val items = ArrayList<Sug>()
        if (synList.isNotEmpty() && panelMode == 0) {
            val per = maxOf(1, sugViews.size)
            val from = (synPage * per) % synList.size
            for (k in 0 until per) {
                val w = synList.getOrNull(from + k) ?: break
                items.add(Sug(w, false, true))
            }
        } else if (panelMode == 0 && !rawField) {
            val w = currentWord()
            if (w.isNotEmpty()) {
                if (w.length >= 2 && !suggester.isKnown(w)) items.add(Sug(w, true))
                val c1 = if (cfg.ctxOn) prevWord() else ""
                val c2 = if (cfg.ctxOn) prevWord2() else ""
                for (s in suggester.suggest(w, sugViews.size, c1, c2)) if (items.size < sugViews.size) items.add(Sug(s, false))
                if (cfg.emojiSug) {
                    val em = suggester.emojiFor(w)
                    if (em.isNotEmpty() && sugViews.isNotEmpty()) {
                        val e = Sug(em[0], false, false, true)
                        if (items.size >= sugViews.size) items[items.size - 1] = e else items.add(e)
                    }
                }
            } else {
                val prev = prevWord()
                val bt = beforeText()
                if (prev.isNotEmpty() || (bt.isNotEmpty() && bt.last().isWhitespace())) {
                    val p = if (prev.isNotEmpty()) prev else wordAtEnd(bt.trimEnd())
                    if (p.isNotEmpty()) for (s in suggester.nextWords(p, sugViews.size, if (cfg.ctxOn && prev.isNotEmpty()) prevWord2() else "")) items.add(Sug(s, false))
                }
                // بداية حقل أو جملة: كلمات افتتاحية شائعة
                val tt = bt.trimEnd()
                val atStart = bt.isEmpty() || bt.endsWith("\n") || (bt.last().isWhitespace() && tt.isNotEmpty() && tt.last() in ".!?؟")
                if (items.isEmpty() && atStart) {
                    for (s in suggester.starters(keyboard.isEnglish(), sugViews.size)) items.add(Sug(s, false))
                }
            }
        }
        for (i in sugViews.indices) {
            val sg = items.getOrNull(i)
            sugViews[i].text = if (sg == null) "" else if (sg.typed) "“${sg.text}”" else sg.text
            sugViews[i].tag = sg
        }
    }

    private fun applySuggestion(sg: Sug) {
        if (searching) return
        if (sg.syn) { applySynonym(sg.text); return }
        if (sg.emoji) { applyEmoji(sg.text); return }
        if (active() && !deferred && !segmentIntact()) resetSegment()
        val prev = prevWord()
        val prev2 = prevWord2()
        val w = currentWord()
        lastFix = null
        if (active()) {
            logical.setLength(logical.length - w.length)
            logical.append(sg.text).append(' ')
            if (deferred) updateUi() else refresh()
        } else {
            val ic = currentInputConnection ?: return
            if (w.isNotEmpty()) ic.deleteSurroundingText(w.length, 0)
            ic.commitText(sg.text + " ", 1)
        }
        if (cfg.suggest) {
            suggester.learn(sg.text, if (sg.typed) 2 else 1)
            suggester.learnPair(prev, sg.text)
            suggester.learnTriple(prev2, prev, sg.text)
        }
        spaceFromSuggestion = true
        updateSuggestions()
    }

    /** إيموجي مقترحة: تنهي الكلمة الحالية ثم تُدرج الإيموجي بعدها. */
    private fun applyEmoji(e: String) {
        onText(" ")
        onText(e)
    }

    /** ضغطة مطوّلة على اقتراح: إضافة الكلمة المكتوبة لقاموسك، أو حذف كلمة متعلَّمة. */
    private fun onSugLong(sg: Sug) {
        if (sg.typed) {
            suggester.addPersonal(sg.text)
            toast("أُضيفت «${sg.text}» إلى قاموسك")
        } else if (suggester.removeLearned(sg.text)) {
            toast("حُذفت «${sg.text}» من قاموسك")
        } else {
            toast("هذه من القاموس الأساسي ولا يمكن حذفها")
        }
        updateSuggestions()
    }

    private fun appendLogical(text: String, afterSuggestion: Boolean = false) {
        if (text == " ") finishWord()
        val n = logical.length
        // بعد اختيار اقتراح توجد مسافة أصلاً: مسافتك التالية تُكتب مسافة عادية ولا تتحول إلى نقطة
        if (text == " " && !afterSuggestion && cfg.doubleSpace && n >= 2 && logical[n - 1] == ' ' && logical[n - 2] !in " .،؟!?:;\n") {
            logical.setLength(n - 1)
            logical.append(". ")
        } else {
            logical.append(text)
        }
    }

    override fun onText(text: String) {
        if (searching) {
            if (text == "\n") showSearchResults() else { query.append(text); updateClipBar() }
            return
        }
        if (text == " ") dismissChip()
        clearSyn()
        onTextInner(text)
        // وضع «نافذة التأكيد»: عند نهاية الجملة نعرض تدقيقاً إن وُجدت أخطاء
        if (cfg.fixMode == 2 && panelMode == 0 && text.length == 1 && text[0] in "!?؟." && !rawField && !beforeText().endsWith("..")) {
            uiHandler.post { runProofread(true) }
        }
    }

    private fun onTextInner(text: String) {
        lastFix = null
        val afterSug = spaceFromSuggestion
        spaceFromSuggestion = false
        if ((writer || cfg.typoGlobal) && writerTypography(text)) return
        if (!active()) {
            val ic = currentInputConnection
            if (text == " " && !rawField && (cfg.suggest || cfg.autoFix || cfg.shortcutsOn)) {
                val w = currentWord()
                if (w.isNotEmpty()) {
                    val prev = prevWord()
                    val prev2 = prevWord2()
                    val f = suggester.expand(w) ?: (if (cfg.autoFix) suggester.fix(w) else null)
                    if (f != null) { ic?.deleteSurroundingText(w.length, 0); ic?.commitText(f, 1) }
                    val done = f ?: w
                    if (cfg.suggest && done.length >= 2) {
                        suggester.learn(done)
                        suggester.learnPair(prev, done)
                        suggester.learnTriple(prev2, prev, done)
                    }
                }
            }
            ic?.commitText(text, 1)
            updateSuggestions()
            return
        }
        if (text == "\n") { onEnter(); return }
        if (deferred) { appendLogical(text, afterSug); updateUi(); return }
        if (!segmentIntact()) resetSegment()
        appendLogical(text, afterSug)
        refresh()
    }

    override fun onDelete() {
        if (searching) {
            if (query.isNotEmpty()) query.setLength(query.offsetByCodePoints(query.length, -1))
            updateClipBar()
            return
        }
        spaceFromSuggestion = false
        clearSyn()
        // الرجوع عن التصحيح التلقائي: حذف بعد التصحيح مباشرة يعيد كلمتك الأصلية ولا يصححها ثانية
        val lf = lastFix
        if (lf != null && active() && logical.endsWith(lf.second + " ") && (deferred || segmentIntact())) {
            logical.setLength(logical.length - lf.second.length - 1)
            logical.append(lf.first)
            suggester.markNoFix(lf.first)
            lastFix = null
            if (deferred) updateUi() else refresh()
            return
        }
        lastFix = null
        if (active() && logical.isNotEmpty()) {
            if (deferred) {
                logical.setLength(logical.offsetByCodePoints(logical.length, -1))
                updateUi()
                return
            }
            if (segmentIntact()) {
                logical.setLength(logical.offsetByCodePoints(logical.length, -1))
                if (logical.isEmpty()) { deleteShown(); updateUi() } else refresh()
                return
            }
            resetSegment()
            updateUi()
        }
        sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL)
        updateSuggestions()
    }

    override fun onDeleteWord() {
        if (searching) { query.setLength(0); updateClipBar(); return }
        lastFix = null
        if (active() && logical.isNotEmpty()) {
            if (deferred || segmentIntact()) {
                var n = logical.length
                while (n > 0 && logical[n - 1].isWhitespace()) n--
                while (n > 0 && !logical[n - 1].isWhitespace()) n--
                logical.setLength(n)
                if (deferred) updateUi()
                else if (logical.isEmpty()) { deleteShown(); updateUi() }
                else refresh()
                return
            }
            resetSegment()
            updateUi()
        }
        val ic = currentInputConnection ?: return
        val b = ic.getTextBeforeCursor(40, 0)?.toString() ?: ""
        var n = b.length
        while (n > 0 && b[n - 1].isWhitespace()) n--
        while (n > 0 && !b[n - 1].isWhitespace()) n--
        val count = b.length - n
        if (count <= 0) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL); return }
        if (gameMode) repeat(count) { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }
        else ic.deleteSurroundingText(count, 0)
    }

    private fun insertPending() {
        if (logical.isEmpty()) return
        val out = if (active()) shapeFor(logical.toString()) else logical.toString()
        currentInputConnection?.commitText(out, 1)
        resetSegment()
        updateUi()
    }

    override fun onEnter() {
        if (searching) { showSearchResults(); return }
        lastFix = null
        if (deferred && active() && logical.isNotEmpty()) { insertPending(); return }
        if (active() && cfg.suggest) {
            val w = wordAtEnd(logical)
            if (w.length >= 2) suggester.learn(w)
        }
        resetSegment()
        updateUi()
        spaceFromSuggestion = false
        clearSyn()
        val ei = currentInputEditorInfo
        val action = ei?.imeOptions?.and(EditorInfo.IME_MASK_ACTION) ?: EditorInfo.IME_ACTION_NONE
        val noEnterAction = ei != null && (ei.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0
        if (!noEnterAction && action != EditorInfo.IME_ACTION_NONE && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
            sendDefaultEditorAction(true)
        } else if (writer && !rawField && !gameMode && !converting) {
            writerEnter()
        } else {
            sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        }
    }

    /** Enter في وضع الكاتب: إنهاء حوار فارغ، ومتابعة شرطة الحوار، ومسافة بادئة للفقرة الجديدة. */
    private fun writerEnter() {
        val ic = currentInputConnection
        if (ic == null) { sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER); return }
        val lastLine = (ic.getTextBeforeCursor(300, 0)?.toString() ?: "").substringAfterLast('\n')
        if (lastLine.isNotEmpty() && lastLine.isBlank()) ic.deleteSurroundingText(lastLine.length, 0)
        else if (lastLine.trim() == "—" || lastLine.trim() == "•") ic.deleteSurroundingText(lastLine.length, 0) // سطر حوار فارغ: ينهي الحوار
        sendDownUpKeyEvents(KeyEvent.KEYCODE_ENTER)
        val t = lastLine.trimStart()
        val add = when {
            lastLine.isBlank() -> ""
            t.startsWith("• ") && t.length > 2 -> "• "
            cfg.wDialogue && t.startsWith("— ") && t.length > 2 -> "— "
            cfg.wIndent > 0 -> " ".repeat(cfg.wIndent.coerceIn(0, 8))
            else -> ""
        }
        if (add.isNotEmpty()) ic.commitText(add, 1)
        updateSuggestions()
    }

    private fun computeEnterAction(info: EditorInfo): Int {
        if ((info.imeOptions and EditorInfo.IME_FLAG_NO_ENTER_ACTION) != 0) return 0
        return when (info.imeOptions and EditorInfo.IME_MASK_ACTION) {
            EditorInfo.IME_ACTION_SEND -> 1
            EditorInfo.IME_ACTION_SEARCH -> 2
            EditorInfo.IME_ACTION_GO, EditorInfo.IME_ACTION_NEXT, EditorInfo.IME_ACTION_PREVIOUS -> 3
            EditorInfo.IME_ACTION_DONE -> 4
            else -> 0
        }
    }

    override fun onLangLongPress() {
        (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
    }

    override fun onCursor(dir: Int) {
        moveCursor(if (dir < 0) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
    }

    private fun onAction() {
        if (deferred) insertPending() else { resetSegment(); updateUi() }
    }

    private fun setConverting(on: Boolean) {
        if (deferred) insertPending()
        converting = on
        prefs.edit().putBoolean("convert", on).apply()
        rootView?.applyBg(cfg, converting)
        applyNavBar()
        resetSegment()
        updateUi()
    }

    private fun toggleDeferred() {
        if (deferred) insertPending()
        deferred = !deferred
        prefs.edit().putBoolean("deferred", deferred).apply()
        resetSegment()
        updateUi()
    }

    private fun moveCursor(code: Int) {
        if (deferred) insertPending() else resetSegment()
        sendDownUpKeyEvents(code)
        updateUi()
    }

    // ===== ToolActions (الأدوات والحافظة) =====
    override fun cursor(left: Boolean) {
        moveCursor(if (left) KeyEvent.KEYCODE_DPAD_LEFT else KeyEvent.KEYCODE_DPAD_RIGHT)
    }

    override fun menu(id: Int) {
        if (deferred) insertPending() else resetSegment()
        currentInputConnection?.performContextMenuAction(id)
        updateUi()
    }

    private fun commitConverted(t: String) {
        if (t.isEmpty()) return
        if (deferred) insertPending() else resetSegment()
        currentInputConnection?.commitText(if (active()) shapeFor(t) else t, 1)
        updateUi()
    }

    override fun pasteConverted() {
        val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        val t = cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString().orEmpty()
        commitConverted(t)
    }

    override fun insertClip(text: String) = commitConverted(text)

    override fun clearClips() {
        clips.clear()
        saveList("clips", clips)
        prefs.edit().putString("clip_seen", prefs.getString("clip_last", null)).apply()
        refreshPanels()
    }

    override fun pinClip(text: String) {
        if (!pins.remove(text)) pins.add(0, text)
        saveList("pins", pins)
        refreshPanels()
    }

    override fun savePhraseFromCurrent() {
        val t = logical.toString().trim()
        if (t.isEmpty()) {
            toast("اكتب جملة أولاً (في وضع معكوس) ثم احفظها")
            return
        }
        phrases.remove(t)
        phrases.add(0, t)
        while (phrases.size > 50) phrases.removeAt(phrases.size - 1)
        saveList("phrases", phrases)
        refreshPanels()
        toast("تم حفظ العبارة")
    }

    override fun deletePhrase(text: String) {
        phrases.remove(text)
        saveList("phrases", phrases)
        refreshPanels()
    }

    /** fresh = حدث نسخ جديد الآن؛ وإلا فهي مجرد مزامنة لا تعيد ما حذفته. */
    private fun captureClip(fresh: Boolean = false) {
        try {
            val clip = clipMgr?.primaryClip?.takeIf { it.itemCount > 0 } ?: return
            // النصوص التي يعلّمها النظام حساسة (كلمات السر) لا تُحفظ ولا تُعرض
            if (clip.description?.extras?.getBoolean("android.content.extra.IS_SENSITIVE") == true) {
                prefs.edit().remove("clip_last").apply()
                updateClipBar()
                return
            }
            val t = clip.getItemAt(0).coerceToText(this)?.toString()?.replace("\u0001", "")
            if (t.isNullOrBlank() || t.length > 50000) return
            if (!fresh && t == prefs.getString("clip_last", null)) return
            prefs.edit().putString("clip_last", t).remove("clip_seen").apply()
            clips.remove(t)
            clips.add(0, t)
            while (clips.size > 50) clips.removeAt(clips.size - 1)
            saveList("clips", clips)
            refreshPanels()
            updateClipBar()
        } catch (e: Throwable) {
            // بعض الأجهزة تمنع قراءة الحافظة أحياناً؛ نتجاهل
        }
    }

    // ===== شريط آخر منسوخ والبحث في الحافظة =====
    private var clipBar: LinearLayout? = null
    private var clipBarText: TextView? = null
    private var toolStrip: View? = null
    private var passwordField = false
    private var searching = false
    private val query = StringBuilder()

    private fun chipText(): String? {
        if (passwordField || panelMode != 0) return null
        val t = prefs.getString("clip_last", null) ?: return null
        return if (t == prefs.getString("clip_seen", null)) null else t
    }

    private fun updateClipBar() {
        val bar = clipBar ?: return
        val chip = if (searching) null else chipText()
        val show = searching || chip != null
        bar.visibility = if (show) View.VISIBLE else View.GONE
        toolStrip?.visibility = if (show) View.INVISIBLE else View.VISIBLE
        clipBarText?.text = when {
            searching && query.isEmpty() -> "🔍 اكتب للبحث في الحافظة…"
            searching -> "🔍 $query  (${TextTools.orderClips(pins, clips, false, query.toString()).size}) — Enter للعرض"
            chip != null -> "📋 " + chip.take(80).replace("\n", " ")
            else -> ""
        }
    }

    private fun dismissChip() {
        val t = chipText() ?: return
        prefs.edit().putString("clip_seen", t).apply()
        updateClipBar()
    }

    private fun onClipBarTap() {
        if (searching) { showSearchResults(); return }
        val t = chipText() ?: return
        dismissChip()
        insertClip(t)
    }

    private fun closeClipBar() {
        if (searching) endClipSearch() else dismissChip()
    }

    private fun showSearchResults() {
        searching = false
        showPanel(2)
    }

    override fun startClipSearch() {
        query.setLength(0)
        showPanel(0)
        searching = true
        updateClipBar()
    }

    override fun clipQuery(): String = query.toString()

    override fun endClipSearch() {
        searching = false
        query.setLength(0)
        showPanel(2)
    }

    override fun clipOldestFirst(): Boolean = prefs.getBoolean("clip_oldest", false)

    override fun toggleClipOrder() {
        prefs.edit().putBoolean("clip_oldest", !clipOldestFirst()).apply()
        refreshPanels()
    }

    override fun deleteClip(text: String) {
        clips.remove(text)
        pins.remove(text)
        saveList("clips", clips)
        saveList("pins", pins)
        if (text == prefs.getString("clip_last", null)) prefs.edit().putString("clip_seen", text).apply()
        refreshPanels()
    }

    // ===== ToolsActions (قائمة الأدوات) =====
    override fun openCalculator() { showPanel(4) }

    override fun isWriter(): Boolean = writer

    override fun toggleWriter() {
        writer = !writer
        prefs.edit().putBoolean("writer", writer).apply()
        toolsPanel?.setWriterActive(writer)
        toast(if (writer) "☕ وضع الكاتب مفعّل" else "تم إيقاف وضع الكاتب")
        showPanel(0)
    }

    /** نمط الأرقام الفعلي حالياً: 0 لاتيني، 1 عربي، 2 فارسي. */
    private fun digitStyle(): Int =
        if (cfg.digits != 3) cfg.digits else if (keyboard.isEnglish()) 0 else if (cfg.arLayout == 4) 2 else 1

    private fun convDigits(s: String, style: Int): String {
        if (style == 0) return s
        val sb = StringBuilder()
        for (ch in s) {
            if (ch in '0'..'9') sb.append(((if (style == 1) 0x0660 else 0x06F0) + (ch - '0')).toChar())
            else sb.append(ch)
        }
        return sb.toString()
    }

    override fun insertDate(kind: Int) {
        val today = java.time.LocalDate.now()
        val text: String = when (kind) {
            1 -> {
                val h = java.time.chrono.HijrahDate.from(today)
                java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd").format(h) + " هـ"
            }
            2 -> java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))
            3 -> java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd  HH:mm"))
            else -> {
                val dow = today.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale("ar"))
                dow + " " + today.format(java.time.format.DateTimeFormatter.ofPattern("yyyy/MM/dd"))
            }
        }
        onText(convDigits(text, digitStyle()))
        showPanel(0)
    }

    override fun textTool(kind: Int) {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        if (sel.isNullOrEmpty()) {
            toast("حدّد نصاً أولاً")
            return
        }
        if (kind == 2) {
            toast(TextTools.stats(sel))
            return
        }
        val out = when (kind) {
            0 -> TextTools.clean(sel)
            3 -> TextTools.sortLines(sel)
            4 -> TextTools.uniqueLines(sel)
            else -> TextTools.decorate(sel)
        }
        ic.commitText(out, 1)
        resetSegment()
        updateUi()
    }

    override fun insertPhrase(text: String) {
        onText(text)
        showPanel(0)
    }

    override fun changeCase(mode: Int) {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        if (sel.isNullOrEmpty()) {
            toast("حدّد نصاً إنجليزياً أولاً")
            return
        }
        val out = when (mode) {
            0 -> sel.uppercase()
            1 -> sel.lowercase()
            else -> sel.split(" ").joinToString(" ") { w -> w.replaceFirstChar { c -> c.uppercaseChar() } }
        }
        ic.commitText(out, 1)
        resetSegment()
        updateUi()
    }

    override fun undo() { menu(android.R.id.undo) }

    override fun redo() { menu(android.R.id.redo) }

    private fun rebuildKeyboardView() {
        prefs.edit().putLong("stamp", System.currentTimeMillis()).apply()
        setInputView(onCreateInputView())
    }

    /** حالة اليد الواحدة من الإعدادات المحفوظة: 0 كلتا اليدين، 1 يمين، 2 يسار، 3 عرض مخصص. */
    override fun oneHandMode(): Int {
        val land = cfg.landscape
        val full = if (land && cfg.phone) 80 else 100
        val w = prefs.getInt(if (land) "width_l" else "width", full)
        val h = prefs.getInt(if (land) "hpos_l" else "hpos", 50)
        return when {
            w >= full -> 0
            h >= 100 -> 1
            h <= 0 -> 2
            else -> 3
        }
    }

    /**
     * يد واحدة: كلتا اليدين ← يمين ← يسار ← كلتا اليدين.
     * عند الدخول إلى وضع اليد الواحدة يُحفظ عرضك وموضعك السابقان، ويُستعادان عند العودة.
     */
    override fun oneHand() {
        val land = cfg.landscape
        val full = if (land && cfg.phone) 80 else 100
        val wk = if (land) "width_l" else "width"
        val hk = if (land) "hpos_l" else "hpos"
        val saveW = if (land) "oh_w_l" else "oh_w"
        val saveH = if (land) "oh_h_l" else "oh_h"
        val e = prefs.edit()
        when (oneHandMode()) {
            1 -> e.putInt(wk, ONE_HAND_WIDTH).putInt(hk, 0)
            2 -> {
                var w = prefs.getInt(saveW, full)
                var h = prefs.getInt(saveH, 50)
                if (w < full && (h >= 100 || h <= 0)) { w = full; h = 50 }
                e.putInt(wk, w).putInt(hk, h)
            }
            else -> {
                e.putInt(saveW, prefs.getInt(wk, full)).putInt(saveH, prefs.getInt(hk, 50))
                e.putInt(wk, ONE_HAND_WIDTH).putInt(hk, 100)
            }
        }
        e.putLong("stamp", System.currentTimeMillis()).apply()
        toast(
            when (oneHandMode()) {
                1 -> "يد واحدة: يمين"
                2 -> "يد واحدة: يسار"
                3 -> "عرض مخصص"
                else -> "كلتا اليدين"
            },
        )
        setInputView(onCreateInputView())
    }

    override fun openClock() { showPanel(5) }

    override fun openResize() {
        startActivity(Intent(this, ResizeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    override fun isNight(): Boolean = cfg.night

    override fun toggleNight() {
        prefs.edit().putInt("theme", if (cfg.night) 1 else 2).apply()
        toast(if (cfg.night) "الوضع النهاري" else "الوضع الليلي")
        rebuildKeyboardView()
    }

    override fun isSuggestOn(): Boolean = cfg.suggest

    override fun toggleSuggest() {
        prefs.edit().putBoolean("suggest", !cfg.suggest).apply()
        toast(if (cfg.suggest) "تم إيقاف الاقتراحات" else "تم تفعيل الاقتراحات")
        rebuildKeyboardView()
    }

    /** يحوّل النص المحدّد في الحقل إلى حروف عربية متصلة (نفس تحويل الكتابة المعكوسة). */
    override fun convertSelection() {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        if (sel.isNullOrEmpty()) {
            toast("حدّد نصاً عربياً أولاً")
            return
        }
        ic.commitText(shapeFor(sel), 1)
        resetSegment()
        updateUi()
    }

    /** يدوّر أرقام النص المحدّد: لاتيني ← عربي ← فارسي ← لاتيني. */
    override fun convertDigits() {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        if (sel.isNullOrEmpty()) {
            toast("حدّد نصاً يحوي أرقاماً أولاً")
            return
        }
        val hasLat = sel.any { it in '0'..'9' }
        val hasAr = sel.any { it in '\u0660'..'\u0669' }
        val hasFa = sel.any { it in '\u06F0'..'\u06F9' }
        if (!hasLat && !hasAr && !hasFa) {
            toast("لا توجد أرقام في النص المحدّد")
            return
        }
        val target = if (hasLat) 1 else if (hasAr) 2 else 0
        val sb = StringBuilder()
        for (ch in sel) {
            val d = when (ch) {
                in '0'..'9' -> ch - '0'
                in '\u0660'..'\u0669' -> ch - '\u0660'
                in '\u06F0'..'\u06F9' -> ch - '\u06F0'
                else -> -1
            }
            if (d < 0) sb.append(ch)
            else sb.append(
                when (target) {
                    1 -> '\u0660' + d
                    2 -> '\u06F0' + d
                    else -> '0' + d
                },
            )
        }
        ic.commitText(sb.toString(), 1)
        resetSegment()
        updateUi()
    }

    override fun openSettings() {
        startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    // ===== وضع الكاتب ☕ =====
    private val closingPunct = "،؛؟!.:,;?)»”]…"
    private val openingContext = "([{«“—–-/\n"

    private fun isArabicLetter(c: Char) = c in '\u0621'..'\u064A' || c in '\u0671'..'\u06D3' || c in '\u064B'..'\u0652'

    private fun pairFor(i: Int): Pair<String, String> = when (i) {
        0 -> "«" to "»"
        1 -> "“" to "”"
        2 -> "(" to ")"
        3 -> "[" to "]"
        else -> if (cfg.wQuoteStyle == 0) "«" to "»" else "“" to "”"
    }

    /** فتح أم إغلاق؟ يُقرَّر من الحرف قبل المؤشر، فلا تختل الأقواس أبداً. */
    private fun isOpeningContext(last: Char?): Boolean = last == null || last.isWhitespace() || last in openingContext

    /** أقواس وتنصيص ذكية: تحيط النص المحدد إن وُجد، وإلا تفتح أو تغلق حسب السياق. */
    private fun writerPair(i: Int) {
        val (o, c) = pairFor(i)
        if (!active()) {
            val ic = currentInputConnection
            val sel = ic?.getSelectedText(0)?.toString()
            if (ic != null && !sel.isNullOrEmpty()) {
                ic.commitText(o + sel + c, 1)
                updateSuggestions()
                return
            }
        }
        onText(if (isOpeningContext(beforeText().lastOrNull())) o else c)
    }

    /** يعالج حرفاً واحداً بقواعد الكاتب (ترقيم عربي، نقاط الحذف، شرطة، تنصيص، مسافات)؛ true إن أدرجه بنفسه. */
    private fun writerTypography(text: String): Boolean {
        if (text.length != 1 || rawField || gameMode) return false
        val c = text[0]
        if (c.isLetterOrDigit() || c == ' ' || c == '\n') return false
        val isActive = active()
        if (isActive && !deferred && !segmentIntact()) resetSegment()
        val before = beforeText()
        val last = before.lastOrNull()
        var del = 0
        var out = text
        var changed = false
        val prior = if (last == ' ' && before.length >= 2) before[before.length - 2] else last
        if (cfg.wArPunct && (c == ',' || c == ';' || c == '?') && prior != null && isArabicLetter(prior)) {
            out = when (c) { ',' -> "،"; ';' -> "؛"; else -> "؟" }
            changed = true
        }
        if (cfg.wSpacing && out.length == 1 && closingPunct.indexOf(out[0]) >= 0 && last == ' ' &&
            before.length >= 2 && !before[before.length - 2].isWhitespace()
        ) {
            del = 1
            changed = true
        }
        if (cfg.wEllipsis && c == '.' && before.endsWith("..")) {
            del = 2
            out = "…"
            changed = true
        }
        if (cfg.wDash && c == '-' && before.endsWith("-")) {
            del = 1
            out = "—"
            changed = true
        }
        if (cfg.wQuotes && c == '"') {
            val (o, cl) = pairFor(4)
            out = if (isOpeningContext(last)) o else cl
            changed = true
        }
        if (!changed) return false
        lastFix = null
        if (isActive) {
            if (del > 0) logical.setLength(maxOf(0, logical.length - del))
            logical.append(out)
            if (deferred) updateUi() else refresh()
        } else {
            val ic = currentInputConnection ?: return false
            if (del > 0) ic.deleteSurroundingText(del, 0)
            ic.commitText(out, 1)
            updateSuggestions()
        }
        return true
    }

    private fun allText(): String =
        currentInputConnection?.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString().orEmpty()

    private fun tidySelection() {
        val ic = currentInputConnection ?: return
        val sel = ic.getSelectedText(0)?.toString()
        if (sel.isNullOrEmpty()) { toast("حدّد نصاً أولاً"); return }
        ic.commitText(TextTools.tidy(sel), 1)
        resetSegment()
        updateUi()
    }

    private fun saveDraft() {
        if (passwordField) return
        val t = allText()
        if (t.isBlank()) { toast("لا يوجد نص لحفظه"); return }
        prefs.edit().putString("w_draft", t).apply()
        toast("حُفظت المسودة")
    }

    private fun restoreDraft() {
        val t = prefs.getString("w_draft", null)
        if (t == null) toast("لا توجد مسودة محفوظة") else writerRaw(t)
    }

    private fun copyAll() {
        if (passwordField) return
        val t = allText()
        if (t.isNotEmpty()) clipMgr?.setPrimaryClip(android.content.ClipData.newPlainText("text", t))
        toast(if (t.isEmpty()) "لا يوجد نص" else "نُسخ النص كله")
    }

    /** حوار: شرطة في بداية السطر (وسطر جديد إن لم نكن في بدايته). */
    private fun writerDialogue() {
        val b = beforeText()
        if (b.isEmpty() || b.endsWith("\n")) writerRaw("— ") else writerRaw("\n— ")
    }

    /** يحذف الجملة الأخيرة (حتى آخر علامة نهاية جملة أو بداية السطر). */
    private fun writerDeleteSentence() {
        if (active()) { toast("متاح في الكتابة العادية فقط"); return }
        val ic = currentInputConnection ?: return
        val b = ic.getTextBeforeCursor(4000, 0)?.toString() ?: return
        var n = b.length
        while (n > 0 && (b[n - 1].isWhitespace() || b[n - 1] in ".!?؟…")) n--
        while (n > 0 && b[n - 1] !in ".!?؟…\n") n--
        val count = b.length - n
        if (count > 0) ic.deleteSurroundingText(count, 0)
        updateSuggestions()
    }

    /** إدراج نص خام (أسطر/مسافات بادئة) دون المرور بالتحويل. */
    private fun writerRaw(t: String) {
        if (deferred) insertPending() else resetSegment()
        currentInputConnection?.commitText(t, 1)
        updateUi()
    }

    private fun todayKey(): String = java.time.LocalDate.now().toString()

    private fun todayWords(): Int =
        if (prefs.getString("w_day", "") == todayKey()) prefs.getInt("w_today", 0) else 0

    private fun addToday(d: Int) {
        prefs.edit().putString("w_day", todayKey()).putInt("w_today", todayWords() + d).apply()
    }

    private fun refreshCounter() {
        if (!writer) return
        val t = currentInputConnection?.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString()
        if (t == null) {
            writerCounter.text = "كلمات: —"
            return
        }
        val words = t.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
        if (wSessionBase < 0) wSessionBase = words
        // نحتسب فقط الزيادات الصغيرة (كتابة حقيقية) لا اللصق الكبير
        if (wLastWords >= 0) {
            val d = words - wLastWords
            if (d in 1..40) addToday(d)
        }
        wLastWords = words
        val goal = cfg.wGoal
        val today = todayWords()
        if (goal > 0 && today >= goal && prefs.getString("w_goaldone", "") != todayKey()) {
            prefs.edit().putString("w_goaldone", todayKey()).apply()
            toast("🎉 حققت هدفك اليومي: $goal كلمة")
        }
        val sprintLeft = if (sprintEnd != 0L) sprintEnd - System.currentTimeMillis() else 0L
        val txt = if (sprintEnd != 0L) {
            val sec = maxOf(0L, sprintLeft / 1000)
            "⏱ " + String.format(java.util.Locale.US, "%02d:%02d", sec / 60, sec % 60) + " · +" + maxOf(0, words - sprintStartWords) + " كلمة"
        } else when (wCounterMode) {
            1 -> "الجلسة +${maxOf(0, words - wSessionBase)} كلمة"
            2 -> if (goal > 0) "اليوم $today / $goal (${minOf(999, today * 100 / goal)}%)" else "اليوم $today كلمة"
            3 -> {
                val sentences = Regex("[.!?؟…]+").findAll(t).count().coerceAtLeast(if (words > 0) 1 else 0)
                val paras = t.split("\n").count { it.isNotBlank() }
                val mins = (words + 179) / 180
                "$sentences جملة · $paras فقرة · $mins د قراءة"
            }
            else -> "كلمات $words · أحرف ${t.length}"
        }
        writerCounter.text = convDigits(txt, digitStyle())
    }

    // ===== تدقيق الجملة (نافذة التأكيد) =====
    override fun proofread() { runProofread(false) }

    /** يلتقط آخر جملة قبل المؤشر (من المخزن المنطقي في الوضع المعكوس، وإلا من الحقل). */
    private fun captureSentence(): ProofCtx? {
        if (rawField || gameMode) return null
        val isActive = active()
        if (isActive && !deferred && !segmentIntact()) resetSegment()
        val src: String = if (isActive) logical.toString()
        else (currentInputConnection?.getTextBeforeCursor(500, 0)?.toString() ?: return null)
        var e = src.length
        while (e > 0 && src[e - 1].isWhitespace()) e--
        if (e == 0) return null
        var core = e
        while (core > 0 && src[core - 1] in ".!?؟…") core--
        var st = core
        while (st > 0 && src[st - 1] !in ".!?؟…\n") st--
        while (st < e && src[st].isWhitespace()) st++
        if (st >= e) return null
        return ProofCtx(isActive, st, src.substring(st, e), src.substring(e))
    }

    private fun runProofread(auto: Boolean) {
        if (panelMode == 6) return
        val ctx = captureSentence()
        if (ctx == null) {
            if (!auto) toast("اكتب جملة أولاً ثم اضغط تدقيق")
            return
        }
        if (auto && ctx.original == lastProofSkip) return
        val fixes = suggester.checkSentence(ctx.original)
        if (fixes.isEmpty()) {
            if (!auto) toast("✓ لا توجد أخطاء في الجملة")
            return
        }
        proof = ctx
        correctionPanel?.show(ctx.original, fixes)
        showPanel(6)
    }

    private fun applyProofText(corrected: String) {
        val ctx = proof
        proof = null
        if (ctx == null) { showPanel(0); return }
        // الكلمات التي اختار المستخدم إبقاءها كما هي نتعلّمها فلا تُعلَّم خطأً مرة أخرى
        correctionPanel?.keptOriginals()?.forEach { suggester.learn(it, 2) }
        val tail = ctx.original + ctx.trailing
        var ok = true
        if (ctx.active) {
            if (ctx.start <= logical.length && logical.substring(ctx.start) == tail) {
                logical.setLength(ctx.start)
                logical.append(corrected).append(ctx.trailing)
            } else ok = false
        } else {
            val ic = currentInputConnection
            val now = ic?.getTextBeforeCursor(tail.length, 0)?.toString()
            if (ic != null && now == tail) {
                ic.deleteSurroundingText(tail.length, 0)
                ic.commitText(corrected + ctx.trailing, 1)
            } else ok = false
        }
        showPanel(0)
        if (!ok) { toast("تغيّر النص، أعد التدقيق"); return }
        if (ctx.active) { if (deferred) updateUi() else refresh() }
        updateSuggestions()
    }

    private fun cancelProof() {
        lastProofSkip = proof?.original ?: ""
        proof = null
        showPanel(0)
    }

    // ===== أدوات الكاتب الإضافية =====
    private fun clearSyn() {
        if (synList.isNotEmpty() || synTarget != null) {
            synList = emptyList()
            synTarget = null
            synPage = 0
        }
    }

    /** يعرض مرادفات الكلمة المحدّدة أو الأخيرة في صف الاقتراحات؛ الضغط المتكرر يعرض المزيد. */
    private fun showSynonyms() {
        if (panelMode != 0) return
        if (!cfg.suggest) { toast("فعّل الاقتراحات لعرض المرادفات"); return }
        if (synList.isNotEmpty()) {
            synPage++
            updateSuggestions()
            return
        }
        var w = ""
        var selected = false
        if (!active()) {
            val sel = currentInputConnection?.getSelectedText(0)?.toString()?.trim() ?: ""
            if (sel.isNotEmpty() && !sel.contains(' ')) { w = sel; selected = true }
        }
        if (w.isEmpty()) w = wordAtEnd(beforeText().trimEnd())
        if (w.isEmpty()) { toast("اكتب كلمة أو حدّدها أولاً"); return }
        val list = suggester.synonyms(w, 24)
        if (list.isEmpty()) { toast("لا مرادفات لـ «$w» في القاموس"); return }
        synTarget = w
        synSelected = selected
        synList = list
        synPage = 0
        updateSuggestions()
    }

    private fun applySynonym(syn: String) {
        val target = synTarget
        if (target == null) { clearSyn(); updateSuggestions(); return }
        if (synSelected && !active()) {
            currentInputConnection?.commitText(syn, 1)
        } else {
            if (active() && !deferred && !segmentIntact()) resetSegment()
            val bt = beforeText()
            val trailing = bt.length - bt.trimEnd().length
            val tw = wordAtEnd(bt.trimEnd())
            if (tw.isEmpty()) { clearSyn(); updateSuggestions(); return }
            val spaces = bt.substring(bt.length - trailing)
            val total = trailing + tw.length
            if (active()) {
                logical.setLength(maxOf(0, logical.length - total))
                logical.append(syn).append(spaces)
                if (deferred) updateUi() else refresh()
            } else {
                val ic = currentInputConnection ?: return
                ic.deleteSurroundingText(total, 0)
                ic.commitText(syn + spaces, 1)
            }
        }
        clearSyn()
        updateSuggestions()
    }

    /** يضيف الكلمة المحدّدة (أو الأخيرة) إلى قاموسك ليقترحها الكيبورد دائماً (أسماء الشخصيات والأماكن…). */
    private fun addWordToDictionary() {
        var w = ""
        if (!active()) w = currentInputConnection?.getSelectedText(0)?.toString()?.trim() ?: ""
        if (w.isEmpty()) w = wordAtEnd(beforeText().trimEnd())
        if (w.length < 2 || w.contains(' ')) { toast("اكتب الكلمة أو حدّدها أولاً"); return }
        suggester.addPersonal(w)
        toast("أُضيفت «$w» إلى قاموسك")
    }

    private fun currentWordCount(): Int {
        val t = currentInputConnection?.getExtractedText(ExtractedTextRequest(), 0)?.text?.toString() ?: return 0
        return t.trim().split(Regex("\\s+")).count { it.isNotEmpty() }
    }

    private val sprintTick = object : Runnable {
        override fun run() {
            if (sprintEnd == 0L) return
            if (System.currentTimeMillis() >= sprintEnd) { finishSprint(); return }
            refreshCounter()
            uiHandler.postDelayed(this, 1000L)
        }
    }

    /** سباق كتابة: مؤقّت بمدة قابلة للضبط، يعرض الوقت المتبقي وعدد الكلمات التي كتبتها خلاله. */
    private fun toggleSprint() {
        if (sprintEnd != 0L) { finishSprint(); return }
        sprintStartWords = currentWordCount()
        wLastWords = sprintStartWords
        sprintEnd = System.currentTimeMillis() + cfg.wSprint.coerceIn(1, 120) * 60_000L
        toast("⏱ بدأ سباق الكتابة: ${cfg.wSprint} دقيقة")
        uiHandler.post(sprintTick)
    }

    private fun finishSprint() {
        val wrote = maxOf(0, currentWordCount() - sprintStartWords)
        sprintEnd = 0L
        uiHandler.removeCallbacks(sprintTick)
        toast("🏁 انتهى السباق: كتبت $wrote كلمة")
        refreshCounter()
    }

    companion object {
        private const val ONE_HAND_WIDTH = 55
    }
}
