// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.suggestions

/**
 * Finds punctuation marks that fit to what was written, e.g. ? after তুমি কেমন আছো.
 * Only for the suggestion strip, nothing is ever inserted without a tap.
 */
object PunctuationForText {
    /** [marks] with the most likely one first. [isComplete] if the sentence seems to be finished, so the mark is more likely than another word. */
    class Result(val marks: List<String>, val isComplete: Boolean)

    @JvmStatic fun isMark(c: Char) = c in "?!।.,;"

    /** @param before the text before the cursor, [after] what follows it */
    fun find(before: String, after: String = ""): Result? {
        if (after.takeWhile { it != '\n' }.isNotBlank()) return null // somewhere in the middle
        val text = before.trimEnd(' ')
        val last = text.lastOrNull() ?: return null
        if (before.length - text.length > 1 || !isWordPart(last)) return null
        val sentence = text.substring(text.indexOfLast { it in SENTENCE_END } + 1)
        val words = sentence.split(separators).filter { it.isNotEmpty() }.map { it.lowercase().replace("য\u09BC", "\u09DF") }
        if (words.isEmpty()) return null
        // words after the last comma decide whether something is finished
        val part = sentence.substringAfterLast(',').split(separators).count { it.isNotEmpty() }
        val isBengali = last in '\u0980'..'\u09FF'
        return if (isBengali) bengali(words, part) else if (last in 'a'..'z' || last in 'A'..'Z') english(words, part) else null
    }

    private fun bengali(words: List<String>, wordsInPart: Int): Result? {
        val last = words.last()
        val complete = last in predicates || words.size > 1 && verb.matches(last)
        if (words.size == 1 && last in calls || words.size == 2 && last == "আলাইকুম") return Result(listOf(",", "!", "।"), true)
        if (words.first() in exclamations || amazing(words)) return Result(listOf("!", "।", ","), complete || words.size > 1 || last in exclamations)
        val question = words.indexOfFirst { it in questions }
        if (question >= 0 && !isIndefinite(words, question)) {
            if (words.size == 1) return Result(listOf("?"), last !in needMore)
            // আপনি কি … goes on, but এটা কী, যাবে কি and তুমি কোথায় can be finished
            val asks = question < words.lastIndex && complete || question == words.lastIndex && (last !in needMore || verb.matches(words[words.size - 2]))
            return Result(listOf("?", "!", ","), asks)
        }
        if (!complete) return when {
            wordsInPart >= 2 && last in connected -> Result(listOf(","), false)
            // আমার নাম হাসান has no verb, but can be finished too
            words.size >= 3 && last !in goesOn && !attached.matches(last) -> Result(listOf("।", ",", "!"), false)
            else -> null
        }
        if (words.size == 1) return Result(listOf("।", ",", "!"), false)
        if (words.first() in conditions && wordsInPart == words.size) return Result(listOf(",", "।", "?"), true) // যদি তুমি আসো,
        return Result(if (words.size >= LONG_SENTENCE) listOf("।", ",", ";") else listOf("।", ",", "!"), true)
    }

    private fun english(words: List<String>, wordsInPart: Int): Result? {
        val last = words.last()
        val complete = words.size >= 3 && last !in englishGoesOn
        if (words.size == 1 && last in englishCalls) return Result(listOf(",", "!", "."), true)
        if (words.first() in englishExclamations || words.size > 2 && words[0] == "what" && words[1] in setOf("a", "an"))
            return Result(listOf("!", ".", ","), complete || last in englishExclamations)
        if (words.first() in englishQuestions || words.size > 1 && words[0] in englishStart && words[1] in englishQuestions)
            return if (last in englishGoesOn && words.size > 1) null else Result(listOf("?", "!", ","), complete || words.size == 1 && last in englishAlone)
        // Bengali in Latin letters: tumi kemon acho
        if (words.size > 1 && words.any { it in latinQuestions }) return Result(listOf("?", "!", ","), last !in latinQuestions || last != "ki" && last != "kon")
        if (!complete || wordsInPart < 2) return null
        if (words.first() in englishConditions && wordsInPart == words.size) return Result(listOf(",", "."), words.size >= 4)
        return Result(if (words.size >= LONG_SENTENCE) listOf(".", ",", ";") else listOf(".", ",", "!"), words.size >= 5 || last in englishEnds)
    }

    /** জানি না কে করেছে is no question, and neither is যে কোন or কোন কোন */
    private fun isIndefinite(words: List<String>, question: Int) =
        words.getOrNull(question - 1).let { it == "যে" || it == "যা" || it == words[question] }
            || words.subList(0, question).joinToString(" ").let { before -> notAsking.any { " $it " in " $before " } }

    /** কত সুন্দর, কি দারুণ */
    private fun amazing(words: List<String>) = words.size > 1 && words.last() in feelings
        && (words[words.size - 2] in setOf("কত", "কতো", "কি", "কী", "খুব", "খুবই", "অনেক", "এত", "এতো"))

    private fun isWordPart(c: Char) = c.isLetterOrDigit() || Character.getType(c).let {
        it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt()
    }

    private fun words(text: String) = text.split(' ').map { it.replace("য\u09BC", "\u09DF") }.toHashSet()

    private const val SENTENCE_END = "।?!.;\n…"
    private const val LONG_SENTENCE = 9
    private val separators = Regex("[\\s,:\"“”()]+")

