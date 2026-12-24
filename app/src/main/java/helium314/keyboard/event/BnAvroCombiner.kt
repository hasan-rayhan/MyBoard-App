// SPDX-License-Identifier: GPL-3.0-only

package helium314.keyboard.event

import helium314.keyboard.keyboard.internal.keyboard_parser.floris.KeyCode
import helium314.keyboard.latin.common.Constants
import java.util.ArrayList

/** Keeps the typed Latin letters of the current word and shows them as Bengali, see [AvroPhonetic] */
class BnAvroCombiner : Combiner {
    private val composingText = StringBuilder()
    private var finishedText = ""

    /** The typed letters of the current word, or of the last one if it was just finished. Null if a Bengali word was resumed. */
    val latinText: String?
        get() = composingText.toString().ifEmpty { finishedText }.takeIf { text -> text.isNotEmpty() && text.all { it.code < 128 } }

    override fun processEvent(previousEvents: ArrayList<Event>?, event: Event): Event {
        if (event.keyCode == KeyCode.SHIFT) return event

        if (event.keyCode == KeyCode.DELETE) {
            if (composingText.isEmpty()) return event
            composingText.setLength(composingText.length - Character.charCount(composingText.codePointBefore(composingText.length)))
            if (composingText.isEmpty()) {
                // same approach as in HangulCombiner for leaving the composing state
                reset()
                return Event.createHardwareKeypressEvent(0x20, Constants.CODE_SPACE, 0, event, event.isKeyRepeat)
            }
            return Event.createConsumedEvent(event)
        }

        val codePoint = event.codePoint
        val isValid = codePoint != Integer.MAX_VALUE && Character.isValidCodePoint(codePoint)
        if (!event.isFunctionalKeyEvent && isValid && isPartOfWord(codePoint)) {
            composingText.append(Character.toChars(codePoint))
            finishedText = ""
            return Event.createConsumedEvent(event)
        }
        // digits, punctuation, whitespace and functional keys end the word
        if (composingText.isEmpty()) return event
        val converted = combiningStateFeedback
        finishedText = composingText.toString()
        reset()
        return Event.createSoftwareTextEvent(converted, KeyCode.MULTIPLE_CODE_POINTS, event)
    }

    private fun isPartOfWord(codePoint: Int): Boolean {
        if (codePoint == '`'.code || codePoint == '^'.code) return composingText.isNotEmpty()
        return Character.isLetter(codePoint) || Character.getType(codePoint).let {
            it == Character.NON_SPACING_MARK.toInt() || it == Character.COMBINING_SPACING_MARK.toInt()
        }
    }

    override val combiningStateFeedback: CharSequence
        get() = AvroPhonetic.convert(composingText.toString())

    override fun reset() = composingText.setLength(0)
}
