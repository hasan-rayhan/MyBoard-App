// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard

import helium314.keyboard.keyboard.internal.keyboard_parser.BottomRow
import helium314.keyboard.latin.utils.ToolbarButtons
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.defaultToolbarPref
import kotlin.test.Test
import kotlin.test.assertEquals

class ArrangeButtonsTest {
    private val start = ToolbarButtons.fromString(defaultToolbarPref)

    @Test fun toolbar() {
        assertEquals(ToolbarKey.REVERSE, start.enabled.first())
        assertEquals(ToolbarKey.entries.toSet(), (start.enabled + start.disabled).toSet())
        val moved = start.move(ToolbarKey.PASTE, ToolbarKey.REVERSE)
        assertEquals(listOf(ToolbarKey.PASTE, ToolbarKey.REVERSE), moved.enabled.take(2))
        assertEquals(start.enabled, moved.move(ToolbarKey.PASTE, moved.enabled[start.enabled.indexOf(ToolbarKey.PASTE)]).enabled)
        assertEquals(ToolbarKey.EMOJI, start.enable(ToolbarKey.EMOJI).enabled.last())
        assertEquals(ToolbarKey.VOICE, start.enable(ToolbarKey.VOICE, first = true).enabled.first())
        assertEquals(false, ToolbarKey.UNDO in start.disable(ToolbarKey.UNDO).enabled)
    }

    @Test fun toolbarIsStoredAndRead() {
        val changed = start.enable(ToolbarKey.EMOJI).disable(ToolbarKey.COPY)
        assertEquals(changed, ToolbarButtons.fromString(changed.toString()))
        assertEquals(ToolbarKey.entries.size, ToolbarButtons.fromString("broken").disabled.size)
    }

    @Test fun emojiKeyStaysInPlaceOnEmojiPage() {
        fun edges(order: String, language: Boolean, emoji: Boolean) =
            BottomRow.emojiPageEdges(BottomRow.parse(order), language, emoji).toList().map { Math.round(it * 100) }
        assertEquals(listOf(32, 14), edges(BottomRow.DEFAULT, true, true))
        assertEquals(listOf(23, 14), edges(BottomRow.DEFAULT, false, true))
        assertEquals(listOf(14, 23), edges("comma;language_switch;space;emoji;period", true, true))
        assertEquals(listOf(14, 14), edges(BottomRow.DEFAULT, true, false))
    }

    @Test fun bottomRow() {
        assertEquals(listOf("emoji", "comma", "language_switch", "space", "period"), BottomRow.parse("emoji;x;emoji"))
        val row = listOf("sym", "comma", "emoji", "space", "arrow", "period", "enter")
        val order = BottomRow.parse("space;emoji;period;comma;language_switch")
        assertEquals(listOf("sym", "space", "emoji", "period", "arrow", "comma", "enter"),
            BottomRow.arrange(row, order) { it.takeIf { it in order } })
        assertEquals(row, BottomRow.arrange(row, BottomRow.parse(BottomRow.DEFAULT)) { it.takeIf { it in order } })
    }
}
