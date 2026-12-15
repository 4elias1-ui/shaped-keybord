package com.arabickb.shaped

import android.content.Context
import android.content.SharedPreferences
import kotlin.math.abs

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
        "اظن" to "أظن", "اعتقد" to "أعتقد", "احتاج" to "أحتاج", "اتمنى" to "أتمنى", "ارجو" to "أرجو", "اقول" to "أقول",
        "احس" to "أحس", "اشعر" to "أشعر", "اشوف" to "أشوف", "ابغى" to "أبغى",
        "ابراهيم" to "إبراهيم", "اسماعيل" to "إسماعيل", "اسراء" to "إسراء", "الاسلام" to "الإسلام", "اسلامي" to "إسلامي",
        "الامارات" to "الإمارات", "الاردن" to "الأردن", "الازهر" to "الأزهر", "الاحد" to "الأحد", "الاثنين" to "الاثنين",
        "الاربعاء" to "الأربعاء", "الاول" to "الأول", "الاخير" to "الأخير", "الاخ" to "الأخ", "الام" to "الأم", "الاب" to "الأب",
        "الانترنت" to "الإنترنت", "الانسان" to "الإنسان", "الامر" to "الأمر", "الاسرة" to "الأسرة", "الاهل" to "الأهل",
        "الاصدقاء" to "الأصدقاء", "الاستاذ" to "الأستاذ", "الاجابة" to "الإجابة", "الاجازة" to "الإجازة", "الادارة" to "الإدارة",
        "الاعدادات" to "الإعدادات", "الاشعارات" to "الإشعارات", "الاسئلة" to "الأسئلة", "الاسم" to "الاسم",
        "اللغه" to "اللغة", "العربيه" to "العربية", "الانجليزيه" to "الإنجليزية", "الجامعه" to "الجامعة", "المدرسه" to "المدرسة",
        "الحمدلله" to "الحمد لله", "الحمدالله" to "الحمد لله", "سبحانالله" to "سبحان الله", "جزاكالله" to "جزاك الله",
        "انشاءالله" to "إن شاء الله", "ان" to "ان", "لاأعرف" to "لا أعرف", "ياربي" to "يا ربي", "يارب" to "يا رب",
        "مرحبآ" to "مرحبا", "شكرآ" to "شكرا", "اهلآ" to "أهلا", "عفوآ" to "عفوا", "جدآ" to "جدا", "ايضآ" to "أيضا",
        "اهلا" to "أهلا", "اسف" to "آسف", "اكيد" to "أكيد", "اكثر" to "أكثر", "اقل" to "أقل", "احسن" to "أحسن", "افضل" to "أفضل",
        "اجمل" to "أجمل", "اكبر" to "أكبر", "اصغر" to "أصغر", "اسرع" to "أسرع", "ابدا" to "أبدا", "ايضا" to "أيضا", "اذا" to "إذا",
        "الى" to "إلى", "هدا" to "هذا", "هذة" to "هذه", "هاذه" to "هذه", "ذالك" to "ذلك", "كدلك" to "كذلك", "اولا" to "أولا",
        "اخرى" to "أخرى", "اخري" to "أخرى", "امس" to "أمس", "امام" to "أمام", "اهم" to "أهم", "اربعة" to "أربعة", "اسبوع" to "أسبوع",
        "ارض" to "أرض", "اعرف" to "أعرف", "احب" to "أحب", "اريد" to "أريد", "ارجوك" to "أرجوك", "اشكرك" to "أشكرك",
        "مدرسه" to "مدرسة", "جامعه" to "جامعة", "حياه" to "حياة", "الحياه" to "الحياة", "صلاه" to "صلاة", "الصلاه" to "الصلاة",
        "مشكله" to "مشكلة", "المشكله" to "المشكلة", "سياره" to "سيارة", "السياره" to "السيارة", "ساعه" to "ساعة", "الساعه" to "الساعة",
        "رساله" to "رسالة", "الرساله" to "الرسالة", "قصه" to "قصة", "القصه" to "القصة", "فكره" to "فكرة", "الفكره" to "الفكرة",
        "مره" to "مرة", "كلمه" to "كلمة", "الكلمه" to "الكلمة", "جمله" to "جملة", "الجمله" to "الجملة", "دقيقه" to "دقيقة",
        "الدقيقه" to "الدقيقة", "وقفه" to "وقفة", "رحله" to "رحلة", "الرحله" to "الرحلة", "عائله" to "عائلة", "العائله" to "العائلة",
        "شركه" to "شركة", "الشركه" to "الشركة", "حكومه" to "حكومة", "الحكومه" to "الحكومة", "منطقه" to "منطقة", "المنطقه" to "المنطقة",
        "اللذي" to "الذي", "اللذين" to "الذين", "لاكن" to "لكن", "لكنّ" to "لكنّ", "انشاء" to "إنشاء", "استخدام" to "استخدام",
        "اسلوب" to "أسلوب", "اصبح" to "أصبح", "اصبحت" to "أصبحت", "اخبار" to "أخبار", "اخبرني" to "أخبرني", "اخبرته" to "أخبرته",
        "انتبه" to "انتبه", "انتظر" to "انتظر", "اعتذر" to "أعتذر", "اشتري" to "أشتري", "اشوفك" to "أشوفك", "اكلم" to "أكلم",
    )

    /** أخطاء إملائية شائعة في الإنجليزية (تُطابَق بالأحرف الصغيرة وتُحفظ حالة الأحرف الكبيرة). */
    val FIX_EN: Map<String, String> = mapOf(
        "teh" to "the", "adn" to "and", "taht" to "that", "thier" to "their", "wich" to "which", "waht" to "what",
        "becuase" to "because", "becasue" to "because", "beacuse" to "because", "recieve" to "receive", "recieved" to "received",
        "beleive" to "believe", "belive" to "believe", "freind" to "friend", "freinds" to "friends", "wierd" to "weird",
        "definately" to "definitely", "definatly" to "definitely", "seperate" to "separate", "occured" to "occurred",
        "untill" to "until", "tommorow" to "tomorrow", "tomorow" to "tomorrow", "tommorrow" to "tomorrow",
        "goverment" to "government", "enviroment" to "environment", "accomodate" to "accommodate", "acheive" to "achieve",
        "neccessary" to "necessary", "necesary" to "necessary", "truely" to "truly", "writting" to "writing", "wich" to "which",
        "alot" to "a lot", "thankyou" to "thank you", "thx" to "thanks", "pls" to "please", "plz" to "please",
        "dont" to "don't", "cant" to "can't", "wont" to "won't", "isnt" to "isn't", "doesnt" to "doesn't", "didnt" to "didn't",
        "wasnt" to "wasn't", "arent" to "aren't", "couldnt" to "couldn't", "wouldnt" to "wouldn't", "shouldnt" to "shouldn't",
        "havent" to "haven't", "hasnt" to "hasn't", "werent" to "weren't", "hadnt" to "hadn't",
        "im" to "I'm", "ive" to "I've", "youre" to "you're", "theyre" to "they're", "thats" to "that's", "whats" to "what's",
        "theres" to "there's", "lets" to "let's", "i" to "I",
        "adress" to "address", "agressive" to "aggressive", "apparantly" to "apparently", "basicly" to "basically",
        "begining" to "beginning", "buisness" to "business", "calender" to "calendar", "cemetary" to "cemetery",
        "collegue" to "colleague", "commited" to "committed", "comming" to "coming", "completly" to "completely",
        "concious" to "conscious", "dissapear" to "disappear", "embarass" to "embarrass", "existance" to "existence",
        "familar" to "familiar", "finaly" to "finally", "foward" to "forward", "gaurd" to "guard", "garantee" to "guarantee",
        "happend" to "happened", "harrass" to "harass", "hieght" to "height", "immediatly" to "immediately",
        "independant" to "independent", "intresting" to "interesting", "knowlege" to "knowledge", "lenght" to "length",
        "millenium" to "millennium", "mispell" to "misspell", "noticable" to "noticeable", "occassion" to "occasion",
        "occurence" to "occurrence", "persistant" to "persistent", "posession" to "possession", "prefered" to "preferred",
        "publically" to "publicly", "realy" to "really", "reccomend" to "recommend", "relevent" to "relevant",
        "religous" to "religious", "rythm" to "rhythm", "sincerly" to "sincerely", "succesful" to "successful",
        "suprise" to "surprise", "tendancy" to "tendency", "tounge" to "tongue", "unfortunatly" to "unfortunately",
        "useing" to "using", "vaccum" to "vacuum", "wouldve" to "would've", "couldve" to "could've", "shouldve" to "should've",
        "whats" to "what's", "whos" to "who's", "hows" to "how's", "wheres" to "where's", "itll" to "it'll", "youll" to "you'll",
        "theyll" to "they'll", "wasnt" to "wasn't", "aint" to "ain't", "yall" to "y'all", "gonna" to "gonna",
    )

    val AR_STARTERS: List<String> = listOf("السلام", "مرحبا", "كيف", "هل", "أنا", "شكرا", "ما", "لا")
    val EN_STARTERS: List<String> = listOf("I", "Hello", "Hi", "How", "Thanks", "The", "Can", "What")
}

