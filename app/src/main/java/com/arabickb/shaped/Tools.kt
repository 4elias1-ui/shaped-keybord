package com.arabickb.shaped

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.format.DateFormat
import android.text.style.RelativeSizeSpan
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs

interface ToolsActions {
    fun openCalculator()
    fun openClock()
    fun toggleWriter()
    fun isWriter(): Boolean
    fun insertDate(kind: Int)
    fun changeCase(mode: Int)
    fun undo()
    fun redo()
    fun oneHand()
    /** حالة اليد الواحدة الحالية: 0 كلتا اليدين، 1 يمين، 2 يسار، 3 عرض مخصص. */
    fun oneHandMode(): Int
    fun openResize()
    fun toggleNight()
    fun isNight(): Boolean
    fun toggleSuggest()
    fun isSuggestOn(): Boolean
    fun convertSelection()
    fun convertDigits()
    fun proofread()
    fun openSettings()
    /** 0 تنظيف، 1 زخرفة، 2 إحصاء، 3 ترتيب الأسطر، 4 حذف المكرر. */
    fun textTool(kind: Int)
    fun insertPhrase(text: String)
}

private fun toolBg(color: Int, r: Float) = GradientDrawable().apply { cornerRadius = r; setColor(color); setStroke(1, 0x33808080) }

/** تعريف بلاطة: الأيقونة والعنوان والتمييز تُقرأ من دوال حتى تعكس الحالة الحالية في كل مرة تُفتح فيها اللوحة. */
private class TileDef(
    val icon: () -> Ic,
    val label: () -> String,
    val active: () -> Boolean,
    val onClick: () -> Unit,
)

