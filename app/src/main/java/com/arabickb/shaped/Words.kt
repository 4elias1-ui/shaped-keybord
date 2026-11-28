package com.arabickb.shaped

import android.content.SharedPreferences

object Words {
    /** أدوات ووظائف وضمائر. */
    private const val A1 = "في من على إلى عن مع هذا هذه ذلك تلك هؤلاء أولئك هناك هنا الذي التي الذين اللذان الله أنا أنت أنتِ هو هي نحن هم هن أنتم أنتما كل بعض أي أيضا جدا الآن اليوم غدا أمس " +
        "بعد قبل عند بين حتى لكن لأن لأنه لأنها إذا إن أن أو ثم بل لا نعم ما ماذا لماذا كيف أين متى هل كم أيها أيتها يا ليت لعل لو لولا لقد قد سوف سأ كان كانت يكون تكون أكون نكون ليس ليست يوجد توجد " +
        "فقط أيضاً دائما أحيانا أبدا مرة مرتين غالبا نادرا تقريبا تماما كثيرا قليلا أكثر أقل أفضل أسوأ أحسن أول ثاني ثالث رابع خامس آخر أخرى غير مثل نفس ذات عند لدى لدي لديك لديه لديها " +
        "داخل خارج فوق تحت أمام خلف جانب قرب بعيد وسط حول ضد نحو خلال منذ مذ أثناء بدون دون بسبب رغم عبر حيث حينما عندما بينما كلما إلا سوى عدا خلا حاشا"

    /** تحيات وعبارات اجتماعية ودينية. */
    private const val A2 = "مرحبا مرحباً أهلا أهلاً وسهلا سلام السلام عليكم ورحمة وبركاته وعليكم صباح مساء الخير النور تصبح على خير حياك يا هلا بارك الله فيك فيكم جزاك خيرا شكرا شكراً عفوا عفواً تفضل تفضلي " +
        "من فضلك لو سمحت آسف أسف سامحني معذرة عذرا الحمد لله إن شاء الله ما شاء الله سبحان الله لا إله إلا الله الله أكبر استغفر الله لا حول ولا قوة إلا بالله حسبي الله ونعم الوكيل " +
        "كيف حالك أخبارك شلونك شخبارك بخير تمام الحمد لله كل عام وأنتم بخير عيد مبارك رمضان كريم مبروك تهانينا ألف مبروك الله يعطيك العافية يسلمو يعطيك الصحة الله يسلمك الله يحفظك الله يوفقك " +
        "الله يرحمه رحمه الله غفر الله له أدعو لك دعواتك تقبل الله صالح الأعمال رزقك الله أسعد الله أوقاتك في أمان الله إلى اللقاء مع السلامة وداعا تصبحون على خير أحلام سعيدة"

