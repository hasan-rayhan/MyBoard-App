// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.suggestions.CommonNextWords
import helium314.keyboard.latin.suggestions.NextWords
import helium314.keyboard.latin.suggestions.NextWords.Companion.START
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class NextWordsTest {
    private fun NextWords.write(sentence: String, day: Int = 0) = apply {
        val words = listOf(START) + sentence.split(' ')
        for (i in 1..words.lastIndex) learn(words.subList(0, i), words[i], day)
    }

    private fun NextWords.after(text: String, day: Int = 0) = predict(listOf(START) + text.split(' ').filter { it.isNotEmpty() }, day)

    @Test fun usualWordsFirst() {
        val words = NextWords()
        assertEquals(emptyList<String>(), words.after("আমি"))
        words.write("আমি ভালো আছি").write("আমি স্কুলে যাচ্ছি").write("আমি স্কুলে আছি").write("আমি বাসায় যাচ্ছি")
        assertEquals(listOf("স্কুলে", "বাসায়", "ভালো"), words.after("আমি")) // most often, then latest
        assertEquals(listOf("আছি", "যাচ্ছি"), words.after("আমি স্কুলে"))
        assertEquals(listOf("আমি"), words.after(""))
    }

    @Test fun twoWordsAreBetterThanOne() {
        val words = NextWords().write("আমি ভালো আছি").write("খুব ভালো লাগছে").write("অনেক ভালো লাগছে")
        assertEquals("আছি", words.after("আমি ভালো").first())
        assertEquals("লাগছে", words.after("তিনি ভালো").first()) // not known, so only last word is used
    }

    @Test fun privacy() {
        val words = NextWords().write("কোড 483920 দিন").write("pin abc123 ok")
        assertEquals(emptyList<String>(), words.after("কোড"))
        assertEquals(true, words.toLines().none { line -> line.split('\t').take(2).any { it.contains(Regex("\\d")) } })
    }

    @Test fun forget() {
        val words = NextWords().write("আমি যাব").write("আমি যাব").write("আমি খাব")
        words.unlearn(listOf(START, "আমি"), "খাব")
        assertEquals(listOf("যাব"), words.after("আমি"))
        words.remove("যাব")
        assertEquals(emptyList<String>(), words.after("আমি"))
    }

    @Test fun oldHabitsFade() {
        val words = NextWords().write("see him", 0).write("see him", 0).write("see her", 300)
        assertEquals(listOf("her", "him"), words.after("see", 300))
    }

    @Test fun saveAndLoad() {
        val words = NextWords().write("আমি ভালো আছি").write("Hello my friend").write("আমি খাব")
        assertEquals(words.toLines(), NextWords(words.toLines()).toLines())
        assertEquals(listOf("খাব", "ভালো"), NextWords(words.toLines()).after("আমি"))
        assertEquals(emptyList<String>(), NextWords(listOf("broken", "a\tb\tc\td")).toLines())
    }

    @Test fun sizeIsLimited() {
        val words = NextWords()
        fun word(i: Int) = "w" + i.toString().map { 'a' + (it - '0') }.joinToString("")
        for (i in 0..40000) words.learn(listOf(word(i)), word(i + 1), i / 100)
        assertEquals(true, words.toLines().size in 3000..12000)
        assertEquals(listOf(word(40001)), words.predict(listOf(word(40000)), 400))
    }

    @Test fun commonWords() {
        val common = CommonNextWords(File("src/main/assets/next_words_bn.txt").readLines())
        assertEquals("আছেন", common.find(listOf(START, "কেমন")).first())
        assertEquals("সাথে", common.find(listOf("আমার")).first())
        assertEquals("ধন্যবাদ", common.find(listOf("আপনাকে", "অনেক")).first())
        assertEquals("মোবারক", common.find(listOf(START, "ঈদ")).first())
        assertEquals(emptyList<String>(), common.find(listOf("অজানাশব্দ")))
        assertEquals(emptyList<String>(), common.find(emptyList()))
    }
}
