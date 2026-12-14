package com.arabickb.shaped

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.view.View
import kotlin.math.cos
import kotlin.math.sin

/** أيقونات الأدوات. كلها مرسومة برمجياً على شبكة 24×24 فتبقى واضحة بأي حجم ولون. */
enum class Ic {
    GEAR, EMOJI, CLIPBOARD, TOOLBOX, GLOBE, CALC, COFFEE, CLOCK, CALENDAR, UNDO, REDO,
    HAND_BOTH, HAND_RIGHT, HAND_LEFT, RESIZE, SWAP, DIGITS, CONTRAST, SUGGEST, KEYBOARD,
    TXT_UP, TXT_LOW, TXT_CAP, PROOF, SYNONYM, SPRINT, PHRASES, CLEAN, DECOR, STATS, SORT, UNIQUE,
}

class IconView(context: Context) : View(context) {
    var icon: Ic = Ic.GEAR
        set(v) { field = v; invalidate() }
    var tint: Int = 0xFF888888.toInt()
        set(v) { field = v; invalidate() }

    /** نسبة حجم الأيقونة من أصغر ضلعي المساحة المتاحة. */
    var iconScale: Float = 1f
        set(v) { field = v; invalidate() }

    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
        strokeWidth = 1.9f
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val path = Path()
    private val rf = RectF()

    private fun line(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float) = c.drawLine(x1, y1, x2, y2, stroke)

    private fun rr(c: Canvas, l: Float, t: Float, r: Float, b: Float, rad: Float, p: Paint) {
        rf.set(l, t, r, b)
        c.drawRoundRect(rf, rad, rad, p)
    }

    private fun circ(c: Canvas, cx: Float, cy: Float, r: Float, p: Paint) = c.drawCircle(cx, cy, r, p)

    private fun label(c: Canvas, s: String, size: Float) {
        fill.textSize = size
        fill.textAlign = Paint.Align.CENTER
        fill.typeface = Typeface.DEFAULT_BOLD
        val fm = fill.fontMetrics
        c.drawText(s, 12f, 12f - (fm.ascent + fm.descent) / 2f, fill)
    }

    private fun hand(c: Canvas, mode: Int) {
        // الهاتف
        rr(c, 6f, 2.5f, 18f, 21.5f, 2.8f, stroke)
        line(c, 10.5f, 4.9f, 13.5f, 4.9f)
        // منطقة الكيبورد: إطار باهت + الجزء النشط ممتلئ
        stroke.alpha = 110
        rr(c, 7.8f, 11.5f, 16.2f, 19.3f, 1.3f, stroke)
        stroke.color = tint
        when (mode) {
            0 -> rr(c, 7.8f, 11.5f, 16.2f, 19.3f, 1.3f, fill)
            1 -> rr(c, 12.2f, 11.5f, 16.2f, 19.3f, 1.3f, fill)
            else -> rr(c, 7.8f, 11.5f, 11.8f, 19.3f, 1.3f, fill)
        }
    }

