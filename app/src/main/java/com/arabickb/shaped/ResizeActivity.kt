package com.arabickb.shaped

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.color.MaterialColors
import com.google.android.material.materialswitch.MaterialSwitch
import kotlin.math.abs

private class Geo(val l: Float, val t: Float, val r: Float, val b: Float)

/**
 * شاشة تعديل حجم الكيبورد: كيبورد حقيقي للمعاينة تعدّل حجمه وموضعه بالسحب أو بالأسهم،
 * ولا يُحفظ شيء إلا بعد الضغط على «تأكيد».
 * - اسحب الحافة العلوية: ارتفاع المفاتيح. اسحب الحافتين الجانبيتين: العرض.
 * - اسحب وسط الكيبورد: يتحرك يميناً ويساراً (والسحب للأعلى يرفعه عن الحافة السفلية).
 */
class ResizeActivity : AppCompatActivity() {
    private lateinit var prefs: SharedPreferences
    private var phone = true
    private var land = false
    private var kh = 44
    private var wPct = 100
    private var hPos = 50
    private var bPad = 0
    private var fit = true
    private var khMin = 34
    private var khMax = 60
    private var wMin = 50

    private lateinit var kb: KeyboardView
    private lateinit var frame: BgLinearLayout
    private lateinit var overlay: Overlay
    private lateinit var readout: TextView
    private val rep = Handler(Looper.getMainLooper())
    private var repeater: Runnable? = null

    private fun dp(v: Float): Float = v * resources.displayMetrics.density
    private fun dpi(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = getSharedPreferences("kb", Context.MODE_PRIVATE)
        build()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        build()
    }

    override fun onDestroy() {
        stopRepeat()
        super.onDestroy()
    }

    private fun loadState() {
        phone = Screen.isPhone(this)
        land = Screen.isLandscape(this)
        khMin = if (phone) 34 else 40
        khMax = if (phone) 60 else 76
        wMin = if (land) 40 else 50
        kh = (if (phone) prefs.getInt("height_p", 44) else prefs.getInt("height", 56)).coerceIn(khMin, khMax)
        wPct = (if (land) prefs.getInt("width_l", if (phone) 80 else 100) else prefs.getInt("width", 100)).coerceIn(wMin, 100)
        hPos = (
            if (land) prefs.getInt("hpos_l", 50)
            else if (prefs.contains("hpos")) prefs.getInt("hpos", 50)
            else when (prefs.getInt("align", 1)) { 0 -> 0; 2 -> 100; else -> 50 }
            ).coerceIn(0, 100)
        bPad = prefs.getInt("bpad", 0).coerceIn(0, 48)
        fit = prefs.getBoolean("autofit", true)
    }

    private fun cfgNow(): KbConfig = KbConfig.load(
        prefs, this,
        mapOf(
            (if (phone) "height_p" else "height") to kh,
            (if (land) "width_l" else "width") to wPct,
            (if (land) "hpos_l" else "hpos") to hPos,
            "bpad" to bPad,
            "autofit" to (if (fit) 1 else 0),
        ),
    )

    private fun themeColor(attr: Int, fallback: Int): Int = MaterialColors.getColor(this, attr, fallback)

    private fun build() {
        loadState()
        val surface = themeColor(com.google.android.material.R.attr.colorSurface, 0xFFFFFFFF.toInt())
        val onSurface = themeColor(com.google.android.material.R.attr.colorOnSurface, 0xFF000000.toInt())
        val onVariant = themeColor(com.google.android.material.R.attr.colorOnSurfaceVariant, 0xFF666666.toInt())
        val primaryC = themeColor(com.google.android.material.R.attr.colorPrimaryContainer, 0xFFE0E0FF.toInt())
        val onPrimaryC = themeColor(com.google.android.material.R.attr.colorOnPrimaryContainer, 0xFF000000.toInt())

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = View.LAYOUT_DIRECTION_RTL
            setBackgroundColor(surface)
        }

