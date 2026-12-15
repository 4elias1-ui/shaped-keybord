package com.arabickb.shaped

/** أدوات نصية تعمل على النص المحدد. */
object TextTools {
    /** يزيل التشكيل والتطويل والمسافات والأسطر الفارغة الزائدة. */
    fun clean(s: String): String = s
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        .replace(Regex("[ \\t]{2,}"), " ")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()

    private val frames = listOf("『" to "』", "✦ " to " ✦", "꧁ " to " ꧂", "★彡 " to " 彡★", "•─ " to " ─•", "﴾ " to " ﴿")
    private var next = 0

    /** يحيط النص بإطار زخرفي، ويتبدل الإطار مع كل استعمال. */
    fun decorate(s: String): String {
        val f = frames[next++ % frames.size]
        return f.first + s + f.second
    }

    fun sortLines(s: String): String = s.lines().sorted().joinToString("\n")

    /** يحذف تكرار الأسطر ويبقي أول ظهور بترتيبه. */
    fun uniqueLines(s: String): String = s.lines().distinct().joinToString("\n")

    /** صيغة موحدة للبحث: تفك أشكال الحروف وتتجاهل التشكيل والهمزات وحالة الأحرف. */
    fun searchKey(s: String): String = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFKC)
        .replace(Regex("[\\u064B-\\u065F\\u0670\\u0640]"), "")
        .replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا').replace('ى', 'ي').replace('ة', 'ه')
        .lowercase()

    /** المثبّتة أولاً ثم السجل (الأحدث أولاً في التخزين)، مع الترتيب والبحث. */
    fun orderClips(pins: List<String>, clips: List<String>, oldest: Boolean, query: String): List<String> {
        fun sorted(l: List<String>) = if (oldest) l.asReversed() else l
        val all = sorted(pins) + sorted(clips.filter { it !in pins })
        val q = searchKey(query.trim())
        if (q.isEmpty()) return all
        // النص المحوّل للكتابة المعكوسة قد يكون محفوظاً بترتيب مقلوب
        return all.filter { val k = searchKey(it); q in k || q.reversed() in k }
    }

    /** يضبط المسافات حول علامات الترقيم العربية. */
    fun tidy(s: String): String = s
        .replace(Regex("[ \\t]{2,}"), " ")
        .replace(Regex("[ \\t]+([،؛؟!,])"), "$1")
        .replace(Regex("([،؛؟])(?=\\p{L})"), "$1 ")

    fun writerReport(s: String): String {
        val words = s.split(Regex("\\s+")).count { it.isNotEmpty() }
        val sentences = s.split(Regex("[.!?؟…\n]+")).count { it.isNotBlank() }
        val paragraphs = s.split(Regex("\n\\s*\n")).count { it.isNotBlank() }
        return "$words كلمة • $sentences جملة • $paragraphs فقرة • قراءة ${(words + 199) / 200} د"
    }

    fun stats(s: String): String {
        val words = s.split(Regex("\\s+")).count { it.isNotEmpty() }
        return "الكلمات: $words • الأحرف: ${s.codePointCount(0, s.length)} • الأسطر: ${s.lines().size}"
    }
}
