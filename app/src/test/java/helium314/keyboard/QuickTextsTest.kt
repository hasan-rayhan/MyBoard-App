// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.latin.utils.QuickTexts
import java.util.Calendar
import java.util.GregorianCalendar
import kotlin.test.Test
import kotlin.test.assertEquals

class QuickTextsTest {
    @Test fun dates() {
        val now = GregorianCalendar(2026, Calendar.DECEMBER, 23, 18, 5)
        assertEquals(listOf("২৩ ডিসেম্বর ২০২৬", "বুধবার, ২৩ ডিসেম্বর ২০২৬", "২৩/১২/২০২৬", "সন্ধ্যা ৬:০৫"), QuickTexts.datesAndTime(now, true))
        assertEquals(listOf("23 December 2026", "Wednesday, 23 December 2026", "23/12/2026", "6:05 PM"), QuickTexts.datesAndTime(now, false))
        val night = GregorianCalendar(2027, Calendar.JANUARY, 1, 0, 30)
        assertEquals("রাত ১২:৩০", QuickTexts.datesAndTime(night, true).last())
        assertEquals("12:30 AM", QuickTexts.datesAndTime(night, false).last())
    }

    @Test fun digits() {
        assertEquals("১,২৫০ টাকা", QuickTexts.convertDigits("1,250 টাকা"))
        assertEquals("01712", QuickTexts.convertDigits("০১৭১২"))
        assertEquals(null, QuickTexts.convertDigits("টাকা"))
        assertEquals("12/5/2026", QuickTexts.numberAtEnd("আজ 12/5/2026"))
        assertEquals("7", QuickTexts.numberAtEnd("ক্লাস 7"))
        assertEquals(null, QuickTexts.numberAtEnd("7 জন"))
        assertEquals(null, QuickTexts.numberAtEnd("7."))
    }

    @Test fun texts() {
        val texts = listOf("দেবীগঞ্জ, পঞ্চগড়", "two\nlines", "back\\slash \\n")
        assertEquals(texts, QuickTexts.fromString(QuickTexts.toString(texts)))
        assertEquals(emptyList<String>(), QuickTexts.fromString(""))
        assertEquals(listOf("a", "b"), QuickTexts.put(listOf("a"), -1, " b "))
        assertEquals(listOf("c"), QuickTexts.put(listOf("a"), 0, "c"))
        assertEquals(emptyList<String>(), QuickTexts.put(listOf("a"), 0, " "))
    }
}