/** قائمة الأدوات: بلاطات بأيقونات مرسومة؛ البلاطات ذات الحالة (اليد الواحدة، الكاتب…) تعرض حالتها الفعلية. */
class ToolsPanel(
    context: Context,
    private val pal: Palette,
    private val actions: ToolsActions,
) : LinearLayout(context) {
    private val dpx = resources.displayMetrics.density

    private class TileView(val box: LinearLayout, val icon: IconView, val label: TextView, val def: TileDef)

    private val tiles = ArrayList<TileView>()
    private lateinit var scroller: ScrollView
    private lateinit var home: View

    init {
        orientation = LinearLayout.VERTICAL
        val defs = listOf(
            TileDef({ Ic.CALC }, { "حاسبة" }, { false }) { actions.openCalculator() },
            TileDef({ Ic.COFFEE }, { "وضع الكاتب" }, { actions.isWriter() }) { actions.toggleWriter() },
            TileDef({ Ic.CLOCK }, { "الوقت والتاريخ" }, { false }) { actions.openClock() },
            TileDef({ Ic.UNDO }, { "تراجع" }, { false }) { actions.undo() },
            TileDef({ Ic.REDO }, { "إعادة" }, { false }) { actions.redo() },
            TileDef({ Ic.TXT_UP }, { "أحرف كبيرة" }, { false }) { actions.changeCase(0) },
            TileDef({ Ic.TXT_LOW }, { "أحرف صغيرة" }, { false }) { actions.changeCase(1) },
            TileDef({ Ic.TXT_CAP }, { "أول حرف كبير" }, { false }) { actions.changeCase(2) },
            TileDef({ Ic.PROOF }, { "تدقيق الجملة" }, { false }) { actions.proofread() },
            TileDef({ Ic.SWAP }, { "تحويل المحدد" }, { false }) { actions.convertSelection() },
            TileDef({ Ic.DIGITS }, { "تحويل الأرقام" }, { false }) { actions.convertDigits() },
            TileDef(
                {
                    when (actions.oneHandMode()) {
                        1 -> Ic.HAND_RIGHT
                        2 -> Ic.HAND_LEFT
                        else -> Ic.HAND_BOTH
                    }
                },
                {
                    when (actions.oneHandMode()) {
                        1 -> "يد واحدة: يمين"
                        2 -> "يد واحدة: يسار"
                        3 -> "عرض مخصص"
                        else -> "كلتا اليدين"
                    }
                },
                { actions.oneHandMode() != 0 },
            ) { actions.oneHand() },
            TileDef({ Ic.RESIZE }, { "حجم الكيبورد" }, { false }) { actions.openResize() },
            TileDef({ Ic.CONTRAST }, { "الوضع الليلي" }, { actions.isNight() }) { actions.toggleNight() },
            TileDef({ Ic.SUGGEST }, { "الاقتراحات" }, { actions.isSuggestOn() }) { actions.toggleSuggest() },
            TileDef({ Ic.PHRASES }, { "عبارات المناسبات" }, { false }) { showPhrases() },
            TileDef({ Ic.CLEAN }, { "تنظيف النص" }, { false }) { actions.textTool(0) },
            TileDef({ Ic.DECOR }, { "زخرفة المحدد" }, { false }) { actions.textTool(1) },
            TileDef({ Ic.STATS }, { "إحصاء المحدد" }, { false }) { actions.textTool(2) },
            TileDef({ Ic.SORT }, { "ترتيب الأسطر" }, { false }) { actions.textTool(3) },
            TileDef({ Ic.UNIQUE }, { "حذف الأسطر المكررة" }, { false }) { actions.textTool(4) },
            TileDef({ Ic.GEAR }, { "الإعدادات" }, { false }) { actions.openSettings() },
        )
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((6 * dpx).toInt(), (6 * dpx).toInt(), (6 * dpx).toInt(), (6 * dpx).toInt())
        }
        val cols = 4
        val groups = defs.groupBy { section(it.label()) }
        for (title in listOf("الكتابة", "تحرير النص", "أدوات مساعدة", "المظهر والإعدادات")) {
          grid.addView(TextView(context).apply {
              text = title
              textSize = 13f
              gravity = Gravity.CENTER
              setTextColor(pal.hint)
          })
          for (chunk in groups[title].orEmpty().chunked(cols)) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (d in chunk) {
                val box = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding((2 * dpx).toInt(), (4 * dpx).toInt(), (2 * dpx).toInt(), (4 * dpx).toInt())
                }
                val iv = IconView(context)
                box.addView(iv, LinearLayout.LayoutParams((30 * dpx).toInt(), (30 * dpx).toInt()))
                val tv = TextView(context).apply {
                    textSize = 11.5f
                    gravity = Gravity.CENTER
                    maxLines = 2
                    typeface = Typeface.DEFAULT_BOLD
                }
                box.addView(tv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
                val tile = TileView(box, iv, tv, d)
                box.setOnClickListener {
                    d.onClick()
                    refresh()
                }
                tiles.add(tile)
                val lp = LinearLayout.LayoutParams(0, (78 * dpx).toInt(), 1f)
                lp.setMargins((4 * dpx).toInt(), (4 * dpx).toInt(), (4 * dpx).toInt(), (4 * dpx).toInt())
                row.addView(box, lp)
            }
            // خانات فارغة لإبقاء الشبكة منتظمة في السطر الأخير
            for (i in chunk.size until cols) {
                val lp = LinearLayout.LayoutParams(0, (78 * dpx).toInt(), 1f)
                lp.setMargins((4 * dpx).toInt(), (4 * dpx).toInt(), (4 * dpx).toInt(), (4 * dpx).toInt())
                row.addView(View(context), lp)
            }
            grid.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
          }
        }
        scroller = ScrollView(context).apply { addView(grid) }
        home = grid
        val sv = scroller
        addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))
        refresh()
    }

    /** يعيد قراءة حالة كل بلاطة (الأيقونة والعنوان والتمييز). تُستدعى عند فتح اللوحة وبعد كل ضغطة. */
    fun refresh() {
        for (t in tiles) {
            val on = t.def.active()
            t.icon.icon = t.def.icon()
            t.icon.tint = if (on) pal.onAccent else pal.text
            t.label.text = t.def.label()
            t.label.setTextColor(if (on) pal.onAccent else pal.text)
            t.box.background = toolBg(if (on) pal.accent else pal.func, 14 * dpx)
        }
    }

    /** يعرض العبارات من assets/phrases.txt: سطر «# قسم» عنوان، وكل سطر آخر عبارة. */
    private fun showPhrases() {
        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        fun row(text: String, header: Boolean, click: (() -> Unit)?) {
            val tv = TextView(context).apply {
                this.text = text
                textSize = if (header) 13f else 16f
                gravity = Gravity.CENTER
                setTextColor(if (header) pal.hint else pal.text)
                setPadding((8 * dpx).toInt(), (10 * dpx).toInt(), (8 * dpx).toInt(), (10 * dpx).toInt())
                if (!header) background = toolBg(pal.func, 12 * dpx)
                if (click != null) setOnClickListener { click() }
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins((8 * dpx).toInt(), (3 * dpx).toInt(), (8 * dpx).toInt(), (3 * dpx).toInt())
            list.addView(tv, lp)
        }
        fun back() {
            scroller.removeAllViews()
            scroller.addView(home)
        }
        row("‹ رجوع للأدوات", false) { back() }
        try {
            context.assets.open("phrases.txt").bufferedReader(Charsets.UTF_8).forEachLine { raw ->
                val line = raw.trim()
                if (line.startsWith("#")) row(line.removePrefix("#").trim(), true, null)
                else if (line.isNotEmpty()) row(line, false) { back(); actions.insertPhrase(line) }
            }
        } catch (e: Exception) {
            row("تعذر تحميل العبارات", true, null)
        }
        scroller.removeAllViews()
        scroller.addView(list)
        scroller.scrollTo(0, 0)
    }

    /** يعيد اللوحة إلى شبكة الأدوات. */
    fun reset() {
        scroller.removeAllViews()
        scroller.addView(home)
        scroller.scrollTo(0, 0)
    }

    private fun section(label: String): String = when (label) {
        "تراجع", "إعادة", "أحرف كبيرة", "أحرف صغيرة", "أول حرف كبير", "تحويل المحدد", "تحويل الأرقام",
        "تنظيف النص", "زخرفة المحدد", "إحصاء المحدد",
        "ترتيب الأسطر", "حذف الأسطر المكررة" -> "تحرير النص"
        "وضع الكاتب", "تدقيق الجملة", "عبارات المناسبات", "الاقتراحات" -> "الكتابة"
        "حاسبة", "الوقت والتاريخ" -> "أدوات مساعدة"
        else -> "المظهر والإعدادات"
    }

    fun setWriterActive(on: Boolean) {
        refresh()
    }
}

