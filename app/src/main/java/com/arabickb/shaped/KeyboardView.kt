package com.arabickb.shaped

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import kotlin.math.abs

class KeyboardView(context: Context, private var cfg: KbConfig) : View(context) {
    interface Listener {
        fun onText(text: String)
        fun onDelete()
        fun onDeleteWord() {}
        fun onEnter()
        fun onLangLongPress()
        fun onCursor(dir: Int)
        fun onLayerChanged() {}
    }

    var listener: Listener? = null
    private var pal = Palette.of(cfg)
    private var layer = Layer.AR
    private var lastLetters = Layer.AR
    private var shift = 0 // 0 = off, 1 = once, 2 = lock
    private var lastShiftTap = 0L

    private class Cell(val key: Key, val r: RectF, val row: Int) {
        var grad: LinearGradient? = null
        var gradBase = 0
    }
    private var cells: List<List<Cell>> = emptyList()
    private var cachedRows: List<List<Key>> = emptyList()

    private inner class Press(val cell: Cell, val startX: Float, val startY: Float) {
        var lastX = startX
        val t0 = SystemClock.uptimeMillis()
        var longDone = false
        var job: Runnable? = null
    }

    private class Popup(
        val pointer: Int,
        val items: List<String>,
        val rects: List<RectF>,
        val box: RectF,
        val below: Boolean,
        val cellTop: Float,
        val cellBottom: Float,
        val lang: Boolean = false,
        val base: Int = 0,
        val originX: Float = 0f,
    ) {
        var hover = -1
        val born = SystemClock.uptimeMillis()
        fun nearest(x: Float): Int {
            var best = 0
            var bd = Float.MAX_VALUE
            for (i in rects.indices) {
                val d = abs(rects[i].centerX() - x)
                if (d < bd) { bd = d; best = i }
            }
            return best
        }
    }

    private class Fade(val rect: RectF, val label: String, val t: Long)

    private val presses = HashMap<Int, Press>()
    private var popup: Popup? = null
    private val releasedAt = HashMap<Cell, Long>()
    private val fades = ArrayList<Fade>()
    private val handler = Handler(Looper.getMainLooper())
    private val vibrator: Vibrator? = try { context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator } catch (e: Throwable) { null }

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val txt = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
    /** إجراء الحقل الحالي لأيقونة Enter: 0 عادي، 1 إرسال، 2 بحث، 3 اذهب/التالي، 4 تم. */
    var enterAction: Int = 0
        set(v) { if (field != v) { field = v; invalidate() } }

    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val iconPath = Path()
    private val tmp = RectF()
    private val tmp2 = RectF()

    private fun dp(v: Float) = v * resources.displayMetrics.density
    private fun sp(v: Float) = v * resources.displayMetrics.scaledDensity * cfg.fontScale

    private fun lerp(a: Int, b: Int, t: Float): Int {
        val k = t.coerceIn(0f, 1f)
        return Color.argb(
            (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * k).toInt(),
            (Color.red(a) + (Color.red(b) - Color.red(a)) * k).toInt(),
            (Color.green(a) + (Color.green(b) - Color.green(a)) * k).toInt(),
            (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * k).toInt(),
        )
    }