        // ---- الجزء العلوي: العنوان والأسهم والأزرار
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dpi(14), dpi(12), dpi(14), dpi(8))
        }
        col.addView(TextView(this).apply {
            text = "تعديل حجم الكيبورد"
            textSize = 20f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(onSurface)
        })
        if (!land) {
            col.addView(TextView(this).apply {
                text = "اسحب الحافة العلوية لتغيير الارتفاع، والحافتين الجانبيتين لتغيير العرض، واسحب وسط الكيبورد لتحريكه. أو استعمل الأسهم. لا يُطبَّق شيء قبل التأكيد."
                textSize = 12.5f
                setTextColor(onVariant)
                setPadding(0, dpi(4), 0, dpi(6))
            })
        }
        readout = TextView(this).apply {
            textSize = 13f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(onPrimaryC)
            background = GradientDrawable().apply { cornerRadius = dp(10f); setColor(primaryC) }
            setPadding(dpi(10), dpi(6), dpi(10), dpi(6))
        }
        col.addView(readout, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dpi(8) })

        fun group(title: String, minus: String, plus: String, onMinus: () -> Unit, onPlus: () -> Unit): LinearLayout =
            LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                addView(TextView(context).apply {
                    text = title
                    textSize = 13f
                    setTextColor(onSurface)
                }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
                addView(stepBtn(minus, primaryC, onPrimaryC, onMinus), LinearLayout.LayoutParams(dpi(42), dpi(40)).apply { marginEnd = dpi(4) })
                addView(stepBtn(plus, primaryC, onPrimaryC, onPlus), LinearLayout.LayoutParams(dpi(42), dpi(40)))
            }

        fun pair(a: LinearLayout, b: LinearLayout): LinearLayout = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            addView(a, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dpi(12) })
            addView(b, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        }

        col.addView(pair(
            group("الارتفاع", "−", "+", { setKh(kh - 1) }, { setKh(kh + 1) }),
            group("العرض", "−", "+", { setW(wPct - 1) }, { setW(wPct + 1) }),
        ))
        col.addView(pair(
            group("الموضع", "◀", "▶", { setH(hPos - 1) }, { setH(hPos + 1) }),
            group("الرفع", "▼", "▲", { setB(bPad - 1) }, { setB(bPad + 1) }),
        ), LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6) })

        val fitRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        fitRow.addView(TextView(this).apply {
            text = "تكيّف الارتفاع تلقائياً مع الشاشة (يحدّ الارتفاع الأقصى)"
            textSize = 12.5f
            setTextColor(onSurface)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        fitRow.addView(MaterialSwitch(this).apply {
            isChecked = fit
            setOnCheckedChangeListener { _, on ->
                fit = on
                applyAll()
            }
        })
        col.addView(fitRow, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(6) })

        val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        actions.addView(MaterialButton(this).apply {
            text = "✓ تأكيد وتطبيق"
            setOnClickListener { confirm() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1.5f).apply { marginEnd = dpi(6) })
        actions.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "الافتراضي"
            setOnClickListener { resetDefaults() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = dpi(6) })
        actions.addView(MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "إلغاء"
            setOnClickListener { finish() }
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        col.addView(actions, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { topMargin = dpi(10) })

        val sv = ScrollView(this).apply { addView(col) }
        root.addView(sv, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // ---- المعاينة: منطقة تحاكي التطبيق، والكيبورد الحقيقي في أسفلها
        val cfg0 = cfgNow()
        val dm = resources.displayMetrics
        val maxTotal = dpi(16 + 5 * khMax + 4 * 12 + 48)
        val stageH = minOf(maxTotal + dpi(24), (dm.heightPixels * 0.62f).toInt())
        val stage = FrameLayout(this).apply {
            setBackgroundColor(themeColor(com.google.android.material.R.attr.colorSurfaceVariant, 0xFFDDDDDD.toInt()))
        }
        frame = BgLinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        frame.applyBg(cfg0, false)
        kb = KeyboardView(this, cfg0)
        frame.addView(kb, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        stage.addView(frame, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM))
        overlay = Overlay(this, cfg0)
        stage.addView(overlay, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(stage, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, stageH))

        setContentView(root)
        applyAll()
    }

    private fun stepBtn(label: String, bg: Int, fg: Int, step: () -> Unit): TextView = TextView(this).apply {
        text = label
        textSize = 18f
        gravity = Gravity.CENTER
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(fg)
        background = GradientDrawable().apply { cornerRadius = dp(10f); setColor(bg) }
        isClickable = true
        setOnTouchListener { v, ev ->
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    v.alpha = 0.6f
                    step()
                    startRepeat(step)
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    v.alpha = 1f
                    stopRepeat()
                    true
                }
                else -> true
            }
        }
    }

    private fun startRepeat(step: () -> Unit) {
        stopRepeat()
        val r = object : Runnable {
            override fun run() {
                step()
                rep.postDelayed(this, 70L)
            }
        }
        repeater = r
        rep.postDelayed(r, 380L)
    }

    private fun stopRepeat() {
        repeater?.let { rep.removeCallbacks(it) }
        repeater = null
    }

    private fun setKh(v: Int) { kh = v.coerceIn(khMin, khMax); applyAll() }
    private fun setW(v: Int) { wPct = v.coerceIn(wMin, 100); applyAll() }
    private fun setH(v: Int) { hPos = v.coerceIn(0, 100); applyAll() }
    private fun setB(v: Int) { bPad = v.coerceIn(0, 48); applyAll() }

    /** يُستدعى من اللمس على المعاينة. */
    private fun setAll(nkh: Int, nw: Int, nh: Int, nb: Int) {
        kh = nkh.coerceIn(khMin, khMax)
        wPct = nw.coerceIn(wMin, 100)
        hPos = nh.coerceIn(0, 100)
        bPad = nb.coerceIn(0, 48)
        applyAll()
    }

    private fun applyAll() {
        val c = cfgNow()
        kb.applyConfig(c)
        frame.applyBg(c, false)
        overlay.cfg = c
        overlay.invalidate()
        frame.requestLayout()
        val capped = c.keyHeight + 0.5f < kh
        readout.text = "ارتفاع المفاتيح: $kh dp" +
            (if (capped) " (محدود تلقائياً إلى ${c.keyHeight.toInt()})" else "") +
            "  •  العرض: $wPct%  •  الموضع: $hPos  •  الرفع: $bPad dp" +
            (if (land) "  (الوضع الأفقي)" else "")
    }

    private fun resetDefaults() {
        kh = if (phone) 44 else 56
        wPct = if (land && phone) 80 else 100
        hPos = 50
        bPad = 0
        fit = true
        build()
    }

    private fun confirm() {
        prefs.edit()
            .putInt(if (phone) "height_p" else "height", kh)
            .putInt(if (land) "width_l" else "width", wPct)
            .putInt(if (land) "hpos_l" else "hpos", hPos)
            .putInt("bpad", bPad)
            .putBoolean("autofit", fit)
            .putLong("stamp", System.currentTimeMillis())
            .apply()
        Toast.makeText(this, "تم تطبيق الأبعاد الجديدة", Toast.LENGTH_SHORT).show()
        finish()
    }

    private fun clampF(v: Float, lo: Float, hi: Float): Float = if (hi < lo) lo else v.coerceIn(lo, hi)

    /** طبقة تفاعلية فوق المعاينة: إطار منقّط ومقابض، وتترجم السحب إلى قيم. */
    private inner class Overlay(context: Context, var cfg: KbConfig) : View(context) {
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = dp(2f)
        }
        private val fillP = Paint(Paint.ANTI_ALIAS_FLAG)
        private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.DEFAULT_BOLD
            textSize = dp(13f)
        }
        private val rf = RectF()

        private var mode = 0 // 1 أعلى، 2 يسار، 3 يمين، 4 تحريك
        private var x0 = 0f
        private var y0 = 0f
        private var s0 = IntArray(4)
        private var g0: Geo? = null

        private fun geo(): Geo {
            val w = width.toFloat()
            val h = height.toFloat()
            val cw = w * cfg.widthPct.coerceIn(40, 100) / 100f
            val left = (w - cw) * cfg.hPos.coerceIn(0, 100) / 100f
            val total = kb.heightPx().toFloat()
            val bp = dp(cfg.bottomPad.coerceIn(0, 60).toFloat())
            return Geo(left, h - total, left + cw, h - bp)
        }

        override fun onDraw(c: Canvas) {
            val acc = Palette.of(cfg).accent
            // أسطر وهمية تحاكي نص التطبيق
            fillP.color = 0x22808080
            var y = dp(18f)
            for (i in 0 until 4) {
                rf.set(dp(16f), y, width - dp(16f) - (i % 2) * dp(80f), y + dp(10f))
                c.drawRoundRect(rf, dp(5f), dp(5f), fillP)
                y += dp(22f)
            }
            val g = geo()
            line.color = acc
            line.pathEffect = DashPathEffect(floatArrayOf(dp(8f), dp(6f)), 0f)
            rf.set(g.l, g.t, g.r, g.b)
            c.drawRoundRect(rf, dp(6f), dp(6f), line)
            line.pathEffect = null

            fillP.color = acc
            txt.color = Palette.of(cfg).onAccent
            val cx = (g.l + g.r) / 2f
            val cy = (g.t + g.b) / 2f
            // مقبض الارتفاع
            rf.set(cx - dp(30f), g.t - dp(12f), cx + dp(30f), g.t + dp(12f))
            c.drawRoundRect(rf, dp(12f), dp(12f), fillP)
            c.drawText("↕", cx, g.t + dp(5f), txt)
            // مقبضا العرض
            rf.set(g.l - dp(12f), cy - dp(30f), g.l + dp(12f), cy + dp(30f))
            c.drawRoundRect(rf, dp(12f), dp(12f), fillP)
            c.drawText("↔", g.l, cy + dp(5f), txt)
            rf.set(g.r - dp(12f), cy - dp(30f), g.r + dp(12f), cy + dp(30f))
            c.drawRoundRect(rf, dp(12f), dp(12f), fillP)
            c.drawText("↔", g.r, cy + dp(5f), txt)
        }

        override fun onTouchEvent(e: MotionEvent): Boolean {
            when (e.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val g = geo()
                    val hit = dp(30f)
                    val cx = (g.l + g.r) / 2f
                    val cy = (g.t + g.b) / 2f
                    mode = when {
                        abs(e.x - cx) < dp(46f) && abs(e.y - g.t) < hit -> 1
                        abs(e.x - g.l) < hit && abs(e.y - cy) < dp(46f) -> 2
                        abs(e.x - g.r) < hit && abs(e.y - cy) < dp(46f) -> 3
                        e.x >= g.l && e.x <= g.r && e.y >= g.t && e.y <= g.b -> 4
                        else -> 0
                    }
                    if (mode == 0) return false
                    x0 = e.x
                    y0 = e.y
                    s0 = intArrayOf(kh, wPct, hPos, bPad)
                    g0 = g
                    parent?.requestDisallowInterceptTouchEvent(true)
                    return true
                }
                MotionEvent.ACTION_MOVE -> {
                    if (mode != 0) drag(e.x - x0, e.y - y0)
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    mode = 0
                    return true
                }
            }
            return true
        }

        private fun drag(dx: Float, dy: Float) {
            val g = g0 ?: return
            val w = width.toFloat()
            val d = resources.displayMetrics.density
            val minW = w * wMin / 100f
            var nkh = s0[0]
            var nw = s0[1]
            var nh = s0[2]
            var nb = s0[3]
            when (mode) {
                1 -> nkh = Math.round(s0[0] - dy / d / 5f)
                2 -> {
                    val nl = clampF(g.l + dx, 0f, g.r - minW)
                    nw = Math.round((g.r - nl) * 100f / w)
                    val cw = w * nw.coerceIn(wMin, 100) / 100f
                    val left = g.r - cw
                    nh = if (w - cw < 1f) 50 else Math.round(left * 100f / (w - cw))
                }
                3 -> {
                    val nr = clampF(g.r + dx, g.l + minW, w)
                    nw = Math.round((nr - g.l) * 100f / w)
                    val cw = w * nw.coerceIn(wMin, 100) / 100f
                    nh = if (w - cw < 1f) 50 else Math.round(g.l * 100f / (w - cw))
                }
                4 -> {
                    val room = w - (g.r - g.l)
                    val nl = clampF(g.l + dx, 0f, maxOf(room, 0f))
                    nh = if (room < 1f) 50 else Math.round(nl * 100f / room)
                    if (abs(nh - 50) <= 2) nh = 50
                    nb = Math.round(s0[3] - dy / d)
                }
            }
            setAll(nkh, nw, nh, nb)
        }
    }
}
