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
