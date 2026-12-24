// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.keyboard.emoji.EmojiNames
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EmojiNamesTest {
    private val names = EmojiNames(File("src/main/assets/emoji_names.txt").readLines(),
        EmojiNames.popular(File("src/main/assets/emoji_for_text.txt").readLines()))

    @Test fun english() {
        assertEquals("🔥", names.search("fire").first())
        assertTrue("❤️" in names.search("red heart").take(2))
        assertTrue("🎂" in names.search("birth"))
    }

    @Test fun popularFirst() {
        assertEquals("🎂", names.search("cake").first())
        assertTrue("🍰" in names.search("cake").take(3))
        assertEquals("🐕", names.search("dog").first { it == "🐕" || it == "🌭" })
    }

    @Test fun bengali() {
        assertEquals("😀", names.search("হাসি").first())
        assertTrue("❤️" in names.search("ভালবাসা")) // other spelling
        assertEquals(listOf("🇧🇩"), names.search("বাংলাদেশ"))
    }

    @Test fun bengaliInLatinLetters() {
        assertTrue("😀" in names.search("hasi").take(10))
        assertTrue("🤲" in names.search("doa"))
    }

    @Test fun nothingAndEverything() {
        assertEquals(emptyList(), names.search("zzzz"))
        assertTrue(names.search(" ").size > 1500)
    }

    @Test fun names() {
        assertEquals("fire", names.getName("🔥", false))
        assertEquals("গোলাপ", names.getName("🌹", true))
    }
}
