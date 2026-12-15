package com.arabickb.shaped

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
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
import android.widget.HorizontalScrollView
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
import com.google.android.material.color.MaterialColors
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
        "theme", "accent", "radius", "gap", "font", "keyalpha", "height", "height_p", "width", "hpos", "bpad", "digits", "splitgap", "kstyle", "depth",
        "c_key", "c_func", "c_bg", "c_accent", "c_text", "bgmode", "bggrad", "bgdim", "bgmode_r", "bggrad_r", "bgdim_r",
    )
    private val themeBools = listOf("fround", "edge", "hints", "preview", "flip", "numbers", "split", "bgsplit", "prow", "bold")

    /** معرض الثيمات: تصنيفات، شبكة بثلاثة أعمدة، ومولّد ثيم عشوائي. */
    private fun themeGallery(): View {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val chips = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fun show(filter: Int) {
            grid.removeAllViews()
            val list = ReadyThemes.ALL.filter {
                when (filter) {
                    1 -> it.data.startsWith("theme=1;")
                    2 -> !it.data.startsWith("theme=1;")
                    3 -> "bgmode=1" in it.data
                    4 -> "kstyle=5" in it.data || "kstyle=2" in it.data
                    else -> true
                }
            }
            val current = prefs.getString("theme_name", "")
            for (chunk in list.chunked(3)) {
                val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
                for (t in chunk) {
                    val col = card(t.name == current) { useTheme(t.name, t.data) }
                    col.addView(ThemeSwatch(this, t), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(64)))
                    col.addView(TextView(this).apply {
                        text = if (t.name == current) "✓ " + t.name else t.name
                        textSize = 12f
                        gravity = Gravity.CENTER
                        maxLines = 1
                    })
                    row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                }
                repeat(3 - chunk.size) { row.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f)) }
                grid.addView(row)
            }
        }
        for ((i, name) in listOf("الكل", "فاتح", "داكن", "متدرّج", "مضيء").withIndex()) {
            chips.addView(TextView(this).apply {
                text = name
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(0, dp(10), 0, dp(10))
                setOnClickListener { v ->
                    for (j in 0 until chips.childCount) chips.getChildAt(j).alpha = 0.5f
                    v.alpha = 1f
                    show(i)
                }
                alpha = if (i == 0) 1f else 0.5f
                background = GradientDrawable().apply { cornerRadius = dp(20).toFloat(); setColor(0x22808080) }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { setMargins(dp(2), dp(4), dp(2), dp(6)) })
        }
        val random = TextView(this).apply {
            text = "🎲 ولّد لي ثيماً عشوائياً"
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, dp(10))
            setOnClickListener { useTheme("عشوائي", randomTheme()) }
        }
        root.addView(random)
        root.addView(chips)
        root.addView(grid)
        show(0)
        return root
    }

    /** شبكة معاينات لأشكال المفاتيح. */
    private fun shapePicker(): View {
        val names = listOf("ناعم", "مسطّح", "حدود", "زجاجي", "ثلاثي الأبعاد", "توهّج", "متدرّج", "كبسولة", "بسيط")
        val grid = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val selected = prefs.getInt("kstyle", 0)
        for (chunk in names.indices.chunked(3)) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (i in chunk) {
                val sample = ThemeDef(names[i], "kstyle=$i;radius=12", 0xFF17191E.toInt(), 0xFF3A3F4B.toInt(), 0xFF5B7CFA.toInt(), 0xFFFFFFFF.toInt())
                val col = card(i == selected) {
                    prefs.edit().putInt("kstyle", i).putLong("stamp", System.currentTimeMillis()).apply()
                    recreate()
                }
                col.addView(ThemeSwatch(this, sample), LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(58)))
                col.addView(TextView(this).apply {
                    text = if (i == selected) "✓ " + names[i] else names[i]
                    textSize = 12f
                    gravity = Gravity.CENTER
                })
                row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            grid.addView(row)
        }
        return grid
    }

    /** بطاقة قابلة للضغط، بإطار أزرق إن كانت المختارة. */
    private fun card(on: Boolean, click: () -> Unit): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(5), dp(5), dp(5), dp(5))
        if (on) background = GradientDrawable().apply { cornerRadius = dp(16).toFloat(); setColor(0x225B7CFA); setStroke(dp(2), 0xFF5B7CFA.toInt()) }
        setOnClickListener { click() }
    }

    private fun useTheme(name: String, data: String) {
        applyThemeData(data, keepLayout = true)
        prefs.edit().putString("theme_name", name).apply()
        Toast.makeText(this, "طُبّق ثيم «$name»", Toast.LENGTH_SHORT).show()
        recreate()
    }

    /** ألوان متناسقة من درجة لون عشوائية، داكنة أو فاتحة. */
    private fun randomTheme(): String {
        val hue = (0..359).random().toFloat()
        val dark = listOf(true, false).random()
        fun hsv(s: Float, v: Float) = android.graphics.Color.HSVToColor(floatArrayOf(hue, s, v))
        val bg = if (dark) hsv(0.45f, 0.10f) else hsv(0.12f, 0.94f)
        val key = if (dark) hsv(0.40f, 0.20f) else hsv(0.02f, 1f)
        val func = if (dark) hsv(0.40f, 0.28f) else hsv(0.20f, 0.87f)
        val accent = if (dark) hsv(0.55f, 0.95f) else hsv(0.80f, 0.55f)
        val text = if (dark) hsv(0.06f, 0.97f) else hsv(0.50f, 0.18f)
        return "theme=${if (dark) 2 else 1};kstyle=${listOf(0, 1, 4, 6, 7).random()};radius=${(6..18).random()};c_bg=$bg;c_key=$key;c_func=$func;c_accent=$accent;c_text=$text"
    }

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

    private val layoutKeys = setOf("height", "height_p", "width", "hpos", "bpad", "digits", "splitgap", "font",
        "numbers", "split", "flip", "preview", "prow", "hints", "bold")

    private fun applyThemeData(d: String, keepLayout: Boolean = false) {
        edit {
            for (k in themeInts) if (!keepLayout || k !in layoutKeys) remove(k)
            for (k in themeBools) if (!keepLayout || k !in layoutKeys) remove(k)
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
    /** لوحة سفلية: معاينة، شبكة ألوان بدرجاتها، ورمز اختياري. */
    private fun colorDialog(title: String, key: String, onDone: () -> Unit) {
        var chosen = if (prefs.contains(key)) prefs.getInt(key, 0) else 0xFF3F5EFB.toInt()
        val sheet = com.google.android.material.bottomsheet.BottomSheetDialog(this)
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(24))
        }
        val preview = TextView(this).apply { textSize = 18f; gravity = Gravity.CENTER; text = title }
        val hex = EditText(this).apply { textSize = 14f; gravity = Gravity.CENTER; inputType = InputType.TYPE_CLASS_TEXT }
        fun show(color: Int) {
            chosen = color
            preview.background = GradientDrawable().apply { cornerRadius = dp(18).toFloat(); setColor(color) }
            preview.setTextColor(if (Color.luminance(color) > 0.4f) Color.BLACK else Color.WHITE)
            hex.setText(String.format("#%06X", 0xFFFFFF and color))
        }
        box.addView(preview, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(64)))
        val hues = listOf(0f, 28f, 48f, 130f, 175f, 215f, 265f, 325f)
        val shades = listOf(0.18f to 1f, 0.45f to 1f, 0.75f to 0.95f, 0.85f to 0.7f, 0.8f to 0.4f)
        val rows = listOf(listOf("FFFFFF", "E5E7EB", "C4C8CF", "9CA3AF", "6B7280", "374151", "18181B", "000000").map { Color.parseColor("#$it") }) +
            shades.map { (sat, value) -> hues.map { Color.HSVToColor(floatArrayOf(it, sat, value)) } }
        for (line in rows) {
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            for (color in line) {
                val dot = View(this).apply {
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(color); setStroke(dp(1), 0x55808080) }
                    setOnClickListener { show(color) }
                }
                row.addView(dot, LinearLayout.LayoutParams(0, dp(34), 1f).apply { setMargins(dp(3), dp(7), dp(3), 0) })
            }
            box.addView(row)
        }
        box.addView(hex)
        show(chosen)
        fun action(label: String, f: () -> Unit) = MaterialButton(this).apply { text = label; setOnClickListener { f() } }
        box.addView(action("حفظ") {
            val t = hex.text.toString().trim().removePrefix("#")
            val typed = try { Color.parseColor("#$t") } catch (e: Exception) { null }
            edit { putInt(key, typed ?: chosen) }
            sheet.dismiss()
            onDone()
        })
        box.addView(action("لون الثيم الافتراضي") { edit { remove(key) }; sheet.dismiss(); onDone() })
        sheet.setContentView(android.widget.ScrollView(this).apply { addView(box) })
        sheet.show()
    }

    /** يعرض حجم القواميس وما تعلّمه الكيبورد. */
    private fun dictStats() {
        fun count(name: String): Int = try {
            assets.open(name).bufferedReader(Charsets.UTF_8).useLines { seq -> seq.count { l -> l.isNotBlank() && !l.startsWith("#") } }
        } catch (e: Exception) {
            0
        }
        val learned = Suggester(prefs).learnedCount()
        val msg = "العربية: ${count("words_ar.txt")} كلمة\nالإنجليزية: ${count("words_en.txt")} كلمة\n" +
            "تنبؤ الكلمة التالية: ${count("next_ar.txt") + count("next_en.txt")} سطراً\nمرادفات: ${count("synonyms.txt")} مجموعة\n" +
            "إيموجي مقترحة بالكلمات: ${count("emoji_keywords.txt")} رمزاً\nكلمات تعلّمها الكيبورد منك: $learned\nكلمات رائجة: ${count("extra_ar.txt") + count("extra_en.txt")}\nكلمات إضافية: ${count("more_ar.txt") + count("more_en.txt")}"
        AlertDialog.Builder(this).setTitle("إحصاءات القاموس").setMessage(msg).setPositiveButton("حسناً", null).show()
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
        val cOnVar = MaterialColors.getColor(ctx, com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF666666.toInt())
        val cPrimary = MaterialColors.getColor(ctx, com.google.android.material.R.attr.colorPrimary, 0xFF3F5EFB.toInt())
        val cPrimaryC = MaterialColors.getColor(ctx, com.google.android.material.R.attr.colorPrimaryContainer, 0xFFE0E0FF.toInt())
        val cOnPrimaryC = MaterialColors.getColor(ctx, com.google.android.material.R.attr.colorOnPrimaryContainer, 0xFF000000.toInt())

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
        fun body(t: String) = TextView(ctx).apply {
            text = t; textSize = 13f; setTextColor(cOnVar); setLineSpacing(0f, 1.15f); setPadding(0, dp(2), 0, dp(8))
        }
        fun btn(t: String, onClick: () -> Unit) = MaterialButton(ctx, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = t; setOnClickListener { onClick() }
        }
        fun primaryBtn(t: String, onClick: () -> Unit) = MaterialButton(ctx).apply {
            text = t; setOnClickListener { onClick() }
        }
        fun subhead(t: String) = TextView(ctx).apply {
            text = t; textSize = 14f; setTypeface(typeface, Typeface.BOLD); setTextColor(cPrimary); setPadding(0, dp(12), 0, dp(4))
        }
        fun sw(t: String, key: String, def: Boolean) {
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(14), dp(6), dp(14), dp(6))
                background = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(0x14808080) }
            }
            val s = MaterialSwitch(ctx).apply {
                isChecked = prefs.getBoolean(key, def)
                setOnCheckedChangeListener { _, c -> edit { putBoolean(key, c) } }
            }
            row.addView(TextView(ctx).apply { text = t; textSize = 14f }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
            row.addView(s)
            row.setOnClickListener { s.toggle() }
            cur.addView(row, lp())
        }
        fun slider(label: String, key: String, lo: Int, hi: Int, def: Int, unit: String = "") {
            val curV = prefs.getInt(key, def).coerceIn(lo, hi)
            val head = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
            val chip = TextView(ctx).apply {
                textSize = 12f
                setTypeface(typeface, Typeface.BOLD)
                setTextColor(cOnPrimaryC)
                background = GradientDrawable().apply { cornerRadius = dp(10).toFloat(); setColor(cPrimaryC) }
                setPadding(dp(8), dp(2), dp(8), dp(2))
                text = "$curV$unit"
            }
            head.addView(TextView(ctx).apply { textSize = 14f; text = label }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dp(8) })
            head.addView(chip)
            cur.addView(head)
            val sb = SeekBar(ctx)
            sb.max = hi - lo
            sb.progress = curV - lo
            sb.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(s: SeekBar?, p: Int, u: Boolean) {
                    chip.text = "${p + lo}$unit"
                    if (u) edit { putInt(key, p + lo) }
                }
                override fun onStartTrackingTouch(s: SeekBar?) {}
                override fun onStopTrackingTouch(s: SeekBar?) {}
            })
            cur.addView(sb, lp())
        }
        fun rowBg() = GradientDrawable().apply { cornerRadius = dp(14).toFloat(); setColor(0x14808080) }
        fun spinner(label: String, key: String, items: List<String>, def: Int) {
            fun now() = prefs.getInt(key, def).coerceIn(0, items.size - 1)
            val value = TextView(ctx).apply { textSize = 13f; setTextColor(cPrimary); text = items[now()] }
            val row = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                background = rowBg()
                setPadding(dp(14), dp(10), dp(14), dp(10))
                addView(TextView(ctx).apply { textSize = 14f; text = label })
                addView(value)
                setOnClickListener {
                    com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx)
                        .setTitle(label)
                        .setSingleChoiceItems(items.toTypedArray(), now()) { d, pos ->
                            edit { putInt(key, pos) }
                            value.text = items[pos]
                            d.dismiss()
                        }
                        .show()
                }
            }
            cur.addView(row, lp())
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
                swatch.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(if (prefs.contains(key)) prefs.getInt(key, 0) else 0xFF9E9E9E.toInt())
                    setStroke(dp(2), 0x55808080)
                }
            }
            paint()
            row.setOnClickListener { colorDialog(label, key) { paint() } }
            val change = btn("تغيير") { colorDialog(label, key) { paint() } }
            row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            row.addView(swatch, LinearLayout.LayoutParams(dp(36), dp(36)).apply { marginEnd = dp(8); marginStart = dp(8) })
            row.addView(change, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT))
            cur.addView(row, lp())
        }
        fun bgSection(heading: String, suffix: String, rev: Boolean) {
            cur.addView(subhead(heading))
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

        val allSections = ArrayList<Pair<LinearLayout, () -> Unit>>()

        /** قسم قابل للطي داخل بطاقة؛ فتح قسم يطوي بقية الأقسام ليبقى كل شيء مرتباً. */
        fun section(titleText: String, emoji: String, expanded: Boolean, build: () -> Unit) {
            val card = MaterialCardView(ctx).apply {
                radius = dp(18).toFloat()
                cardElevation = 0f
                strokeWidth = dp(1)
                setStrokeColor(0x33808080)
            }
            val inner = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(14), dp(4), dp(14), dp(4))
            }
            val header = LinearLayout(ctx).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(10), 0, dp(10))
            }
            val icon = TextView(ctx).apply {
                text = emoji
                textSize = 17f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(cPrimaryC) }
            }
            val title = TextView(ctx).apply {
                text = titleText
                textSize = 16f
                setTypeface(typeface, Typeface.BOLD)
            }
            val chev = TextView(ctx).apply { textSize = 18f; setTextColor(cOnVar) }
            header.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)).apply { marginEnd = dp(12) })
            header.addView(title, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            header.addView(chev)
            val content = LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                val saved = prefs.getString("ui_open", null)
                visibility = if (if (saved == null) expanded else saved == titleText) View.VISIBLE else View.GONE
                setPadding(0, 0, 0, dp(6))
            }
            val refresh = { chev.text = if (content.visibility == View.VISIBLE) "⌄" else "‹" }
            refresh()
            allSections.add(Pair(content, refresh))
            header.setOnClickListener {
                val wasOpen = content.visibility == View.VISIBLE
                for (sec in allSections) {
                    sec.first.visibility = View.GONE
                    sec.second()
                }
                if (!wasOpen) content.visibility = View.VISIBLE
                prefs.edit().putString("ui_open", if (wasOpen) "" else titleText).apply()
                card.setStrokeColor(if (wasOpen) 0x33808080 else cOnVar)
                refresh()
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
        page.addView(
            LinearLayout(ctx).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(18), dp(14), dp(18), dp(2))
                addView(TextView(ctx).apply { text = "⌨  mitoboard"; textSize = 22f; setTypeface(typeface, Typeface.BOLD) })
                addView(TextView(ctx).apply { text = "الإعدادات: افتح قسماً من القائمة أدناه، والمعاينة تتحدث فوراً"; textSize = 12.5f; setTextColor(cOnVar) })
            },
            LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT),
        )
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
            cur.addView(primaryBtn("📐 تعديل حجم الكيبورد بالسحب") { startActivity(Intent(ctx, ResizeActivity::class.java)) }, lp())
            cur.addView(EditText(ctx).apply { hint = "جرّب الكتابة هنا"; minLines = 2; gravity = Gravity.TOP }, lp())
        }

        section("الثيم والمظهر", "🎨", false) {
            cur.addView(body("اضغط على أي ثيم لتطبيقه فوراً؛ يبقى حجم الكيبورد وتخطيطه كما ضبطتهما."))
            cur.addView(themeGallery(), lp())
        }

        section("الأشكال والمفاتيح", "🔷", false) {
            spinner("وضع الألوان", "theme", listOf("حسب النظام", "فاتح", "داكن", "أسود تماماً (AMOLED)"), 0)
            spinner("لون التمييز", "accent", listOf("أزرق", "أخضر", "وردي", "بنفسجي", "برتقالي", "سماوي"), 5)
            cur.addView(shapePicker())
            slider("عمق المفتاح (للشكل ثلاثي الأبعاد)", "depth", 1, 6, 3, " dp")
            spinner("الشريط السفلي تحت الكيبورد", "navmode", listOf("مدمج مع الخلفية (يختفي)", "بلون مخصص", "ظاهر بالأبيض"), 0)
            colorRow("لون الشريط السفلي (مع خيار: بلون مخصص)", "c_nav")
            spinner("شكل مفتاح Enter", "enter_style", listOf("كلاسيكي ↵", "ممتلئ", "مستدير", "نص «إدخال»"), 1)
            sw("تغيير أيقونة Enter حسب الحقل (إرسال / بحث / تم / التالي)", "enter_dyn", true)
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

        section("الأبعاد والموضع", "📐", false) {
            cur.addView(primaryBtn("📐 تعديل الحجم بالسحب والأسهم") { startActivity(Intent(ctx, ResizeActivity::class.java)) }, lp())
            cur.addView(body("تظهر لك معاينة لكيبورد حقيقي تمدّه وتحرّكه بإصبعك أو بالأسهم، ثم تضغط «تأكيد» ليُطبَّق. أو استعمل المنزلقات أدناه والتغيير فوري."))
            cur.addView(subhead("الارتفاع"))
            slider("ارتفاع المفاتيح على التابلت", "height", 40, 76, 56, " dp")
            slider("ارتفاع المفاتيح على الهاتف", "height_p", 34, 60, 44, " dp")
            cur.addView(subhead("العرض والموضع"))
            slider("عرض الكيبورد", "width", 50, 100, 100, "%")
            slider("موضع الكيبورد (0 يسار … 100 يمين)", "hpos", 0, 100, 50, "")
            slider("رفع الكيبورد عن الحافة السفلية", "bpad", 0, 48, 0, " dp")
            cur.addView(subhead("خيارات إضافية"))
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

        section("التخطيطات والأرقام", "⌨", false) {
            spinner("تخطيط الحروف العربية", "arlayout",
                listOf("حديث (الافتراضي)", "Windows القياسي (101)", "أبجدي (حسب ترتيب الحروف)", "صوتي (QWERTY)", "فارسي (ISIRI)"), 0)
            spinner("تخطيط الحروف الإنجليزية", "enlayout", listOf("QWERTY", "AZERTY", "QWERTZ", "Dvorak", "Colemak"), 0)
            sw("صف أرقام مستقل في الأعلى", "numbers", true)
            spinner("شكل الأرقام", "digits", listOf("1 2 3 (لاتيني)", "١ ٢ ٣ (عربي)", "۱ ۲ ۳ (فارسي)", "حسب اللغة (عربي مع العربية، لاتيني مع الإنجليزية)"), 3)
        }

        section("الاقتراح والتصحيح الذكي", "🧠", false) {
            sw("اقتراح الكلمات", "suggest", true)
            sw("فهم سياق الجملة: يرتّب الاقتراحات والتصحيحات حسب الكلمات السابقة", "s_context", true)
            sw("اقتراح الكلمة التالية بعد المسافة", "s_nextword", true)
            sw("اقتراح إيموجي مناسب للكلمة 😀", "s_emoji", true)
            sw("التعلّم من كتابتي (يُحفظ على جهازك فقط)", "s_learn", true)
            slider("عدد الاقتراحات في الصف (أقل من 3 = تلقائي)", "s_max", 0, 6, 0, "")
            slider("حجم خط الاقتراحات (أقل من 11 = تلقائي)", "s_size", 0, 22, 0, "")
            cur.addView(subhead("التصحيح التلقائي"))
            spinner("نمط التصحيح", "fixmode", listOf("إيقاف", "تلقائي فوري أثناء الكتابة", "نافذة تأكيد عند نهاية الجملة"), if (prefs.getBoolean("autofix", true)) 1 else 0)
            cur.addView(body("«تلقائي فوري» يصحح الأخطاء الشائعة (هاذا ← هذا، dont ← don't) عند المسافة، واضغط حذف للتراجع. «نافذة تأكيد» لا يغيّر شيئاً وحده: عند كتابة . ! ؟ تظهر نافذة تعرض الجملة بأخطائها وتحتها الجملة المصححة، فتؤكد أو تلغي أو تختار التصحيح لكل خطأ. وزر «تدقيق الجملة» في الأدوات وفي شريط الكاتب يعمل في كل الأنماط."))
            cur.addView(subhead("ما الذي يفحصه التدقيق؟"))
            sw("قواعد السياق: a/an، then/than، its/it's، your/you're، their/there، أن/إن، على/علي…", "fx_context", true)
            sw("اقتراح الإملاء من القاموس للكلمات المجهولة (مع ترجيح السياق)", "fx_spell", true)
            sw("الهمزات والتاء المربوطة والألف المقصورة", "fx_hamza", true)
            sw("أول حرف كبير في الجملة الإنجليزية", "fx_case", true)
            sw("الكلمات المكررة", "fx_dup", true)
            sw("المسافات وعلامات الترقيم", "fx_spaces", true)
            cur.addView(subhead("الكتابة"))
            sw("أول حرف كبير تلقائياً أثناء الكتابة (الإنجليزية)", "autocap", true)
            sw("مسافتان تعطيان نقطة", "dspace", true)
            sw("تطبيق قواعد الكاتب (، ؛ ؟ … —) في كل التطبيقات لا في وضع الكاتب فقط", "typo_global", false)
            slider("تقسيم الأسطر الطويلة: عدد الأحرف في السطر (0 = معطّل)", "wrap", 0, 120, 0, "")
            cur.addView(subhead("اختصارات النص"))
            sw("تفعيل الاختصارات", "sc_on", true)
            cur.addView(body("سطر لكل اختصار بصيغة: اختصار=النص الكامل. عند كتابة الاختصار ثم مسافة يتحوّل إلى النص."))
            val scEdit = EditText(ctx).apply {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
                minLines = 3; gravity = Gravity.TOP
                setText(prefs.getString("shortcuts", "") ?: "")
            }
            cur.addView(scEdit, lp())
            cur.addView(btn("حفظ الاختصارات") {
                edit { putString("shortcuts", scEdit.text.toString().trim()) }
                Toast.makeText(ctx, "تم الحفظ", Toast.LENGTH_SHORT).show()
            }, lp())
            cur.addView(btn("إضافة أمثلة جاهزة") {
                scEdit.append((if (scEdit.text.isNotEmpty()) "\n" else "") + "سع=السلام عليكم ورحمة الله وبركاته\nجز=جزاك الله خيراً\nانش=إن شاء الله\nتصبح=تصبح على خير\nomw=on my way\nbtw=by the way\nty=thank you")
            }, lp())
            cur.addView(subhead("قاموسي"))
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
            cur.addView(btn("إحصاءات القاموس") { dictStats() }, lp())
            cur.addView(btn("مسح كل ما تعلّمه الكيبورد") {
                Suggester(prefs).clear()
                edit { }
                Toast.makeText(ctx, "تم المسح", Toast.LENGTH_SHORT).show()
            }, lp())
        }

        section("الأدوات", "🧰", false) {
            cur.addView(body("زر الأدوات في الشريط العلوي يفتح شبكة أيقونات: الحاسبة، وضع الكاتب، الوقت والتاريخ (ساعة حيّة)، تراجع وإعادة، تغيير حالة الأحرف، تحويل النص المحدّد إلى حروف متصلة، تحويل الأرقام المحدّدة (لاتيني/عربي/فارسي)، اليد الواحدة (يمين/يسار/كلتا اليدين وتعرض حالتها الحالية)، حجم الكيبورد، الوضع الليلي، تشغيل الاقتراحات، والإعدادات."))
        }

        section("وضع الكاتب ☕", "☕", false) {
            cur.addView(body("شريط خاص بكتابة الروايات والنصوص يظهر فوق الكيبورد: تنصيص وأقواس ذكية، علامات الترقيم، الحوار والفقرات، فاصل المشاهد، تراجع وإعادة، حركة المؤشر، حذف جملة، تدقيق الجملة، مرادفات للكلمة، إضافة كلمة لقاموسك، سباق كتابة بمؤقّت، صف تشكيل، مع عدّاد كلمات وهدف يومي."))
            sw("تفعيل وضع الكاتب", "writer", false)
            cur.addView(subhead("الكتابة الذكية"))
            sw("تنصيص وأقواس ذكية: تفتح وتغلق حسب السياق وتحيط النص المحدد", "w_quotes", true)
            spinner("شكل التنصيص عند ضغط علامة \" من الكيبورد", "w_qstyle", listOf("« »", "“ ”"), 0)
            sw("تحويل , ; ? إلى ، ؛ ؟ بعد الحرف العربي", "w_arpunct", true)
            sw("تحويل ... إلى …", "w_ellipsis", true)
            sw("تحويل -- إلى —", "w_dash", true)
            sw("حذف المسافة قبل علامات الترقيم", "w_spacing", true)
            cur.addView(subhead("الفقرات والحوار"))
            sw("متابعة شرطة الحوار في السطر الجديد (Enter على سطر حوار فارغ ينهي الحوار)", "w_dialogue", true)
            slider("مسافة بادئة تلقائية للفقرة الجديدة", "w_indent", 0, 8, 0, " مسافات")
            cur.addView(subhead("الهدف والإحصاءات"))
            slider("هدف الكلمات اليومي (0 = بدون هدف)", "w_goal", 0, 5000, 0, " كلمة")
            slider("مدة سباق الكتابة ⏱", "w_sprint", 5, 60, 15, " دقيقة")
            cur.addView(body("اضغط على عدّاد الكاتب في الشريط لتبديل العرض: كلمات وأحرف ← الجلسة ← تقدّم الهدف اليومي ← الجمل والفقرات ووقت القراءة."))
            cur.addView(btn("تصفير عدّاد اليوم") {
                edit { putInt("w_today", 0); remove("w_goaldone") }
                Toast.makeText(ctx, "تم التصفير", Toast.LENGTH_SHORT).show()
            }, lp())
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
            slider("مستوى صوت النقر", "soundvol", 5, 100, 60, "%")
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

        section("عن التطبيق", "ℹ", false) {
            cur.addView(body("mitoboard — الإصدار 7.7"))
            cur.addView(body("الجديد في 7.0: اسم وأيقونة جديدان، قاموس نحو 20 ألف كلمة لكل لغة، فهم سياق الجملة في الاقتراح والتصحيح (ثلاثيات من كتابتك + قواعد a/an وأن/إن)، إيموجي مقترحة، اختصارات نص، نافذة تأكيد التصحيح، وتبديلات كثيرة في قسم الاقتراح والتصحيح الذكي."))
            cur.addView(body("الخصوصية: كل ما يتعلمه الكيبورد يبقى على جهازك فقط."))
        }

        section("أنماط الحجم الجاهزة وإعادة الضبط", "♻", false) {
            preset("الافتراضي", "radius" to null, "gap" to null, "height" to null, "height_p" to null, "font" to null, "width" to null, "hpos" to null, "bpad" to null, "keyalpha" to null)
            preset("يد واحدة (يمين)", "width" to 65, "hpos" to 100, "height" to 60, "height_p" to 46)
            preset("يد واحدة (يسار)", "width" to 65, "hpos" to 0, "height" to 60, "height_p" to 46)
            preset("كبير ومريح", "height" to 68, "height_p" to 52, "font" to 115, "gap" to 8, "radius" to 14, "width" to 100)
            preset("مدمج", "height" to 46, "height_p" to 38, "font" to 90, "gap" to 4, "radius" to 8, "width" to 100)
            cur.addView(btn("إعادة ضبط كل الإعدادات") {
                com.google.android.material.dialog.MaterialAlertDialogBuilder(ctx)
                    .setTitle("إعادة ضبط كل شيء؟")
                    .setMessage("سيُمسح كل شيء: الإعدادات والكلمات المتعلَّمة والحافظة والعبارات والمسودة. لا يمكن التراجع.")
                    .setPositiveButton("امسح") { _, _ -> edit { clear() }; recreate() }
                    .setNegativeButton("إلغاء", null)
                    .show()
            }, lp())
        }

        val scroll = ScrollView(ctx).apply { addView(listBody) }
        page.addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(page)
        updateStatus()
        updateScreenInfo()
    }
}