    /** أفعال شائعة (ماضي ومضارع وأمر). */
    private const val A3 = "أريد تريد يريد نريد أحب تحب يحب أحبك أكره أقدر تقدر يقدر ممكن يمكن أستطيع تستطيع أعرف تعرف يعرف عرفت أعلم تعلم يعلم علمت أفهم تفهم يفهم فهمت أظن تظن يظن أعتقد تعتقد " +
        "ساعدني ساعد ساعدنا تعال تعالي تعالوا اذهب اذهبي اذهبوا روح رح انتظر انتظري انتظرني انتظروا بسرعة هيا يلا اجلس قف قم نم كل اشرب خذ أعطني هات جرب جربي حاول حاولي فكر فكري تذكر انسى " +
        "اسمع اسمعي شوف شوفي انظر انظري قل قولي قول اكتب اكتبي اقرأ اقرئي افتح افتحي أغلق اغلق ابدأ ابدأي توقف استمر استمري عد ارجع ارجعي أرسل ارسل أرسلت استلم استلمت " +
        "ذهب ذهبت أذهب نذهب يذهب جاء جئت أجيء يجيء أتى أتيت آتي يأتي رجع رجعت أرجع يرجع خرج خرجت أخرج يخرج دخل دخلت أدخل يدخل وصل وصلت أصل يصل بدأ بدأت أبدأ يبدأ انتهى انتهيت أنتهي ينتهي " +
        "قال قلت أقول يقول كتب كتبت أكتب يكتب قرأ قرأت أقرأ يقرأ سمع سمعت أسمع يسمع رأى رأيت أرى يرى فعل فعلت أفعل يفعل عمل عملت أعمل يعمل لعب لعبت ألعب يلعب نلعب لعبنا " +
        "أكل أكلت آكل يأكل شرب شربت أشرب يشرب نام نمت أنام ينام استيقظ استيقظت أستيقظ يستيقظ جلس جلست أجلس يجلس وقف وقفت أقف يقف مشى مشيت أمشي يمشي ركض ركضت أركض يركض " +
        "اشترى اشتريت أشتري يشتري باع بعت أبيع يبيع دفع دفعت أدفع يدفع أخذ أخذت آخذ يأخذ أعطى أعطيت أعطي يعطي وجد وجدت أجد يجد فقد فقدت أفقد يفقد ربح ربحت أربح يربح خسر خسرت أخسر يخسر " +
        "فاز فزت أفوز يفوز هزم هزمت أهزم يهزم قتل قتلت أقتل يقتل مات ماتت أموت يموت عاش عشت أعيش يعيش سافر سافرت أسافر يسافر زار زرت أزور يزور تكلم تكلمت أتكلم يتكلم " +
        "سأل سألت أسأل يسأل أجاب أجبت أجيب يجيب طلب طلبت أطلب يطلب شكر شكرت أشكر يشكر اعتذر اعتذرت أعتذر يعتذر نسي نسيت أنسى ينسى تذكر تذكرت أتذكر يتذكر انتظرت أنتظر ينتظر " +
        "تعلم تعلمت أتعلم يتعلم درس درست أدرس يدرس علم علمت أعلم يعلم نجح نجحت أنجح ينجح رسب رسبت أرسب يرسب بنى بنيت أبني يبني كسر كسرت أكسر يكسر فتح فتحت أفتح يفتح أغلقت يغلق " +
        "حمل حملت أحمل يحمل رفع رفعت أرفع يرفع نزل نزلت أنزل ينزل صعد صعدت أصعد يصعد حفظ حفظت أحفظ يحفظ حذف حذفت أحذف يحذف أضاف أضفت أضيف يضيف غير غيرت أغير يغير بدل بدلت أبدل يبدل " +
        "ضحك ضحكت أضحك يضحك بكى بكيت أبكي يبكي فرح فرحت أفرح يفرح حزن حزنت أحزن يحزن غضب غضبت أغضب يغضب خاف خفت أخاف يخاف تعب تعبت أتعب يتعب ارتاح ارتحت أرتاح يرتاح"

    /** أسماء: عائلة وجسم وبيت ومدرسة وعمل. */
    private const val A4 = "أب أم أخ أخت ابن ابنة بنت ولد رجل امرأة طفل أطفال شاب شابة صديق صديقة أصدقاء أصدقائي زميل زملاء جار عائلة أسرة أهل أقارب عم عمة خال خالة جد جدة زوج زوجة حبيب حبيبي حبيبتي " +
        "رأس وجه عين عيون أذن أنف فم يد يدين رجل قدم قلب عقل جسم شعر ظهر بطن صدر كتف إصبع أصابع دم صحة مرض ألم دواء طبيب مستشفى " +
        "بيت منزل غرفة مطبخ حمام باب نافذة سقف جدار حديقة شارع طريق مدينة قرية بلد دولة عاصمة حي سوق محل مطعم مقهى فندق مسجد جامع كنيسة مدرسة جامعة كلية مكتبة مكتب شركة مصنع بنك مطار محطة ملعب " +
        "سيارة سيارات حافلة قطار طائرة دراجة سفينة مركب مفتاح حقيبة كتاب كتب دفتر قلم أقلام ورقة صورة صور فيلم أغنية موسيقى لوحة كرسي طاولة سرير ساعة هاتف جوال حاسوب كمبيوتر شاشة لوحة مفاتيح " +
        "ماء ماي قهوة شاي حليب عصير خبز أرز لحم دجاج سمك بيض جبن تمر فاكهة خضار تفاح موز برتقال عنب بطيخ طماطم بطاطس بصل ثوم ملح سكر زيت حلوى شوكولاتة آيس كريم وجبة فطور غداء عشاء " +
        "وقت ساعة دقيقة ثانية يوم أسبوع شهر سنة عام صباح ظهر عصر مساء ليل نهار فجر غروب شروق اليوم أمس غدا الآن لاحقا قريبا متأخر مبكر " +
        "عمل شغل وظيفة مدير موظف راتب إجازة اجتماع مشروع فكرة خطة هدف نتيجة مشكلة حل سؤال جواب سبب فرصة تجربة خبرة معلومة معلومات خبر أخبار موضوع قصة رواية كلمة كلمات جملة جمل حرف حروف لغة عربية إنجليزية"

