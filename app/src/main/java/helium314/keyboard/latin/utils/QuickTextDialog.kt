// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.app.AlertDialog
import android.os.IBinder
import android.view.WindowManager
import helium314.keyboard.latin.LatinIME
import helium314.keyboard.latin.R
import helium314.keyboard.latin.RichInputMethodManager
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.settings.SettingsDestination
import java.util.Calendar

/**
 * List of texts that are inserted with a single tap, see [QuickTexts].
 * [selected] is the selected text, [before] the text before the cursor.
 */
fun createQuickTextDialog(latinIme: LatinIME, windowToken: IBinder, selected: CharSequence?, before: CharSequence?): AlertDialog {
    val prefs = latinIme.prefs()
    val labels = mutableListOf<String>()
    val actions = mutableListOf<() -> Unit>()
    if (prefs.getBoolean(Settings.PREF_QUICK_DATE, Defaults.PREF_QUICK_DATE)) {
        val number = if (selected.isNullOrEmpty()) before?.let { QuickTexts.numberAtEnd(it) } else selected.toString()
        val converted = number?.let { QuickTexts.convertDigits(it) }
        if (converted != null) {
            labels.add("${number.shorten()} → ${converted.shorten()}")
            actions.add { latinIme.replaceWithQuickText(if (selected.isNullOrEmpty()) number.length else 0, converted) }
        }
        val bengali = RichInputMethodManager.getInstance().currentSubtype.locale.language == "bn"
        QuickTexts.datesAndTime(Calendar.getInstance(), bengali).forEach {
            labels.add(it)
            actions.add { latinIme.replaceWithQuickText(0, it) }
        }
    }
    if (prefs.getBoolean(Settings.PREF_QUICK_TEXTS_ENABLED, Defaults.PREF_QUICK_TEXTS_ENABLED)) {
        QuickTexts.fromString(prefs.getString(Settings.PREF_QUICK_TEXTS, Defaults.PREF_QUICK_TEXTS)!!).reversed().forEach {
            labels.add(0, it.shorten())
            actions.add(0) { latinIme.replaceWithQuickText(0, it) }
        }
        labels.add(latinIme.getString(R.string.quick_texts_edit))
        actions.add { latinIme.launchSettings(SettingsDestination.QuickTexts) }
    }

    val dialog = AlertDialog.Builder(getPlatformDialogThemeContext(latinIme))
        .setItems(labels.toTypedArray()) { dialog, i ->
            dialog.dismiss()
            actions[i]()
        }
        .create()
    // don't take the focus, so the text field stays active
    val window = dialog.window
    val layoutParams = window?.attributes
    layoutParams?.token = windowToken
    layoutParams?.type = WindowManager.LayoutParams.TYPE_APPLICATION_ATTACHED_DIALOG
    window?.attributes = layoutParams
    window?.addFlags(WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM)
    return dialog
}

private fun String.shorten() = replace('\n', ' ').let { if (it.length > 60) it.take(60) + "…" else it }
