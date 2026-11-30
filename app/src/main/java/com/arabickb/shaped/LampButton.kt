package com.arabickb.shaped

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.view.View

/**
 * زر الكتابة المعكوسة: دائرة مجوفة؛ عند التشغيل يمتلئ جوفها بالأخضر ويتوهّج،
 * وعند الإطفاء تعود مجوّفة (الكتابة العادية).
 */
class LampButton(context: Context) : View(context) {
    private var lit = false
    private var glow = 0f
    private var animator: ValueAnimator? = null
    private var textColor = 0xFFE6E7EA.toInt()
    private var ringOff = 0xFF8A8F9C.toInt()
    private val lampOn = 0xFF39F58A.toInt()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val d = resources.displayMetrics.density

    fun style(bg: Int, text: Int, accent: Int, lampOff: Int) {
        textColor = text
        ringOff = lampOff
        invalidate()
    }

    /** يشعل أو يطفئ الزر؛ animate = false لتعيين الحالة فوراً. */
    fun setLit(v: Boolean, animate: Boolean = true) {
        if (lit == v && animate) return
        lit = v
        animator?.cancel()
        val target = if (v) 1f else 0f
        if (!animate) {
            glow = target
            invalidate()
            return
        }
        val a = ValueAnimator.ofFloat(glow, target)
        a.duration = 240
        a.addUpdateListener {
            glow = it.animatedValue as Float
            invalidate()
        }
        animator = a
        a.start()
    }

    private fun lerp(a: Int, b: Int, t: Float): Int = Color.argb(
        (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * t).toInt(),
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt(),
    )

    override fun onDetachedFromWindow() {
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val cx = width / 2f
        val cy = height / 2f
        val sw = 2.4f * d
        val r = minOf(width, height) / 2f - sw / 2f - 2f * d
        if (r <= 0f) return

        // توهّج خارجي عند التشغيل
        if (glow > 0.01f) {
            val gr = r * 2.1f
            paint.style = Paint.Style.FILL
            paint.shader = RadialGradient(
                cx, cy, gr,
                intArrayOf(Color.argb((150 * glow).toInt(), 57, 245, 138), Color.argb(0, 57, 245, 138)),
                null, Shader.TileMode.CLAMP,
            )
            canvas.drawCircle(cx, cy, gr, paint)
            paint.shader = null
        }
        // الجوف: شفاف عند الإطفاء، أخضر مضيء عند التشغيل
        paint.style = Paint.Style.FILL
        paint.shader = null
        paint.color = Color.argb((235 * glow).toInt(), 57, 245, 138)
        canvas.drawCircle(cx, cy, r, paint)
        // الإطار
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = sw
        paint.color = lerp(ringOff, lampOn, glow)
        canvas.drawCircle(cx, cy, r, paint)
        // رمز الانعكاس داخل الدائرة
        paint.style = Paint.Style.FILL
        paint.color = lerp(textColor, 0xFF06301A.toInt(), glow)
        paint.textSize = r * 1.05f
        paint.typeface = Typeface.DEFAULT_BOLD
        paint.textAlign = Paint.Align.CENTER
        val fm = paint.fontMetrics
        canvas.drawText("⇄", cx, cy - (fm.ascent + fm.descent) / 2, paint)
    }
}