    /** صفات وألوان وأرقام وأيام وأشهر. */
    private const val A5 = "جميل جميلة حلو حلوة رائع رائعة ممتاز ممتازة جيد جيدة سيئ سيئة كبير كبيرة صغير صغيرة طويل قصير سريع بطيء سهل صعب قوي ضعيف جديد قديم نظيف وسخ غالي رخيص ثقيل خفيف " +
        "حار بارد دافئ مفتوح مغلق ممتلئ فارغ قريب بعيد عالي منخفض واسع ضيق سعيد حزين غاضب مشغول فاضي تعبان جوعان عطشان نعسان مريض سليم صحيح خطأ غلط حقيقي مزيف مهم مهمة ضروري مستحيل " +
        "أحمر أزرق أخضر أصفر أبيض أسود رمادي بني برتقالي بنفسجي وردي ذهبي فضي " +
        "واحد اثنان اثنين ثلاثة أربعة خمسة ستة سبعة ثمانية تسعة عشرة أحد عشر اثنا عشر عشرون ثلاثون أربعون خمسون ستون سبعون ثمانون تسعون مئة مائة ألف مليون مليار نصف ربع ثلث " +
        "السبت الأحد الاثنين الثلاثاء الأربعاء الخميس الجمعة يناير فبراير مارس أبريل مايو يونيو يوليو أغسطس سبتمبر أكتوبر نوفمبر ديسمبر محرم صفر ربيع جمادى رجب شعبان رمضان شوال ذو القعدة ذو الحجة " +
        "السعودية الإمارات مصر العراق الأردن الكويت قطر عمان البحرين لبنان سوريا فلسطين المغرب الجزائر تونس ليبيا السودان اليمن موريتانيا الرياض جدة مكة المدينة القاهرة دبي بغداد دمشق عمان بيروت الدوحة الكويت أبوظبي الخرطوم تونس الرباط"

    /** لهجات ودردشة وألعاب وتقنية. */
    private const val A6 = "وش ايش شو إيش ليش ليه علاش كذا كده هيك بس يلا خلاص طيب زين تمام ماشي أوكي اوكي مو مب مش ما في فيه عندي عندك عنده أبغى أبي ابغى أبغا أبا أبو ودي ودك وش رايك رأيك شرايك " +
        "حبيبي حبيبتي يا حبيبي يا رب يا الله والله وجد صدق صدقا بجد بجدية أكيد أكيدة طبعا بالطبع إن شاء الله لا بأس لا مشكلة مشكلة ولا يهمك ولا تهتم عادي عادية اوك ايوه ايوا أيوه لأ لا لا لا نعم نعم " +
        "هههه ههههه ضحكت يضحك مضحك نكتة ممتع مملة ممل زهق زهقان متحمس متحمسة مستعد مستعدة جاهز جاهزة جاهزين خلنا خلني خلك خليك تعال معي معك معنا ما أدري ما أعرف ما أقدر ما أبغى ما أبي " +
        "لاعب لاعبين فريق فرق لعبة ألعاب مباراة جولة مستوى لفل رانك رتبة نقاط نقطة هجوم دفاع قتال معركة عدو أعداء صديق حليف سلاح أسلحة شخصية شخصيات بطل أبطال وحش زعيم بوس مهمة مهام جائزة جوائز " +
        "خادم سيرفر حساب اسم المستخدم كلمة السر رسالة رسائل محادثة دردشة شات صوت مايك سماعة اتصال انترنت إنترنت شبكة واي فاي تأخير لاق بنق تحديث تحديثات تنزيل تحميل تثبيت تطبيق تطبيقات برنامج برامج " +
        "رابط روابط موقع مواقع صفحة صفحات منشور تعليق تعليقات متابع متابعين إعجاب مشاركة قناة بث مباشر فيديو فيديوهات صورة صور ملف ملفات مجلد نسخة نسخ لصق حفظ إعدادات خيارات قائمة زر أزرار شاشة لوحة"

