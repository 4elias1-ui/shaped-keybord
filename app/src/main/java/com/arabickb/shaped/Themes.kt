package com.arabickb.shaped

import android.content.Context
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.view.View

/** ثيم جاهز: data بصيغة مفاتيح الإعدادات، وبقية الحقول للمعاينة المصغّرة فقط. grad ≥ 0 يعني خلفية متدرجة. */
class ThemeDef(val name: String, val data: String, val bg: Int, val key: Int, val accent: Int, val text: Int, val grad: Int = -1)

object ReadyThemes {
    val ALL: List<ThemeDef> = listOf(
        ThemeDef("سماوي ليلي", "theme=2;accent=5;kstyle=0;radius=12;gap=5", 0xFF121315.toInt(), 0xFF212224.toInt(), 0xFF22D3EE.toInt(), 0xFFE6E7EA.toInt()),
        ThemeDef("أبيض نقي", "theme=1;accent=0;kstyle=0;radius=12;gap=5", 0xFFE4E7EE.toInt(), 0xFFFFFFFF.toInt(), 0xFF3F5EFB.toInt(), 0xFF16181D.toInt()),
        ThemeDef("أسود ذهبي", "theme=3;kstyle=4;c_accent=-2838729;c_key=-15264755;c_func=-14541550;c_text=-792639;radius=12;gap=5", 0xFF000000.toInt(), -15264755, -2838729, -792639),
        ThemeDef("غابة", "theme=2;kstyle=6;c_bg=-16048361;c_key=-15453398;c_func=-14988741;c_accent=-11870592;c_text=-1640724;radius=12;gap=5", -16048361, -15453398, -11870592, -1640724),
        ThemeDef("وردي ناعم", "theme=1;kstyle=7;radius=14;c_bg=-6932;c_key=-1;c_func=-15660;c_accent=-2079365;c_text=-12969436;gap=5", -6932, -1, -2079365, -12969436),
        ThemeDef("نيون", "theme=3;kstyle=5;radius=12;c_accent=-53613;c_key=-15921900;c_func=-15069136;c_text=-1507329;gap=5", 0xFF000000.toInt(), -15921900, -53613, -1507329),
        ThemeDef("زجاجي ليلي", "theme=2;accent=5;kstyle=3;radius=14;bgmode=1;bggrad=3;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFF22D3EE.toInt(), 0xFFFFFFFF.toInt(), 3),
        ThemeDef("غروب زجاجي", "theme=2;accent=2;kstyle=3;radius=14;bgmode=1;bggrad=0;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFFF59E0B.toInt(), 0xFFFFFFFF.toInt(), 0),
        ThemeDef("محيط", "theme=2;accent=5;kstyle=3;radius=12;bgmode=1;bggrad=1;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFF22D3EE.toInt(), 0xFFFFFFFF.toInt(), 1),
        ThemeDef("رمادي كلاسيكي", "theme=1;accent=0;kstyle=1;radius=10;gap=5", 0xFFE4E7EE.toInt(), 0xFFFFFFFF.toInt(), 0xFF3F5EFB.toInt(), 0xFF16181D.toInt()),
        ThemeDef("Dracula", "theme=2;kstyle=6;radius=10;c_bg=-14144970;c_key=-12302502;c_func=-13355194;c_accent=-4353031;c_text=-460558;gap=5", 0xFF282A36.toInt(), 0xFF44475A.toInt(), 0xFFBD93F9.toInt(), 0xFFF8F8F2.toInt()),
        ThemeDef("Nord", "theme=2;kstyle=1;radius=10;c_bg=-13749184;c_key=-12893614;c_func=-12366754;c_accent=-7814960;c_text=-1249292;gap=5", 0xFF2E3440.toInt(), 0xFF3B4252.toInt(), 0xFF88C0D0.toInt(), 0xFFECEFF4.toInt()),
        ThemeDef("Solarized داكن", "theme=2;kstyle=0;radius=10;c_bg=-16766154;c_key=-16304574;c_func=-15776430;c_accent=-4880128;c_text=-1120043;gap=5", 0xFF002B36.toInt(), 0xFF073642.toInt(), 0xFFB58900.toInt(), 0xFFEEE8D5.toInt()),
        ThemeDef("Solarized فاتح", "theme=1;kstyle=0;radius=10;c_bg=-133405;c_key=-1041;c_func=-1120043;c_accent=-14251054;c_text=-10981771;gap=5", 0xFFFDF6E3.toInt(), 0xFFFFFBEF.toInt(), 0xFF268BD2.toInt(), 0xFF586E75.toInt()),
        ThemeDef("Monokai", "theme=2;kstyle=0;radius=10;c_bg=-14211038;c_key=-12698318;c_func=-11974594;c_accent=-5840338;c_text=-460558;gap=5", 0xFF272822.toInt(), 0xFF3E3D32.toInt(), 0xFFA6E22E.toInt(), 0xFFF8F8F2.toInt()),
        ThemeDef("Gruvbox", "theme=2;kstyle=4;radius=10;c_bg=-14145496;c_key=-12830666;c_func=-11515579;c_accent=-344785;c_text=-1320014;gap=5", 0xFF282828.toInt(), 0xFF3C3836.toInt(), 0xFFFABD2F.toInt(), 0xFFEBDBB2.toInt()),
        ThemeDef("Tokyo Night", "theme=2;kstyle=6;radius=12;c_bg=-15066330;c_key=-14407621;c_func=-13683891;c_accent=-8740105;c_text=-4142347;gap=5", 0xFF1A1B26.toInt(), 0xFF24283B.toInt(), 0xFF7AA2F7.toInt(), 0xFFC0CAF5.toInt()),
        ThemeDef("Catppuccin داكن", "theme=2;kstyle=7;radius=12;c_bg=-14803410;c_key=-13553084;c_func=-12236966;c_accent=-3430665;c_text=-3287308;gap=5", 0xFF1E1E2E.toInt(), 0xFF313244.toInt(), 0xFFCBA6F7.toInt(), 0xFFCDD6F4.toInt()),
        ThemeDef("Catppuccin فاتح", "theme=1;kstyle=7;radius=12;c_bg=-1052171;c_key=-1;c_func=-3354406;c_accent=-7849489;c_text=-11776151;gap=5", 0xFFEFF1F5.toInt(), 0xFFFFFFFF.toInt(), 0xFF8839EF.toInt(), 0xFF4C4F69.toInt()),
        ThemeDef("كرز", "theme=2;kstyle=6;radius=12;c_bg=-13956590;c_key=-11922912;c_func=-10610134;c_accent=-45715;c_text=-6678;gap=5", 0xFF2B0A12.toInt(), 0xFF4A1220.toInt(), 0xFFFF4D6D.toInt(), 0xFFFFE5EA.toInt()),
        ThemeDef("لافندر", "theme=1;kstyle=7;radius=14;c_bg=-1448715;c_key=-1;c_func=-2897430;c_accent=-8696321;c_text=-13752752;gap=5", 0xFFE9E4F5.toInt(), 0xFFFFFFFF.toInt(), 0xFF7B4DFF.toInt(), 0xFF2E2650.toInt()),
        ThemeDef("نعناع", "theme=1;kstyle=7;radius=14;c_bg=-2231318;c_key=-1;c_func=-4201004;c_accent=-15555222;c_text=-15582420;gap=5", 0xFFDDF3EA.toInt(), 0xFFFFFFFF.toInt(), 0xFF12A56A.toInt(), 0xFF123B2C.toInt()),
        ThemeDef("رمال الصحراء", "theme=1;kstyle=4;radius=12;c_bg=-924468;c_key=-1814;c_func=-2045021;c_accent=-3900898;c_text=-11913962;gap=5", 0xFFF1E4CC.toInt(), 0xFFFFF8EA.toInt(), 0xFFC47A1E.toInt(), 0xFF4A3516.toInt()),
        ThemeDef("قهوة", "theme=2;kstyle=4;radius=12;c_bg=-14674673;c_key=-13360102;c_func=-12242657;c_accent=-2973589;c_text=-793133;gap=5", 0xFF20150F.toInt(), 0xFF34241A.toInt(), 0xFFD2A06B.toInt(), 0xFFF3E5D3.toInt()),
        ThemeDef("أزرق ملكي", "theme=2;kstyle=6;radius=12;c_bg=-16050896;c_key=-15457459;c_func=-14930077;c_accent=-11760129;c_text=-1642753;gap=5", 0xFF0B1530.toInt(), 0xFF14234D.toInt(), 0xFF4C8DFF.toInt(), 0xFFE6EEFF.toInt()),
        ThemeDef("وردي ذهبي", "theme=1;kstyle=7;radius=16;c_bg=-466460;c_key=-2571;c_func=-866612;c_accent=-3573622;c_text=-10868173;gap=5", 0xFFF8E1E4.toInt(), 0xFFFFF5F5.toInt(), 0xFFC9788A.toInt(), 0xFF5A2A33.toInt()),
        ThemeDef("ثلجي", "theme=1;kstyle=0;radius=12;c_bg=-1642246;c_key=-1;c_func=-3153678;c_accent=-13664019;c_text=-14730657;gap=5", 0xFFE6F0FA.toInt(), 0xFFFFFFFF.toInt(), 0xFF2F80ED.toInt(), 0xFF1F3A5F.toInt()),
        ThemeDef("iOS", "theme=1;kstyle=4;radius=8;c_bg=-3025959;c_key=-1;c_func=-5393990;c_accent=-16745729;c_text=-16777216;gap=5", 0xFFD1D3D9.toInt(), 0xFFFFFFFF.toInt(), 0xFF007AFF.toInt(), 0xFF000000.toInt()),
        ThemeDef("Gboard داكن", "theme=2;kstyle=1;radius=12;c_bg=-14671580;c_key=-12828605;c_func=-13816015;c_accent=-7686920;c_text=-1512723;gap=5", 0xFF202124.toInt(), 0xFF3C4043.toInt(), 0xFF8AB4F8.toInt(), 0xFFE8EAED.toInt()),
        ThemeDef("زمردي ليلي", "theme=2;kstyle=0;radius=12;c_bg=-16048358;c_key=-15584213;c_func=-15252166;c_accent=-13315175;c_text=-1572875;gap=5", 0xFF0B1F1A.toInt(), 0xFF12342B.toInt(), 0xFF34D399.toInt(), 0xFFE7FFF5.toInt()),
        ThemeDef("بنفسج غامق", "theme=2;kstyle=0;radius=12;c_bg=-15331287;c_key=-14411200;c_func=-13556646;c_accent=-5796870;c_text=-922113;gap=5", 0xFF161029.toInt(), 0xFF241A40.toInt(), 0xFFA78BFA.toInt(), 0xFFF1EDFF.toInt()),
        ThemeDef("فحمي برتقالي", "theme=2;kstyle=0;radius=12;c_bg=-15198181;c_key=-14211286;c_func=-12632250;c_accent=-290244;c_text=-328966;gap=5", 0xFF18181B.toInt(), 0xFF27272A.toInt(), 0xFFFB923C.toInt(), 0xFFFAFAFA.toInt()),
        ThemeDef("ورق قديم", "theme=1;kstyle=0;radius=12;c_bg=-1384504;c_key=-264988;c_func=-2570331;c_accent=-7643596;c_text=-12899814;gap=5", 0xFFEADFC8.toInt(), 0xFFFBF4E4.toInt(), 0xFF8B5E34.toInt(), 0xFF3B2A1A.toInt()),
        ThemeDef("سماء فاتحة", "theme=1;kstyle=0;radius=12;c_bg=-2298117;c_key=-1;c_func=-4465163;c_accent=-16553567;c_text=-15979968;gap=5", 0xFFDCEEFB.toInt(), 0xFFFFFFFF.toInt(), 0xFF0369A1.toInt(), 0xFF0C2A40.toInt()),
        ThemeDef("تباين عالٍ", "theme=3;kstyle=1;radius=12;c_bg=-16777216;c_key=-15066598;c_func=-13421773;c_accent=-10752;c_text=-1;gap=5", 0xFF000000.toInt(), 0xFF1A1A1A.toInt(), 0xFFFFD600.toInt(), 0xFFFFFFFF.toInt()),
        ThemeDef("محيط ثلاثي", "theme=2;kstyle=4;radius=14;c_bg=-16115409;c_key=-15259067;c_func=-14469804;c_accent=-10158118;c_text=-1641985", 0xFF0A192F.toInt(), 0xFF172A45.toInt(), 0xFF64FFDA.toInt(), 0xFFE6F1FF.toInt()),
        ThemeDef("حلوى", "theme=1;kstyle=4;radius=14;c_bg=-7188;c_key=-1;c_func=-15660;c_accent=-2739348;c_text=-11923933", 0xFFFFE3EC.toInt(), 0xFFFFFFFF.toInt(), 0xFFD6336C.toInt(), 0xFF4A0E23.toInt()),
        ThemeDef("نيون أخضر", "theme=3;kstyle=5;radius=14;c_bg=-16777216;c_key=-15722480;c_func=-15195112;c_accent=-12976364;c_text=-1048598", 0xFF000000.toInt(), 0xFF101810.toInt(), 0xFF39FF14.toInt(), 0xFFEFFFEA.toInt()),
        ThemeDef("نيون بنفسجي", "theme=3;kstyle=5;radius=14;c_bg=-16318449;c_key=-15398364;c_func=-14478792;c_accent=-3703297;c_text=-594689", 0xFF07000F.toInt(), 0xFF150A24.toInt(), 0xFFC77DFF.toInt(), 0xFFF6ECFF.toInt()),
        ThemeDef("شفق", "theme=2;kstyle=6;radius=14;c_bg=-15594718;c_key=-14411202;c_func=-13359528;c_accent=-34106;c_text=-265985", 0xFF120B22.toInt(), 0xFF241A3E.toInt(), 0xFFFF7AC6.toInt(), 0xFFFBF0FF.toInt()),
        ThemeDef("فجر", "theme=1;kstyle=6;radius=14;c_bg=-3610;c_key=-1;c_func=-9022;c_accent=-4046580;c_text=-12903154", 0xFFFFF1E6.toInt(), 0xFFFFFFFF.toInt(), 0xFFC2410C.toInt(), 0xFF3B1D0E.toInt()),
        ThemeDef("كبسولة ليلية", "theme=2;kstyle=7;radius=14;c_bg=-15723496;c_key=-14735826;c_func=-13880000;c_accent=-11744784;c_text=-920071", 0xFF101418.toInt(), 0xFF1F262E.toInt(), 0xFF4CC9F0.toInt(), 0xFFF1F5F9.toInt()),
        ThemeDef("كبسولة فاتحة", "theme=1;kstyle=7;radius=14;c_bg=-1117449;c_key=-1;c_func=-2563862;c_accent=-14326805;c_text=-15788246", 0xFFEEF2F7.toInt(), 0xFFFFFFFF.toInt(), 0xFF2563EB.toInt(), 0xFF0F172A.toInt()),
        ThemeDef("بساطة داكنة", "theme=2;kstyle=8;radius=14;c_bg=-15658735;c_key=-14540254;c_func=-14277082;c_accent=-657931;c_text=-328966", 0xFF111111.toInt(), 0xFF222222.toInt(), 0xFFF5F5F5.toInt(), 0xFFFAFAFA.toInt()),
        ThemeDef("بساطة فاتحة", "theme=1;kstyle=8;radius=14;c_bg=-328966;c_key=-1;c_func=-1513240;c_accent=-14540254;c_text=-15658735", 0xFFFAFAFA.toInt(), 0xFFFFFFFF.toInt(), 0xFF222222.toInt(), 0xFF111111.toInt()),
        ThemeDef("سايبربانك", "theme=3;kstyle=5;radius=10;c_bg=-16777216;c_key=-15924703;c_func=-15070405;c_accent=-54675;c_text=-3016705;gap=5", 0xFF000000.toInt(), 0xFF0D0221.toInt(), 0xFFFF2A6D.toInt(), 0xFFD1F7FF.toInt()),
        ThemeDef("ماتريكس", "theme=3;kstyle=2;radius=10;c_bg=-16777216;c_key=-16770550;c_func=-16767473;c_accent=-16711834;c_text=-4784176;gap=5", 0xFF000000.toInt(), 0xFF001A0A.toInt(), 0xFF00FF66.toInt(), 0xFFB6FFD0.toInt()),
        ThemeDef("غابة زجاجي", "theme=2;accent=4;kstyle=3;radius=14;bgmode=1;bggrad=2;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFF34D399.toInt(), 0xFFFFFFFF.toInt(), 2),
        ThemeDef("شفق زجاجي", "theme=2;accent=6;kstyle=3;radius=14;bgmode=1;bggrad=6;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFFF472B6.toInt(), 0xFFFFFFFF.toInt(), 6),
        ThemeDef("فجر زجاجي", "theme=2;accent=3;kstyle=3;radius=14;bgmode=1;bggrad=7;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFFFBBF24.toInt(), 0xFFFFFFFF.toInt(), 7),
        ThemeDef("أرجوان زجاجي", "theme=2;accent=6;kstyle=3;radius=14;bgmode=1;bggrad=8;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFFC084FC.toInt(), 0xFFFFFFFF.toInt(), 8),
        ThemeDef("نعناع زجاجي", "theme=2;accent=4;kstyle=3;radius=14;bgmode=1;bggrad=10;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFF34D399.toInt(), 0xFFFFFFFF.toInt(), 10),
        ThemeDef("سماء زجاجي", "theme=2;accent=5;kstyle=3;radius=14;bgmode=1;bggrad=12;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFF22D3EE.toInt(), 0xFFFFFFFF.toInt(), 12),
        ThemeDef("كرز زجاجي", "theme=2;accent=3;kstyle=3;radius=14;bgmode=1;bggrad=13;gap=5", 0xFF000000.toInt(), 0x55FFFFFF.toInt(), 0xFFFB7185.toInt(), 0xFFFFFFFF.toInt(), 13),
    )
}

/** معاينة مصغّرة لثيم: خلفية ومفاتيح وزر مميّز. */
class ThemeSwatch(context: Context, private val def: ThemeDef) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rf = RectF()

    override fun onDraw(c: Canvas) {
        val d = resources.displayMetrics.density
        val w = width.toFloat()
        val h = height.toFloat()
        rf.set(0f, 0f, w, h)
        if (def.grad >= 0 && def.grad < Backgrounds.GRADS.size) {
            val g = Backgrounds.GRADS[def.grad]
            p.shader = LinearGradient(0f, 0f, 0f, h, g[0], g[g.size - 1], Shader.TileMode.CLAMP)
        } else {
            p.shader = null
            p.color = def.bg
        }
        c.drawRoundRect(rf, 12 * d, 12 * d, p)
        p.shader = null
        fun num(k: String, def: Int) = Regex("(^|;)$k=(\\d+)").find(this.def.data)?.groupValues?.get(2)?.toInt() ?: def
        val style = num("kstyle", 0)
        val corner = num("radius", 10) * d / 3.5f
        val pad = 8 * d
        val gap = 3 * d
        val rows = 3
        val rh = (h - 2 * pad - (rows - 1) * gap) / rows
        val cols = intArrayOf(6, 5, 4)
        for (r in 0 until rows) {
            val n = cols[r]
            val kw = (w - 2 * pad - (n - 1) * gap) / n
            for (i in 0 until n) {
                val l = pad + i * (kw + gap)
                val t = pad + r * (rh + gap)
                p.color = if (r == rows - 1 && i == n - 1) def.accent else def.key
                rf.set(l, t, l + kw, t + rh)
                val r2 = if (style == 7) rh / 2 else corner
                if (style == 4) {
                    val face = p.color
                    p.color = 0x66000000
                    rf.offset(0f, 2 * d)
                    c.drawRoundRect(rf, r2, r2, p)
                    rf.offset(0f, -2 * d)
                    p.color = face
                }
                if (style == 2 || style == 5) {
                    p.style = Paint.Style.STROKE
                    p.strokeWidth = d
                    p.color = def.accent
                }
                when (style) {
                    3 -> p.alpha = 110
                    6 -> p.shader = LinearGradient(rf.left, rf.top, rf.right, rf.bottom, p.color, def.accent, Shader.TileMode.CLAMP)
                    8 -> if (p.color == def.key) p.alpha = 25
                }
                c.drawRoundRect(rf, r2, r2, p)
                p.shader = null
                p.style = Paint.Style.FILL
            }
        }
        p.style = Paint.Style.STROKE
        p.strokeWidth = 1f * d
        p.color = 0x33808080
        rf.set(0.5f * d, 0.5f * d, w - 0.5f * d, h - 0.5f * d)
        c.drawRoundRect(rf, 12 * d, 12 * d, p)
        p.style = Paint.Style.FILL
    }
}
