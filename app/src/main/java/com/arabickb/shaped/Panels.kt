package com.arabickb.shaped

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

object EmojiData {
    /** (أيقونة التبويب, الرموز مفصولة بمسافة) */
    val CATS: List<Pair<String, String>> = listOf(
        "😀" to "😀 😁 😂 😃 😄 😅 😆 😇 😈 😉 😊 😋 😌 😍 😎 😏 😐 😑 😒 😓 😔 😕 😖 😗 😘 😙 😚 😛 😜 😝 😞 😟 😠 😡 😢 😣 😤 😥 😦 😧 😨 😩 😪 😫 😬 😭 😮 😯 😰 😱 😲 😳 😴 😵 😶 😷 😸 😹 😺 😻 😼 😽 😾 😿 🙀 🙁 🙂 🙃 🙄 🤐 🤑 🤒 🤓 🤔 🤕 🤗 🤠 🤡 🤢 🤣 🤤 🤥 🤦 🤧 ☺ ☹",
        "👍" to "👆 👇 👈 👉 👊 👋 👌 👍 👎 👏 👐 ✊ ✋ ✌ ✍ ☝ 🤘 🤙 🤚 🤛 🤜 🤝 🤞 🤟 🙅 🙆 🙇 🙈 🙉 🙊 🙋 🙌 🙍 🙎 🙏 💪 👀 👁 👂 👃 👄 👅 👦 👧 👨 👩 👪 👫 👬 👭 👮 👯 👰 👱 👲 👳 👴 👵 👶 👷 👸 👻 👼 👽 👾 👿 💀 💁 💂 💃 🤷 🤦 🤳 🤰",
        "❤" to "💓 💔 💕 💖 💗 💘 💙 💚 💛 💜 💝 💞 💟 ❤ ❣ 🖤 💋 💌 💢 💣 💤 💥 💦 💧 💨 💩 💫 💬 💭 💮 💯 🔥 ✨ ⭐ 🌟 🎉 🎊 🎁 🏆 🎯",
        "🐱" to "🐀 🐁 🐂 🐃 🐄 🐅 🐆 🐇 🐈 🐉 🐊 🐋 🐌 🐍 🐎 🐏 🐐 🐑 🐒 🐓 🐔 🐕 🐖 🐗 🐘 🐙 🐚 🐛 🐜 🐝 🐞 🐟 🐠 🐡 🐢 🐣 🐤 🐥 🐦 🐧 🐨 🐩 🐪 🐫 🐬 🐭 🐮 🐯 🐰 🐱 🐲 🐳 🐴 🐵 🐶 🐷 🐸 🐹 🐺 🐻 🐼 🐽 🐾 🦀 🦁 🦂 🦃 🦄 🦅 🦆 🦇 🦈 🦉 🦊 🦋 🦌 🦍 🦎 🦏 🦐 🦑",
        "🌸" to "🌰 🌱 🌲 🌳 🌴 🌵 🌶 🌷 🌸 🌹 🌺 🌻 🌼 🌽 🌾 🌿 🍀 🍁 🍂 🍃 🍄 🌀 🌁 🌂 🌃 🌄 🌅 🌆 🌇 🌈 🌉 🌊 🌋 🌌 🌍 🌎 🌏 🌐 🌑 🌒 🌓 🌔 🌕 🌖 🌗 🌘 🌙 🌚 🌛 🌜 🌝 🌞 🌟 🌠 ☀ ☁ ☔ ⚡ ❄ ⛄ ☃",
        "🍕" to "🍅 🍆 🍇 🍈 🍉 🍊 🍋 🍌 🍍 🍎 🍏 🍐 🍑 🍒 🍓 🍔 🍕 🍖 🍗 🍘 🍙 🍚 🍛 🍜 🍝 🍞 🍟 🍠 🍡 🍢 🍣 🍤 🍥 🍦 🍧 🍨 🍩 🍪 🍫 🍬 🍭 🍮 🍯 🍰 🍱 🍲 🍳 🍴 🍵 🍶 🍷 🍸 🍹 🍺 🍻 🍼 ☕ 🍿",
        "⚽" to "🎀 🎁 🎂 🎃 🎄 🎅 🎆 🎇 🎈 🎉 🎊 🎋 🎌 🎍 🎎 🎏 🎐 🎑 🎒 🎓 🎠 🎡 🎢 🎣 🎤 🎥 🎦 🎧 🎨 🎩 🎪 🎫 🎬 🎭 🎮 🎯 🎰 🎱 🎲 🎳 🎴 🎵 🎶 🎷 🎸 🎹 🎺 🎻 🎼 🎽 🎾 🎿 🏀 🏁 🏂 🏃 🏄 🏅 🏆 🏇 🏈 🏉 🏊 ⚽ ⚾ ⛳",
        "✈" to "🚀 🚁 🚂 🚃 🚄 🚅 🚆 🚇 🚈 🚉 🚊 🚋 🚌 🚍 🚎 🚏 🚐 🚑 🚒 🚓 🚔 🚕 🚖 🚗 🚘 🚙 🚚 🚛 🚜 🚝 🚞 🚟 🚠 🚡 🚢 🚣 🚤 🏠 🏡 🏢 🏣 🏤 🏥 🏦 🏧 🏨 🏩 🏪 🏫 🏬 🏭 🏮 🏯 🏰 ✈ ⛵",
        "💡" to "💡 💰 💱 💲 💳 💴 💵 💶 💷 💸 💹 💺 💻 💼 💽 💾 💿 📀 📁 📂 📃 📄 📅 📆 📇 📈 📉 📊 📋 📌 📍 📎 📏 📐 📑 📒 📓 📔 📕 📖 📗 📘 📙 📚 📛 📜 📝 📞 📟 📠 📡 📢 📣 📤 📥 📦 📧 📨 📩 📪 📫 📬 📭 📮 📯 📰 📱 📲 📳 📴 📵 📶 📷 📸 📹 📺 📻 📼 ⌚ ⌛ ☎ ✉ ✏ ✂ 🔋 🔌 🔑 🔒 🔓 🔔 🔨 🔧 🔍",
        "🚩" to "🇸🇦 🇦🇪 🇪🇬 🇮🇶 🇯🇴 🇰🇼 🇶🇦 🇴🇲 🇧🇭 🇱🇧 🇸🇾 🇵🇸 🇲🇦 🇩🇿 🇹🇳 🇱🇾 🇸🇩 🇾🇪 🇲🇷 🇸🇴 🇩🇯 🇰🇲 🇹🇷 🇮🇷 🇵🇰 🇮🇳 🇺🇸 🇬🇧 🇫🇷 🇩🇪 🇪🇸 🇮🇹 🇷🇺 🇨🇳 🇯🇵 🇰🇷 🇧🇷 🇨🇦 🇦🇺",
        "@" to "@ # \$ % & * + - = _ ~ ^ | \\ / < > ( ) [ ] { } « » ‹ › “ ” ‘ ’ „ ‚ ! ? . , : ; … • · – — ¡ ¿ ' \" ` ‼ ⁉ ※",
        "∑" to "± × ÷ = ≠ ≈ ≤ ≥ < > ∞ √ ∛ ∑ ∏ ∫ ∂ ∆ ∇ ∈ ∉ ∪ ∩ ⊂ ⊃ ∧ ∨ ¬ ∀ ∃ ∴ ∵ ° ′ ″ ‰ ‱ % ٪ ٫ ٬ ² ³ ¹ ½ ¼ ¾ π Ω μ α β γ δ θ λ σ φ ψ",
        "→" to "← → ↑ ↓ ↔ ↕ ↖ ↗ ↘ ↙ ⇐ ⇒ ⇑ ⇓ ⇔ ⇄ ⇆ ↩ ↪ ↺ ↻ ➔ ➜ ➤ ➥ ✔ ✓ ✗ ✘ ✚ ✖ ✱ ✲ ✳ ❖ ❯ ❮ ◄ ► ▲ ▼",
        "♕" to "♔ ♕ ♖ ♗ ♘ ♙ ♚ ♛ ♜ ♝ ♞ ♟ ★ ☆ ✦ ✧ ✪ ✯ ♠ ♣ ♥ ♦ ♡ ♢ ♤ ♧ ● ○ ◆ ◇ ■ □ ▲ △ ▼ ▽ ◀ ▶ ♪ ♫ ♬ ☀ ☁ ☂ ☃ ☎ ☏ ✉ ✂ ✎ ✏ ☯ ☮ ☪ ✝ ✡ ☢ ☣ ⚔ ⚖ ⚙ ⚑ ⚐ ¶ § © ® ™ † ‡ ❝ ❞ ❛ ❜ ❥ ❦ ❧ ☘ ♨",
        "\$" to "\$ € £ ¥ ¢ ₹ ₽ ₩ ₺ ₪ © ® ™ ℠ № ℅ ℗ ª º ° ‰ § ¶ † ‡ • ◦ ‣ ⁂ ※",
    )
}