    val AR: List<String> = (A1 + " " + A2 + " " + A3 + " " + A4 + " " + A5 + " " + A6)
        .split(" ").filter { it.isNotEmpty() }.distinct()

    val EN: List<String> = (
        "the be to of and a in that have it for not on with he as you do at this but his by from they we say her she or an will my one all would there their what so up out if about who get which go me when make can like time no just him know take people into year your good some could them see other than then now look only come its over think also back after use two how our work first well way even new want because any these give day most us " +
            "hello hi hey thanks thank you please sorry yes okay ok sure game games play player players team win lose won lost help wait come go let lets now nice cool great awesome bad love friend friends again never always maybe really very much many more less better best worst " +
            "where why when who whom whose which while until since before after during between through against without within along across behind beyond under above below around near far away here there everywhere somewhere anywhere nowhere " +
            "message messages chat voice video photo picture file files link links code server account password username login logout online offline update download install setting settings menu button screen keyboard phone computer internet network " +
            "morning afternoon evening night today tomorrow yesterday week month year hour minute second monday tuesday wednesday thursday friday saturday sunday january february march april may june july august september october november december " +
            "name number address email contact call text send receive reply forward delete save copy paste cut select open close start stop pause continue finish complete cancel confirm accept reject agree disagree " +
            "important please remember forget understand explain describe discuss decide choose prefer enjoy believe imagine suppose expect remind suggest recommend consider appreciate apologize congratulations welcome goodbye"
        ).split(" ").filter { it.isNotEmpty() }.distinct()

    /** أخطاء إملائية شائعة وتصحيحها. */
    val FIX: Map<String, String> = mapOf(
        "انا" to "أنا", "الى" to "إلى", "اذا" to "إذا", "هاذا" to "هذا", "هاذه" to "هذه", "هاذي" to "هذي", "هاذول" to "هؤلاء",
        "لاكن" to "لكن", "لاكنه" to "لكنه", "ذالك" to "ذلك", "ذالكَ" to "ذلك", "اللة" to "الله",
        "لانه" to "لأنه", "لانك" to "لأنك", "لاني" to "لأني", "لانها" to "لأنها", "لانهم" to "لأنهم", "لان" to "لأن",
        "اكثر" to "أكثر", "اكيد" to "أكيد", "ايضا" to "أيضا", "الان" to "الآن", "امس" to "أمس", "اكل" to "أكل",
        "احبك" to "أحبك", "احب" to "أحب", "اريد" to "أريد", "انشالله" to "إن شاء الله", "ان شاء الله" to "إن شاء الله",
        "مشاءالله" to "ما شاء الله", "ماشاءالله" to "ما شاء الله", "ماشاء" to "ما شاء",
        "اهلا" to "أهلا", "اسف" to "آسف", "اخي" to "أخي", "اختي" to "أختي", "امي" to "أمي", "ابي" to "أبي",
        "اولا" to "أولا", "اخر" to "آخر", "ادري" to "أدري", "اعرف" to "أعرف", "اقدر" to "أقدر", "استطيع" to "أستطيع",
        "انت" to "أنت", "انتم" to "أنتم", "اول" to "أول", "اصدقاء" to "أصدقاء", "اصدقائي" to "أصدقائي",
        "شئ" to "شيء", "شيئ" to "شيء", "مائة" to "مئة", "هذى" to "هذه",
    )
}

