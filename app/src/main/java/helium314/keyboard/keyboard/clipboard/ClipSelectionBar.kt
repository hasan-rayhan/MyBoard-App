// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.keyboard.clipboard

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.utils.isBrightColor
import helium314.keyboard.latin.utils.dpToPx

/** Shown above the clips while the user chooses what to delete. Nothing is deleted before a second tap. */
@SuppressLint("ViewConstructor")
class ClipSelectionBar(
    context: Context,
    private val colors: Colors,
    private val onAll: () -> Unit,
    private val onCancel: () -> Unit,
    private val onDelete: () -> Unit,
) : LinearLayout(context) {
    private val accent = colors.get(ColorType.ACTION_KEY_BACKGROUND)
    private val message = TextView(context).apply {
        setTextColor(colors.get(ColorType.KEY_TEXT))
        textSize = 15f
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        gravity = Gravity.CENTER_VERTICAL
    }
    private val all = button(R.string.clips_all, false) { onAll() }
    private val cancel = button(R.string.clips_cancel, false) { onCancel() }
    private val delete = button(R.string.clips_delete, true) { if (confirming) onDelete() else if (count > 0) { confirming = true; update() } }
    private var count = 0
    var confirming = false
        private set

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(12.dpToPx(resources), 0, 6.dpToPx(resources), 0)
        setBackgroundColor(colors.get(ColorType.KEY_BACKGROUND) or (0xFF shl 24))
        isClickable = true // taps should not reach the clips below
        addView(message, LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f))
        listOf(all, cancel, delete).forEach {
            addView(it, LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, 36.dpToPx(resources)).apply { marginStart = 4.dpToPx(resources) })
        }
        update()
    }

    fun setCount(selected: Int, askNow: Boolean = false) {
        count = selected
        confirming = askNow && selected > 0
        update()
    }

    private fun update() {
        message.text = when {
            confirming -> resources.getString(R.string.clips_confirm, count)
            count == 0 -> resources.getString(R.string.clips_choose)
            else -> resources.getString(R.string.clips_chosen, count)
        }
        all.isVisible = !confirming
        delete.setText(if (confirming) R.string.clips_delete_yes else R.string.clips_delete)
        delete.alpha = if (count == 0) 0.4f else 1f
    }

    private fun button(text: Int, filled: Boolean, onClick: () -> Unit) = TextView(context).apply {
        setText(text)
        textSize = 14f
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        setPadding(10.dpToPx(resources), 0, 10.dpToPx(resources), 0)
        if (filled) {
            background = GradientDrawable().apply { setColor(accent); cornerRadius = 18.dpToPx(resources).toFloat() }
            setTextColor(if (isBrightColor(accent)) 0xFF202020.toInt() else 0xFFFFFFFF.toInt())
        } else setTextColor(colors.get(ColorType.KEY_TEXT))
        setOnClickListener { onClick() }
    }

    companion object {
        const val HEIGHT_DP = 48
    }
}
