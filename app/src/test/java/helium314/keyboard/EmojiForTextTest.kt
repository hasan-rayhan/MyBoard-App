// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.keyboard.emoji.EmojiForText
import helium314.keyboard.keyboard.emoji.MyEmojis
import helium314.keyboard.latin.common.isEmoji
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals

class EmojiForTextTest {
    private val emojis = EmojiForText(File("src/main/assets/emoji_for_text.txt").readLines())

    @Test fun firstEmoji() = mapOf(
        "শুভ জন্মদিন " to "🎂", "আমি তোমাকে ভালোবাসি" to "❤️", "ভালবাসি" to "❤️", "ami tomake valobasi" to "❤️", "আজ খুব বৃষ্টি হচ্ছে " to "🌧️",
        "কেমন আছো?" to "😊", "মন ভালো না" to "😔", "চা খাবো" to "☕", "happy birthday bro" to "🎂",
        "আমার বন্ধুর বাবা মারা গেছেন" to "🤲", // nothing cheerful for friend or father
        "আমি তোমাকে ভালোবাসি না" to null, "i am not happy" to null, "হাহা 😂 " to null, "" to null,
    ).forEach { (text, emoji) -> assertEquals(emoji, emojis.find(text).firstOrNull(), text) }

    @Test fun notAgain() {
        assertEquals(emptyList<String>(), emojis.find("ধন্যবাদ 🙏 তুমি ")) // already has an emoji
        assertEquals(emptyList<String>(), emojis.find("ধন্যবাদ তুমি", true)) // another word is being typed
        assertEquals("🙏", emojis.find("অনেক ধন্যবাদ", true).first())
    }

    @Test fun ownWords() {
        val text = MyEmojis.toString(mapOf("পঞ্চগড়" to listOf("🏔️", "🌄"), "ভালোবাসি" to listOf("💙"), "বৃষ্টি" to emptyList(), "school" to listOf("🏫"), "class 10" to listOf("📘")))
        val own = EmojiForText(File("src/main/assets/emoji_for_text.txt").readLines(), MyEmojis.fromString(text))
        assertEquals(listOf("🏔️", "🌄"), own.find("আমি পঞ্চগড়ের ").take(2))
        assertEquals("💙", own.find("আমি তোমাকে ভালোবাসি").first()) // instead of ❤️
        assertEquals("💙", own.find("ভালবাসি", true).first()) // other spelling
        assertEquals(emptyList<String>(), own.find("বৃষ্টি", true)) // turned off
        assertEquals("🏫", own.find("My School ").first())
        assertEquals("📘", own.find("class 10").first())
        assertEquals("🎂", own.find("শুভ জন্মদিন").first()) // others don't change
    }

    @Test fun editOwnWords() {
        assertEquals("আমার স্কুল", MyEmojis.cleanPhrase(" আমার = স্কুল!\n"))
        assertEquals("", MyEmojis.cleanPhrase("এক দুই তিন চার পাঁচ"))
        val words = MyEmojis.put(mapOf("ভালবাসি" to listOf("❤️"), "a" to listOf("🅰️")), "a", "ভালোবাসি", listOf("💙"))
        assertEquals(mapOf("ভালোবাসি" to listOf("💙")), words)
        assertEquals(listOf("🏔️", "👨‍👩‍👧", "🇧🇩"), MyEmojis.findEmojis("x🏔️👨‍👩‍👧 🇧🇩🏔️") { isEmoji(it) })
        assertEquals(emptyMap<String, List<String>>(), MyEmojis.fromString(""))
    }
}
