// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.suggestions

import android.content.Context
import helium314.keyboard.latin.NgramContext
import helium314.keyboard.latin.utils.DeviceProtectedUtils
import helium314.keyboard.latin.utils.Log
import java.io.File
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

/**
 * Remembers which words the user writes after which other words, and predicts the next word from that.
 * In contrast to the user history dictionary this works from the first use, also for words that are in no dictionary.
 * Everything stays in a file on the device. Words with numbers are never stored (could be codes or phone numbers).
 */
class NextWords(lines: List<String> = emptyList()) {
    private class Entry(var count: Int, var day: Int, var order: Int)

    // previous one or two words -> next word -> how often and when it was used
    private val words = HashMap<String, HashMap<String, Entry>>()
    private var size = 0
    private var order = 0

    init {
        for (line in lines) {
            val parts = line.split('\t')
            if (parts.size != 4) continue
            words.getOrPut(parts[0]) { HashMap() }[parts[1]] = Entry(parts[2].toIntOrNull() ?: continue, parts[3].toIntOrNull() ?: continue, order++)
            size++
        }
    }

    /** [previous] are the words before [word], last one at the end, [START] for start of a sentence */
    @Synchronized fun learn(previous: List<String>, word: String, day: Int) {
        if (!isUsable(word)) return
        for (key in keys(previous)) {
            val next = words.getOrPut(key) { HashMap() }
            val entry = next[word]
            if (entry == null) {
                next[word] = Entry(1, day, order++)
                size++
            } else {
                entry.count = minOf(entry.count + 1, MAX_COUNT)
                entry.day = day
                entry.order = order++
            }
        }
        if (size > MAX_SIZE) shrink(day)
    }

    /** The word was deleted or replaced right after writing it. */
    @Synchronized fun unlearn(previous: List<String>, word: String) {
        for (key in keys(previous)) {
            val next = words[key] ?: continue
            val entry = next[word] ?: continue
            if (--entry.count > 0) continue
            next.remove(word)
            size--
            if (next.isEmpty()) words.remove(key)
        }
    }

    /** Never suggest the word again, unless it's used again. */
    @Synchronized fun remove(word: String) {
        words.values.forEach { if (it.remove(word) != null) size-- }
        words.values.removeAll { it.isEmpty() }
    }

    /** Most usual words first. What was used after the last two words is more important than what was used after the last one. */
    @Synchronized fun predict(previous: List<String>, day: Int): List<String> {
        val keys = keys(previous)
        val scores = HashMap<String, Pair<Double, Int>>()
        keys.forEachIndexed { i, key ->
            val weight = if (i == 0 && keys.size > 1) TWO_WORDS_WEIGHT else 1.0
            words[key]?.forEach { (word, entry) ->
                val old = scores[word]
                scores[word] = (old?.first ?: 0.0) + weight * score(entry, day) to maxOf(old?.second ?: 0, entry.order)
            }
        }
        return scores.entries.sortedWith(compareByDescending<Map.Entry<String, Pair<Double, Int>>> { it.value.first }.thenByDescending { it.value.second })
            .take(MAX_PREDICTIONS).map { it.key }
    }

    @Synchronized fun toLines(): List<String> = words.entries
        .flatMap { (key, next) -> next.map { (word, entry) -> entry.order to "$key\t$word\t${entry.count}\t${entry.day}" } }
        .sortedBy { it.first }.map { it.second }

    private fun score(entry: Entry, day: Int) = entry.count / (1 + maxOf(0, day - entry.day) / 30.0) // old habits fade

    private fun shrink(day: Int) {
        val limit = words.values.flatMap { next -> next.values.map { score(it, day) } }.sorted()[size / 4]
        words.values.forEach { next -> next.values.removeAll { score(it, day) <= limit && order - it.order > MAX_SIZE / 8 } }
        words.values.removeAll { it.isEmpty() }
        size = words.values.sumOf { it.size }
    }

    companion object {
        const val START = "<S>"
        const val FILE_NAME = "next_words.txt"
        private const val MAX_SIZE = 12000
        private const val MAX_COUNT = 1000
        private const val MAX_PREDICTIONS = 6
        private const val MAX_WORD_LENGTH = 40
        private const val TWO_WORDS_WEIGHT = 4.0
        private const val SAVE_DELAY_SECONDS = 3L
        private val TAG = NextWords::class.java.simpleName

        private val usable = Regex("[\\p{L}\\p{M}'’\\-\u200C\u200D]+")

        private fun isUsable(word: String) = word.length <= MAX_WORD_LENGTH && usable.matches(word) && word.any { it.isLetter() }

        /** longest context first, empty if nothing is known about the last word */
        private fun keys(previous: List<String>): List<String> {
            val usablePrevious = previous.takeLast(2).takeLastWhile { it == START || isUsable(it) }.map { if (it == START) it else it.lowercase() }
            return when (usablePrevious.size) {
                0 -> emptyList()
                1 -> usablePrevious
                else -> listOf(usablePrevious.joinToString(" "), usablePrevious.last())
            }
        }

        // android part

        private var instance: NextWords? = null
        private var saveRequested = false
        private val saver by lazy { Executors.newSingleThreadScheduledExecutor() }

        private fun file(context: Context) = File(DeviceProtectedUtils.getFilesDir(context), FILE_NAME)

        private fun today() = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis()).toInt()

        /** words before the cursor, last one at the end, [START] for start of a sentence, empty if unknown */
        fun previousWords(context: NgramContext) =
            if (context.isValid) context.extractPrevWordsContextArray().toList() else emptyList()

        @Synchronized private fun get(context: Context): NextWords = instance ?: run {
            val lines = try {
                file(context).takeIf { it.exists() }?.readLines().orEmpty()
            } catch (e: Exception) {
                Log.w(TAG, "could not read learned words", e)
                emptyList()
            }
            NextWords(lines).also { instance = it }
        }

        @JvmStatic
        fun learn(context: Context, ngramContext: NgramContext, word: String) {
            get(context).learn(previousWords(ngramContext), word, today())
            saveLater(context)
        }

        @JvmStatic
        fun unlearn(context: Context, ngramContext: NgramContext, word: String, locale: Locale) {
            val lowercase = word.lowercase(locale) // this is how automatically capitalized words are learned
            get(context).unlearn(previousWords(ngramContext), if (ngramContext.isBeginningOfSentenceContext) lowercase else word)
            saveLater(context)
        }

        @JvmStatic
        fun remove(context: Context, word: String) {
            get(context).remove(word)
            saveLater(context)
        }

        fun predict(context: Context, ngramContext: NgramContext): List<String> =
            get(context).predict(previousWords(ngramContext), today())

        /** forget everything */
        @JvmStatic @Synchronized
        fun clear(context: Context) {
            instance = NextWords()
            file(context).delete()
        }

        /** read the file again when needed, it was replaced when restoring a backup */
        @Synchronized fun reload() {
            instance = null
        }

        @Synchronized private fun saveLater(context: Context) {
            if (saveRequested) return
            saveRequested = true
            saver.schedule({ save(context.applicationContext ?: context) }, SAVE_DELAY_SECONDS, TimeUnit.SECONDS)
        }

        @Synchronized private fun save(context: Context) {
            saveRequested = false
            val nextWords = instance ?: return
            try {
                val file = file(context)
                val newFile = File(file.path + ".new")
                newFile.writeText(nextWords.toLines().joinToString("\n"))
                newFile.renameTo(file) // never leave a half written file
            } catch (e: Exception) {
                Log.w(TAG, "could not save learned words", e)
            }
        }
    }
}