    private fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)
    private fun scaleAlpha(c: Int, f: Float) = withAlpha(c, (Color.alpha(c) * f).toInt())
    private fun keyAlpha(c: Int): Int = withAlpha(c, Color.alpha(c) * cfg.keyAlpha.coerceIn(20, 100) / 100)

    init { rebuild() }

    fun applyConfig(c: KbConfig) {
        cfg = c
        pal = Palette.of(c)
        rebuild()
        requestLayout()
    }

    private fun baseHeight(): Float = dp(8f) * 2 + 5 * dp(cfg.keyHeight) + 4 * dp(cfg.gap)
    private fun totalHeight(): Float = baseHeight() + dp(cfg.bottomPad.coerceIn(0, 60).toFloat())
    fun heightPx(): Int = totalHeight().toInt()

    fun isEnglish(): Boolean =
        layer == Layer.EN || (layer in listOf(Layer.NUM, Layer.SYM1, Layer.SYM2, Layer.SYM3) && lastLetters == Layer.EN)
    fun isExtLayer(): Boolean = layer == Layer.AR_EXT
    fun showLanguage(english: Boolean) = setLayer(if (english) Layer.EN else Layer.AR)
    fun toggleExtLayer() = setLayer(if (layer == Layer.AR_EXT) Layer.AR else Layer.AR_EXT)
    fun showNumbers() { if (layer != Layer.NUM) setLayer(Layer.NUM) }
    fun backToLetters() { if (layer == Layer.NUM || layer == Layer.SYM1 || layer == Layer.SYM2 || layer == Layer.SYM3) setLayer(lastLetters) }

    /** يفعّل Shift لمرة واحدة تلقائياً (بداية الجملة) دون إشعار المستمع. */
    fun autoShift(on: Boolean) {
        if (on && layer == Layer.EN && shift == 0) { shift = 1; rebuild() }
    }

    private fun rebuild() {
        layoutCells(Layouts.rows(layer, shift != 0, lastLetters, cfg), width)
        invalidate()
    }

    private fun layoutCells(rows: List<List<Key>>, w: Int) {
        cachedRows = rows
        val pad = dp(8f)
        val gap = dp(cfg.gap)
        val contentW = w * cfg.widthPct.coerceIn(40, 100) / 100f
        val left = (w - contentW) * cfg.hPos.coerceIn(0, 100) / 100f
        val rowH = (baseHeight() - 2 * pad - (rows.size - 1) * gap) / rows.size
        val gapMid = if (cfg.split) contentW * cfg.splitGap.coerceIn(5, 40) / 100f else 0f
        val out = ArrayList<List<Cell>>()
        rows.forEachIndexed { ri, row ->
            val total = row.sumOf { it.weight.toDouble() }.toFloat()
            var mid = -1
            if (cfg.split && ri < rows.size - 1 && row.size >= 6) {
                var cum = 0.0
                for (j in row.indices) {
                    if (cum + row[j].weight / 2.0 >= total / 2.0) { mid = j; break }
                    cum += row[j].weight
                }
            }
            val avail = contentW - 2 * pad - gap * (row.size - 1) - (if (mid > 0) gapMid else 0f)
            var x = left + pad
            val y = pad + ri * (rowH + gap)
            out.add(
                row.mapIndexed { j, key ->
                    if (j == mid && mid > 0) x += gapMid
                    val kw = avail * key.weight / total
                    val c = Cell(key, RectF(x, y, x + kw, y + rowH), ri)
                    x += kw + gap
                    c
                },
            )
        }
        cells = out
    }

    override fun onMeasure(wSpec: Int, hSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(wSpec), totalHeight().toInt())
    }

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        layoutCells(cachedRows.ifEmpty { Layouts.rows(layer, shift != 0, lastLetters, cfg) }, w)
    }

    private fun setLayer(l: Layer) {
        layer = l
        if (l == Layer.AR || l == Layer.EN) lastLetters = l
        shift = 0
        rebuild()
        listener?.onLayerChanged()
    }

    private fun labelOf(k: Key): String = when (k.kind) {
        Kind.SHIFT -> if (shift == 2) "⇪" else "⇧"
        else -> k.label
    }

    /** الحركات تُعرض فوق تطويلة ليسهل رؤيتها. */
    private fun display(s: String): String =
        if (s.isNotEmpty() && s.all { it in '\u064B'..'\u0652' || it == '\u0670' }) "ـ$s" else s

    private fun centerText(c: Canvas, s: String, r: RectF) {
        val fm = txt.fontMetrics
        c.drawText(s, r.centerX(), r.centerY() - (fm.ascent + fm.descent) / 2, txt)
    }

    // ===== الاهتزاز =====
    private fun buzz() {
        if (!cfg.haptic) return
        val v = vibrator
        if (cfg.vibMs > 0 && v != null) {
            try {
                v.vibrate(VibrationEffect.createOneShot(cfg.vibMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE))
                return
            } catch (e: Throwable) {
                // نكمل بالاهتزاز العادي
            }
        }
        performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    // ===== الرسم =====
    /** مستوى الضغط من 0 إلى 1 (يرتفع بسرعة عند اللمس وينزل بنعومة عند الرفع). */
    private fun pressLevel(cell: Cell, now: Long): Float {
        for (p in presses.values) {
            if (p.cell === cell) return ((now - p.t0) / 60f).coerceIn(0f, 1f)
        }
        val tr = releasedAt[cell] ?: return 0f
        return 1f - ((now - tr) / 170f).coerceIn(0f, 1f)
    }

    private fun gradFor(cell: Cell, base: Int): LinearGradient {
        val g = cell.grad
        if (g != null && cell.gradBase == base) return g
        val ng = LinearGradient(
            0f, cell.r.top, 0f, cell.r.bottom,
            lerp(base, Color.WHITE, 0.10f), lerp(base, Color.BLACK, 0.09f), Shader.TileMode.CLAMP,
        )
        cell.grad = ng
        cell.gradBase = base
        return ng
    }

    private fun drawKey(c: Canvas, cell: Cell, level: Float, rad: Float) {
        val k = cell.key
        val isFunc = k.kind != Kind.CHAR && k.kind != Kind.SPACE
        val accentKey = k.kind == Kind.ENTER || (k.kind == Kind.SHIFT && shift != 0)
        val base = when {
            accentKey -> pal.accent
            isFunc -> pal.func
            else -> pal.key
        }
        val target = if (accentKey) lerp(pal.accent, pal.text, 0.2f) else pal.pressed
        val color = lerp(base, target, level)
        val rr = if (cfg.funcRound && k.pill) cell.r.height() / 2f else rad
        val inset = level * dp(1.3f)
        tmp.set(cell.r.left + inset, cell.r.top + inset, cell.r.right - inset, cell.r.bottom - inset)
        fill.style = Paint.Style.FILL
        fill.shader = null
        val letter = k.kind == Kind.CHAR || k.kind == Kind.SPACE
        when (cfg.keyStyle) {
            4 -> { // ثلاثي الأبعاد: المفتاح يغوص عند الضغط
                val d = dp(cfg.depth.coerceIn(1, 6).toFloat())
                fill.color = keyAlpha(lerp(color, Color.BLACK, 0.35f))
                tmp2.set(tmp.left, tmp.top + d, tmp.right, tmp.bottom)
                c.drawRoundRect(tmp2, rr, rr, fill)
                fill.color = keyAlpha(color)
                tmp2.set(tmp.left, tmp.top + d * level, tmp.right, tmp.bottom - d + d * level)
                c.drawRoundRect(tmp2, rr, rr, fill)
            }
            5 -> { // توهّج
                fill.color = keyAlpha(if (accentKey) color else lerp(color, if (cfg.night) Color.BLACK else Color.WHITE, 0.4f))
                c.drawRoundRect(tmp, rr, rr, fill)
                stroke.strokeWidth = dp(3.5f)
                stroke.color = withAlpha(pal.accent, 55 + (150 * level).toInt())
                c.drawRoundRect(tmp, rr, rr, stroke)
                stroke.strokeWidth = dp(1f)
                stroke.color = pal.accent
                c.drawRoundRect(tmp, rr, rr, stroke)
            }
            6, 7 -> { // 6 متدرّج ملوّن، 7 كبسولة
                val r = if (cfg.keyStyle == 7) tmp.height() / 2f else rr
                if (cfg.keyStyle == 6) {
                    fill.shader = android.graphics.LinearGradient(tmp.left, tmp.top, tmp.right, tmp.bottom, color, lerp(color, pal.accent, 0.35f), android.graphics.Shader.TileMode.CLAMP)
                    fill.color = Color.WHITE
                    fill.alpha = 255 * cfg.keyAlpha.coerceIn(20, 100) / 100
                } else {
                    fill.color = keyAlpha(color)
                }
                c.drawRoundRect(tmp, r, r, fill)
                fill.shader = null
            }
            8 -> { // بسيط: الحروف بلا خلفية
                fill.color = if (letter) withAlpha(color, (200 * level).toInt()) else keyAlpha(color)
                c.drawRoundRect(tmp, rr, rr, fill)
            }
            1 -> { // مسطّح
                fill.color = keyAlpha(color)
                c.drawRoundRect(tmp, rr, rr, fill)
            }
            2 -> { // حدود فقط
                fill.color = withAlpha(color, 34 + (110 * level).toInt())
                c.drawRoundRect(tmp, rr, rr, fill)
                stroke.strokeWidth = dp(1.3f)
                stroke.color = lerp(if (accentKey) pal.accent else pal.hint, pal.accent, level)
                c.drawRoundRect(tmp, rr, rr, stroke)
            }
            3 -> { // زجاجي
                val glass = lerp(color, Color.WHITE, 0.25f)
                fill.color = withAlpha(glass, (if (cfg.night) 80 else 165) + (60 * level).toInt())
                if (accentKey) fill.color = withAlpha(pal.accent, 210)
                c.drawRoundRect(tmp, rr, rr, fill)
                stroke.strokeWidth = dp(1f)
                stroke.color = Color.argb(if (cfg.night) 70 else 150, 255, 255, 255)
                c.drawRoundRect(tmp, rr, rr, stroke)
            }
            else -> { // ناعم متدرّج
                if (cfg.edge && level < 0.5f) {
                    tmp2.set(tmp.left, tmp.top + dp(1.6f), tmp.right, tmp.bottom + dp(1.6f))
                    fill.color = keyAlpha(pal.edge)
                    c.drawRoundRect(tmp2, rr, rr, fill)
                }
                if (level < 0.02f) {
                    fill.shader = gradFor(cell, base)
                    fill.color = Color.WHITE
                    fill.alpha = (255 * cfg.keyAlpha.coerceIn(20, 100) / 100)
                } else {
                    fill.color = keyAlpha(color)
                }
                c.drawRoundRect(tmp, rr, rr, fill)
                fill.shader = null
                stroke.strokeWidth = dp(1f)
                stroke.color = Color.argb(if (cfg.night) 34 else 110, 255, 255, 255)
                c.drawRoundRect(tmp, rr, rr, stroke)
            }
        }
    }

    /** مفتاح Enter: يتبع إعداد الشكل، ويتحول إلى أيقونة الإجراء (إرسال/بحث/تم) إن فُعّل ذلك. */
    private fun drawEnter(c: Canvas, cx: Float, cy: Float, s: Float, color: Int) {
        iconPaint.color = color
        iconPaint.strokeCap = Paint.Cap.ROUND
        iconPaint.strokeJoin = Paint.Join.ROUND
        iconPath.reset()
        val act = if (cfg.enterDyn) enterAction else 0
        when {
            act == 1 -> { // إرسال: طائرة ورقية
                iconPath.moveTo(cx - s * 1.05f, cy - s * 0.95f)
                iconPath.lineTo(cx + s * 1.1f, cy)
                iconPath.lineTo(cx - s * 1.05f, cy + s * 0.95f)
                iconPath.lineTo(cx - s * 0.5f, cy)
                iconPath.close()
                iconPaint.style = Paint.Style.FILL
                c.drawPath(iconPath, iconPaint)
            }
            act == 2 -> { // بحث: عدسة
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.4f)
                c.drawCircle(cx - s * 0.2f, cy - s * 0.2f, s * 0.72f, iconPaint)
                c.drawLine(cx + s * 0.35f, cy + s * 0.35f, cx + s * 1.0f, cy + s * 1.0f, iconPaint)
            }
            act == 3 -> { // اذهب / التالي: سهم
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.6f)
                iconPath.moveTo(cx - s, cy)
                iconPath.lineTo(cx + s, cy)
                iconPath.moveTo(cx + s * 0.25f, cy - s * 0.75f)
                iconPath.lineTo(cx + s, cy)
                iconPath.lineTo(cx + s * 0.25f, cy + s * 0.75f)
                c.drawPath(iconPath, iconPaint)
            }
            act == 4 -> { // تم: علامة صح
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(3f)
                iconPath.moveTo(cx - s * 0.95f, cy + s * 0.05f)
                iconPath.lineTo(cx - s * 0.3f, cy + s * 0.7f)
                iconPath.lineTo(cx + s * 0.95f, cy - s * 0.65f)
                c.drawPath(iconPath, iconPaint)
            }
            cfg.enterStyle == 1 -> { // ممتلئ: ساق + رأس مثلث ممتلئ
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.8f)
                iconPath.moveTo(cx + s, cy - s * 0.9f)
                iconPath.lineTo(cx + s, cy + s * 0.25f)
                iconPath.lineTo(cx - s * 0.2f, cy + s * 0.25f)
                c.drawPath(iconPath, iconPaint)
                iconPath.reset()
                iconPath.moveTo(cx - s * 1.05f, cy + s * 0.25f)
                iconPath.lineTo(cx - s * 0.1f, cy - s * 0.5f)
                iconPath.lineTo(cx - s * 0.1f, cy + s * 1.0f)
                iconPath.close()
                iconPaint.style = Paint.Style.FILL
                c.drawPath(iconPath, iconPaint)
            }
            cfg.enterStyle == 2 -> { // مستدير: زاوية منحنية ورأس مفتوح
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.6f)
                iconPath.moveTo(cx + s, cy - s * 0.9f)
                iconPath.lineTo(cx + s, cy - s * 0.05f)
                iconPath.quadTo(cx + s, cy + s * 0.55f, cx + s * 0.4f, cy + s * 0.55f)
                iconPath.lineTo(cx - s, cy + s * 0.55f)
                iconPath.moveTo(cx - s + s * 0.65f, cy - s * 0.1f)
                iconPath.lineTo(cx - s, cy + s * 0.55f)
                iconPath.lineTo(cx - s + s * 0.65f, cy + s * 1.2f)
                c.drawPath(iconPath, iconPaint)
            }
            else -> { // كلاسيكي
                iconPath.moveTo(cx + s, cy - s * 0.9f)
                iconPath.lineTo(cx + s, cy + s * 0.25f)
                iconPath.lineTo(cx - s, cy + s * 0.25f)
                iconPath.moveTo(cx - s + s * 0.65f, cy - s * 0.4f)
                iconPath.lineTo(cx - s, cy + s * 0.25f)
                iconPath.lineTo(cx - s + s * 0.65f, cy + s * 0.9f)
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.6f)
                c.drawPath(iconPath, iconPaint)
            }
        }
    }

    /** أيقونات مرسومة (حذف، إدخال، Shift) بحجم واضح بدل رموز النص الصغيرة. */
    private fun drawIcon(c: Canvas, kind: Kind, r: RectF, color: Int) {
        val cx = r.centerX()
        val cy = r.centerY()
        val s = minOf(r.width(), r.height()) * 0.27f
        iconPaint.color = color
        iconPath.reset()
        when (kind) {
            Kind.DELETE -> {
                val hw = s * 1.25f
                val hh = s * 0.85f
                val tip = hh * 0.95f
                iconPath.moveTo(cx - hw, cy)
                iconPath.lineTo(cx - hw + tip, cy - hh)
                iconPath.lineTo(cx + hw, cy - hh)
                iconPath.lineTo(cx + hw, cy + hh)
                iconPath.lineTo(cx - hw + tip, cy + hh)
                iconPath.close()
                val bx = cx + tip * 0.35f
                val d = hh * 0.42f
                iconPath.moveTo(bx - d, cy - d)
                iconPath.lineTo(bx + d, cy + d)
                iconPath.moveTo(bx + d, cy - d)
                iconPath.lineTo(bx - d, cy + d)
                iconPaint.style = Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.2f)
                c.drawPath(iconPath, iconPaint)
            }
            Kind.ENTER -> drawEnter(c, cx, cy, s, color)
            Kind.SHIFT -> {
                iconPath.moveTo(cx, cy - s)
                iconPath.lineTo(cx - s, cy + s * 0.05f)
                iconPath.lineTo(cx - s * 0.45f, cy + s * 0.05f)
                iconPath.lineTo(cx - s * 0.45f, cy + s * 0.9f)
                iconPath.lineTo(cx + s * 0.45f, cy + s * 0.9f)
                iconPath.lineTo(cx + s * 0.45f, cy + s * 0.05f)
                iconPath.lineTo(cx + s, cy + s * 0.05f)
                iconPath.close()
                iconPaint.style = if (shift != 0) Paint.Style.FILL else Paint.Style.STROKE
                iconPaint.strokeWidth = dp(2.2f)
                c.drawPath(iconPath, iconPaint)
                if (shift == 2) {
                    iconPaint.style = Paint.Style.FILL
                    tmp2.set(cx - s * 0.45f, cy + s * 1.15f, cx + s * 0.45f, cy + s * 1.4f)
                    c.drawRoundRect(tmp2, dp(1.5f), dp(1.5f), iconPaint)
                }
            }
            else -> {}
        }
    }

    private fun drawBubble(c: Canvas, r: RectF, label: String, alpha: Float, lift: Float) {
        val bw = maxOf(r.width() * 1.45f, dp(60f))
        val bh = r.height() * 1.3f
        val l = (r.centerX() - bw / 2).coerceIn(dp(2f), maxOf(dp(2f), width - bw - dp(2f)))
        val t = maxOf(dp(2f), r.top - bh + dp(8f) - lift)
        val body = RectF(l, t, l + bw, t + bh)
        val neck = RectF(r.left + dp(1f), t + bh - dp(16f), r.right - dp(1f), r.top + r.height() * 0.4f)
        val corner = dp(14f)
        val face = lerp(pal.key, pal.text, if (cfg.night) 0.14f else 0.03f)
        // ظل خفيف
        fill.style = Paint.Style.FILL
        fill.shader = null
        fill.color = Color.argb((70 * alpha).toInt(), 0, 0, 0)
        tmp2.set(body.left, body.top + dp(3f), body.right, body.bottom + dp(3f))
        c.drawRoundRect(tmp2, corner, corner, fill)
        // الجسم والعنق
        fill.color = scaleAlpha(face or (0xFF shl 24), alpha)
        c.drawRoundRect(body, corner, corner, fill)
        c.drawRoundRect(neck, dp(8f), dp(8f), fill)
        stroke.strokeWidth = dp(1f)
        stroke.color = scaleAlpha(withAlpha(pal.accent, 150), alpha)
        c.drawRoundRect(body, corner, corner, stroke)
        txt.color = scaleAlpha(pal.text or (0xFF shl 24), alpha)
        txt.textSize = sp(32f)
        tmp.set(body.left, body.top, body.right, body.bottom - dp(8f))
        centerText(c, label, tmp)
    }

    override fun onDraw(c: Canvas) {
        val now = SystemClock.uptimeMillis()
        var animating = false
        val rad = dp(cfg.radius)
        txt.typeface = if (cfg.boldKeys) Typeface.DEFAULT_BOLD else Typeface.DEFAULT

        val ri = releasedAt.entries.iterator()
        while (ri.hasNext()) { if (now - ri.next().value > 180) ri.remove() }
        val fi = fades.iterator()
        while (fi.hasNext()) { if (now - fi.next().t > 130) fi.remove() }

        for (row in cells) for (cell in row) {
            val k = cell.key
            if (k.kind == Kind.SPACER) continue
            val level = pressLevel(cell, now)
            if (level > 0f && level < 1f) animating = true
            if (releasedAt.containsKey(cell)) animating = true
            drawKey(c, cell, level, rad)

            val onAcc = k.kind == Kind.ENTER || (k.kind == Kind.SHIFT && shift != 0)
            val label = labelOf(k)
            txt.textSize = when {
                k.kind == Kind.SPACE -> sp(13f)
                k.kind == Kind.CHAR && label.length <= 2 -> sp(23f)
                k.kind == Kind.SYMBOLS || k.kind == Kind.NUMBERS -> sp(17f)
                else -> sp(16f)
            }
            txt.color = when {
                k.kind == Kind.SPACE -> pal.hint
                onAcc -> pal.onAccent
                k.kind == Kind.SYMBOLS || k.kind == Kind.NUMBERS || k.kind == Kind.DELETE -> readableAccent()
                else -> pal.text
            }
            val dy = level * dp(0.8f)
            tmp.set(cell.r.left, cell.r.top + dy, cell.r.right, cell.r.bottom + dy)
            if (k.kind == Kind.ENTER && cfg.enterStyle == 3 && !(cfg.enterDyn && enterAction != 0)) {
                txt.textSize = sp(13f)
                centerText(c, "إدخال", tmp)
            } else if (k.kind == Kind.DELETE || k.kind == Kind.ENTER || k.kind == Kind.SHIFT) drawIcon(c, k.kind, tmp, txt.color)
            else centerText(c, label, tmp)
            val isDigitKey = label.length == 1 && Character.isDigit(label[0])
            if (cfg.hints && !isDigitKey && k.kind == Kind.CHAR && k.alts.isNotEmpty()) {
                txt.color = readableAccent()
                txt.textSize = sp(11f)
                val f2 = txt.fontMetrics
                c.drawText(display(k.alts[0]), cell.r.right - dp(10f), cell.r.top + dp(6f) - f2.ascent, txt)
            }
        }

        // فقاعة معاينة الحرف: تبقى أثناء الضغط ثم تختفي بنعومة
        if (cfg.preview && popup == null) {
            for (p in presses.values) {
                val k = p.cell.key
                if (k.kind != Kind.CHAR || p.longDone || k.label.isEmpty()) continue
                val e = ((now - p.t0) / 70f).coerceIn(0f, 1f)
                if (e < 1f) animating = true
                drawBubble(c, p.cell.r, k.label, 0.35f + 0.65f * e, dp(6f) * (1f - e))
            }
            for (f in fades) {
                val a = 1f - ((now - f.t) / 130f).coerceIn(0f, 1f)
                animating = true
                drawBubble(c, f.rect, f.label, a, 0f)
            }
        }

        popup?.let { p ->
            val corner = dp(14f)
            // انبثاق متدرّج من جهة المفتاح
            val grow = ((SystemClock.uptimeMillis() - p.born) / 130f).coerceIn(0f, 1f)
            val scale = 0.6f + 0.4f * grow
            c.save()
            c.scale(scale, scale, p.box.centerX(), if (p.below) p.box.top else p.box.bottom)
            if (grow < 1f) postInvalidateOnAnimation()
            fill.style = Paint.Style.FILL
            fill.shader = null
            fill.color = Color.argb(80, 0, 0, 0)
            tmp2.set(p.box.left, p.box.top + dp(3f), p.box.right, p.box.bottom + dp(3f))
            c.drawRoundRect(tmp2, corner, corner, fill)
            fill.color = pal.func or (0xFF shl 24)
            c.drawRoundRect(p.box, corner, corner, fill)
            stroke.strokeWidth = dp(1f)
            stroke.color = withAlpha(pal.accent, 140)
            c.drawRoundRect(p.box, corner, corner, stroke)
            p.rects.forEachIndexed { i, r ->
                if (i == p.hover) {
                    fill.color = pal.accent
                    c.drawRoundRect(r, dp(10f), dp(10f), fill)
                }
                txt.color = if (i == p.hover) pal.onAccent else pal.text
                txt.textSize = sp(if (p.lang) 17f else 24f)
                centerText(c, if (p.lang) p.items[i] else display(p.items[i]), r)
            }
            c.restore()
        }
        if (animating) postInvalidateOnAnimation()
    }

    // ===== اللمس =====
    private fun hit(x: Float, y: Float): Cell? {
        var best: Cell? = null
        var bd = Float.MAX_VALUE
        for (row in cells) for (cell in row) {
            if (cell.key.kind == Kind.SPACER) continue
            val dx = if (x < cell.r.left) cell.r.left - x else if (x > cell.r.right) x - cell.r.right else 0f
            val dy = if (y < cell.r.top) cell.r.top - y else if (y > cell.r.bottom) y - cell.r.bottom else 0f
            val d = dx * dx + dy * dy
            if (d < bd) { bd = d; best = cell }
        }
        return if (bd <= dp(8f) * dp(8f)) best else null
    }

    private val audio by lazy {
        (context.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager).apply { loadSoundEffects() }
    }

    /** صوت مختلف للمسافة والحذف والإدخال، ولا صوت في الوضع الصامت. */
    private fun clickSound(kind: Kind) {
        if (audio.ringerMode != android.media.AudioManager.RINGER_MODE_NORMAL) return
        val fx = when (kind) {
            Kind.DELETE -> android.media.AudioManager.FX_KEYPRESS_DELETE
            Kind.SPACE -> android.media.AudioManager.FX_KEYPRESS_SPACEBAR
            Kind.ENTER -> android.media.AudioManager.FX_KEYPRESS_RETURN
            else -> android.media.AudioManager.FX_KEYPRESS_STANDARD
        }
        audio.playSoundEffect(fx, cfg.soundVol / 100f)
    }

    /** لون التمييز إن كان واضحاً على الخلفية، وإلا لون النص. */
    private fun readableAccent(): Int {
        val back = if (cfg.night) 0.03f else 0.8f
        return if (kotlin.math.abs(Color.luminance(pal.accent) - back) < 0.18f) pal.text else pal.accent
    }

    private fun begin(id: Int, x: Float, y: Float) {
        val cell = hit(x, y) ?: return
        val p = Press(cell, x, y)
        presses[id] = p
        buzz()
        if (cfg.sound) clickSound(cell.key.kind)
        val k = cell.key
        when {
            k.kind == Kind.DELETE -> {
                p.longDone = true
                listener?.onDelete()
                val rep = object : Runnable {
                    var n = 0
                    override fun run() {
                        n++
                        if (n > 10) listener?.onDeleteWord() else listener?.onDelete()
                        handler.postDelayed(this, if (n > 10) 140L else cfg.repeatMs.toLong())
                    }
                }
                p.job = rep
                handler.postDelayed(rep, 420)
            }
            k.kind == Kind.CHAR && k.alts.isNotEmpty() -> {
                val r = Runnable { openPopup(id, p) }
                p.job = r
                handler.postDelayed(r, cfg.longPressMs.toLong())
            }
            k.kind == Kind.SPACE -> {
                val r = Runnable {
                    p.longDone = true
                    openLanguagePopup(id, p)
                }
                p.job = r
                handler.postDelayed(r, cfg.longPressMs.toLong())
            }
        }
        invalidate()
    }

    /** يفتح قائمة البدائل (بالضغط المطوّل أو بالسحب للأعلى). */
    private fun openPopup(id: Int, p: Press) {
        val k = p.cell.key
        if (k.alts.isEmpty() || popup != null) return
        p.longDone = true
        p.job?.let { handler.removeCallbacks(it) }
        buzz()
        val n = k.alts.size
        val cw = minOf(maxOf(p.cell.r.width(), dp(46f)), (width - dp(8f)) / n)
        val total = cw * n
        // المفتاح الأول من البدائل يقع فوق المفتاح مباشرة (ليكون السحب القصير = أول بديل)
        val x0 = p.cell.r.left.coerceIn(dp(4f), maxOf(dp(4f), width - total - dp(4f)))
        val kh = p.cell.r.height()
        val below = p.cell.row == 0
        val y0 = if (below) p.cell.r.bottom + dp(8f) else p.cell.r.top - kh - dp(8f)
        val rects = k.alts.indices.map {
            RectF(x0 + it * cw + dp(3f), y0 + dp(3f), x0 + (it + 1) * cw - dp(3f), y0 + kh - dp(3f))
        }
        val pop = Popup(id, k.alts, rects, RectF(x0, y0, x0 + total, y0 + kh), below, p.cell.r.top, p.cell.r.bottom)
        pop.hover = pop.nearest(p.lastX)
        popup = pop
        invalidate()
    }

    /** ضغط مطوّل على المسافة ثم تمرير: العربية / English / لوحة مفاتيح أخرى. */
    private fun openLanguagePopup(id: Int, p: Press) {
        if (popup != null) return
        buzz()
        val items = listOf("العربية", "English", "⌨")
        val cw = minOf(dp(104f), (width - dp(8f)) / items.size)
        val total = cw * items.size
        val x0 = (p.cell.r.centerX() - total / 2f).coerceIn(dp(4f), maxOf(dp(4f), width - total - dp(4f)))
        val kh = p.cell.r.height()
        val y0 = p.cell.r.top - kh - dp(10f)
        val rects = items.indices.map { RectF(x0 + it * cw + dp(3f), y0 + dp(3f), x0 + (it + 1) * cw - dp(3f), y0 + kh - dp(3f)) }
        // يبدأ التحديد على اللغة الأخرى: ضغطة مطوّلة ثم رفع تبدّل اللغة
        val other = if (isEnglish()) 0 else 1
        val pop = Popup(id, items, rects, RectF(x0, y0, x0 + total, y0 + kh), false, p.cell.r.top, p.cell.r.bottom, true, other, p.lastX)
        pop.hover = other
        popup = pop
        invalidate()
    }

    private fun hoverAt(pop: Popup, x: Float, y: Float): Int {
        if (pop.lang) {
            if (y > pop.cellBottom + dp(40f)) return -1
            return (pop.base + Math.round((x - pop.originX) / dp(56f))).coerceIn(0, pop.items.size - 1)
        }
        val cancel = if (pop.below) y < pop.cellTop - dp(30f) else y > pop.cellBottom + dp(40f)
        return if (cancel) -1 else pop.nearest(x)
    }

    private fun end(id: Int, x: Float, y: Float, cancel: Boolean) {
        val p = presses.remove(id) ?: return
        p.job?.let { handler.removeCallbacks(it) }
        val now = SystemClock.uptimeMillis()
        releasedAt[p.cell] = now
        val pop = popup
        if (pop != null && pop.pointer == id) {
            val h = if (cancel) -1 else hoverAt(pop, x, y)
            popup = null
            if (pop.lang) {
                if (h == 2) listener?.onLangLongPress()
                else if (h >= 0) {
                    showLanguage(h == 1)
                    if (cfg.preview) fades.add(Fade(RectF(p.cell.r), pop.items[h], now))
                }
            } else if (h >= 0) { listener?.onText(pop.items[h]); afterChar() }
            invalidate()
            return
        }
        if (!cancel && !p.longDone && cfg.preview && p.cell.key.kind == Kind.CHAR && p.cell.key.label.isNotEmpty()) {
            fades.add(Fade(RectF(p.cell.r), p.cell.key.label, now))
        }
        if (!p.longDone && !cancel) fire(p.cell.key)
        invalidate()
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val i = e.actionIndex
                begin(e.getPointerId(i), e.getX(i), e.getY(i))
            }
            MotionEvent.ACTION_MOVE -> {
                for (i in 0 until e.pointerCount) {
                    val id = e.getPointerId(i)
                    val p = presses[id] ?: continue
                    val x = e.getX(i)
                    val y = e.getY(i)
                    val pop = popup
                    if (pop != null && pop.pointer == id) {
                        val h = hoverAt(pop, x, y)
                        if (h != pop.hover) {
                            pop.hover = h
                            if (h >= 0 && cfg.haptic) performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            invalidate()
                        }
                        p.lastX = x
                    } else if (p.cell.key.kind == Kind.SPACE && cfg.swipeSpace) {
                        val step = dp(22f)
                        val dx = x - p.lastX
                        if (abs(dx) >= step) {
                            p.job?.let { handler.removeCallbacks(it) }
                            val n = (abs(dx) / step).toInt()
                            val dir = if (dx > 0) 1 else -1
                            repeat(n) { listener?.onCursor(dir) }
                            p.lastX += dir * n * step
                            p.longDone = true
                        }
                    } else if (p.cell.key.kind == Kind.CHAR && p.cell.key.alts.isNotEmpty() &&
                        p.cell.row > 0 && p.startY - y > dp(16f) && !p.longDone
                    ) {
                        // سحب للأعلى: تظهر البدائل فوراً بدون انتظار الضغط المطوّل
                        p.lastX = x
                        openPopup(id, p)
                    } else {
                        val cell = hit(x, y)
                        if (cell?.key !== p.cell.key) {
                            p.job?.let { handler.removeCallbacks(it) }
                            presses.remove(id)
                            releasedAt[p.cell] = SystemClock.uptimeMillis()
                            begin(id, x, y)
                        }
                    }
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val i = e.actionIndex
                end(e.getPointerId(i), e.getX(i), e.getY(i), false)
            }
            MotionEvent.ACTION_CANCEL -> {
                presses.keys.toList().forEach { end(it, 0f, 0f, true) }
                popup = null
                invalidate()
            }
        }
        return true
    }

    private fun afterChar() {
        if (layer == Layer.EN && shift == 1) { shift = 0; rebuild() }
    }

    private fun fire(k: Key) {
        when (k.kind) {
            Kind.CHAR, Kind.SPACE -> { listener?.onText(k.text); afterChar() }
            Kind.ENTER -> listener?.onEnter()
            Kind.SHIFT -> {
                val now = SystemClock.uptimeMillis()
                shift = if (shift == 2) 0 else if (now - lastShiftTap < 350 && shift == 1) 2 else if (shift == 0) 1 else 0
                lastShiftTap = now
                rebuild()
            }
            Kind.EXT -> setLayer(if (layer == Layer.AR_EXT) Layer.AR else Layer.AR_EXT)
            Kind.SYMBOLS -> setLayer(Layer.SYM1)
            Kind.NUMBERS -> setLayer(Layer.NUM)
            Kind.LETTERS -> setLayer(lastLetters)
            Kind.SYM_PAGE -> setLayer(when (layer) { Layer.SYM1 -> Layer.SYM2; Layer.SYM2 -> Layer.SYM3; else -> Layer.SYM1 })
            else -> {}
        }
    }
}
