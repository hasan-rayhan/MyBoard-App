// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.emoji

/** Words of the user with the emojis to suggest for them, stored as text with one word or phrase per line: `পঞ্চগড়=🏔️ 🌄` */
object MyEmojis {
    fun fromString(text: String): Map<String, List<String>> = text.lines().filter { '=' in it }.associate { line ->
        line.substringBefore('=') to line.substringAfter('=').split(' ').filter { it.isNotEmpty() }
    }

    fun toString(words: Map<String, List<String>>) = words.entries.joinToString("\n") { it.key + "=" + it.value.joinToString(" ") }

    /** Only letters and numbers with single spaces, empty if there is nothing to search for or if it's too long to be found. */
    fun cleanPhrase(text: String): String {
        val words = text.split(Regex("[^\\p{L}\\p{M}\\p{N}']+")).filter { it.isNotEmpty() }
        return if (words.size > EmojiForText.MAX_PHRASE) "" else words.joinToString(" ")
    }

    /** All emojis in the text, other characters are ignored. */
    fun findEmojis(text: String, isEmoji: (String) -> Boolean): List<String> =
        Regex("\\X").findAll(text).map { it.value }.filter(isEmoji).distinct().take(EmojiForText.MAX_EMOJIS).toList()

    /** [old] is replaced, and so are other spellings of [phrase]. */
    fun put(words: Map<String, List<String>>, old: String?, phrase: String, emojis: List<String>): Map<String, List<String>> {
        val key = EmojiForText.key(phrase)
        return words.filterKeys { it != old && EmojiForText.key(it) != key } + (phrase to emojis)
    }
}
