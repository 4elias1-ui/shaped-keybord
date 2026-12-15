package com.arabickb.shaped

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.graphics.Color
import kotlin.math.sqrt

/** كل إعدادات الكيبورد تُقرأ من هنا (من SharedPreferences). */
data class KbConfig(
    val themeMode: Int,      // 0 نظام، 1 فاتح، 2 داكن، 3 أسود AMOLED
    val accent: Int,
    val radius: Float,
    val gap: Float,
    val keyHeight: Float,
    val fontScale: Float,
    val widthPct: Int,
    val hPos: Int,           // موضع الكيبورد أفقياً من 0 (يسار) إلى 100 (يمين)
    val bottomPad: Int,      // رفع الكيبورد عن الحافة السفلية (dp)
    val numbers: Boolean,
    val hints: Boolean,
    val flip: Boolean,
    val haptic: Boolean,
    val sound: Boolean,
    val longPressMs: Int,
    val repeatMs: Int,
    val swipeSpace: Boolean,
    val doubleSpace: Boolean,
    val edge: Boolean,
    val preview: Boolean,
    val digits: Int,         // 0 لاتيني، 1 عربي، 2 فارسي
    val funcRound: Boolean,
    val bgMode: Int,         // 0 لون الثيم، 1 تدرّج، 2 صورة
    val bgGrad: Int,
    val bgDim: Int,
    val bgSplit: Boolean,    // خلفية مختلفة للكتابة المعكوسة
    val bgModeR: Int,
    val bgGradR: Int,
    val bgDimR: Int,
    val keyAlpha: Int,
    val previewRow: Boolean,
    val split: Boolean,      // كيبورد منقسم
    val splitGap: Int,       // عرض الفراغ الأوسط %
    val wrapLen: Int,        // تقسيم الأسطر الطويلة (0 = معطّل)
    val suggest: Boolean,    // اقتراح الكلمات
    val autoFix: Boolean,    // تصحيح الأخطاء الشائعة
    val cKey: Int?,
    val cFunc: Int?,
    val cBg: Int?,
    val cAccent: Int?,
    val cText: Int?,
    val phone: Boolean,      // هاتف (أصغر عرض أقل من 600dp)
    val keyStyle: Int,       // 0 ناعم متدرّج، 1 مسطّح، 2 حدود فقط، 3 زجاجي
    val arLayout: Int,       // 0 حديث، 1 Windows، 2 أبجدي، 3 صوتي، 4 فارسي
    val enLayout: Int,       // 0 QWERTY، 1 AZERTY، 2 QWERTZ، 3 Dvorak، 4 Colemak
    val vibMs: Int,          // مدة الاهتزاز (0 = اهتزاز النظام)
    val boldKeys: Boolean,
    val autoCap: Boolean,    // أول حرف كبير تلقائياً (إنجليزي)
    val landscape: Boolean,  // الشاشة أفقية
    val compactTop: Boolean, // أفقي: الأيقونات والاقتراحات في سطر واحد لتوفير الارتفاع
    val screenHdp: Int,      // ارتفاع الشاشة المكتشف (dp)
    val estTotalDp: Int,     // الارتفاع الكلي المقدّر للكيبورد (dp)
    val night: Boolean,
    val enterStyle: Int,     // شكل مفتاح Enter: 0 كلاسيكي، 1 ممتلئ، 2 مستدير، 3 نص «إدخال»
    val enterDyn: Boolean,   // تغيير أيقونة Enter حسب نوع الحقل (إرسال/بحث/تم…)
    val wQuotes: Boolean,    // كاتب: علامات تنصيص ذكية (فتح/إغلاق حسب السياق)
    val wQuoteStyle: Int,    // 0 « »، 1 “ ”
    val wArPunct: Boolean,   // كاتب: , ; ? ← ، ؛ ؟ بعد الحرف العربي
    val wEllipsis: Boolean,  // كاتب: ... ← …
    val wDash: Boolean,      // كاتب: -- ← —
    val wSpacing: Boolean,   // كاتب: حذف المسافة قبل علامات الترقيم
    val wDialogue: Boolean,  // كاتب: متابعة شرطة الحوار في السطر الجديد
    val wIndent: Int,        // كاتب: مسافة بادئة تلقائية للفقرة الجديدة (عدد المسافات)
    val wGoal: Int,          // كاتب: هدف الكلمات اليومي (0 = بدون)
    val wSprint: Int,        // كاتب: مدة سباق الكتابة بالدقائق
    val fixMode: Int,        // التصحيح: 0 إيقاف، 1 تلقائي فوري، 2 نافذة تأكيد عند نهاية الجملة
    val depth: Int = 3,      // عمق المفتاح في الشكل ثلاثي الأبعاد
    val navMode: Int = 0,    // الشريط السفلي: 0 مدمج، 1 لون مخصص، 2 أبيض
    val navColor: Int = 0,
    val soundVol: Int = 60,
    val sugCount: Int,       // عدد الاقتراحات في الصف (3..6، غير ذلك = تلقائي)
    val sugSize: Int,        // حجم خط الاقتراحات (11..22، غير ذلك = تلقائي)
    val typoGlobal: Boolean, // تطبيق قواعد الكاتب (ترقيم عربي، …، —) في كل التطبيقات
    val ctxOn: Boolean,      // فهم سياق الجملة
    val emojiSug: Boolean,   // إيموجي مقترحة
    val shortcutsOn: Boolean,// اختصارات النص
) {
    val amoled: Boolean get() = themeMode == 3

    companion object {
        fun systemNight(ctx: Context): Boolean =
            (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        private fun opt(p: SharedPreferences, k: String): Int? = if (p.contains(k)) p.getInt(k, 0) else null

        /** مقدار ارتفاع الشريط العلوي وبقية الصفوف غير المفاتيح (dp) لحساب ما تبقى للمفاتيح. */
        private fun overheadDp(phone: Boolean, compactTop: Boolean, suggest: Boolean, prow: Boolean, writer: Boolean): Float {
            val top = if (compactTop) 42f else (if (phone) 44f else 52f) + (if (suggest) (if (phone) 34f else 38f) else 0f)
            return top + (if (prow) (if (phone) 28f else 34f) else 0f) + (if (writer) 36f else 0f)
        }

        /** ov: قيم مؤقتة تتجاوز المحفوظ (تُستعمل في شاشة تعديل الحجم لمعاينة النتيجة الفعلية دون حفظ). */
        fun load(p: SharedPreferences, ctx: Context, ov: Map<String, Int>? = null): KbConfig {
            fun gi(k: String, d: Int): Int = ov?.get(k) ?: p.getInt(k, d)
            fun gb(k: String, d: Boolean): Boolean = if (ov != null && ov.containsKey(k)) ov[k] == 1 else p.getBoolean(k, d)
            fun has(k: String): Boolean = (ov != null && ov.containsKey(k)) || p.contains(k)
            val fixModeV = gi("fixmode", if (gb("autofix", true)) 1 else 0)
            val mode = gi("theme", 0)
            val phone = Screen.isPhone(ctx)
            val landscape = Screen.isLandscape(ctx)
            val screenH = Screen.heightDp(ctx).coerceAtLeast(240)
            val compactTop = landscape && Screen.widthDp(ctx) >= 560
            val gapDp = gi("gap", if (phone) 4 else 6)
            val suggestOn = gb("suggest", true)
            val prowOn = gb("prow", !phone)
            val writerOn = gb("writer", false)
            val bpad = gi("bpad", 0)
            val userKey = (if (phone) gi("height_p", 44) else gi("height", 56)).toFloat()
            // التكيّف التلقائي: لا يتجاوز الكيبورد نسبة معيّنة من ارتفاع الشاشة (يحلّ مشكلة الوضع الأفقي)
            val fit = gb("autofit", true)
            val maxPct = if (landscape) gi("maxh_l", 50) else gi("maxh_p", 50)
            val overhead = overheadDp(phone, compactTop, suggestOn, prowOn, writerOn)
            val inner = 16f + 4 * gapDp
            var keyH = userKey
            if (fit) {
                val room = (screenH * maxPct / 100f - overhead - inner - bpad) / 5f
                // أرضية لحجم المفتاح: أصغر قليلاً على الهاتف الأفقي (يُعرض فيه 4 صفوف أطول قليلاً)
                val floor = if (landscape && phone) 24f else 28f
                keyH = minOf(userKey, maxOf(room, floor))
            }
            val est = (overhead + inner + 5 * keyH + bpad).toInt()
            val night = when (mode) {
                1 -> false
                2, 3 -> true
                else -> systemNight(ctx)
            }
            return KbConfig(
                themeMode = mode,
                accent = gi("accent", 5),
                radius = gi("radius", 10).toFloat(),
                gap = gapDp.toFloat(),
                keyHeight = keyH,
                fontScale = gi("font", 100) / 100f,
                widthPct = if (landscape) gi("width_l", if (phone) 80 else 100) else gi("width", 100),
                hPos = if (landscape) gi("hpos_l", 50) else if (has("hpos")) gi("hpos", 50) else when (gi("align", 1)) { 0 -> 0; 2 -> 100; else -> 50 },
                bottomPad = bpad,
                numbers = if (landscape && phone) gb("numbers_l", false) else gb("numbers", true),
                hints = gb("hints", true),
                flip = gb("flip", false),
                haptic = gb("haptic", true),
                sound = gb("sound", false),
                longPressMs = gi("longms", 350),
                repeatMs = gi("repeatms", 45),
                swipeSpace = gb("swipe", true),
                doubleSpace = gb("dspace", true),
                edge = gb("edge", true),
                preview = gb("preview", true),
                digits = gi("digits", 3),
                funcRound = gb("fround", true),
                bgMode = gi("bgmode", 0),
                bgGrad = gi("bggrad", 0),
                bgDim = gi("bgdim", 30),
                bgSplit = gb("bgsplit", false),
                bgModeR = gi("bgmode_r", 0),
                bgGradR = gi("bggrad_r", 0),
                bgDimR = gi("bgdim_r", 30),
                keyAlpha = gi("keyalpha", 100),
                previewRow = prowOn,
                split = gb("split", false),
                splitGap = gi("splitgap", 20),
                wrapLen = gi("wrap", 0),
                suggest = suggestOn,
                autoFix = fixModeV == 1,
                cKey = opt(p, "c_key"),
                cFunc = opt(p, "c_func"),
                cBg = opt(p, "c_bg"),
                cAccent = opt(p, "c_accent"),
                cText = opt(p, "c_text"),
                phone = phone,
                keyStyle = gi("kstyle", 0),
                arLayout = gi("arlayout", 0),
                enLayout = gi("enlayout", 0),
                vibMs = gi("vibms", 14),
                boldKeys = gb("bold", false),
                autoCap = gb("autocap", true),
                landscape = landscape,
                compactTop = compactTop,
                screenHdp = screenH,
                estTotalDp = est,
                night = night,
                enterStyle = gi("enter_style", 1),
                enterDyn = gb("enter_dyn", true),
                wQuotes = gb("w_quotes", true),
                wQuoteStyle = gi("w_qstyle", 0),
                wArPunct = gb("w_arpunct", true),
                wEllipsis = gb("w_ellipsis", true),
                wDash = gb("w_dash", true),
                wSpacing = gb("w_spacing", true),
                wDialogue = gb("w_dialogue", true),
                wIndent = gi("w_indent", 0),
                wGoal = gi("w_goal", 0),
                wSprint = gi("w_sprint", 15),
                fixMode = fixModeV,
                depth = gi("depth", 3),
                navMode = gi("navmode", 0),
                navColor = gi("c_nav", 0),
                soundVol = gi("soundvol", 60),
                sugCount = gi("s_max", 0),
                sugSize = gi("s_size", 0),
                typoGlobal = gb("typo_global", false),
                ctxOn = gb("s_context", true),
                emojiSug = gb("s_emoji", true),
                shortcutsOn = gb("sc_on", true),
            )
        }
    }
}

object Backgrounds {
    val NAMES = listOf("غروب", "محيط", "غابة", "ليل", "وردي", "ثلجي", "شفق", "فجر", "أرجوان", "ذهب", "نعناع", "فحم", "سماء", "كرز")
    val GRADS: Array<IntArray> = arrayOf(
        intArrayOf(0xFF3A1C71.toInt(), 0xFFD76D77.toInt(), 0xFFFFAF7B.toInt()),
        intArrayOf(0xFF0F2027.toInt(), 0xFF2C5364.toInt()),
        intArrayOf(0xFF0B3D2E.toInt(), 0xFF1B8A5A.toInt()),
        intArrayOf(0xFF0F0C29.toInt(), 0xFF302B63.toInt(), 0xFF24243E.toInt()),
        intArrayOf(0xFFFF9A9E.toInt(), 0xFFFAD0C4.toInt()),
        intArrayOf(0xFFE0EAFC.toInt(), 0xFFCFDEF3.toInt()),
        intArrayOf(0xFF1D2B64.toInt(), 0xFFF8CDDA.toInt()),
        intArrayOf(0xFF2C3E50.toInt(), 0xFFFD746C.toInt()),
        intArrayOf(0xFF41295A.toInt(), 0xFF2F0743.toInt()),
        intArrayOf(0xFF5C4400.toInt(), 0xFFC9A227.toInt()),
        intArrayOf(0xFF11998E.toInt(), 0xFF38EF7D.toInt()),
        intArrayOf(0xFF232526.toInt(), 0xFF414345.toInt()),
        intArrayOf(0xFF2193B0.toInt(), 0xFF6DD5ED.toInt()),
        intArrayOf(0xFF3B0A1E.toInt(), 0xFFE94057.toInt()),
    )
}

class Palette(
    val bg: Int, val key: Int, val func: Int, val pressed: Int,
    val text: Int, val hint: Int, val edge: Int, val accent: Int, val onAccent: Int,
) {
    companion object {
        private val DAY = intArrayOf(
            0xFF3F5EFB.toInt(), 0xFF12A56A.toInt(), 0xFFE0457B.toInt(), 0xFF7B4DFF.toInt(),
            0xFFE8650A.toInt(), 0xFF0097A7.toInt(),
        )
        private val NIGHT = intArrayOf(
            0xFF7C9BFF.toInt(), 0xFF4FD6A0.toInt(), 0xFFFF8FB3.toInt(), 0xFFB39BFF.toInt(),
            0xFFFFB066.toInt(), 0xFF22D3EE.toInt(),
        )

        private fun shade(c: Int, f: Float): Int =
            Color.argb(255, (Color.red(c) * f).toInt().coerceIn(0, 255), (Color.green(c) * f).toInt().coerceIn(0, 255), (Color.blue(c) * f).toInt().coerceIn(0, 255))

        private fun blend(a: Int, b: Int, t: Float): Int =
            Color.argb(
                255,
                (Color.red(a) * (1 - t) + Color.red(b) * t).toInt(),
                (Color.green(a) * (1 - t) + Color.green(b) * t).toInt(),
                (Color.blue(a) * (1 - t) + Color.blue(b) * t).toInt(),
            )

        private fun contrastOn(c: Int): Int {
            val lum = (0.299 * Color.red(c) + 0.587 * Color.green(c) + 0.114 * Color.blue(c)) / 255.0
            return if (lum > 0.6) 0xFF101418.toInt() else 0xFFFFFFFF.toInt()
        }

        private fun base(c: KbConfig): Palette {
            val i = c.accent.coerceIn(0, DAY.size - 1)
            return when {
                c.amoled -> Palette(
                    0xFF000000.toInt(), 0xFF1A1A1D.toInt(), 0xFF2A2A2E.toInt(), 0xFF3C3C42.toInt(),
                    0xFFFFFFFF.toInt(), 0xFF8A8F9C.toInt(), 0xFF0A0A0C.toInt(), NIGHT[i], 0xFF06202A.toInt(),
                )
                c.night -> Palette(
                    0xFF121315.toInt(), 0xFF212224.toInt(), 0xFF2E3033.toInt(), 0xFF45484D.toInt(),
                    0xFFE6E7EA.toInt(), 0xFF8A8F9C.toInt(), 0xFF0A0A0B.toInt(), NIGHT[i], 0xFF06202A.toInt(),
                )
                else -> Palette(
                    0xFFE4E7EE.toInt(), 0xFFFFFFFF.toInt(), 0xFFCBD0DB.toInt(), 0xFFB4BBCB.toInt(),
                    0xFF16181D.toInt(), 0xFF7B8190.toInt(), 0xFFB5BBC9.toInt(), DAY[i], 0xFFFFFFFF.toInt(),
                )
            }
        }

        /** الألوان الأساسية للثيم، ثم تُطبَّق فوقها الألوان المخصصة إن وُجدت. */
        fun of(c: KbConfig): Palette {
            val b = base(c)
            val ck = c.cKey
            val cf = c.cFunc
            val cb = c.cBg
            val ca = c.cAccent
            val ct = c.cText
            if (ck == null && cf == null && cb == null && ca == null && ct == null) return b
            val key = ck ?: b.key
            val func = cf ?: b.func
            val bg = cb ?: b.bg
            val accent = ca ?: b.accent
            val text = ct ?: b.text
            val pressed = if (ck != null || cf != null) blend(func, text, 0.2f) else b.pressed
            val edge = if (ck != null) shade(key, 0.75f) else b.edge
            val hint = if (ct != null) blend(text, bg, 0.45f) else b.hint
            val onAccent = if (ca != null) contrastOn(accent) else b.onAccent
            return Palette(bg, key, func, pressed, text, hint, edge, accent, onAccent)
        }
    }
}

/** التعرّف على الشاشة: الأبعاد والاتجاه ونوع الجهاز، لتكييف الكيبورد معها. */
object Screen {
    fun widthDp(ctx: Context): Int = ctx.resources.configuration.screenWidthDp
    fun heightDp(ctx: Context): Int = ctx.resources.configuration.screenHeightDp
    fun isLandscape(ctx: Context): Boolean =
        ctx.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    fun isPhone(ctx: Context): Boolean = ctx.resources.configuration.smallestScreenWidthDp < 600

    /** القطر الفعلي التقريبي بالإنش. */
    fun diagonalInches(ctx: Context): Double {
        val dm = ctx.resources.displayMetrics
        val w = dm.widthPixels / dm.xdpi.toDouble()
        val h = dm.heightPixels / dm.ydpi.toDouble()
        return sqrt(w * w + h * h)
    }

    fun describe(ctx: Context, c: KbConfig): String {
        val dm = ctx.resources.displayMetrics
        val pct = if (c.screenHdp > 0) c.estTotalDp * 100 / c.screenHdp else 0
        return "الشاشة: " + widthDp(ctx) + "×" + heightDp(ctx) + " dp  (" + dm.widthPixels + "×" + dm.heightPixels + " بكسل)\n" +
            "الحجم التقريبي: " + String.format(java.util.Locale.US, "%.1f", diagonalInches(ctx)) + " إنش • الكثافة " + dm.densityDpi + " dpi\n" +
            "الجهاز: " + (if (isPhone(ctx)) "هاتف" else "تابلت") + " • الاتجاه الحالي: " + (if (isLandscape(ctx)) "أفقي" else "عمودي") + "\n" +
            "ارتفاع الكيبورد المحسوب الآن: نحو " + c.estTotalDp + " dp (" + pct + "% من ارتفاع الشاشة)"
    }
}