    private val questions = words("কি কী কে কারা কার কাদের কাকে কেন কেনো কেমন কেমনে কখন কবে কোথায় কোথাকার কোথা কোন কোনটা কোনটি কোনগুলো কত কতো কতটা কতটুকু " +
        "কতগুলো কতজন কতক্ষণ কতদিন কতদূর কতবার কয় কয়টা কয়টি কয়জন কয়টায় কয়দিন কিভাবে কীভাবে কিসে কিসের কীসের কেমনভাবে নাকি কিরে কীরে")
    /** usually there is another word after them */
    private val needMore = words("কি কোন কার কত কতো কয় কে কেমনভাবে কাদের")
    private val notAsking = listOf("জানি না", "জানিনা", "জানতাম না", "জানে না", "জানেনা", "বুঝি না", "বুঝতেছি না", "মনে নেই", "বলতে পারি না", "বলতে পারবো না")
    private val exclamations = words("বাহ বাঃ ওয়াও দারুণ চমৎকার অসাধারণ অভিনন্দন শুভেচ্ছা সাবাশ শাবাশ আহ আহা ইশ ইস উফ ওহ ওমা হায় মাশাআল্লাহ সুবহানাল্লাহ " +
        "আলহামদুলিল্লাহ ইনশাআল্লাহ ধন্যবাদ শুভ সাবধান হুররে স্বাগতম স্বাগত")
    private val feelings = words("সুন্দর দারুণ ভালো ভাল চমৎকার মজা মিষ্টি অসাধারণ কষ্ট খারাপ বড় সহজ কঠিন কিউট")
    private val calls = words("হ্যাঁ হা জি জ্বি না আচ্ছা ভাই ভাইয়া আপু আপা স্যার ম্যাডাম বন্ধু মা বাবা আম্মু আব্বু দোস্ত হ্যালো হাই ওকে ঠিক সালাম নমস্কার আদাব শোনো শোন শুনুন প্রিয়")
    private val connected = words("ভাই ভাইয়া আপু আপা স্যার ম্যাডাম বন্ধু দোস্ত তাই অতএব")
    private val conditions = words("যদি যখন যেহেতু যদিও যতক্ষণ")
    private val predicates = words("আছে আছি আছো আছ আছেন আছিস নেই নাই নয় নন নও নই হয় হন হও হই হলো হল না নি নাকি গেল গেলো গেছে ছিল ছিলো ছিলাম ছিলে ছিলেন " +
        "যায় খায় চায় পায় দেয় নেয় চাই যাই খাই পাই দেই নেই চাও যাও খাও দাও নাও পাও চান যান খান দিন নিন পান লাগে লাগবে আসে আসেন করে করেন করি করো করুন বলে বলেন বলি বলো বলুন " +
        "জানি জানে জানো জানেন পারি পারে পারো পারেন থাকি থাকে থাকো থাকেন আসো আসুন আসি দেখো দেখুন দেখি শুনুন দরকার উচিত প্রয়োজন আল্লাহ")
    private val goesOn = words("আর এবং ও কিন্তু তবে একটা একটি একজন এক এই সেই ওই ঐ যে যা যদি যখন তখন তাহলে বা অথবা খুব অনেক আমি তুমি আপনি সে তিনি আমরা তারা " +
        "জন্য সঙ্গে সাথে মতো থেকে দিয়ে নিয়ে করে হয়ে পর আগে মধ্যে কারণ তাই আজ কাল আজকে এখন আবার আরও আরো শুধু প্রতি সব কোনো কিছু")
    /** with endings that connect to another word */
    private val attached = Regex(".+(র|তে|কে|দের|লে|িয়ে|ে)")
    /** past, present and future of verbs. Forms that look like nouns or like করতে and করলে are not in here. */
    private val verb = Regex(".+(ছি|ছো|ছে|ছেন|ছিস|ছিল|ছিলো|ছিলাম|ছিলে|ছিলেন|লাম|লেন|তাম|তেন|বো|বে|বেন|বেনা|বোনা|বি|িনি|ইনি|\u09DFনি|েনি|েননি|বেননা|ছিলোনা|ছেনা)")

    private val englishQuestions = words("what who whom whose which when where why how is are am was were do does did can could will would should shall may have has had " +
        "isn't aren't wasn't don't doesn't didn't can't couldn't won't wouldn't shouldn't haven't hasn't whats what's who's where's how's")
    private val englishAlone = words("what who when where why how really")
    /** often last in a sentence */
    private val englishEnds = words("you me him us them it now today tomorrow yesterday tonight here there too much well again already yet done home fine okay ok good great " +
        "ready busy sick tired late soon later back everything nothing something always work problem time school office night morning")
    private val latinQuestions = words("kemon kothay kothai keno kano kobe kokhon koto kotota koyta kivabe kibhabe kon konta ki naki kar kake")
    private val englishStart = words("so and but then okay ok hey hi hello well")
    private val englishExclamations = words("wow great awesome amazing congratulations congrats thanks welcome hurray yay bravo excellent happy oh")
    private val englishCalls = words("yes no okay ok hello hi hey dear well sorry please sir")
    private val englishConditions = words("if when although though because since while")
    private val englishGoesOn = words("a an the and or but to of in on at for with from by as is are am was were be my your his their our its very so than that's not if because i we they he she")
}