/** شاشة الوقت والتاريخ: ساعة حيّة تتحدّث كل ثانية (تتوقف تلقائياً عند إخفائها)، مع أزرار إدراج الوقت أو التاريخ. */
class ClockPanel(
    context: Context,
    private val pal: Palette,
    private val digitStyle: () -> Int,
    private val onInsert: (Int) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {
    private val dpx = resources.displayMetrics.density
    private val timeView = TextView(context)
    private val dateView = TextView(context)
    private val hijriView = TextView(context)
    private var running = false

    private val tick = object : Runnable {
        override fun run() {
            if (!running) return
            update()
            postDelayed(this, 1000L - (System.currentTimeMillis() % 1000L) + 4L)
        }
    }

    private fun conv(s: String): String {
        val st = digitStyle()
        if (st == 0) return s
        val sb = StringBuilder()
        for (ch in s) {
            if (ch in '0'..'9') sb.append(((if (st == 1) 0x0660 else 0x06F0) + (ch - '0')).toChar())
            else sb.append(ch)
        }
        return sb.toString()
    }

    private fun update() {
        val now = java.time.LocalDateTime.now()
        val h24 = DateFormat.is24HourFormat(context)
        val hh = if (h24) now.hour else (if (now.hour % 12 == 0) 12 else now.hour % 12)
        val sb = SpannableStringBuilder(conv(String.format(java.util.Locale.US, "%02d:%02d", hh, now.minute)))
        val from = sb.length
        sb.append(conv(String.format(java.util.Locale.US, ":%02d", now.second)))
        if (!h24) sb.append(if (now.hour < 12) " ص" else " م")
        sb.setSpan(RelativeSizeSpan(0.45f), from, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        timeView.text = sb

        val d = now.toLocalDate()
        dateView.text = conv(DAYS[d.dayOfWeek.value - 1] + "  " + d.dayOfMonth + " " + MONTHS[d.monthValue - 1] + " " + d.year)
        hijriView.text = try {
            val hd = java.time.chrono.HijrahDate.from(d)
            val day = hd.get(java.time.temporal.ChronoField.DAY_OF_MONTH)
            val mon = hd.get(java.time.temporal.ChronoField.MONTH_OF_YEAR)
            val year = hd.get(java.time.temporal.ChronoField.YEAR)
            conv("الموافق $day ${HIJRI[(mon - 1).coerceIn(0, 11)]} $year هـ")
        } catch (e: Exception) {
            ""
        }
    }

    private fun start() {
        if (running) return
        running = true
        removeCallbacks(tick)
        post(tick)
    }

    private fun stop() {
        running = false
        removeCallbacks(tick)
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (isAttachedToWindow && isShown) start() else stop()
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == View.VISIBLE && isShown) start() else stop()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (isShown) start()
    }

    override fun onDetachedFromWindow() {
        stop()
        super.onDetachedFromWindow()
    }

    private fun button(label: String, weight: Float, accent: Boolean, onClick: () -> Unit): TextView = TextView(context).apply {
        text = label
        textSize = 14f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        setTextColor(if (accent) pal.onAccent else pal.text)
        background = toolBg(if (accent) pal.accent else pal.func, 12 * dpx)
        setOnClickListener { onClick() }
        val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight)
        lp.setMargins((3 * dpx).toInt(), (3 * dpx).toInt(), (3 * dpx).toInt(), (3 * dpx).toInt())
        layoutParams = lp
    }

    init {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setPadding((8 * dpx).toInt(), (4 * dpx).toInt(), (8 * dpx).toInt(), (4 * dpx).toInt())

        timeView.apply {
            textSize = 44f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setTextColor(pal.text)
            layoutDirection = View.LAYOUT_DIRECTION_LTR
            textDirection = View.TEXT_DIRECTION_LTR
            includeFontPadding = false
        }
        dateView.apply {
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(pal.accent)
            typeface = Typeface.DEFAULT_BOLD
            textDirection = View.TEXT_DIRECTION_ANY_RTL
        }
        hijriView.apply {
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(pal.hint)
            textDirection = View.TEXT_DIRECTION_ANY_RTL
        }
        val center = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        center.addView(timeView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        center.addView(dateView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = (4 * dpx).toInt() })
        center.addView(hijriView, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { topMargin = (2 * dpx).toInt() })
        val sv = ScrollView(context).apply {
            isFillViewport = true
            addView(center, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))
        }
        addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))

        val actions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("⌨", 0.8f, false) { onClose() })
        actions.addView(button("الوقت", 1.2f, false) { onInsert(2) })
        actions.addView(button("التاريخ", 1.2f, false) { onInsert(0) })
        actions.addView(button("هجري", 1.2f, false) { onInsert(1) })
        actions.addView(button("الاثنان", 1.2f, true) { onInsert(3) })
        addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (46 * dpx).toInt()))
        update()
    }

    companion object {
        private val DAYS = arrayOf("الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت", "الأحد")
        private val MONTHS = arrayOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
        private val HIJRI = arrayOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")
    }
}

