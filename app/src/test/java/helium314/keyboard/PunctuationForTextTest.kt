// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.suggestions.PunctuationForText
import kotlin.test.Test
import kotlin.test.assertEquals

class PunctuationForTextTest {
    private fun first(text: String) = PunctuationForText.find("$text ")?.takeIf { it.isComplete }?.marks?.first()

    @Test fun questions() = listOf(
        "তুমি কেমন আছো", "আপনি কি কাল আসবেন", "তোমার নাম কী", "তুমি কোথায়", "এটা কত টাকা লাগবে", "তুমি যাবে কি", "কেন", "কখন আসবে", "কাজটা কে করেছে",
        "ভালো আছি। তুমি কেমন আছো", "তুমি যাবে নাকি", "how are you", "what is this", "are you coming today", "so what happened next", "why", "tumi kemon acho", "apni kothay jaben",
    ).forEach { assertEquals("?", first(it), it) }

    @Test fun exclamations() = listOf("বাহ", "কত সুন্দর", "অভিনন্দন", "দারুণ হয়েছে", "শুভ জন্মদিন", "wow", "what a beautiful day", "happy birthday to you").forEach { assertEquals("!", first(it), it) }

    @Test fun statements() = listOf("আমি ভালো আছি", "আমি কাল যাবো", "সে বাড়ি গেছে", "আমার কাছে টাকা নেই", "আমি যাইনি", "জানি না সে কোথায় গেছে")
        .forEach { assertEquals("।", first(it), it) }

    @Test fun fullStops() = listOf("i will call you", "we are going home", "i sent the report to the office yesterday", "ami kal office jabo na").forEach { assertEquals(".", first(it), it) }

    @Test fun visibleAtTheSide() = mapOf("আমার নাম হাসান" to "।", "i like cricket" to ".").forEach { (text, mark) ->
        assertEquals(mark, PunctuationForText.find("$text ")?.marks?.first(), text)
        assertEquals(null, first(text), text)
    }

    @Test fun commas() = listOf("হ্যাঁ", "আচ্ছা", "আসসালামু আলাইকুম", "যদি তুমি আসো", "hello").forEach { assertEquals(",", first(it), it) }

    @Test fun nothingInTheMiddle() {
        listOf("আমি", "আমার", "আপনি কি", "আমি বাড়ি", "তুমি কোন", "the", "how is the", "i am going").forEach { assertEquals(null, first(it), it) }
        assertEquals(null, PunctuationForText.find("তুমি কেমন আছো", " ভাই"))
        listOf("তুমি কেমন আছো? ", "তুমি কেমন আছো  ", "", " ", "আমি ভালো আছি ❤️ ").forEach { assertEquals(null, PunctuationForText.find(it), it) }
        assertEquals("।", PunctuationForText.find("তুমি কেমন আছো? আমি ভালো আছি ")?.marks?.first())
    }

    @Test fun semicolonInLongSentences() =
        assertEquals(listOf("।", ",", ";"), PunctuationForText.find("আজ সকালে আমি বাজারে গিয়ে মাছ আর সবজি কিনে এনেছি ")?.marks)
}
