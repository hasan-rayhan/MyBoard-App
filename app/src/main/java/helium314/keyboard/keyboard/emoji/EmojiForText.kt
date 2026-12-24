// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.emoji

import android.content.Context
import helium314.keyboard.event.AvroPhonetic
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs

/**
 * Suggests emojis that fit to what was written: phrases first (শুভ জন্মদিন), then the last word, then earlier words of the sentence.
 * Only words from the list in [lines] and the words added by the user are used. Better no emoji than a wrong one.
 * @param own words and phrases with the emojis chosen by the user, no emojis means that nothing is suggested, see [MyEmojis]
 */
class EmojiForText(lines: List<String>, own: Map<String, List<String>> = emptyMap()) {
    private class Match(val emojis: List<String>, val isSad: Boolean)

    private val phrases = HashMap<String, Match>()
    private val ownPhrases = HashMap<String, Match>()

    init {
        var isSad = false
        for (line in lines) {
            if (line.startsWith("# sad")) isSad = true
            else if (line.startsWith("#")) isSad = false
            else if ('=' in line) {
                val match = Match(line.substringBefore('=').split(' '), isSad)
                line.substringAfter('=').split('|').forEach { phrases[key(it)] = match }
            }
        }
        // also find own words written in Latin letters when they are typed in Bengali, but prefer exact matches
        own.forEach { (phrase, emojis) ->
            if (phrase.all { it.code < 128 }) addOwn(key(phrase.split(' ').joinToString(" ") { AvroPhonetic.convert(it) }), emojis)
        }
        own.forEach { (phrase, emojis) -> addOwn(key(phrase), emojis) }
    }

    private fun addOwn(key: String, emojis: List<String>) {
        val match = Match(emojis, false)
        if (emojis.isEmpty()) {
            ownPhrases.remove(key)
            phrases[key] = match
        } else ownPhrases[key] = match
    }

    /**
     * @param text everything before the cursor, including the word being typed
     * @param onlyEnd whether only the last word or phrase is considered, and not the entire sentence
     */
    fun find(text: CharSequence, onlyEnd: Boolean = false): List<String> {
        val sentence = text.takeLast(MAX_LENGTH).toString().trimEnd()
        // something else than letters at the end is fine once (কেমন আছো?), but don't repeat suggestions after an emoji
        if (sentence.isEmpty() || !sentence.last().isLetterOrMark() && !sentence.last().isDigit() && sentence.last() !in SENTENCE_END) return emptyList()
        val words = sentence.trimEnd { it in SENTENCE_END }
            .takeLastWhile { it !in SENTENCE_END && !it.isSurrogate() && it.category != CharCategory.OTHER_SYMBOL } // emoji ends it too
            .split(Regex("[^\\p{L}\\p{M}\\p{N}']+")).filter { it.isNotEmpty() }.takeLast(MAX_WORDS)
        val folded = words.map { fold(it) }
        // Bengali written in Latin letters
        val fromLatin = words.map { word -> if (word.all { it.code < 128 }) fold(AvroPhonetic.convert(word)) else null }

        val found = ArrayList<Pair<Match, Int>>() // match and rank, lower is better
        var end = words.size
        while (end > 0) {
            var used = 0
            for (length in minOf(MAX_PHRASE, end) downTo 1) { // what the user chose is always first
                val match = lookUp(ownPhrases, folded, fromLatin, end, length) ?: continue
                found.add(match to -OWN_BONUS + words.size - end)
                used = length
                break
            }
            if (used == 0) for (length in minOf(MAX_PHRASE, end) downTo 1) {
                val match = lookUp(phrases, folded, fromLatin, end, length) ?: continue
                if (!match.isSad && (folded.getOrNull(end) in negations || folded.getOrNull(end - length - 1) in negationsBefore))
                    break // ভালোবাসি না, not happy
                found.add(match to (words.size - end) - if (length > 1) PHRASE_BONUS else 0)
                used = length
                break
            }
            if (onlyEnd) break
            end -= maxOf(used, 1)
        }
        val sad = found.filter { it.first.isSad }
        return (if (sad.isEmpty()) found else sad + found.filter { it.second < -PHRASE_BONUS }).sortedBy { it.second }.flatMap { it.first.emojis }.distinct().take(MAX_EMOJIS)
    }

    private fun lookUp(phrases: Map<String, Match>, folded: List<String>, fromLatin: List<String?>, end: Int, length: Int): Match? =
        lookUp(phrases, folded.subList(end - length, end), length)
            ?: fromLatin.subList(end - length, end).filterNotNull().takeIf { it.size == length }?.let { lookUp(phrases, it, length) }

    private fun lookUp(phrases: Map<String, Match>, words: List<String>, length: Int): Match? {
        phrases[words.joinToString(" ")]?.let { return it }
        if (length > 1 || words[0].length < 5) return null
        return endings.firstNotNullOfOrNull { ending ->
            if (words[0].endsWith(ending) && words[0].length - ending.length >= 3) phrases[words[0].removeSuffix(ending)] else null
        }
    }

    companion object {
        const val ASSET = "emoji_for_text.txt"
        private const val MAX_LENGTH = 150
        private const val MAX_WORDS = 8
        const val MAX_PHRASE = 4
        private const val PHRASE_BONUS = 3
        private const val OWN_BONUS = 100
        const val MAX_EMOJIS = 3
        private const val SENTENCE_END = ".!?।\n"
        private val endings = listOf("গুলো", "ের", "কে", "টা", "টি", "তে", "রা", "র", "ে", "ও", "ই")
        private val negations = setOf("না", "নাই", "নেই", "নাহ", "নয়", "নি", "not")
        private val negationsBefore = setOf("not", "no", "never", "don't", "dont", "isn't", "didn't")
        @Volatile private var instance: Pair<String, EmojiForText>? = null // with the own words it was created for

        fun get(context: Context): EmojiForText {
            val own = context.prefs().getString(Settings.PREF_MY_EMOJIS, Defaults.PREF_MY_EMOJIS)!!
            instance?.let { if (it.first == own) return it.second }
            return synchronized(this) {
                val lines = context.assets.open(ASSET).bufferedReader().use { it.readLines() }
                EmojiForText(lines, MyEmojis.fromString(own)).also { instance = own to it }
            }
        }

        private fun Char.isLetterOrMark() = isLetter() || category == CharCategory.NON_SPACING_MARK || category == CharCategory.COMBINING_SPACING_MARK

        /** words that are the same for finding emojis have the same key */
        fun key(phrase: String) = phrase.split(' ').joinToString(" ") { fold(it) }

        /** same result for spelling variants like ভালবাসি and ভালোবাসি */
        private fun fold(word: String) = word.lowercase().replace("ো", "").replace('ী', 'ি').replace('ূ', 'ু').replace("ঁ", "")
            .replace("\u09DF", "য়").replace("\u09DC", "ড়").replace("\u200D", "").replace("\u200C", "").replace("শ", "স")
    }
}