/** تصحيح مقترح داخل جملة (يُعرض في نافذة التأكيد). kind: 1 شائع، 2 إملاء، 3 حالة أحرف، 4 تنسيق. */
class Fix(val start: Int, val end: Int, val original: String, val options: List<String>, val kind: Int, val label: String = "") {
    /** فهرس الخيار المختار؛ -1 يعني إبقاء الأصل. */
    var choice = 0
    fun chosen(): String = if (choice in options.indices) options[choice] else original
}

/**
 * اقتراح الكلمات: قاموس مضمّن (ملفات assets) + قاموس شخصي + ما يتعلمه الكيبورد من كتابتك (يُحفظ على الجهاز فقط).
 * ctx اختياري: بدونه يُستعمل القاموس الصغير المضمّن في Words فقط (كما في شاشة الإعدادات).
 */
class Suggester(private val prefs: SharedPreferences, private val ctx: Context? = null) {
    private val learned = LinkedHashMap<String, Int>()
    private val personal = LinkedHashSet<String>()
    private val noFix = HashSet<String>()
    private val bigrams = HashMap<String, Int>()
    private val trigrams = HashMap<String, Int>()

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
        for (line in (prefs.getString("trigrams", "") ?: "").split("\n")) {
            val parts = line.split("\t")
            if (parts.size == 2 && parts[0].isNotEmpty()) trigrams[parts[0]] = parts[1].toIntOrNull() ?: 1
        }
    }

    private fun flag(k: String, d: Boolean = true): Boolean = prefs.getBoolean(k, d)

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

    /** يقرأ ملفاً نصياً من assets (كلمة في كل سطر، والأسطر التي تبدأ بـ # تُتجاهل). */
    private fun readAsset(name: String): List<String> {
        val c = ctx ?: return emptyList()
        return try {
            c.assets.open(name).bufferedReader(Charsets.UTF_8).useLines { seq ->
                seq.map { it.trim() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toList()
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    // الكلمات الأكثر شيوعاً أولاً (ملف assets)، ثم القاموس الأساسي المضمّن
    // الكلمات الرائجة (extra_*.txt) تُرفع بعد أشيع 4000 كلمة
    private fun ranked(lang: String, builtIn: List<String>): List<String> {
        val base = readAsset("words_$lang.txt")
        return (base.take(4000) + readAsset("extra_$lang.txt") + base.drop(4000) + builtIn + readAsset("more_$lang.txt")).distinct()
    }

    private val arDict: List<Pair<String, String>> by lazy {
        ranked("ar", Words.AR).map { Pair(norm(it), it) }
    }
    private val enDict: List<Pair<String, String>> by lazy {
        ranked("en", Words.EN).map { Pair(norm(it), it) }
    }
    private val knownSet: HashSet<String> by lazy {
        val h = HashSet<String>()
        for (p in arDict) h.add(p.first)
        for (p in enDict) h.add(p.first)
        h
    }

    /** تنبؤ الكلمة التالية المضمّن (ملفات next_ar.txt و next_en.txt بصيغة: كلمة: تالية1 تالية2 …). */
    private val builtNext: HashMap<String, List<String>> by lazy {
        val m = HashMap<String, List<String>>()
        for (name in listOf("next_ar.txt", "next_en.txt")) {
            for (line in readAsset(name)) {
                val i = line.indexOf(':')
                if (i <= 0) continue
                val key = norm(line.substring(0, i).trim())
                val vals = line.substring(i + 1).trim().split(" ").filter { it.isNotEmpty() }
                if (key.isNotEmpty() && vals.isNotEmpty()) m[key] = ((m[key] ?: emptyList()) + vals).distinct()
            }
        }
        m
    }

    private val prefixes = listOf("وال", "فال", "بال", "كال", "لل", "ال", "و", "ف", "ب", "ل", "ك")
    private val arSuffixes = listOf("هما", "ها", "هم", "هن", "كم", "كن", "نا", "ني", "ون", "ين", "ان", "ات", "ة", "ه", "ك", "ي", "ا")
    private val enSuffixes = listOf("es", "s", "ed", "d", "ing", "ly", "er", "est")

    fun isKnown(word: String): Boolean {
        val k = norm(word)
        if (k.isEmpty() || knownSet.contains(k)) return true
        for (w in learned.keys) if (norm(w) == k) return true
        for (w in personal) if (norm(w) == k) return true
        if (k.any { it.isDigit() }) return true
        if (k[0].code in 0x0600..0x06FF) {
            // كلمة عليها سابقة (ال، و، ب …) أو لاحقة (ها، هم، ات …) وبقيتها معروفة
            for (pf in listOf("") + prefixes) {
                if (!k.startsWith(pf) || k.length <= pf.length) continue
                val rest = k.substring(pf.length)
                if (pf.isNotEmpty() && knownSet.contains(rest)) return true
                for (sf in arSuffixes) {
                    if (rest.length > sf.length + 1 && rest.endsWith(sf) && knownSet.contains(rest.substring(0, rest.length - sf.length))) return true
                }
            }
        } else {
            for (sf in enSuffixes) {
                if (k.length > sf.length + 2 && k.endsWith(sf) && knownSet.contains(k.substring(0, k.length - sf.length))) return true
            }
        }
        return false
    }

    /** المسافة بين كلمتين (إدراج/حذف/استبدال/تبديل حرفين متجاورين)؛ تتوقف مبكراً إن تجاوزت max. */
    private fun osa(a: String, b: String, max: Int): Int {
        val n = a.length
        val m = b.length
        if (abs(n - m) > max) return max + 1
        var prev2 = IntArray(m + 1)
        var prev = IntArray(m + 1) { it }
        var cur = IntArray(m + 1)
        for (i in 1..n) {
            cur[0] = i
            var rowMin = cur[0]
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var v = minOf(prev[j] + 1, cur[j - 1] + 1, prev[j - 1] + cost)
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) v = minOf(v, prev2[j - 2] + 1)
                cur[j] = v
                if (v < rowMin) rowMin = v
            }
            if (rowMin > max) return max + 1
            val t = prev2
            prev2 = prev
            prev = cur
            cur = t
        }
        return prev[m]
    }

    fun suggest(prefix: String, want: Int, prev: String = "", prev2: String = ""): List<String> {
        val ctxSet = contextSet(prev, prev2)
        // مع السياق نجمع مرشّحين أكثر ثم نرجّح المتوقَّعين بعد الكلمة السابقة
        val n = if (ctxSet.isNotEmpty()) maxOf(want, 14) else want
        val cl = clean(prefix)
        val p = norm(cl)
        if (p.isEmpty()) return emptyList()
        val out = ArrayList<String>()
        val seen = HashSet<String>()
        val arabic = cl[0].code in 0x0600..0x06FF
        // إن بدأ المستخدم بحرف كبير نُخرج الاقتراحات الإنجليزية بنفس الشكل
        val capFirst = !arabic && cl[0].isUpperCase()
        val allCaps = capFirst && cl.length > 1 && cl.all { !it.isLetter() || it.isUpperCase() }
        fun fmt(w: String): String =
            if (allCaps) w.uppercase() else if (capFirst) w.replaceFirstChar { it.uppercaseChar() } else w
        fun add(w: String, format: Boolean) {
            val k = norm(w)
            if (k != p && k.startsWith(p) && seen.add(k) && out.size < n) out.add(if (format) fmt(w) else w)
        }
        for (w in personal) add(w, false)
        learned.entries.sortedByDescending { it.value }.forEach { add(it.key, false) }
        val dict = if (arabic) arDict else enDict
        for (e in dict) {
            if (out.size >= n) break
            add(e.second, true)
        }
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
        if (out.isEmpty() && p.length >= 3 && !isKnown(cl)) {
            // لا كلمة تبدأ بما كُتب: غالباً خطأ إملائي، فنقترح أقرب كلمات القاموس
            val maxD = if (p.length >= 6) 2 else 1
            val cands = ArrayList<Triple<Int, Int, String>>()
            var idx = 0
            for (e in dict) {
                idx++
                val k = e.first
                if (k == p || k[0] != p[0] || abs(k.length - p.length) > maxD) continue
                val d = osa(p, k, maxD)
                if (d <= maxD) cands.add(Triple(d, abs(k.length - p.length) * 1000000 + idx, e.second))
            }
            cands.sortWith(compareBy<Triple<Int, Int, String>>({ it.first }, { it.second }))
            for (c in cands) {
                if (out.size >= n) break
                if (seen.add(norm(c.third))) out.add(fmt(c.third))
            }
        }
        if (ctxSet.isNotEmpty() && out.size > 1) {
            val boosted = out.filter { norm(it) in ctxSet }
            if (boosted.isNotEmpty()) {
                val rest = out.filter { norm(it) !in ctxSet }
                out.clear()
                out.addAll(boosted)
                out.addAll(rest)
            }
        }
        return if (out.size > want) ArrayList(out.subList(0, want)) else out
    }

    /** الكلمات المتوقَّعة بعد prev: ثلاثيات كتابتك، ثم ثنائياتها، ثم القاموس المضمّن. */
    private fun nextRaw(prev: String, n: Int, prev2: String): List<String> {
        val k = norm(prev)
        if (k.isEmpty()) return emptyList()
        val out = ArrayList<String>()
        if (prev2.isNotEmpty()) {
            val pre3 = norm(prev2) + "\u0001" + k + "\u0001"
            val tri = trigrams.entries.filter { it.key.startsWith(pre3) }
                .sortedByDescending { it.value }
                .map { it.key.substring(pre3.length) }
            for (w in tri) if (out.size < n && !out.contains(w)) out.add(w)
        }
        val pre = k + "\u0001"
        val mine = bigrams.entries.filter { it.key.startsWith(pre) }
            .sortedByDescending { it.value }
            .map { it.key.substring(pre.length) }
        for (w in mine) if (out.size < n && !out.contains(w)) out.add(w)
        val built = builtNext[k]
        if (built != null) for (w in built) if (out.size < n && !out.contains(w)) out.add(w)
        return out
    }

    fun nextWords(prev: String, n: Int, prev2: String = ""): List<String> =
        if (flag("s_nextword")) nextRaw(prev, n, if (flag("s_context")) prev2 else "") else emptyList()

    /** كلمات يُتوقَّع أن تلي prev، مطبَّعة، لترجيح الاقتراحات والتصحيحات بالسياق. */
    private fun contextSet(prev: String, prev2: String): Set<String> {
        if (prev.isEmpty() || !flag("s_context")) return emptySet()
        return nextRaw(prev, 30, prev2).map { norm(it) }.toSet()
    }

    // ===== تدقيق جملة كاملة (نافذة التأكيد) =====
    private val exactSet: HashSet<String> by lazy {
        val h = HashSet<String>()
        for (p in arDict) h.add(p.second)
        for (p in enDict) h.add(p.second)
        h
    }

    private val exactByNorm: HashMap<String, MutableList<String>> by lazy {
        val m = HashMap<String, MutableList<String>>()
        for (p in arDict) {
            val l = m.getOrPut(p.first) { ArrayList() }
            if (!l.contains(p.second)) l.add(p.second)
        }
        m
    }

    private fun isWordCh(c: Char) = Character.isLetterOrDigit(c) || c in '\u064B'..'\u0652' || c == '\u0640'

    /** أقرب كلمات القاموس لكلمة مجهولة (مسافة تحرير 1، أو 2 للإنجليزية الطويلة)؛ يُرجَّح ما يلائم الكلمة السابقة. */
    private fun candidates(w: String, n: Int, prev: String = ""): List<String> {
        val arabic = w[0].code in 0x0600..0x06FF
        val dict = if (arabic) arDict else enDict
        val ctx = contextSet(prev, "")
        fun near(word: String): List<String> {
            val p = norm(word)
            if (p.length < 3) return emptyList()
            val maxD = if (!arabic && p.length >= 7) 2 else 1
            val found = ArrayList<Triple<Int, Int, String>>()
            var idx = 0
            for (e in dict) {
                idx++
                val k = e.first
                if (k == p || k[0] != p[0] || abs(k.length - p.length) > maxD) continue
                val d = osa(p, k, maxD)
                if (d <= maxD) found.add(Triple(d, abs(k.length - p.length) * 1000000 + idx, e.second))
            }
            found.sortWith(compareBy<Triple<Int, Int, String>>({ it.first }, { if (norm(it.third) in ctx) 0 else 1 }, { it.second }))
            return found.map { it.third }.distinct().take(n)
        }
        val direct = near(w)
        if (direct.isNotEmpty() || !arabic) return direct
        // كلمة عربية بسابقة: نصحّح الباقي ونعيد السابقة (والمدرسه ← والمدرسة)
        for (pf in prefixes) {
            if (w.length - pf.length >= 3 && w.startsWith(pf)) {
                val r = near(w.substring(pf.length))
                if (r.isNotEmpty()) return r.map { pf + it }
            }
        }
        return emptyList()
    }

    // ----- قواعد السياق (تُفعَّل من الإعدادات: fx_context) -----
    private class Tok(val start: Int, val end: Int, val text: String)

    private val anSounds = setOf("hour", "hours", "hourly", "honest", "honesty", "honor", "honour", "heir", "heiress", "heirloom")
    private val aSounds = setOf("one", "once", "user", "users", "use", "used", "useful", "usual", "usually", "unit", "units", "united", "uniform", "unique", "union", "universe", "universal", "university", "universities", "european", "utility", "unicorn", "unanimous", "ubiquitous")
    private val compWords = setOf("more", "less", "better", "worse", "rather", "other", "bigger", "smaller", "larger", "faster", "slower", "higher", "lower", "older", "younger", "stronger", "easier", "harder", "greater", "longer", "shorter", "taller", "cheaper", "happier", "further", "farther", "earlier", "later")
    private val modalSet = setOf("could", "should", "would", "must", "might", "may")
    private val tooNext = setOf("much", "many", "late", "early", "bad", "big", "small", "little", "long", "far", "hard", "soon")
    private val itsNext = setOf("a", "an", "the", "not", "been", "very", "so", "too", "going", "really", "just", "also", "about", "getting", "my", "time", "okay", "ok", "fine", "true")
    private val yourNext = setOf("welcome", "going", "not", "a", "an", "being", "very", "so", "too", "really", "gonna")
    private val theirNext = setOf("is", "are", "was", "were", "will")
    private val thereNext = setOf("own", "house", "car", "home", "friends", "family", "parents", "mom", "dad", "way", "work", "job", "phone")
    private val dupOk = setOf("had", "that", "is", "do", "can", "no", "bye", "so", "very", "ha", "yes", "well", "going", "جدا", "يا", "لا", "ها", "اه", "هههه", "ههه")
    private val anSet = setOf("ان", "انه", "انها", "انهم", "انك", "اننا", "اني", "انكم", "انهن")
    private val saidBefore = setOf("قال", "قالت", "قالوا", "يقول", "تقول", "يقولون", "اكد", "اكدت", "اعلن", "اعلنت", "صرح", "صرحت", "ذكر", "ذكرت", "وقال", "فقال")
    private val knowBefore = setOf("اعتقد", "اظن", "اعرف", "اعلم", "ارى", "اري", "اتمنى", "ارجو", "اريد", "اشعر", "احس", "تاكد", "يبدو", "واضح", "اكيد", "يجب", "لازم", "ممكن", "يمكن", "اخبرني", "اعلمني", "علمت", "عرفت", "ظننت", "اعتقدت", "رايت", "شعرت", "اتوقع")

    private fun needsAn(next: String): Boolean {
        val w = next.lowercase()
        if (w in anSounds) return true
        if (w in aSounds) return false
        if (w.startsWith("eu")) return false
        if (w.startsWith("uni") && w.length > 3 && w[3] in "fvclqost") return false
        return w[0] in "aeiou"
    }

    private fun contextFix(t: List<Tok>, i: Int): Fix? {
        val tok = t[i]
        val w = tok.text
        val lw = w.lowercase()
        val prev = if (i > 0) t[i - 1].text.lowercase() else ""
        val nextTok = t.getOrNull(i + 1)
        val next = nextTok?.text?.lowercase() ?: ""
        fun cap(x: String) = if (w[0].isUpperCase()) x.replaceFirstChar { it.uppercaseChar() } else x
        fun mk(rep: String, label: String) = Fix(tok.start, tok.end, w, listOf(rep), 5, label)
        if (w[0].code < 0x250) {
            when (lw) {
                "a", "an" -> if (nextTok != null && next.length >= 1 && next.none { it.isDigit() } && !(next.length > 1 && nextTok.text.all { it.isUpperCase() })) {
                    val an = needsAn(next)
                    if (lw == "a" && an) return mk(cap("an"), "a ← an (قبل صوت متحرك)")
                    if (lw == "an" && !an) return mk(cap("a"), "an ← a (قبل صوت ساكن)")
                }
                "of" -> if (prev in modalSet) return mk("have", "$prev of ← $prev have")
                "then" -> if (prev in compWords) return mk(cap("than"), "$prev then ← $prev than")
                "to" -> if (next in tooNext) return mk(cap("too"), "to $next ← too $next")
                "its" -> if (next in itsNext) return mk(cap("it's"), "its ← it's (it is)")
                "your" -> if (next in yourNext) return mk(cap("you're"), "your ← you're (you are)")
                "their" -> if (next in theirNext) return mk(cap("there"), "their ← there")
                "there" -> if (next in thereNext) return mk(cap("their"), "there ← their (ملكية)")
                "loose" -> if (next == "weight" || next == "track" || next == "control") return mk(cap("lose"), "loose ← lose")
            }
            return null
        }
        val n = norm(w)
        if (n == "علي" && w != "على" && next.startsWith("ال")) return mk("على", "علي ← على (حرف جر)")
        if (n == "الي" && w != "إلى" && next.startsWith("ال")) return mk("إلى", "الي ← إلى (حرف جر)")
        if (n in anSet && w[0] == 'ا') {
            val pn = if (i > 0) norm(t[i - 1].text) else ""
            val hamza = when {
                i == 0 || pn in saidBefore -> "إ"
                pn in knowBefore -> "أ"
                else -> null
            }
            if (hamza != null) return mk(hamza + w.substring(1), "همزة ${if (hamza == "إ") "إنّ" else "أنّ"} حسب السياق")
        }
        return null
    }

    private fun tokenFix(w: String, ts: Int, te: Int, atStart: Boolean, prev: String): Fix? {
        if (noFix.contains(w)) return null
        if (w == "i") return Fix(ts, te, w, listOf("I"), 1)
        if (w.length < 2 || w.any { it.isDigit() }) return null
        if (noFix.contains(norm(w))) return null
        val direct = fix(w)
        if (direct != null) return Fix(ts, te, w, listOf(direct), 1)
        val arabic = w[0].code in 0x0600..0x06FF
        if (!arabic) {
            if (w.length >= 2 && w.all { !it.isLetter() || it.isUpperCase() }) return null            // اختصار
            if (w[0].isUpperCase() && !atStart) return null                                          // اسم علم
            if (atStart && w[0].isLowerCase() && isKnown(w) && flag("fx_case")) {
                return Fix(ts, te, w, listOf(w.replaceFirstChar { it.uppercaseChar() }), 3)
            }
        }
        if (arabic && flag("fx_hamza") && w.length >= 4 && w.endsWith("ه") && !knownSet.contains(norm(w)) && knownSet.contains(norm(w.dropLast(1) + "ة"))) {
            // كبيره ← كبيرة: الكلمة نفسها ليست في القاموس لكن صورتها بالتاء المربوطة فيه
            val alt = exactByNorm[norm(w.dropLast(1) + "ة")]?.firstOrNull() ?: (w.dropLast(1) + "ة")
            return Fix(ts, te, w, listOf(alt), 2)
        }
        if (isKnown(w)) {
            if (arabic && flag("fx_hamza") && w.length >= 3 && !exactSet.contains(w)) {
                // مقبولة بعد توحيد الهمزات: نقترح الكتابة الصحيحة إن كانت وحيدة
                val forms = exactByNorm[norm(w)]
                if (forms != null && forms.size == 1 && forms[0] != w) return Fix(ts, te, w, listOf(forms[0]), 2)
            }
            return null
        }
        if (!flag("fx_spell")) return null
        if (arabic && w.length <= 3) return null
        if (!arabic && w.length < 4) return null
        val c = candidates(w, 3, prev)
        return if (c.isEmpty()) null else Fix(ts, te, w, c, 2)
    }

    /** يفحص جملة ويرجع قائمة التصحيحات المقترحة مرتبة حسب الموضع. */
    fun checkSentence(text: String): List<Fix> {
        val out = ArrayList<Fix>()
        val n = text.length
        // تجاوز الروابط والبريد والوسوم وما يشبهها
        val skip = BooleanArray(n)
        var i = 0
        while (i < n) {
            if (text[i].isWhitespace()) { i++; continue }
            var j = i
            while (j < n && !text[j].isWhitespace()) j++
            val chunk = text.substring(i, j)
            val odd = chunk.any { it == '@' || it == '#' || it == '/' || it == '_' || it == '\\' } ||
                chunk.contains("www.", true) || Regex("[\\p{L}\\d]\\.[\\p{L}\\d]").containsMatchIn(chunk)
            if (odd) for (k in i until j) skip[k] = true
            i = j
        }
        // الكلمات
        val toks = ArrayList<Tok>()
        i = 0
        while (i < n) {
            if (!isWordCh(text[i]) || skip[i]) { i++; continue }
            var j = i
            while (j < n && !skip[j] && (isWordCh(text[j]) ||
                    ((text[j] == '\'' || text[j] == '’') && j + 1 < n && j > i && text[j - 1].isLetter() && text[j + 1].isLetter()))) j++
            toks.add(Tok(i, j, text.substring(i, j)))
            i = j
        }
        val ctxOn = flag("fx_context")
        val dupOn = flag("fx_dup")
        for ((idx, t) in toks.withIndex()) {
            val prevTok = if (idx > 0) toks[idx - 1].text else ""
            if (dupOn && idx > 0 && t.text.length >= 2 && norm(t.text) == norm(prevTok) && norm(t.text) !in dupOk) {
                val gap = text.substring(toks[idx - 1].end, t.start)
                if (gap.isNotEmpty() && gap.all { it == ' ' || it == '\t' }) {
                    out.add(Fix(toks[idx - 1].end, t.end, gap + t.text, listOf(""), 4, "كلمة مكررة: «${t.text}»"))
                    continue
                }
            }
            val cf = if (ctxOn) contextFix(toks, idx) else null
            if (cf != null) { out.add(cf); continue }
            val f = tokenFix(t.text, t.start, t.end, idx == 0, prevTok)
            if (f != null) out.add(f)
        }
        // تنسيق: المسافات والترقيم
        if (flag("fx_spaces")) {
            val puncts = "،؛؟!.,;:?"
            val sp = Regex("[ \\t]+")
            for (m in sp.findAll(text)) {
                val a = m.range.first
                val b = m.range.last + 1
                if (skip[a] || a == 0 || b >= n) continue
                if (text[b] in puncts && !text[a - 1].isWhitespace()) {
                    out.add(Fix(a, b, text.substring(a, b), listOf(""), 4, "مسافة قبل علامة الترقيم"))
                } else if (b - a >= 2) {
                    out.add(Fix(a, b, text.substring(a, b), listOf(" "), 4, "مسافة زائدة"))
                }
            }
            for (k in 0 until n - 1) {
                if (skip[k]) continue
                if (text[k] in "،؛,;:!؟?" && text[k + 1].isLetter() && !skip[k + 1]) {
                    if (text[k] == ':' && k > 0 && text[k - 1].isLetter() && k + 2 < n && text[k + 1] == '/') continue
                    out.add(Fix(k + 1, k + 1, "", listOf(" "), 4, "مسافة بعد علامة الترقيم"))
                }
            }
        }
        out.sortWith(compareBy<Fix>({ it.start }, { it.end }))
        // إزالة التداخل
        val clean = ArrayList<Fix>()
        var last = -1
        for (f in out) {
            if (f.start >= last) { clean.add(f); last = maxOf(f.end, f.start) }
        }
        return clean
    }

    // ----- الاختصارات النصية (abbr=expansion) -----
    private var scRaw = ""
    private var scMap: Map<String, String> = emptyMap()

    /** يرجع النص الموسَّع لو كانت الكلمة اختصاراً عرّفه المستخدم (إن كان التفعيل مفعّلاً). */
    fun expand(word: String): String? {
        if (!flag("sc_on")) return null
        val raw = prefs.getString("shortcuts", "") ?: ""
        if (raw != scRaw) {
            scRaw = raw
            val m = HashMap<String, String>()
            for (l in raw.split("\n")) {
                val i = l.indexOf('=')
                if (i <= 0) continue
                val k = l.substring(0, i).trim().lowercase()
                val v = l.substring(i + 1).trim()
                if (k.isNotEmpty() && v.isNotEmpty()) m[k] = v
            }
            scMap = m
        }
        return scMap[word.lowercase()]
    }

    // ----- إيموجي مقترحة للكلمة (assets/emoji_keywords.txt) -----
    private val emojiMap: HashMap<String, MutableList<String>> by lazy {
        val m = HashMap<String, MutableList<String>>()
        val c = ctx
        if (c != null) {
            try {
                c.assets.open("emoji_keywords.txt").bufferedReader(Charsets.UTF_8).useLines { seq ->
                    for (line in seq) {
                        if (line.isBlank() || line.startsWith("#")) continue
                        val p = line.split("\t")
                        if (p.size < 2) continue
                        for (k in p[1].split(" ")) if (k.isNotEmpty()) m.getOrPut(norm(k)) { ArrayList() }.apply { if (p[0] !in this) add(p[0]) }
                    }
                }
            } catch (e: Exception) {
                // لا إيموجي مقترحة
            }
        }
        m
    }

    fun emojiFor(word: String): List<String> {
        if (!flag("s_emoji")) return emptyList()
        val l = emojiMap[norm(word)] ?: return emptyList()
        return l.take(2)
    }

    // ===== المرادفات (للكاتب) =====
    private val synMap: HashMap<String, MutableList<String>> by lazy {
        val m = HashMap<String, MutableList<String>>()
        for (line in readAsset("synonyms.txt")) {
            val i = line.indexOf(':')
            if (i <= 0) continue
            val group = (listOf(line.substring(0, i).trim()) + line.substring(i + 1).trim().split(" ")).filter { it.isNotEmpty() }
            for (w in group) {
                val k = norm(w)
                val l = m.getOrPut(k) { ArrayList() }
                for (o in group) if (norm(o) != k && !l.contains(o)) l.add(o)
            }
        }
        m
    }

    /** مرادفات كلمة (تدعم السوابق العربية و/ف/ب/ل/ك/ال)، وتحفظ الحرف الكبير في الإنجليزية. */
    fun synonyms(word: String, n: Int): List<String> {
        val k = norm(word)
        if (k.isEmpty()) return emptyList()
        val direct = synMap[k]
        if (direct != null) {
            return if (word[0].isUpperCase()) direct.map { it.replaceFirstChar { c -> c.uppercaseChar() } }.take(n) else direct.take(n)
        }
        if (k[0].code in 0x0600..0x06FF) {
            for (pf in prefixes) {
                if (k.length - pf.length >= 3 && k.startsWith(pf)) {
                    val r = synMap[k.substring(pf.length)]
                    if (r != null) return r.map { pf + it }.take(n)
                }
            }
        }
        return emptyList()
    }

    /** يحمّل القواميس في خيط خلفي كي لا يتأخر أول اقتراح. */
    fun warmUp() {
        Thread {
            try {
                isKnown("ا")
                builtNext.size
            } catch (e: Exception) {
                // لا شيء: التحميل سيتم عند أول استعمال
            }
        }.start()
    }

    /** كلمات افتتاحية شائعة لبداية الحقل أو الجملة. */
    fun starters(english: Boolean, n: Int): List<String> =
        (if (english) Words.EN_STARTERS else Words.AR_STARTERS).take(n)

    private val fixesAr by lazy { loadFixes("ar") }
    private val fixesEn by lazy { loadFixes("en") }
    private fun loadFixes(lang: String): Map<String, String> =
        readAsset("fixes_$lang.txt").filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=') }

    fun fix(word: String): String? {
        if (noFix.contains(word) || noFix.contains(norm(word))) return null
        val f = Words.FIX[word] ?: fixesAr[word]
        if (f != null && f != word) return f
        val e = Words.FIX_EN[word.lowercase()] ?: fixesEn[word.lowercase()] ?: return null
        val out = when {
            word.length > 1 && word.all { !it.isLetter() || it.isUpperCase() } -> e.uppercase()
            word[0].isUpperCase() -> e.replaceFirstChar { it.uppercaseChar() }
            else -> e
        }
        return if (out != word) out else null
    }

    fun markNoFix(word: String) {
        if (word.isBlank()) return
        noFix.add(word)
        prefs.edit().putString("nofix", noFix.joinToString("\n")).apply()
    }

    fun learn(word: String, inc: Int = 1) {
        if (!flag("s_learn")) return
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

    fun learnTriple(prev2: String, prev: String, next: String) {
        if (!flag("s_learn")) return
        val a = norm(prev2)
        val b = norm(prev)
        val c = next.trim()
        if (a.isEmpty() || b.isEmpty() || c.length < 2 || c.length > 24) return
        val key = a + "\u0001" + b + "\u0001" + c
        trigrams[key] = (trigrams[key] ?: 0) + 1
        if (trigrams.size > 1200) {
            val keep = trigrams.entries.sortedByDescending { it.value }.take(900)
            trigrams.clear()
            for (e in keep) trigrams[e.key] = e.value
        }
        prefs.edit().putString("trigrams", trigrams.entries.joinToString("\n") { it.key + "\t" + it.value }).apply()
    }

    fun learnPair(prev: String, next: String) {
        if (!flag("s_learn")) return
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
        trigrams.clear()
        saveLearned()
        prefs.edit().putString("bigrams", "").putString("trigrams", "").apply()
    }

    private fun saveLearned() {
        prefs.edit().putString("learned", learned.entries.joinToString("\n") { it.key + "\t" + it.value }).apply()
    }
}
