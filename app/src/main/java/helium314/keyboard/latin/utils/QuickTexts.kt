// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import java.util.Calendar

/** Texts for the quick insert button: sentences saved by the user, date, time, and numbers with other digits */
object QuickTexts {
    // one text per line, so line breaks inside of a text are escaped
    fun fromString(text: String): List<String> = text.lines().filter { it.isNotEmpty() }
        .map { line -> Regex("\\\\(.)").replace(line) { if (it.groupValues[1] == "n") "\n" else it.groupValues[1] } }

    fun toString(texts: List<String>) = texts.joinToString("\n") { it.replace("\\", "\\\\").replace("\n", "\\n") }

    /** [index] is -1 for a new text, blank [text] removes it */
    fun put(texts: List<String>, index: Int, text: String): List<String> {
        val new = text.replace("\r", "").trim()
        val result = texts.toMutableList()
        when {
            new.isEmpty() -> if (index >= 0) result.removeAt(index)
            index >= 0 -> result[index] = new
            else -> result.add(new)
        }
        return result.distinct()
    }

    fun datesAndTime(now: Calendar, bengali: Boolean): List<String> {
        val day = now[Calendar.DAY_OF_MONTH]
        val month = now[Calendar.MONTH]
        val year = now[Calendar.YEAR]
        val weekday = now[Calendar.DAY_OF_WEEK] - 1
        val hour = now[Calendar.HOUR_OF_DAY]
        val clock = "${(hour + 11) % 12 + 1}:" + two(now[Calendar.MINUTE])
        val numbers = "${two(day)}/${two(month + 1)}/$year"
        if (!bengali) return listOf("$day ${months[month]} $year", "${weekdays[weekday]}, $day ${months[month]} $year", numbers,
            clock + if (hour < 12) " AM" else " PM")
        val partOfDay = when (hour) {
            in 4..5 -> "ভোর"
            in 6..11 -> "সকাল"
            in 12..14 -> "দুপুর"
            in 15..17 -> "বিকেল"
            in 18..19 -> "সন্ধ্যা"
            else -> "রাত"
        }
        val date = "$day ${bengaliMonths[month]} $year"
        return listOf(date, "${bengaliWeekdays[weekday]}, $date", numbers, "$partOfDay $clock").map { toBengaliDigits(it) }
    }

    /** the same text with the other digits (123 or ১২৩), null if there are no digits */
    fun convertDigits(text: String): String? = when {
        text.any { it in '0'..'9' } -> toBengaliDigits(text)
        text.any { it in '০'..'৯' } -> text.map { if (it in '০'..'৯') '0' + (it - '০') else it }.joinToString("")
        else -> null
    }

    /** the number at the end of the text, including separators as in 12/5/2026 or 1,250.50 */
    fun numberAtEnd(text: CharSequence): String? =
        Regex("[0-9০-৯](?:[0-9০-৯.,:/-]*[0-9০-৯])?$").find(text)?.value

    private fun toBengaliDigits(text: String) = text.map { if (it in '0'..'9') '০' + (it - '0') else it }.joinToString("")

    private fun two(number: Int) = number.toString().padStart(2, '0')

    private val months = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September",
        "October", "November", "December")
    private val weekdays = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    private val bengaliMonths = listOf("জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন", "জুলাই", "আগস্ট", "সেপ্টেম্বর",
        "অক্টোবর", "নভেম্বর", "ডিসেম্বর")
    private val bengaliWeekdays = listOf("রবিবার", "সোমবার", "মঙ্গলবার", "বুধবার", "বৃহস্পতিবার", "শুক্রবার", "শনিবার")
}
