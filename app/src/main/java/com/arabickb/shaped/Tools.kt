package com.arabickb.shaped

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import kotlin.math.abs

interface ToolsActions {
    fun openCalculator()
    fun toggleWriter()
    fun isWriter(): Boolean
    fun insertDate(kind: Int)
    fun changeCase(mode: Int)
    fun undo()
    fun redo()
    fun oneHand()
    fun openSettings()
}

private fun toolBg(color: Int, r: Float) = GradientDrawable().apply { cornerRadius = r; setColor(color) }

private class Tile(val icon: String, val label: String, val onClick: () -> Unit)

/** قائمة الأدوات: بلاطات كبيرة (حاسبة، وضع الكاتب ☕، التاريخ، تحويل الأحرف، تراجع…). */
class ToolsPanel(
    context: Context,
    private val pal: Palette,
    private val actions: ToolsActions,
) : LinearLayout(context) {
    private val dpx = resources.displayMetrics.density
    private var writerTile: LinearLayout? = null

    init {
        orientation = LinearLayout.VERTICAL
        val tiles = listOf(
            Tile("🧮", "حاسبة") { actions.openCalculator() },
            Tile("☕", "وضع الكاتب") { actions.toggleWriter() },
            Tile("📅", "تاريخ اليوم") { actions.insertDate(0) },
            Tile("🌙", "تاريخ هجري") { actions.insertDate(1) },
            Tile("🕒", "الوقت") { actions.insertDate(2) },
            Tile("↩", "تراجع") { actions.undo() },
            Tile("↪", "إعادة") { actions.redo() },
            Tile("AA", "أحرف كبيرة") { actions.changeCase(0) },
            Tile("aa", "أحرف صغيرة") { actions.changeCase(1) },
            Tile("Aa", "أول حرف كبير") { actions.changeCase(2) },
            Tile("🤚", "يد واحدة") { actions.oneHand() },
            Tile("⚙", "الإعدادات") { actions.openSettings() },
        )
        val grid = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding((6 * dpx).toInt(), (6 * dpx).toInt(), (6 * dpx).toInt(), (6 * dpx).toInt())
        }
        for (chunk in tiles.chunked(4)) {
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (t in chunk) {
                val cell = LinearLayout(context).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    background = toolBg(pal.func, 14 * dpx)
                    setOnClickListener { t.onClick() }
                }
                cell.addView(TextView(context).apply {
                    text = t.icon
                    textSize = 26f
                    gravity = Gravity.CENTER
                    setTextColor(pal.text)
                })
                cell.addView(TextView(context).apply {
                    text = t.label
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(pal.text)
                    typeface = Typeface.DEFAULT_BOLD
                })
                if (t.icon == "☕") writerTile = cell
                val lp = LinearLayout.LayoutParams(0, (78 * dpx).toInt(), 1f)
                lp.setMargins((4 * dpx).toInt(), (4 * dpx).toInt(), (4 * dpx).toInt(), (4 * dpx).toInt())
                row.addView(cell, lp)
            }
            grid.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
        val sv = ScrollView(context).apply { addView(grid) }
        addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT))
        setWriterActive(actions.isWriter())
    }

    fun setWriterActive(on: Boolean) {
        writerTile?.background = toolBg(if (on) pal.accent else pal.func, 14 * dpx)
        val label = writerTile?.getChildAt(1) as? TextView
        label?.setTextColor(if (on) pal.onAccent else pal.text)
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
            return postfix()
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
        val hasOp = expr.any { it in "+-×÷%()" }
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
                if (justEvaluated && label.length == 1 && (label[0] in '0'..'9' || label == ".")) expr.setLength(0)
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