/** اقتراح الكلمات: قاموس مضمّن + قاموس شخصي + ما يتعلمه الكيبورد من كتابتك (يُحفظ على الجهاز فقط). */
class Suggester(private val prefs: SharedPreferences) {
    private val learned = LinkedHashMap<String, Int>()
    private val personal = LinkedHashSet<String>()
    private val noFix = HashSet<String>()
    private val bigrams = HashMap<String, Int>()

    init {
        for (line in (prefs.getString("learned", "") ?: "").split("\n")) {
            val parts = line.split("\t")
            if (parts.size == 2 && parts[0].isNotEmpty()) learned[parts[0]] = parts[1].toIntOrNull() ?: 1
        }
        for (w in (prefs.getString("personal", "") ?: "").split("\n")) if (w.isNotBlank()) personal.add(w.trim())
        for (w in (prefs.getString("nofix", "") ?: "").split("\n")) if (w.isNotBlank()) noFix.add(w.trim())
        for (line in (prefs.getString("bigrams", "") ?: "").split("\n")) {
            val parts = line.split("\t")
            if (parts.size == 2 && parts[0].isNotEmpty()) bigrams[parts[0]] = parts[1].toIntOrNull() ?: 1
        }
    }

    private fun clean(s: String): String = s.filter { !(it in '\u064B'..'\u0652' || it == '\u0640') }

    /** توحيد الأشكال للمطابقة: أ إ آ ← ا، ى ← ي، وحذف التشكيل، وأحرف صغيرة. */
    fun norm(s: String): String {
        val sb = StringBuilder()
        for (ch in clean(s)) {
            sb.append(
                when (ch) {
                    'أ', 'إ', 'آ', 'ٱ' -> 'ا'
                    'ى' -> 'ي'
                    else -> ch.lowercaseChar()
                },
            )
        }
        return sb.toString()
    }

    private val arDict: List<Pair<String, String>> by lazy { Words.AR.map { Pair(norm(it), it) } }
    private val enDict: List<Pair<String, String>> by lazy { Words.EN.map { Pair(norm(it), it) } }
    private val knownSet: HashSet<String> by lazy {
        val h = HashSet<String>()
        for (p in arDict) h.add(p.first)
        for (p in enDict) h.add(p.first)
        h
    }

    private val prefixes = listOf("وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل", "ك")

    fun isKnown(word: String): Boolean {
        val k = norm(word)
        if (k.isEmpty() || knownSet.contains(k)) return true
        for (w in learned.keys) if (norm(w) == k) return true
        for (w in personal) if (norm(w) == k) return true
        // كلمة عليها سابقة (ال، و، ب …) وبقيتها معروفة
        for (pf in prefixes) if (k.length > pf.length && k.startsWith(pf) && knownSet.contains(k.substring(pf.length))) return true
        return false
    }

    fun suggest(prefix: String, n: Int): List<String> {
        val cl = clean(prefix)
        val p = norm(cl)
        if (p.isEmpty()) return emptyList()
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        fun add(w: String) {
            val k = norm(w)
            if (k != p && k.startsWith(p) && seen.add(k) && out.size < n) out.add(w)
        }
        for (w in personal) add(w)
        learned.entries.sortedByDescending { it.value }.forEach { add(it.key) }
        val arabic = cl.isNotEmpty() && cl[0].code in 0x0600..0x06FF
        val dict = if (arabic) arDict else enDict
        for (e in dict) add(e.second)
        if (arabic && out.size < n) {
            // كلمات بسوابق: (و، ف، ب، ل، ك، ال، وال، بال، لل…)
            for (pf in prefixes) {
                if (out.size >= n) break
                // السابقة الواحدة (و، ب، ل…) تحتاج حرفين بعدها لتقليل الاقتراحات العشوائية
                val minRest = if (pf.length >= 2) 1 else 2
                if (p.length < pf.length + minRest || !p.startsWith(pf)) continue
                val rest = p.substring(pf.length)
                val typedPf = cl.substring(0, pf.length)
                for (e in dict) {
                    if (out.size >= n) break
                    if (e.first.startsWith(rest)) {
                        val cand = typedPf + e.second
                        if (norm(cand) != p && seen.add(norm(cand))) out.add(cand)
                    }
                }
                for (w in personal) {
                    if (out.size >= n) break
                    if (norm(w).startsWith(rest)) {
                        val cand = typedPf + w
                        if (norm(cand) != p && seen.add(norm(cand))) out.add(cand)
                    }
                }
            }
        }
        return out
    }

