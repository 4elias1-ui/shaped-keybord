package com.arabickb.shaped

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.StrikethroughSpan
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * نافذة تأكيد التصحيح: تعرض الجملة كما كُتبت (والأخطاء مظلّلة)، وتحتها الجملة بعد التصحيح،
 * ثم أزرار: تأكيد، اختيار التصحيح (خيار لكل خطأ، أو إبقاؤه كما هو)، إلغاء.
 */
class CorrectionPanel(
    context: Context,
    private val pal: Palette,
    private val onApply: (String) -> Unit,
    private val onCancel: () -> Unit,
) : FrameLayout(context) {
    private val dpx = resources.displayMetrics.density
    private var original = ""
    private var fixes: List<Fix> = emptyList()
    private var expanded = false

    private val titleTv = TextView(context)
    private val origTv = TextView(context)
    private val corrTv = TextView(context)
    private val rows = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val btnChoose = TextView(context)

    private fun dp(v: Float) = (v * dpx).toInt()

    private fun round(color: Int, r: Float) = GradientDrawable().apply { cornerRadius = r * dpx; setColor(color) }

    private fun label(t: String) = TextView(context).apply {
        text = t
        textSize = 11.5f
        setTextColor(pal.hint)
        setPadding(0, dp(6f), 0, dp(2f))
    }

    private fun button(t: String, accent: Boolean, weight: Float, onClick: () -> Unit): TextView = TextView(context).apply {
        text = t
        textSize = 14f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        maxLines = 1
        setTextColor(if (accent) pal.onAccent else pal.text)
        background = round(if (accent) pal.accent else pal.func, 12f)
        setOnClickListener { onClick() }
        layoutParams = LinearLayout.LayoutParams(0, dp(42f), weight).apply { setMargins(dp(3f), dp(6f), dp(3f), 0) }
    }

    init {
        setBackgroundColor(0x99000000.toInt())
        isClickable = true // يمنع وصول اللمس إلى ما تحت النافذة
        val card = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            background = round(pal.bg, 18f)
            setPadding(dp(14f), dp(10f), dp(14f), dp(10f))
        }
        titleTv.apply {
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(pal.text)
        }
        card.addView(titleTv)
        card.addView(label("المكتوب"))
        origTv.apply {
            textSize = 16f
            setTextColor(pal.text)
            background = round(pal.func, 10f)
            setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
            textDirection = View.TEXT_DIRECTION_ANY_RTL
        }
        card.addView(origTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        card.addView(label("بعد التصحيح"))
        corrTv.apply {
            textSize = 16f
            setTextColor(pal.text)
            background = round(pal.func, 10f)
            setPadding(dp(10f), dp(8f), dp(10f), dp(8f))
            textDirection = View.TEXT_DIRECTION_ANY_RTL
        }
        card.addView(corrTv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        card.addView(rows, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        val buttons = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        buttons.addView(button("✓ تأكيد", true, 1.1f) { onApply(corrected()) })
        btnChoose.apply {
            text = "اختيار التصحيح"
            textSize = 14f
            gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            maxLines = 1
            setTextColor(pal.text)
            background = round(pal.func, 12f)
            setOnClickListener { toggleExpanded() }
            layoutParams = LinearLayout.LayoutParams(0, dp(42f), 1.4f).apply { setMargins(dp(3f), dp(6f), dp(3f), 0) }
        }
        buttons.addView(btnChoose)
        buttons.addView(button("✕ إلغاء", false, 0.9f) { onCancel() })
        card.addView(buttons, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val sv = ScrollView(context).apply {
            isFillViewport = true
            addView(
                FrameLayout(context).apply {
                    setPadding(dp(8f), dp(8f), dp(8f), dp(8f))
                    addView(card, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER_VERTICAL))
                },
                ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT),
            )
        }
        addView(sv, LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
    }

    /** يعرض الجملة وتصحيحاتها المقترحة. */
    fun show(text: String, list: List<Fix>) {
        original = text
        fixes = list
        for (f in fixes) f.choice = 0
        expanded = false
        rows.removeAllViews()
        rows.visibility = View.GONE
        btnChoose.text = "اختيار التصحيح"
        titleTv.text = "تدقيق الجملة · ${list.size} " + if (list.size == 1) "ملاحظة" else "ملاحظات"
        renderLines()
    }

    /** الكلمات الخاطئة (إملاء/شائعة) التي اختار المستخدم إبقاءها كما هي. */
    fun keptOriginals(): List<String> =
        fixes.filter { it.choice == -1 && (it.kind == 1 || it.kind == 2) }.map { it.original }

    private fun corrected(): String {
        val sb = StringBuilder()
        var cur = 0
        for (f in fixes) {
            if (f.start < cur) continue
            sb.append(original, cur, f.start)
            sb.append(f.chosen())
            cur = f.end
        }
        sb.append(original, cur, original.length)
        return sb.toString()
    }

    private fun renderLines() {
        val red = 0x55E53935
        val green = 0x5543A047
        val a = SpannableStringBuilder(original)
        val b = SpannableStringBuilder()
        var cur = 0
        for (f in fixes) {
            if (f.start < cur) continue
            b.append(original.substring(cur, f.start))
            // الأصل: نظلّل الخطأ (الفراغات الزائدة بلون أيضاً)
            if (f.end > f.start) {
                a.setSpan(BackgroundColorSpan(red), f.start, f.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                if (f.chosen() != f.original && f.kind != 4) a.setSpan(StrikethroughSpan(), f.start, f.end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val rep = f.chosen()
            val s0 = b.length
            b.append(rep)
            if (rep != f.original && rep.isNotEmpty()) {
                b.setSpan(BackgroundColorSpan(green), s0, b.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                b.setSpan(ForegroundColorSpan(pal.text), s0, b.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            cur = f.end
        }
        b.append(original.substring(cur))
        origTv.text = a
        corrTv.text = b
    }

    private fun toggleExpanded() {
        expanded = !expanded
        btnChoose.text = if (expanded) "إخفاء الخيارات" else "اختيار التصحيح"
        rows.visibility = if (expanded) View.VISIBLE else View.GONE
        if (expanded && rows.childCount == 0) buildRows()
    }

    private fun optionLabel(f: Fix, opt: String): String = when {
        f.kind == 4 -> "تصحيح"
        else -> opt
    }

    private fun buildRows() {
        rows.removeAllViews()
        for (f in fixes) {
            val box = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, dp(6f), 0, dp(2f))
            }
            val head = if (f.kind == 4 || f.kind == 5) (if (f.kind == 5) "سياق الجملة · " else "") + f.label else {
                val tag = when (f.kind) { 1 -> "خطأ شائع"; 3 -> "حالة الأحرف"; else -> "إملاء" }
                "«${f.original}»  ·  $tag"
            }
            box.addView(TextView(context).apply {
                text = head
                textSize = 12.5f
                setTextColor(pal.hint)
                textDirection = View.TEXT_DIRECTION_ANY_RTL
            })
            val chipsRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            val chips = ArrayList<TextView>()
            fun paint() {
                for ((idx, tv) in chips.withIndex()) {
                    val sel = (if (idx < f.options.size) f.choice == idx else f.choice == -1)
                    tv.setTextColor(if (sel) pal.onAccent else pal.text)
                    tv.background = round(if (sel) pal.accent else pal.func, 14f)
                }
            }
            fun chip(text: String, index: Int) {
                val tv = TextView(context).apply {
                    this.text = text
                    textSize = 14f
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setPadding(dp(12f), 0, dp(12f), 0)
                    setOnClickListener {
                        f.choice = index
                        paint()
                        renderLines()
                    }
                }
                chips.add(tv)
                chipsRow.addView(tv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(32f)).apply { marginEnd = dp(6f) })
            }
            for ((idx, o) in f.options.withIndex()) chip(optionLabel(f, o), idx)
            chip("كما هو", -1)
            paint()
            box.addView(HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                addView(chipsRow)
            })
            rows.addView(box, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        }
    }
}
