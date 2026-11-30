package com.arabickb.shaped

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.util.Base64
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.materialswitch.MaterialSwitch

class MainActivity : AppCompatActivity() {
    private lateinit var prefs: SharedPreferences
    private var preview: KeyboardView? = null
    private var previewFrame: BgLinearLayout? = null
    private var previewRev = false
    private var statusView: TextView? = null
    private var screenInfoView: TextView? = null

    private val pickImage = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        onImagePicked(uri, false)
    }
    private val pickImageR = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        onImagePicked(uri, true)
    }

    private fun onImagePicked(uri: android.net.Uri?, rev: Boolean) {
        if (uri == null) return
        if (BgImage.saveFrom(this, uri, rev)) {
            edit { putInt(if (rev) "bgmode_r" else "bgmode", 2) }
            Toast.makeText(this, "تم تعيين الصورة كخلفية", Toast.LENGTH_SHORT).show()
            recreate()
        } else {
            Toast.makeText(this, "تعذّر قراءة الصورة", Toast.LENGTH_SHORT).show()
        }
    }

    private val themeInts = listOf(
        "theme", "accent", "radius", "gap", "font", "keyalpha", "height", "height_p", "width", "hpos", "bpad", "digits", "splitgap", "kstyle",
        "c_key", "c_func", "c_bg", "c_accent", "c_text", "bgmode", "bggrad", "bgdim", "bgmode_r", "bggrad_r", "bgdim_r",
    )
    private val themeBools = listOf("fround", "edge", "hints", "preview", "flip", "numbers", "split", "bgsplit", "prow", "bold")

    /** ثيمات جاهزة كاملة (ألوان + شكل المفاتيح + خلفية). */
    private val readyThemes: List<Pair<String, String>> = listOf(
        "سماوي ليلي" to "theme=2;accent=5;kstyle=0",
        "أبيض نقي" to "theme=1;accent=0;kstyle=0",
        "أسود ذهبي" to "theme=3;kstyle=0;c_accent=-2838729;c_key=-15264755;c_func=-14541550;c_text=-792639",
        "غابة" to "theme=2;kstyle=0;c_bg=-16048361;c_key=-15453398;c_func=-14988741;c_accent=-11870592;c_text=-1640724",
        "وردي ناعم" to "theme=1;kstyle=0;radius=14;c_bg=-6932;c_key=-1;c_func=-15660;c_accent=-2079365;c_text=-12969436",
        "نيون" to "theme=3;kstyle=2;radius=12;c_accent=-53613;c_key=-15921900;c_func=-15069136;c_text=-1507329",
        "زجاجي ليلي" to "theme=2;accent=5;kstyle=3;radius=14;bgmode=1;bggrad=3",
        "غروب زجاجي" to "theme=2;accent=2;kstyle=3;radius=14;bgmode=1;bggrad=0",
        "محيط" to "theme=2;accent=5;kstyle=3;radius=12;bgmode=1;bggrad=1",
        "رمادي كلاسيكي" to "theme=1;accent=0;kstyle=1;radius=6",
    )

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    /** يحفظ الإعداد، ويحدّث "بصمة" الإعدادات ليعيد الكيبورد بناء نفسه، ويحدّث المعاينة. */
    private fun edit(block: SharedPreferences.Editor.() -> Unit) {
        val e = prefs.edit()
        e.block()
        e.putLong("stamp", System.currentTimeMillis())
        e.apply()
        val c = KbConfig.load(prefs, this)
        previewFrame?.applyBg(c, previewRev)
        preview?.applyConfig(c)
        updateScreenInfo()
    }

    private fun updateScreenInfo() {
        val v = screenInfoView ?: return
        v.text = Screen.describe(this, KbConfig.load(prefs, this))
    }

    /** توصية جاهزة بحسب نوع الشاشة (هاتف/تابلت) تحدّ من ارتفاع وعرض الكيبورد في كل اتجاه. */
    private fun applyScreenRecommendation() {
        val phone = Screen.isPhone(this)
        edit {
            putBoolean("autofit", true)
            putInt("maxh_p", if (phone) 45 else 40)
            putInt("maxh_l", if (phone) 48 else 45)
            putInt("width_l", if (phone) 80 else 100)
            putInt("hpos_l", 50)
            putBoolean("numbers_l", false)
        }
        Toast.makeText(this, "طُبّقت توصية هذه الشاشة", Toast.LENGTH_SHORT).show()
        recreate()
    }

    // ===== الثيمات المحفوظة =====
    private fun themeData(): String {
        val parts = ArrayList<String>()
        for (k in themeInts) if (prefs.contains(k)) parts.add("$k=${prefs.getInt(k, 0)}")
        for (k in themeBools) if (prefs.contains(k)) parts.add("$k=${prefs.getBoolean(k, false)}")
        return parts.joinToString(";")
    }

    private fun applyThemeData(d: String) {
        edit {
            for (k in themeInts) remove(k)
            for (k in themeBools) remove(k)
            for (part in d.split(";")) {
                val kv = part.split("=")
                if (kv.size != 2) continue
                val k = kv[0]
                val v = kv[1]
                if (k in themeInts) {
                    val n = v.toIntOrNull()
                    if (n != null) putInt(k, n)
                } else if (k in themeBools) {
                    if (v == "true" || v == "false") putBoolean(k, v == "true")
                }
            }
        }
    }

    private fun readThemes(): List<Pair<String, String>> =
        (prefs.getString("themes", "") ?: "").split("\n").mapNotNull {
            val i = it.indexOf('\t')
            if (i > 0) Pair(it.substring(0, i), it.substring(i + 1)) else null
        }

    private fun writeThemes(list: List<Pair<String, String>>) {
        prefs.edit().putString("themes", list.joinToString("\n") { it.first + "\t" + it.second }).apply()
    }

    private fun cleanName(s: String) = s.replace(Regex("[\\t\\n|;]"), " ").trim().take(30)

    // ===== نسخ احتياطي كامل للإعدادات =====
    private fun exportAll(): String {
        val parts = ArrayList<String>()
        for ((k, v) in prefs.all) {
            if (k == "stamp") continue
            when (v) {
                is Int -> parts.add("i:$k=$v")
                is Boolean -> parts.add("b:$k=$v")
                is String -> parts.add("s:$k=" + Base64.encodeToString(v.toByteArray(Charsets.UTF_8), Base64.NO_WRAP or Base64.URL_SAFE or Base64.NO_PADDING))
                else -> {}
            }
        }
        return "SKBALL1|" + parts.joinToString(";")
    }

    private fun importAll(raw: String): Boolean {
        val t = raw.trim()
        if (!t.startsWith("SKBALL1|")) return false
        val parts = t.removePrefix("SKBALL1|").split(";")
        edit {
            clear()
            for (part in parts) {
                if (part.length < 4 || part[1] != ':') continue
                val eq = part.indexOf('=')
                if (eq < 3) continue
                val k = part.substring(2, eq)
                val v = part.substring(eq + 1)
                when (part[0]) {
                    'i' -> v.toIntOrNull()?.let { putInt(k, it) }
                    'b' -> if (v == "true" || v == "false") putBoolean(k, v == "true")
                    's' -> try {
                        val padded = v + "=".repeat((4 - v.length % 4) % 4)
                        putString(k, String(Base64.decode(padded, Base64.URL_SAFE), Charsets.UTF_8))
                    } catch (e: Exception) {
                        // تجاهل القيمة التالفة
                    }
                    else -> {}
                }
            }
        }
        return true
    }

    // ===== نافذة اختيار لون =====
    private fun colorDialog(title: String, key: String, onDone: () -> Unit) {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(12), dp(20), 0)
        }
        val start = if (prefs.contains(key)) prefs.getInt(key, 0) else 0xFF3F5EFB.toInt()
        val hsv = FloatArray(3)
        Color.colorToHSV(start, hsv)
        val swatch = View(this)
        val hex = EditText(this).apply { hint = "#RRGGBB"; inputType = InputType.TYPE_CLASS_TEXT }
        fun cur(): Int = Color.HSVToColor(hsv)
        fun sync() {
            swatch.setBackgroundColor(cur())
            hex.setText(String.format("#%06X", 0xFFFFFF and cur()))
        }
        fun bar(label: String, max: Int, init: Int, set: (Int) -> Unit) {
            box.addView(TextView(this).apply { text = label })
            val sb = SeekBar(this)
            sb.max = max
            sb.progress = init
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) { if (u) { set(p); sync() } }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            box.addView(sb)
        }
        box.addView(swatch, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(48)))
        bar("الدرجة", 360, hsv[0].toInt()) { hsv[0] = it.toFloat() }
        bar("التشبع", 100, (hsv[1] * 100).toInt()) { hsv[1] = it / 100f }
        bar("السطوع", 100, (hsv[2] * 100).toInt()) { hsv[2] = it / 100f }
        box.addView(hex)
        sync()
        AlertDialog.Builder(this)
            .setTitle(title)
            .setView(box)
            .setPositiveButton("حفظ") { _, _ ->
                val t = hex.text.toString().trim()
                val parsed = try { Color.parseColor(if (t.startsWith("#")) t else "#$t") } catch (e: Exception) { null }
                edit { putInt(key, parsed ?: cur()) }
                onDone()
            }
            .setNeutralButton("افتراضي") { _, _ -> edit { remove(key) }; onDone() }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    private fun learnedDialog() {
        val sug = Suggester(prefs)
        val et = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            minLines = 8
            gravity = Gravity.TOP
            setText(sug.learnedText())
        }
        AlertDialog.Builder(this)
            .setTitle("كلمات تعلّمها الكيبورد (كلمة في كل سطر). احذف أو أضف ما تشاء")
            .setView(et)
            .setPositiveButton("حفظ") { _, _ ->
                sug.setLearnedFromText(et.text.toString())
                edit { }
                Toast.makeText(this, "تم الحفظ", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("إلغاء", null)
            .show()
    }

    override fun onResume() {
        super.onResume()
        updateStatus()
    }

    private fun updateStatus() {
        val sv = statusView ?: return
        val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        val enabled = imm.enabledInputMethodList.any { it.packageName == packageName }
        val current = Settings.Secure.getString(contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD) ?: ""
        val selected = current.startsWith(packageName)
        sv.text = when {
            enabled && selected -> "✅ الكيبورد مُفعّل ومُختار. جاهز للاستخدام"
            enabled -> "🟡 مُفعّل لكنه غير مختار: اضغط «اختيار الكيبورد»"
            else -> "⚪ غير مفعّل بعد: اضغط «تفعيل الكيبورد» ثم فعّل «عربي محوّل»"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("kb", Context.MODE_PRIVATE)
        val ctx = this
        val tablet = resources.configuration.smallestScreenWidthDp >= 600

        val page = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
        }
        val listBody = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(10), dp(14), dp(48))
        }
        var cur: LinearLayout = listBody

        fun lp() = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            .apply { bottomMargin = dp(8) }
        fun body(t: String) = TextView(ctx).apply { text = t; textSize = 14f; setPadding(0, dp(2), 0, dp(8)) }
        fun btn(t: String, onClick: () -> Unit) = MaterialButton(ctx).apply {
            text = t; setOnClickListener { onClick() }
        }
        fun sw(t: String, key: String, def: Boolean) {
            cur.addView(MaterialSwitch(ctx).apply {
                text = t; isChecked = prefs.getBoolean(key, def)
                setOnCheckedChangeListener { _, c -> edit { putBoolean(key, c) } }
            }, lp())
        }
        fun slider(label: String, key: String, lo: Int, hi: Int, def: Int, unit: String = "") {
            val curV = prefs.getInt(key, def).coerceIn(lo, hi)
            val tv = TextView(ctx).apply { textSize = 14f; text = "$label: $curV$unit" }
            cur.addView(tv)
            val sb = SeekBar(ctx)
            sb.max = hi - lo
            sb.progress = curV - lo
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    tv.text = "$label: ${p + lo}$unit"
                    if (u) edit { putInt(key, p + lo) }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            cur.addView(sb, lp())
        }
        fun spinner(label: String, key: String, items: List<String>, def: Int) {
            cur.addView(body(label))
            val sp = Spinner(ctx)
            sp.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, items)
            sp.setSelection(prefs.getInt(key, def).coerceIn(0, items.size - 1))
            sp.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                    if (pos != prefs.getInt(key, def)) edit { putInt(key, pos) }
                }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
            cur.addView(sp, lp())
        }
        fun preset(name: String, vararg v: Pair<String, Int?>) {
            cur.addView(btn(name) {
                edit { for ((k, x) in v) { if (x == null) remove(k) else putInt(k, x) } }
                recreate()
            }, lp())
        }
        fun colorRow(label: String, key: String) {
            val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val tv = TextView(ctx).apply { text = label; textSize = 15f }
            val swatch = View(ctx)
            fun paint() {
                swatch.setBackgroundColor(if (prefs.contains(key)) prefs.getInt(key, 0) else 0xFF9E9E9E.toInt())
            }
            paint()
            val change = btn("تغيير") { colorDialog(label, key) { paint() } }
            row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(swatch, LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(8); marginStart = dp(8) })
            row.addView(change, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            cur.addView(row, lp())
        }
        fun bgSection(heading: String, suffix: String, rev: Boolean) {
            cur.addView(TextView(ctx).apply { text = heading; textSize = 15f; setTypeface(typeface, Typeface.BOLD); setPadding(0, dp(8), 0, dp(4)) })
            spinner("نوع الخلفية", "bgmode$suffix", listOf("لون الثيم", "تدرّج لوني", "صورة من المعرض"), 0)
            spinner("التدرّج", "bggrad$suffix", Backgrounds.NAMES, 0)
            cur.addView(btn("اختيار صورة من المعرض") { if (rev) pickImageR.launch("image/*") else pickImage.launch("image/*") }, lp())
            cur.addView(btn("حذف الصورة") {
                BgImage.delete(ctx, rev)
                edit { putInt("bgmode$suffix", 0) }
                recreate()
            }, lp())
            slider("تعتيم الصورة", "bgdim$suffix", 0, 80, 30, "%")
        }

        /** قسم قابل للطي داخل بطاقة. */
        fun section(titleText: String, emoji: String, expanded: Boolean, build: () -> Unit) {
            val card = MaterialCardView(ctx).apply {
                radius = dp(16).toFloat()
                cardElevation = 0f
                strokeWidth = dp(1)
                setStrokeColor(0x33808080)
            }
            val inner = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(8), dp(16), dp(8))
            }
            val header = TextView(ctx).apply {
                textSize = 17f
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, dp(10), 0, dp(10))
            }
            val content = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                visibility = if (expanded) View.VISIBLE else View.GONE
                setPadding(0, 0, 0, dp(6))
            }
            fun setHeader() {
                header.text = (if (content.visibility == View.VISIBLE) "▾  " else "◂  ") + emoji + "  " + titleText
            }
            setHeader()
            header.setOnClickListener {
                content.visibility = if (content.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                setHeader()
            }
            inner.addView(header)
            inner.addView(content)
            card.addView(inner)
            val prev = cur
            cur = content
            build()
            cur = prev
            listBody.addView(card, lp())
        }

        // ===== المعاينة الثابتة في الأعلى =====
        val cfg0 = KbConfig.load(prefs, ctx)
        val frame = BgLinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        frame.applyBg(cfg0, previewRev)
        val pv = KeyboardView(ctx, cfg0)
        frame.addView(pv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        previewFrame = frame
        preview = pv
        val pvCard = MaterialCardView(ctx).apply {
            radius = dp(16).toFloat()
            cardElevation = dp(3).toFloat()
        }
        val pvBox = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        val pvHead = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(4), dp(8), dp(4))
        }
        val pvTitle = TextView(ctx).apply { text = "▾  معاينة مباشرة"; textSize = 15f; setTypeface(typeface, Typeface.BOLD) }
        pvTitle.setOnClickListener {
            frame.visibility = if (frame.visibility == View.VISIBLE) View.GONE else View.VISIBLE
            pvTitle.text = (if (frame.visibility == View.VISIBLE) "▾  " else "◂  ") + "معاينة مباشرة"
        }
        pvHead.addView(pvTitle, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        pvHead.addView(btn("عادي") { previewRev = false; previewFrame?.applyBg(KbConfig.load(prefs, ctx), false) })
        pvHead.addView(btn("معكوس") { previewRev = true; previewFrame?.applyBg(KbConfig.load(prefs, ctx), true) })
        pvBox.addView(pvHead)
        pvBox.addView(frame)
        pvCard.addView(pvBox)
        page.addView(pvCard, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            setMargins(dp(10), dp(8), dp(10), dp(4))
        })

        // ===== الأقسام =====
        section("ابدأ هنا", "🚀", true) {
            val st = TextView(ctx).apply { textSize = 15f; setPadding(0, dp(4), 0, dp(8)) }
            statusView = st
            cur.addView(st)
            cur.addView(body("يكتب بالعربية بحروف متصلة بترتيب مقلوب، فتظهر سليمة في التطبيقات والألعاب التي لا تدعم العربية (Genshin، Minecraft، Notion، Photoshop…)."))
            cur.addView(btn("1) تفعيل الكيبورد") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }, lp())
            cur.addView(btn("2) اختيار الكيبورد") {
                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            }, lp())
            cur.addView(EditText(ctx).apply { hint = "جرّب الكتابة هنا"; minLines = 2; gravity = Gravity.TOP }, lp())
        }

        section("الثيم والمظهر", "🎨", false) {
            cur.addView(body("ثيمات جاهزة: اختر واحداً ثم اضغط تطبيق (يغيّر الألوان وشكل المفاتيح والخلفية)."))
            var chosenReady = 0
            val readySpinner = Spinner(ctx)
            readySpinner.adapter = ArrayAdapter(ctx, android.R.layout.simple_spinner_dropdown_item, readyThemes.map { it.first })
            readySpinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) { chosenReady = pos }
                override fun onNothingSelected(p: AdapterView<*>?) {}
            }
            cur.addView(readySpinner, lp())
            cur.addView(btn("تطبيق الثيم الجاهز") {
                applyThemeData(readyThemes[chosenReady].second)
                recreate()
            }, lp())
            spinner("وضع الألوان", "theme", listOf("حسب النظام", "فاتح", "داكن", "أسود تماماً (AMOLED)"), 0)
            spinner("لون التمييز", "accent", listOf("أزرق", "أخضر", "وردي", "بنفسجي", "برتقالي", "سماوي"), 5)
            spinner("شكل المفاتيح", "kstyle", listOf("ناعم متدرّج", "مسطّح", "حدود فقط", "زجاجي"), 0)
            sw("حروف عريضة", "bold", false)
            slider("استدارة المفاتيح", "radius", 0, 24, 10, " dp")
            slider("المسافة بين المفاتيح", "gap", 2, 12, 6, " dp")
            slider("حجم الخط", "font", 80, 140, 100, "%")
            slider("شفافية المفاتيح (قلّلها لتظهر الخلفية)", "keyalpha", 30, 100, 100, "%")
            sw("مفاتيح الوظائف بيضاوية (حذف، إدخال، ؟123)", "fround", true)
            sw("حافة سفلية للمفاتيح (مع الشكل المتدرّج)", "edge", true)
            sw("إظهار حرف أو رمز البدائل الصغير على المفاتيح", "hints", true)
            sw("فقاعة تكبير الحرف عند الضغط", "preview", true)
        }

        section("ألوان مخصصة", "🖌", false) {
            cur.addView(body("اختر أي لون، أو اضغط «افتراضي» للرجوع إلى لون الثيم."))
            colorRow("لون المفاتيح", "c_key")
            colorRow("لون مفاتيح الوظائف", "c_func")
            colorRow("لون الخلفية", "c_bg")
            colorRow("لون التمييز", "c_accent")
            colorRow("لون النص", "c_text")
        }

        section("الخلفية", "🖼", false) {
            sw("خلفية مختلفة للكتابة المعكوسة (تتغير عند الضغط على زر معكوس)", "bgsplit", false)
            bgSection("خلفية الكتابة العادية (وهي الخلفية الوحيدة إن لم تفعّل الخيار أعلاه)", "", false)
            bgSection("خلفية الكتابة المعكوسة", "_r", true)
        }

        section("الأبعاد والموضع", "📐", false) {
            cur.addView(body("حرّك المنزلقات وراقب المعاينة في الأعلى؛ التغيير فوري وسلس."))
            slider("ارتفاع المفاتيح على التابلت", "height", 40, 76, 56, " dp")
            slider("ارتفاع المفاتيح على الهاتف", "height_p", 34, 60, 44, " dp")
            slider("عرض الكيبورد", "width", 50, 100, 100, "%")
            slider("موضع الكيبورد (0 يسار … 100 يمين)", "hpos", 0, 100, 50, "")
            slider("رفع الكيبورد عن الحافة السفلية", "bpad", 0, 48, 0, " dp")
            sw("كيبورد منقسم (مناسب للتابلت)", "split", false)
            slider("عرض الفراغ الأوسط", "splitgap", 10, 40, 20, "%")
            sw("قلب أماكن مفاتيح الحذف والإدخال", "flip", false)
            sw("إظهار سطر المعاينة فوق الكيبورد", "prow", tablet)
        }

        section("الشاشة والاتجاه (مهم للوضع الأفقي)", "📱", false) {
            val info = TextView(ctx).apply { textSize = 13f; setPadding(0, dp(2), 0, dp(8)) }
            screenInfoView = info
            cur.addView(info)
            cur.addView(body("يتعرّف الكيبورد على أبعاد شاشتك واتجاهها، ويحدّ ارتفاعه بنسبة من الشاشة حتى لا يغطيها، خاصة في الوضع الأفقي. لكل اتجاه إعداداته."))
            sw("التكيّف التلقائي مع الشاشة (يصغّر المفاتيح عند الحاجة)", "autofit", true)
            slider("أقصى ارتفاع للكيبورد في الوضع العمودي (% من الشاشة)", "maxh_p", 30, 70, 50, "%")
            slider("أقصى ارتفاع للكيبورد في الوضع الأفقي (% من الشاشة)", "maxh_l", 25, 70, 50, "%")
            slider("عرض الكيبورد في الوضع الأفقي", "width_l", 40, 100, if (tablet) 100 else 80, "%")
            slider("موضع الكيبورد في الوضع الأفقي (0 يسار … 100 يمين)", "hpos_l", 0, 100, 50, "")
            sw("صف الأرقام في الوضع الأفقي على الهاتف", "numbers_l", false)
            cur.addView(btn("تطبيق التوصية لهذه الشاشة") { applyScreenRecommendation() }, lp())
            cur.addView(body("لرؤية أثر الإعدادات الأفقية أدر الجهاز أفقياً؛ تتحدث المعاينة في الأعلى تلقائياً."))
        }

        section("التخطيطات والأرقام", "⌨", false) {
            spinner("تخطيط الحروف العربية", "arlayout",
                listOf("حديث (الافتراضي)", "Windows القياسي (101)", "أبجدي (حسب ترتيب الحروف)", "صوتي (QWERTY)", "فارسي (ISIRI)"), 0)
            spinner("تخطيط الحروف الإنجليزية", "enlayout", listOf("QWERTY", "AZERTY", "QWERTZ", "Dvorak", "Colemak"), 0)
            sw("صف أرقام مستقل في الأعلى", "numbers", true)
            spinner("شكل الأرقام", "digits", listOf("1 2 3 (لاتيني)", "١ ٢ ٣ (عربي)", "۱ ۲ ۳ (فارسي)", "حسب اللغة (عربي مع العربية، لاتيني مع الإنجليزية)"), 3)
        }

        section("الكتابة الذكية والقاموس", "🧠", false) {
            sw("اقتراح الكلمات (يتعلم من كتابتك ويحفظ ذلك على جهازك فقط)", "suggest", true)
            sw("تصحيح الأخطاء الإملائية الشائعة (هاذا ← هذا). اضغط حذف بعد التصحيح للتراجع عنه", "autofix", true)
            sw("أول حرف كبير تلقائياً في الإنجليزية", "autocap", true)
            sw("مسافتان تعطيان نقطة", "dspace", true)
            slider("تقسيم الأسطر الطويلة: عدد الأحرف في السطر (0 = معطّل)", "wrap", 0, 120, 0, "")
            cur.addView(body("نصيحة: اضغط مطوّلاً على اقتراح بين علامتي اقتباس لإضافته إلى قاموسك الشخصي، أو على كلمة تعلّمها الكيبورد لحذفها."))
            cur.addView(body("قاموسي الشخصي: كلمات تُقترح دائماً بأولوية عالية (كلمة في كل سطر)"))
            val personalEdit = EditText(ctx).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                minLines = 3; gravity = Gravity.TOP
                setText(Suggester(prefs).personalText())
            }
            cur.addView(personalEdit, lp())
            cur.addView(btn("حفظ قاموسي الشخصي") {
                Suggester(prefs).setPersonalFromText(personalEdit.text.toString())
                edit { }
                Toast.makeText(ctx, "تم الحفظ", Toast.LENGTH_SHORT).show()
            }, lp())
            cur.addView(btn("عرض وتعديل الكلمات التي تعلّمها الكيبورد") { learnedDialog() }, lp())
            cur.addView(btn("مسح كل ما تعلّمه الكيبورد") {
                Suggester(prefs).clear()
                edit { }
                Toast.makeText(ctx, "تم المسح", Toast.LENGTH_SHORT).show()
            }, lp())
        }

        section("الأدوات ووضع الكاتب ☕", "🧰", false) {
            cur.addView(body("زر 🧰 في الشريط العلوي يفتح: الحاسبة، وضع الكاتب ☕، التاريخ الميلادي والهجري، الوقت، تراجع وإعادة، تغيير حالة الأحرف، ووضع اليد الواحدة."))
            cur.addView(body("وضع الكاتب يضيف شريطاً لكتابة الروايات والنصوص: علامات اقتباس وأقواس تُفتح وتُغلق بضغطتين، شرطة وحذف وفاصلة وفقرة ومسافة بادئة وحوار، مع عدّاد كلمات وأحرف."))
            sw("تفعيل وضع الكاتب ☕ عند التشغيل", "writer", false)
        }

        section("التحكم والاهتزاز", "🎛", false) {
            sw("تفعيل الكتابة المعكوسة افتراضياً", "convert", true)
            sw("وضع الدفعة: الكتابة في المعاينة ثم الإدراج بزر إدراج أو Enter (الأضمن مع الألعاب)", "deferred", false)
            sw("وضع الألعاب: الحذف بضغطات Backspace (فعّله إن ظهر تكرار أو تشويه في المباشر)", "game", false)
            sw("السحب على مفتاح المسافة لتحريك المؤشر", "swipe", true)
            slider("مدة الضغط المطوّل للبدائل", "longms", 200, 600, 350, " ms")
            slider("سرعة تكرار الحذف (أقل = أسرع)", "repeatms", 20, 100, 45, " ms")
            sw("اهتزاز عند اللمس", "haptic", true)
            slider("قوة الاهتزاز (0 = اهتزاز النظام)", "vibms", 0, 40, 14, " ms")
            sw("صوت عند اللمس", "sound", false)
        }

        section("العبارات الجاهزة", "💬", false) {
            cur.addView(body("كل سطر عبارة تُدرج بضغطة من لوحة 📋 (تبويب العبارات):"))
            val phrasesEdit = EditText(ctx).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                minLines = 3; gravity = Gravity.TOP
                setText((prefs.getString("phrases", "") ?: "").split("\u0001").filter { it.isNotEmpty() }.joinToString("\n"))
            }
            cur.addView(phrasesEdit, lp())
            cur.addView(btn("حفظ العبارات") {
                val list = phrasesEdit.text.toString().split("\n").map { it.trim() }.filter { it.isNotEmpty() }.take(50)
                edit { putString("phrases", list.joinToString("\u0001")) }
                Toast.makeText(ctx, "تم الحفظ", Toast.LENGTH_SHORT).show()
            }, lp())
        }

        section("الثيمات المحفوظة والنسخ الاحتياطي", "💾", false) {
            cur.addView(body("احفظ مظهرك الحالي واستعده لاحقاً، أو شاركه كنص. صور الخلفية لا تُحفظ مع الثيم."))
            val nameEdit = EditText(ctx).apply { hint = "اسم الثيم"; inputType = InputType.TYPE_CLASS_TEXT }
            cur.addView(nameEdit, lp())
            cur.addView(btn("حفظ المظهر الحالي كثيم") {
                val n = cleanName(nameEdit.text.toString())
                if (n.isEmpty()) {
                    Toast.makeText(ctx, "اكتب اسماً للثيم", Toast.LENGTH_SHORT).show()
                } else {
                    writeThemes(readThemes().filter { it.first != n } + Pair(n, themeData()))
                    recreate()
                }
            }, lp())
            for ((name, data) in readThemes()) {
                val row = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
                row.addView(TextView(ctx).apply { text = name; textSize = 16f }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                row.addView(btn("تطبيق") { applyThemeData(data); recreate() })
                row.addView(btn("نسخ") {
                    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("theme", "SKB1|$name|$data"))
                    Toast.makeText(ctx, "تم نسخ الثيم، الصقه لمن تريد مشاركته", Toast.LENGTH_SHORT).show()
                })
                row.addView(btn("حذف") {
                    writeThemes(readThemes().filter { it.first != name })
                    recreate()
                })
                cur.addView(row, lp())
            }
            val importEdit = EditText(ctx).apply { hint = "الصق نص ثيم هنا (يبدأ بـ SKB1)"; inputType = InputType.TYPE_CLASS_TEXT }
            cur.addView(importEdit, lp())
            cur.addView(btn("استيراد ثيم") {
                val parts = importEdit.text.toString().trim().split("|")
                if (parts.size == 3 && parts[0] == "SKB1") {
                    val n = cleanName(parts[1]).ifEmpty { "ثيم مستورد" }
                    writeThemes(readThemes().filter { it.first != n } + Pair(n, parts[2]))
                    applyThemeData(parts[2])
                    recreate()
                } else {
                    Toast.makeText(ctx, "النص غير صالح", Toast.LENGTH_SHORT).show()
                }
            }, lp())
            cur.addView(body("نسخة احتياطية كاملة: كل إعداداتك وقاموسك وعباراتك في نص واحد، تحفظه عند إعادة التثبيت."))
            cur.addView(btn("نسخ نسخة احتياطية كاملة") {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("skb-backup", exportAll()))
                Toast.makeText(ctx, "تم النسخ. الصقه في ملاحظة لتحفظه", Toast.LENGTH_LONG).show()
            }, lp())
            val backupEdit = EditText(ctx).apply { hint = "الصق نص النسخة الاحتياطية هنا (يبدأ بـ SKBALL1)"; inputType = InputType.TYPE_CLASS_TEXT }
            cur.addView(backupEdit, lp())
            cur.addView(btn("استعادة النسخة الاحتياطية") {
                if (importAll(backupEdit.text.toString())) {
                    Toast.makeText(ctx, "تمت الاستعادة", Toast.LENGTH_SHORT).show()
                    recreate()
                } else {
                    Toast.makeText(ctx, "النص غير صالح", Toast.LENGTH_SHORT).show()
                }
            }, lp())
        }

        section("المحوّل (مثل الموقع)", "🔁", false) {
            val input = EditText(ctx).apply {
                hint = "الصق أو اكتب نصاً عربياً"
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                minLines = 3; gravity = Gravity.TOP
            }
            val output = TextView(ctx).apply { textSize = 18f; setTextIsSelectable(true); setPadding(0, dp(8), 0, dp(8)) }
            input.addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) { output.text = ArabicShaper.shape(s?.toString().orEmpty()) }
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
            cur.addView(input, lp())
            cur.addView(output, lp())
            cur.addView(btn("نسخ النص المحوّل") {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("shaped", output.text))
                Toast.makeText(ctx, "تم النسخ", Toast.LENGTH_SHORT).show()
            }, lp())
            cur.addView(body("يظهر الناتج هنا مبعثراً لأن هذا التطبيق يدعم العربية؛ الغرض منه اللصق في التطبيقات التي لا تدعمها."))
        }

        section("أنماط الحجم الجاهزة وإعادة الضبط", "♻", false) {
            preset("الافتراضي", "radius" to null, "gap" to null, "height" to null, "height_p" to null, "font" to null, "width" to null, "hpos" to null, "bpad" to null, "keyalpha" to null)
            preset("يد واحدة (يمين)", "width" to 65, "hpos" to 100, "height" to 60, "height_p" to 46)
            preset("يد واحدة (يسار)", "width" to 65, "hpos" to 0, "height" to 60, "height_p" to 46)
            preset("كبير ومريح", "height" to 68, "height_p" to 52, "font" to 115, "gap" to 8, "radius" to 14, "width" to 100)
            preset("مدمج", "height" to 46, "height_p" to 38, "font" to 90, "gap" to 4, "radius" to 8, "width" to 100)
            cur.addView(btn("إعادة ضبط كل الإعدادات") {
                edit { clear() }
                recreate()
            }, lp())
        }

        val scroll = ScrollView(ctx).apply { addView(listBody) }
        page.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(page)
        updateStatus()
        updateScreenInfo()
    }
}