    override fun onDraw(c: Canvas) {
        val side = minOf(width, height) * iconScale
        if (side <= 0f) return
        val u = side / 24f
        stroke.color = tint
        fill.color = tint
        c.save()
        c.translate((width - side) / 2f, (height - side) / 2f)
        c.scale(u, u)
        when (icon) {
            Ic.GEAR -> {
                circ(c, 12f, 12f, 3.2f, stroke)
                circ(c, 12f, 12f, 7f, stroke)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val cs = cos(a).toFloat()
                    val sn = sin(a).toFloat()
                    line(c, 12f + cs * 7f, 12f + sn * 7f, 12f + cs * 9.9f, 12f + sn * 9.9f)
                }
            }
            Ic.EMOJI -> {
                circ(c, 12f, 12f, 9.5f, stroke)
                circ(c, 8.8f, 10f, 1.25f, fill)
                circ(c, 15.2f, 10f, 1.25f, fill)
                rf.set(7f, 7f, 17f, 17.5f)
                c.drawArc(rf, 25f, 130f, false, stroke)
            }
            Ic.CLIPBOARD -> {
                rr(c, 5f, 4.5f, 19f, 21.5f, 2.5f, stroke)
                rr(c, 8.5f, 2.5f, 15.5f, 6.5f, 1.5f, fill)
                line(c, 8.5f, 11f, 15.5f, 11f)
                line(c, 8.5f, 15f, 15.5f, 15f)
                line(c, 8.5f, 18.5f, 12.5f, 18.5f)
            }
            Ic.TOOLBOX -> {
                rr(c, 3f, 8f, 21f, 20.5f, 2.5f, stroke)
                path.reset()
                path.moveTo(8.5f, 8f)
                path.lineTo(8.5f, 5.5f)
                path.lineTo(15.5f, 5.5f)
                path.lineTo(15.5f, 8f)
                c.drawPath(path, stroke)
                line(c, 3f, 13.5f, 21f, 13.5f)
                rr(c, 10.5f, 11.5f, 13.5f, 15.5f, 0.8f, fill)
            }
            Ic.GLOBE -> {
                circ(c, 12f, 12f, 9.5f, stroke)
                rf.set(8f, 2.5f, 16f, 21.5f)
                c.drawOval(rf, stroke)
                line(c, 2.5f, 12f, 21.5f, 12f)
                line(c, 3.9f, 7f, 20.1f, 7f)
                line(c, 3.9f, 17f, 20.1f, 17f)
            }
            Ic.CALC -> {
                rr(c, 5f, 2.5f, 19f, 21.5f, 2.5f, stroke)
                rr(c, 7.5f, 5f, 16.5f, 9f, 1f, fill)
                for (row in 0 until 3) for (col in 0 until 3) circ(c, 8.7f + col * 3.3f, 12.8f + row * 3.1f, 0.95f, fill)
            }
            Ic.COFFEE -> {
                rr(c, 4.5f, 9.5f, 16f, 19f, 3f, stroke)
                rf.set(13.5f, 10.8f, 20f, 16.2f)
                c.drawArc(rf, -90f, 180f, false, stroke)
                line(c, 7.5f, 3f, 7.5f, 6.5f)
                line(c, 10.3f, 3f, 10.3f, 6.5f)
                line(c, 13.1f, 3f, 13.1f, 6.5f)
                line(c, 3.5f, 21.8f, 17f, 21.8f)
            }
            Ic.CLOCK -> {
                circ(c, 12f, 12f, 9.5f, stroke)
                line(c, 12f, 12f, 12f, 6.3f)
                line(c, 12f, 12f, 15.9f, 14.3f)
            }
            Ic.CALENDAR -> {
                rr(c, 3.5f, 5f, 20.5f, 20.5f, 2.5f, stroke)
                line(c, 3.5f, 9.8f, 20.5f, 9.8f)
                line(c, 8f, 2.8f, 8f, 6.8f)
                line(c, 16f, 2.8f, 16f, 6.8f)
                for (i in 0 until 3) circ(c, 8f + i * 4f, 13.7f, 1f, fill)
                for (i in 0 until 2) circ(c, 8f + i * 4f, 17.1f, 1f, fill)
            }
            Ic.UNDO, Ic.REDO -> {
                if (icon == Ic.REDO) c.scale(-1f, 1f, 12f, 12f)
                path.reset()
                path.moveTo(9f, 5f)
                path.lineTo(4.5f, 9.5f)
                path.lineTo(9f, 14f)
                c.drawPath(path, stroke)
                path.reset()
                path.moveTo(4.8f, 9.5f)
                path.lineTo(14f, 9.5f)
                path.cubicTo(18.2f, 9.5f, 20f, 12.2f, 20f, 15f)
                path.cubicTo(20f, 18f, 17.8f, 20f, 14.5f, 20f)
                path.lineTo(10f, 20f)
                c.drawPath(path, stroke)
            }
            Ic.HAND_BOTH -> hand(c, 0)
            Ic.HAND_RIGHT -> hand(c, 1)
            Ic.HAND_LEFT -> hand(c, 2)
            Ic.RESIZE -> {
                rr(c, 3.5f, 3.5f, 20.5f, 20.5f, 2.2f, stroke)
                line(c, 8f, 16f, 16f, 8f)
                line(c, 11.5f, 8f, 16f, 8f)
                line(c, 16f, 8f, 16f, 12.5f)
                line(c, 12.5f, 16f, 8f, 16f)
                line(c, 8f, 16f, 8f, 11.5f)
            }
            Ic.SWAP -> {
                line(c, 4f, 8f, 20f, 8f)
                line(c, 16f, 4.5f, 20f, 8f)
                line(c, 16f, 11.5f, 20f, 8f)
                line(c, 20f, 16f, 4f, 16f)
                line(c, 8f, 12.5f, 4f, 16f)
                line(c, 8f, 19.5f, 4f, 16f)
            }
            Ic.DIGITS -> label(c, "١٢٣", 10.5f)
            Ic.CONTRAST -> {
                circ(c, 12f, 12f, 9.2f, stroke)
                path.reset()
                rf.set(2.8f, 2.8f, 21.2f, 21.2f)
                path.addArc(rf, 90f, 180f)
                path.close()
                c.drawPath(path, fill)
            }
            Ic.SUGGEST -> {
                rr(c, 3f, 6.5f, 21f, 17.5f, 3.2f, stroke)
                circ(c, 8f, 12f, 1.15f, fill)
                circ(c, 12f, 12f, 1.15f, fill)
                circ(c, 16f, 12f, 1.15f, fill)
            }
            Ic.KEYBOARD -> {
                rr(c, 2.5f, 5.5f, 21.5f, 18.5f, 2.5f, stroke)
                for (i in 0 until 4) circ(c, 6.3f + i * 3.8f, 9.5f, 0.9f, fill)
                for (i in 0 until 3) circ(c, 8.2f + i * 3.8f, 12.7f, 0.9f, fill)
                line(c, 7.5f, 15.6f, 16.5f, 15.6f)
            }
            Ic.PROOF -> {
                path.reset()
                path.moveTo(4f, 11.5f)
                path.lineTo(9f, 16.5f)
                path.lineTo(20f, 5.5f)
                c.drawPath(path, stroke)
                path.reset()
                path.moveTo(3.5f, 21f)
                path.cubicTo(6f, 18.5f, 8f, 23.5f, 10.5f, 21f)
                path.cubicTo(13f, 18.5f, 15f, 23.5f, 17.5f, 21f)
                path.cubicTo(19f, 19.5f, 20f, 20.5f, 20.5f, 21f)
                c.drawPath(path, stroke)
            }
            Ic.SYNONYM -> {
                line(c, 4f, 8f, 17f, 8f)
                line(c, 13.5f, 4.5f, 17f, 8f)
                line(c, 13.5f, 11.5f, 17f, 8f)
                line(c, 20f, 16f, 7f, 16f)
                line(c, 10.5f, 12.5f, 7f, 16f)
                line(c, 10.5f, 19.5f, 7f, 16f)
            }
            Ic.SPRINT -> {
                circ(c, 12f, 13.5f, 8f, stroke)
                line(c, 12f, 13.5f, 12f, 9f)
                line(c, 12f, 13.5f, 15f, 15f)
                line(c, 9.5f, 2.8f, 14.5f, 2.8f)
                line(c, 12f, 2.8f, 12f, 5.5f)
            }
            Ic.PHRASES -> label(c, "“ ”", 13f)
            Ic.CLEAN -> label(c, "⌫", 15f)
            Ic.DECOR -> label(c, "✦", 16f)
            Ic.STATS -> label(c, "123", 10.5f)
            Ic.SORT -> label(c, "↕", 16f)
            Ic.UNIQUE -> label(c, "≠", 16f)
            Ic.TXT_UP -> label(c, "AA", 12.5f)
            Ic.TXT_LOW -> label(c, "aa", 12.5f)
            Ic.TXT_CAP -> label(c, "Aa", 12.5f)
        }
        c.restore()
    }
}
