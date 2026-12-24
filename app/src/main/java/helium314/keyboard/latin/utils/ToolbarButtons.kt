// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.latin.utils

import android.content.SharedPreferences
import androidx.core.content.edit
import helium314.keyboard.latin.common.Constants.Separators
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings

/** Buttons above the keys in the order chosen by the user, and those that are not used */
data class ToolbarButtons(val enabled: List<ToolbarKey>, val disabled: List<ToolbarKey>) {

    /** moves [key] to the place of [target], both need to be enabled */
    fun move(key: ToolbarKey, target: ToolbarKey): ToolbarButtons {
        if (key !in enabled || target !in enabled) return this
        val index = enabled.indexOf(target)
        return copy(enabled = (enabled - key).toMutableList().apply { add(index, key) })
    }

    fun enable(key: ToolbarKey, first: Boolean = false) = when {
        key in enabled -> this
        first -> ToolbarButtons(listOf(key) + enabled, disabled - key)
        else -> ToolbarButtons(enabled + key, disabled - key)
    }

    fun disable(key: ToolbarKey) = if (key in enabled) ToolbarButtons(enabled - key, listOf(key) + disabled) else this

    override fun toString() = (enabled.map { it.name + Separators.KV + true } + disabled.map { it.name + Separators.KV + false })
        .joinToString(Separators.ENTRY)

    fun write(prefs: SharedPreferences) = prefs.edit { putString(Settings.PREF_TOOLBAR_KEYS, this@ToolbarButtons.toString()) }

    companion object {
        /** every key exactly once, unknown names are ignored */
        fun fromString(text: String): ToolbarButtons {
            val keys = text.split(Separators.ENTRY).mapNotNull { entry ->
                val key = ToolbarKey.entries.firstOrNull { it.name == entry.substringBefore(Separators.KV) }
                key?.let { it to entry.endsWith("true") }
            }.distinctBy { it.first }
            val enabled = keys.filter { it.second }.map { it.first }
            return ToolbarButtons(enabled, keys.map { it.first }.filterNot { it in enabled } + ToolbarKey.entries.filter { key -> keys.none { it.first == key } })
        }

        fun read(prefs: SharedPreferences) = fromString(prefs.getString(Settings.PREF_TOOLBAR_KEYS, Defaults.PREF_TOOLBAR_KEYS)!!)
    }
}