private fun roundBg(color: Int, r: Float) = GradientDrawable().apply { cornerRadius = r; setColor(color) }

/** لوحة الإيموجي: شبكة رموز مع تبويبات للفئات وفئة "الأخيرة". */
class EmojiPanel(
    context: Context,
    private val pal: Palette,
    private val prefs: SharedPreferences,
    private val onPick: (String) -> Unit,
) : LinearLayout(context) {
    private val dpx = resources.displayMetrics.density
    private val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val tabs = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
    private val tabViews = ArrayList<TextView>()
    private var current = 1
    private val glyphPaint = android.graphics.Paint()
    private val cache = HashMap<Int, List<String>>()

    private class Cat(val icon: String, val title: String, val items: List<String>)

    /** الفئات من assets/emoji.txt (نحو 4000 رمز)، وإن تعذّر تُستعمل القائمة المضمّنة. */
    private val cats: List<Cat> = loadCats(context)

    private fun loadCats(ctx: Context): List<Cat> {
        val out = ArrayList<Cat>()
        try {
            ctx.assets.open("emoji.txt").bufferedReader(Charsets.UTF_8).useLines { seq ->
                for (line in seq) {
                    if (line.isBlank() || line.startsWith("#")) continue
                    val p = line.split("\t")
                    if (p.size < 3) continue
                    out.add(Cat(p[0], p[1], p[2].split(" ").filter { it.isNotEmpty() }))
                }
            }
        } catch (e: Exception) {
            out.clear()
        }
        if (out.isEmpty()) for (c in EmojiData.CATS) out.add(Cat(c.first, "", c.second.split(" ").filter { it.isNotEmpty() }))
        return out
    }

    /** فئات الرموز النصية: لا نخفي منها إلا الإيموجي الحديثة غير المدعومة. */
    private val textTitles = setOf("كاومجي", "عربي وإسلامي", "رياضيات", "رموز", "أسهم", "زخارف", "عملات", "أرقام وأجزاء", "يونانية وعلمية", "أشكال")

    /** يخفي الرموز التي لا يملك الجهاز خطاً لرسمها (فلا تظهر مربعات فارغة). */
    private fun supported(cat: Cat): List<String> {
        if (cat.title == "كاومجي") return cat.items
        val strict = cat.title !in textTitles
        return cat.items.filter { e ->
            if (!strict && e.codePointAt(0) <= 0xFFFF) true
            else try { glyphPaint.hasGlyph(e) } catch (ex: Exception) { true }
        }
    }

    init {
        orientation = LinearLayout.VERTICAL
        val scroll = ScrollView(context).apply { addView(grid) }
        addView(scroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        val tabScroll = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(tabs)
        }
        addView(tabScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, (44 * dpx).toInt()))
        val all = listOf("🕘") + cats.map { it.icon }
        all.forEachIndexed { i, icon ->
            val tv = TextView(context).apply {
                text = icon
                textSize = 20f
                gravity = Gravity.CENTER
                setPadding((14 * dpx).toInt(), 0, (14 * dpx).toInt(), 0)
                contentDescription = if (i == 0) "الأخيرة" else cats[i - 1].title
                setOnClickListener { select(i) }
            }
            tabViews.add(tv)
            tabs.addView(tv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.MATCH_PARENT))
        }
        select(1)
    }

    private fun recents(): List<String> =
        (prefs.getString("recent_emoji", "") ?: "").split(" ").filter { it.isNotEmpty() }

    private fun pushRecent(e: String) {
        val list = ArrayList<String>()
        list.add(e)
        list.addAll(recents().filter { it != e })
        prefs.edit().putString("recent_emoji", list.take(40).joinToString(" ")).apply()
    }

    private fun select(i: Int) {
        current = i
        tabViews.forEachIndexed { idx, tv ->
            tv.background = if (idx == i) roundBg(pal.func, 12 * dpx) else null
        }
        val cat = if (i == 0) null else cats[i - 1]
        val items = if (cat == null) recents() else cache.getOrPut(i) { supported(cat) }
        grid.removeAllViews()
        if (items.isEmpty()) {
            grid.addView(TextView(context).apply {
                text = "لا توجد رموز أخيرة بعد"
                setTextColor(pal.hint)
                gravity = Gravity.CENTER
                setPadding(0, (24 * dpx).toInt(), 0, 0)
            })
            return
        }
        val kao = cat != null && cat.title == "كاومجي"
        val cols = if (kao) 3 else 9
        items.chunked(cols).forEach { chunk ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            for (c in 0 until cols) {
                val e = chunk.getOrNull(c)
                val tv = TextView(context).apply {
                    text = e ?: ""
                    textSize = if (kao) 14f else 26f
                    gravity = Gravity.CENTER
                    maxLines = 1
                    setTextColor(pal.text)
                    setPadding(0, (6 * dpx).toInt(), 0, (6 * dpx).toInt())
                    if (e != null) setOnClickListener { pushRecent(e); onPick(e) }
                }
                row.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            }
            grid.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))
        }
    }
}