    /** الكلمات التي تلي عادةً الكلمة prev في كتابتك. */
    fun nextWords(prev: String, n: Int): List<String> {
        val k = norm(prev)
        if (k.isEmpty()) return emptyList()
        val pre = k + "\u0001"
        return bigrams.entries.filter { it.key.startsWith(pre) }
            .sortedByDescending { it.value }
            .map { it.key.substring(pre.length) }
            .take(n)
    }

    fun fix(word: String): String? {
        if (noFix.contains(word) || noFix.contains(norm(word))) return null
        val f = Words.FIX[word]
        return if (f != null && f != word) f else null
    }

    fun markNoFix(word: String) {
        if (word.isBlank()) return
        noFix.add(word)
        prefs.edit().putString("nofix", noFix.joinToString("\n")).apply()
    }

    fun learn(word: String, inc: Int = 1) {
        val w = word.trim()
        if (w.length < 2 || w.length > 24) return
        learned[w] = (learned[w] ?: 0) + inc
        if (learned.size > 600) {
            val keep = learned.entries.sortedByDescending { it.value }.take(450)
            learned.clear()
            for (e in keep) learned[e.key] = e.value
        }
        saveLearned()
    }

    fun learnPair(prev: String, next: String) {
        val a = norm(prev)
        val b = next.trim()
        if (a.isEmpty() || b.length < 2 || b.length > 24) return
        val key = a + "\u0001" + b
        bigrams[key] = (bigrams[key] ?: 0) + 1
        if (bigrams.size > 900) {
            val keep = bigrams.entries.sortedByDescending { it.value }.take(700)
            bigrams.clear()
            for (e in keep) bigrams[e.key] = e.value
        }
        prefs.edit().putString("bigrams", bigrams.entries.joinToString("\n") { it.key + "\t" + it.value }).apply()
    }

    fun addPersonal(word: String) {
        val w = word.trim()
        if (w.isEmpty()) return
        personal.add(w)
        prefs.edit().putString("personal", personal.joinToString("\n")).apply()
    }

    /** يحذف الكلمة من المتعلَّمة والشخصية؛ يرجع true إن وُجدت. */
    fun removeLearned(word: String): Boolean {
        val k = norm(word)
        val a = learned.keys.filter { norm(it) == k }
        val b = personal.filter { norm(it) == k }
        a.forEach { learned.remove(it) }
        b.forEach { personal.remove(it) }
        if (a.isNotEmpty()) saveLearned()
        if (b.isNotEmpty()) prefs.edit().putString("personal", personal.joinToString("\n")).apply()
        return a.isNotEmpty() || b.isNotEmpty()
    }

    fun personalText(): String = personal.joinToString("\n")

    fun setPersonalFromText(text: String) {
        personal.clear()
        for (l in text.split("\n")) if (l.isNotBlank()) personal.add(l.trim())
        prefs.edit().putString("personal", personal.joinToString("\n")).apply()
    }

    fun learnedText(): String = learned.entries.sortedByDescending { it.value }.take(200).joinToString("\n") { it.key }

    fun setLearnedFromText(text: String) {
        val keep = LinkedHashMap<String, Int>()
        for (l in text.split("\n")) {
            val w = l.trim()
            if (w.length >= 2) keep[w] = learned[w] ?: 3
        }
        learned.clear()
        learned.putAll(keep)
        saveLearned()
    }

    fun learnedCount(): Int = learned.size

    fun clear() {
        learned.clear()
        bigrams.clear()
        saveLearned()
        prefs.edit().putString("bigrams", "").apply()
    }

    private fun saveLearned() {
        prefs.edit().putString("learned", learned.entries.joinToString("\n") { it.key + "\t" + it.value }).apply()
    }
}
