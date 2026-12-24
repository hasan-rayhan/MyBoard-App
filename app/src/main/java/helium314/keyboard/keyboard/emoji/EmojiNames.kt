// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.emoji

import android.content.Context
import helium314.keyboard.event.AvroPhonetic
import helium314.keyboard.event.PhoneticDictionary

/**
 * Finds emojis by their English and Bengali names, without a dictionary that needs to be downloaded.
 * Bengali is compared by sound, so spelling variants and Latin letters (hasi for হাসি) are found too.
 *
 * [lines] contain emoji, English keywords and Bengali keywords, see tools/emoji-names. The first keyword is the name.
 * If emojis fit equally well, the [popular] ones are first (cake is 🎂 and not 🍥).
 */
class EmojiNames(lines: List<String>, private val popular: Set<String> = emptySet()) {
    private class Entry(val emoji: String, val english: List<String>, val bengali: List<String>) {
        val nameWords = english.firstOrNull().orEmpty().split(' ')
        val nameSounds = bengali.firstOrNull().orEmpty().split(' ').map { PhoneticDictionary.skeleton(it) }
        val englishWords = english.flatMapTo(LinkedHashSet()) { it.split(' ') }
        val sounds = bengali.flatMapTo(LinkedHashSet()) { it.split(' ') + it }
            .mapNotNullTo(LinkedHashSet()) { PhoneticDictionary.skeleton(it).ifEmpty { null } }
    }

    private val entries = lines.mapNotNull { line ->
        val parts = line.split('\t')
        if (parts.size < 3) null
        else Entry(parts[0], parts[1].split('|').filter { it.isNotEmpty() }, parts[2].split('|').filter { it.isNotEmpty() })
    }
    private val byEmoji = entries.associateBy { it.emoji.withoutVariation() }

    /** Emojis matching all words of the [query], best first. Everything in the usual order if there is no query. */
    fun search(query: String): List<String> {
        val words = query.trim().lowercase().split(' ', '\n').filter { it.isNotEmpty() }
        if (words.isEmpty()) return entries.map { it.emoji }
        val sounds = words.map { word ->
            PhoneticDictionary.skeleton(if (word[0].code < 128) AvroPhonetic.convert(word) else word)
        }
        return entries.mapNotNull { entry ->
            var total = 0
            for (i in words.indices) total += score(entry, words[i], sounds[i]) ?: return@mapNotNull null
            entry.emoji to if (total == 0) 0 else maxOf(1, 2 * total - if (entry.emoji.withoutVariation() in popular) 3 else 0)
        }.sortedBy { it.second }.map { it.first }
    }

    /** name to show to the user */
    fun getName(emoji: String, bengali: Boolean): String? = byEmoji[emoji.withoutVariation()]?.let {
        (if (bengali) it.bengali else it.english).firstOrNull() ?: it.english.firstOrNull()
    }

    private fun score(entry: Entry, word: String, sound: String): Int? {
        val isLatin = word[0].code < 128
        if (isLatin) when {
            word == entry.english.firstOrNull() -> return 0
            word in entry.nameWords -> return 1
            word in entry.englishWords -> return 2
            entry.englishWords.any { it.startsWith(word) } -> return 3
        }
        if (sound.length < 2) return null
        val penalty = if (isLatin) 4 else 0
        return when {
            sound in entry.nameSounds -> penalty
            sound in entry.sounds -> penalty + 1
            entry.sounds.any { it.startsWith(sound) } -> penalty + 3
            else -> null
        }
    }

    companion object {
        private const val ASSET = "emoji_names.txt"
        @Volatile private var instance: EmojiNames? = null

        fun get(context: Context): EmojiNames = instance ?: synchronized(this) {
            instance ?: EmojiNames(
                context.assets.open(ASSET).bufferedReader().use { it.readLines() },
                popular(context.assets.open(EmojiForText.ASSET).bufferedReader().use { it.readLines() })
            ).also { instance = it }
        }

        /** emojis that are suggested for common words are the popular ones */
        fun popular(emojiForText: List<String>): Set<String> = emojiForText.filter { '=' in it }
            .flatMap { it.substringBefore('=').split(' ') }.mapTo(HashSet()) { it.withoutVariation() }

        private fun String.withoutVariation() = replace("\uFE0F", "")
    }
}
