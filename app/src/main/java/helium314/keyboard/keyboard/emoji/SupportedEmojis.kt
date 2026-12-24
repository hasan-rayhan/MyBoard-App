// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.emoji

import android.content.Context
import android.graphics.Paint
import android.os.Build
import helium314.keyboard.keyboard.KeyboardLayoutSet
import helium314.keyboard.keyboard.KeyboardTypeface

/** Emojis that this phone can't draw are neither on the emoji pages nor found by the search. */
object SupportedEmojis {
    @Volatile private var unsupportedEmojis = emptySet<String>()

    /** needs to be called again if the emoji font changes */
    fun load(context: Context) {
        val typeface = KeyboardTypeface.emojiTypeface() ?: KeyboardTypeface.customTypeface()
        val paint = Paint()
        if (typeface != null) paint.setTypeface(typeface)
        val lines = context.assets.open("emoji/minApi.txt").reader().use { it.readLines() }
        val new = findUnsupported(lines, Build.VERSION.SDK_INT) {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && paint.hasGlyph(it)
        }
        if (new == unsupportedEmojis) return
        unsupportedEmojis = new
        KeyboardLayoutSet.onKeyboardThemeChanged() // the pages may have been made with the old set
    }

    /** each line of minApi.txt has an Android version and the emojis that came with it, but the font can be newer than Android */
    fun findUnsupported(lines: List<String>, sdk: Int, canDraw: (String) -> Boolean): Set<String> = lines.flatMap { line ->
        val split = line.split(" ").filter { it.isNotEmpty() }
        if ((split.firstOrNull()?.toIntOrNull() ?: 0) <= sdk) emptyList()
        else split.drop(1).filterNot(canDraw)
    }.toHashSet()

    fun isUnsupported(emoji: String) = emoji in unsupportedEmojis
}