/** محرّك حساب آمن (بدون eval): + - × ÷ % وأقواس وأعداد عشرية. */
object Calc {
    private class Parser(val s: String) {
        var i = 0

        fun peek(): Char {
            while (i < s.length && s[i] == ' ') i++
            return if (i < s.length) s[i] else '\u0000'
        }

        fun expr(): Double {
            var v = term()
            while (true) {
                val c = peek()
                if (c == '+') { i++; v += term() }
                else if (c == '-') { i++; v -= term() }
                else break
            }
            return v
        }

        fun term(): Double {
            var v = unary()
            while (true) {
                val c = peek()
                if (c == '*') { i++; v *= unary() }
                else if (c == '/') {
                    i++
                    val d = unary()
                    if (d == 0.0) throw ArithmeticException("div0")
                    v /= d
                } else break
            }
            return v
        }

        fun unary(): Double {
            val c = peek()
            if (c == '-') { i++; return -unary() }
            if (c == '+') { i++; return unary() }
            if (c == '√') { i++; return kotlin.math.sqrt(unary()) }
            val base = postfix()
            if (peek() == '^') { i++; return Math.pow(base, unary()) }
            return base
        }

        fun postfix(): Double {
            var v = primary()
            while (peek() == '%') { i++; v /= 100.0 }
            return v
        }

        fun primary(): Double {
            val c = peek()
            if (c == '(') {
                i++
                val v = expr()
                if (peek() != ')') throw IllegalStateException("paren")
                i++
                return v
            }
            val st = i
            while (i < s.length && (s[i] in '0'..'9' || s[i] == '.')) i++
            if (st == i) throw IllegalStateException("num")
            return s.substring(st, i).toDouble()
        }
    }

    fun eval(raw: String): Double? {
        return try {
            val s = raw.replace('×', '*').replace('÷', '/').replace('−', '-')
            val p = Parser(s)
            val v = p.expr()
            if (p.peek() != '\u0000') null else if (v.isNaN() || v.isInfinite()) null else v
        } catch (e: Exception) {
            null
        }
    }

