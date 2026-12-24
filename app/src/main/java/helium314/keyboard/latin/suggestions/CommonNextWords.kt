// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.suggestions

import android.content.Context

/**
 * Words that people commonly write after other Bengali words. Used when nothing is known from the user, see [NextWords].
 * The main dictionary has next words too, but in Bengali they are few and from encyclopedia texts. The list is made by tools/next-words.
 */
class CommonNextWords(lines: List<String>) {
    private val words = lines.filter { '=' in it }.associate { it.substringBefore('=') to it.substringAfter('=').split(' ') }

    /** [previous] are the words before the cursor, last one at the end, [NextWords.START] for start of a sentence */
    fun find(previous: List<String>): List<String> {
        if (previous.isEmpty()) return emptyList()
        val afterTwo = if (previous.size > 1) words[previous.takeLast(2).joinToString(" ")].orEmpty() else emptyList()
        return (afterTwo + words[previous.last()].orEmpty()).distinct()
    }

    companion object {
        private const val ASSET = "next_words_bn.txt"
        @Volatile private var instance: CommonNextWords? = null

        fun find(context: Context, previous: List<String>, language: String): List<String> {
            if (language != "bn") return emptyList() // English dictionary has enough next words
            val common = instance ?: synchronized(this) {
                instance ?: CommonNextWords(context.assets.open(ASSET).bufferedReader().use { it.readLines() }).also { instance = it }
            }
            return common.find(previous)
        }

        /** the most usual words of the language, for places that are still empty after an unknown word */
        fun anywhere(language: String): List<String> = when (language) {
            "bn" -> listOf("কি", "না", "আর", "আমি")
            "en" -> listOf("is", "and", "the", "to")
            else -> emptyList()
        }
    }
}
