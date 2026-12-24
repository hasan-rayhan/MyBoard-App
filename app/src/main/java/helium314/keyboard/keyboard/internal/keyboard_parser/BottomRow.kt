// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.internal.keyboard_parser

/** Order of the keys in the bottom row, can be changed by the user. ?123 and enter always stay at the edges. */
object BottomRow {
    const val COMMA = "comma"
    const val LANGUAGE = "language_switch"
    const val EMOJI = "emoji"
    const val SPACE = "space"
    const val PERIOD = "period"
    const val DEFAULT = "$COMMA;$LANGUAGE;$EMOJI;$SPACE;$PERIOD"
    private val all = DEFAULT.split(';')

    /** all keys exactly once, also if the stored text is broken */
    fun parse(text: String): List<String> {
        val order = text.split(';').filter { it in all }.distinct()
        return order + all.filterNot { it in order }
    }

    /**
     * Widths of the keys at the left and right edge of the emoji page, so the emoji key is exactly where it is on the main keyboard
     * and a second tap leads back. The numbers are those of functional_keys.json.
     */
    fun emojiPageEdges(order: List<String>, languageKey: Boolean, emojiKey: Boolean): Pair<Float, Float> {
        val shown = order.filter { it != LANGUAGE || languageKey }
        if (!emojiKey) return EDGE_KEY to EDGE_KEY
        val emoji = shown.indexOf(EMOJI)
        return if (emoji < shown.indexOf(SPACE)) EDGE_KEY + SMALL_KEY * emoji to EDGE_KEY
        else EDGE_KEY to EDGE_KEY + SMALL_KEY * (shown.lastIndex - emoji)
    }

    private const val EDGE_KEY = 0.14f
    private const val SMALL_KEY = 0.09f

    /** Sorts the keys known by [idOf], others (null) stay where they are. */
    fun <T> arrange(row: List<T>, order: List<String>, idOf: (T) -> String?): List<T> {
        val sorted = row.filter { idOf(it) != null }.sortedBy { order.indexOf(idOf(it)) }.iterator()
        return row.map { if (idOf(it) == null) it else sorted.next() }
    }
}