    fun format(v: Double): String {
        if (abs(v) < 1e15 && v == Math.rint(v)) return v.toLong().toString()
        var t = String.format(java.util.Locale.US, "%.8f", v)
        t = t.trimEnd('0').trimEnd('.')
        return t
    }
}

/** الحاسبة داخل الكيبورد: تدخل النتيجة أو المعادلة كاملة في الحقل. */
class CalcPanel(
    context: Context,
    private val pal: Palette,
    private val digitStyle: () -> Int,
    private val onInsert: (String) -> Unit,
    private val onClose: () -> Unit,
) : LinearLayout(context) {
    private val dpx = resources.displayMetrics.density
    private val expr = StringBuilder()
    private var justEvaluated = false
    private val exprView = TextView(context)
    private val resView = TextView(context)

    private fun conv(s: String): String {
        val st = digitStyle()
        if (st == 0) return s
        val sb = StringBuilder()
        for (ch in s) {
            if (ch in '0'..'9') sb.append((((if (st == 1) 0x0660 else 0x06F0)) + (ch - '0')).toChar())
            else if (ch == '.' && st == 1) sb.append('\u066B')
            else sb.append(ch)
        }
        return sb.toString()
    }

    private fun refresh() {
        exprView.text = if (expr.isEmpty()) "0" else expr.toString()
        val v = Calc.eval(expr.toString())
        val hasOp = expr.any { it in "+-×÷%()^√" }
        resView.text = if (v != null && hasOp) "= " + Calc.format(v) else ""
    }

    private fun press(label: String) {
        when (label) {
            "C" -> { expr.setLength(0); justEvaluated = false }
            "⌫" -> if (expr.isNotEmpty()) expr.setLength(expr.length - 1)
            "=" -> {
                val v = Calc.eval(expr.toString())
                if (v != null) { expr.setLength(0); expr.append(Calc.format(v)); justEvaluated = true }
            }
            else -> {
                if (justEvaluated && label.length == 1 && (label[0] in '0'..'9' || label == "." || label == "√")) expr.setLength(0)
                justEvaluated = false
                expr.append(label)
            }
        }
        refresh()
    }

    private fun button(label: String, weight: Float, accent: Boolean, onClick: () -> Unit): TextView = TextView(context).apply {
        text = label
        textSize = 19f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(if (accent) pal.onAccent else pal.text)
        background = toolBg(if (accent) pal.accent else pal.func, 12 * dpx)
        setOnClickListener { onClick() }
        val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, weight)
        lp.setMargins((3 * dpx).toInt(), (3 * dpx).toInt(), (3 * dpx).toInt(), (3 * dpx).toInt())
        layoutParams = lp
    }

    init {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_LTR
        setPadding((6 * dpx).toInt(), (4 * dpx).toInt(), (6 * dpx).toInt(), (4 * dpx).toInt())
        val display = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_VERTICAL or Gravity.END }
        exprView.textSize = 24f
        exprView.gravity = Gravity.END
        exprView.setTextColor(pal.text)
        exprView.maxLines = 1
        resView.textSize = 15f
        resView.gravity = Gravity.END
        resView.setTextColor(pal.accent)
        display.addView(exprView)
        display.addView(resView)
        addView(display, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1.25f))
        val rows = listOf(
            listOf("C", "⌫", "(", ")", "÷"),
            listOf("√", "^"),
            listOf("7", "8", "9", "%", "×"),
            listOf("4", "5", "6", ".", "−"),
            listOf("1", "2", "3", "0", "+"),
        )
        for (r in rows) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (l in r) row.addView(button(l, 1f, l in listOf("÷", "×", "−", "+")) { press(l) })
            addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        }
        val actions = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(button("⌨", 1f, false) { onClose() })
        actions.addView(button("إدراج النتيجة", 2.2f, false) {
            val v = Calc.eval(expr.toString())
            if (v != null) onInsert(conv(Calc.format(v)))
        })
        actions.addView(button("=", 1f, true) { press("=") })
        actions.addView(button("إدراج المعادلة", 2.2f, false) {
            val v = Calc.eval(expr.toString())
            if (v != null && expr.isNotEmpty()) onInsert(conv(expr.toString() + " = " + Calc.format(v)))
        })
        addView(actions, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        refresh()
    }
}