interface ToolActions {
    fun cursor(left: Boolean)
    fun menu(id: Int)
    fun pasteConverted()
    fun insertClip(text: String)
    fun clearClips()
    fun pinClip(text: String)
    fun savePhraseFromCurrent()
    fun deletePhrase(text: String)
    fun deleteClip(text: String)
    fun startClipSearch()
    fun clipQuery(): String
    fun endClipSearch()
    fun clipOldestFirst(): Boolean
    fun toggleClipOrder()
}

/** لوحة الأدوات: أزرار التحرير + تبويب الحافظة (مع التثبيت) + تبويب العبارات الجاهزة. */
class ClipPanel(
    context: Context,
    private val pal: Palette,
    private val actions: ToolActions,
) : LinearLayout(context) {
    private val dpx = resources.displayMetrics.density
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
    private val tabClip = TextView(context)
    private val tabPhrases = TextView(context)
    private var tab = 0
    private var clips: List<String> = emptyList()
    private var pins: List<String> = emptyList()
    private var phrases: List<String> = emptyList()

    init {
        orientation = LinearLayout.VERTICAL
        val tools = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        fun tool(label: String, f: () -> Unit) {
            val tv = TextView(context).apply {
                text = label
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(pal.text)
                setPadding((16 * dpx).toInt(), 0, (16 * dpx).toInt(), 0)
                background = roundBg(pal.func, 20 * dpx)
                setOnClickListener { f() }
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, (38 * dpx).toInt())
            lp.marginEnd = (6 * dpx).toInt()
            tools.addView(tv, lp)
        }
        tool("◀") { actions.cursor(true) }
        tool("▶") { actions.cursor(false) }
        tool("تحديد الكل") { actions.menu(android.R.id.selectAll) }
        tool("نسخ") { actions.menu(android.R.id.copy) }
        tool("قص") { actions.menu(android.R.id.cut) }
        tool("لصق") { actions.menu(android.R.id.paste) }
        tool("لصق وتحويل") { actions.pasteConverted() }
        tool("مسح السجل") { actions.clearClips() }
        val hs = HorizontalScrollView(context).apply {
            isHorizontalScrollBarEnabled = false
            addView(tools)
            setPadding((8 * dpx).toInt(), (6 * dpx).toInt(), (8 * dpx).toInt(), (4 * dpx).toInt())
        }
        addView(hs, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val tabs = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        for ((i, tv) in listOf(tabClip, tabPhrases).withIndex()) {
            tv.text = if (i == 0) "الحافظة" else "العبارات الجاهزة"
            tv.textSize = 14f
            tv.typeface = Typeface.DEFAULT_BOLD
            tv.gravity = Gravity.CENTER
            tv.setOnClickListener { tab = i; render() }
            tabs.addView(tv, LinearLayout.LayoutParams(0, (34 * dpx).toInt(), 1f))
        }
        val tlp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        tlp.setMargins((8 * dpx).toInt(), 0, (8 * dpx).toInt(), (4 * dpx).toInt())
        addView(tabs, tlp)

        val sv = ScrollView(context).apply { addView(list) }
        addView(sv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f))
        render()
    }

    fun setData(clips: List<String>, pins: List<String>, phrases: List<String>) {
        this.clips = clips
        this.pins = pins
        this.phrases = phrases
        render()
    }

    private fun hint(t: String): TextView = TextView(context).apply {
        text = t
        textSize = 13f
        setTextColor(pal.hint)
        gravity = Gravity.CENTER
        setPadding(0, (4 * dpx).toInt(), 0, (6 * dpx).toInt())
    }

    private fun action(label: String, f: () -> Unit): TextView = TextView(context).apply {
        text = label
        textSize = 14f
        gravity = Gravity.CENTER
        maxLines = 1
        setTextColor(pal.text)
        background = roundBg(pal.func, 12 * dpx)
        setPadding((10 * dpx).toInt(), (8 * dpx).toInt(), (10 * dpx).toInt(), (8 * dpx).toInt())
        setOnClickListener { f() }
    }

    private fun row(text: String, marked: Boolean, onClick: () -> Unit, onLong: () -> Unit, onDelete: (() -> Unit)? = null) {
        val tv = TextView(context).apply {
            this.text = (if (marked) "📌 " else "") + text.take(300).replace("\n", " ")
            textSize = 15f
            maxLines = 2
            setTextColor(pal.text)
            textDirection = View.TEXT_DIRECTION_ANY_RTL
            setPadding((14 * dpx).toInt(), (10 * dpx).toInt(), (14 * dpx).toInt(), (10 * dpx).toInt())
            background = roundBg(pal.func, 12 * dpx)
            setOnClickListener { onClick() }
            setOnLongClickListener { onLong(); true }
        }
        val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
        lp.setMargins((8 * dpx).toInt(), 0, (8 * dpx).toInt(), (6 * dpx).toInt())
        if (onDelete == null) {
            list.addView(tv, lp)
            return
        }
        val box = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        box.addView(tv, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        box.addView(action("✕") { onDelete() })
        list.addView(box, lp)
    }

    private fun render() {
        for ((i, tv) in listOf(tabClip, tabPhrases).withIndex()) {
            val on = i == tab
            tv.setTextColor(if (on) pal.onAccent else pal.text)
            tv.background = if (on) roundBg(pal.accent, 17 * dpx) else null
        }
        list.removeAllViews()
        if (tab == 0) {
            val query = actions.clipQuery()
            val oldest = actions.clipOldestFirst()
            val bar = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            fun put(v: View) {
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                lp.setMargins((4 * dpx).toInt(), 0, (4 * dpx).toInt(), (6 * dpx).toInt())
                bar.addView(v, lp)
            }
            put(action(if (oldest) "⇅ الأقدم أولاً" else "⇅ الأحدث أولاً") { actions.toggleClipOrder() })
            put(action("🔍 بحث") { actions.startClipSearch() })
            if (query.isNotEmpty()) put(action("✕ $query") { actions.endClipSearch() })
            list.addView(bar)
            val ordered = TextTools.orderClips(pins, clips, oldest, query)
            if (ordered.isEmpty()) {
                list.addView(hint(if (query.isEmpty()) "سجل الحافظة فارغ. انسخ نصاً وسيظهر هنا." else "لا توجد نتائج."))
                return
            }
            list.addView(hint("اضغط للإدراج • مطوّلاً للتثبيت • ✕ للحذف"))
            for (c in ordered) row(c, c in pins, { actions.insertClip(c) }, { actions.pinClip(c) }, { actions.deleteClip(c) })
        } else {
            val add = TextView(context).apply {
                text = "＋ حفظ النص المكتوب حالياً كعبارة"
                textSize = 14f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(pal.onAccent)
                background = roundBg(pal.accent, 12 * dpx)
                setPadding(0, (10 * dpx).toInt(), 0, (10 * dpx).toInt())
                setOnClickListener { actions.savePhraseFromCurrent() }
            }
            val lp = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT)
            lp.setMargins((8 * dpx).toInt(), 0, (8 * dpx).toInt(), (6 * dpx).toInt())
            list.addView(add, lp)
            if (phrases.isEmpty()) {
                list.addView(hint("لا توجد عبارات. اكتب جملة ثم احفظها هنا، أو أضف عباراتك من الإعدادات."))
                return
            }
            list.addView(hint("اضغط للإدراج • اضغط مطوّلاً للحذف"))
            for (p in phrases) row(p, false, { actions.insertClip(p) }, { actions.deletePhrase(p) })
        }
    }
}
