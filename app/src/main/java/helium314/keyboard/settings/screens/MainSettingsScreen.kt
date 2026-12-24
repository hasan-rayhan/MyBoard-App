// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.AudioAndHapticFeedbackManager
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.SettingsDestination
import helium314.keyboard.settings.SettingsPage
import helium314.keyboard.settings.SettingsWithoutKey
import helium314.keyboard.settings.preferences.Preference
import helium314.keyboard.settings.preferences.PreferenceCategory
import helium314.keyboard.settings.preferences.SettingsCard
import helium314.keyboard.settings.preferences.SettingsDivider

/** Every setting that can be changed is on one of the pages in this file, or on the pages for languages, buttons and voice typing. */
private val lookSettings = listOf(
    Settings.PREF_KEYBOARD_HEIGHT_SCALE_PREFIX, Settings.PREF_FONT_SCALE, Settings.PREF_BOTTOM_PADDING_SCALE_PREFIX,
    Settings.PREF_SHOW_NUMBER_ROW, Settings.PREF_SHOW_HINTS, Settings.PREF_THEME_KEY_BORDERS,
    SettingsWithoutKey.BACKGROUND_IMAGE, SettingsWithoutKey.CUSTOM_FONT,
)
private val suggestionSettings = listOf(
    Settings.PREF_AUTO_CORRECTION, Settings.PREF_BIGRAM_PREDICTIONS, Settings.PREF_SUGGEST_MARKS,
    Settings.PREF_SUGGEST_EMOJIS, Settings.PREF_MY_EMOJIS,
)
private val wordSettings = listOf(
    SettingsWithoutKey.EDIT_PERSONAL_DICTIONARY, Settings.PREF_KEY_USE_PERSONALIZED_DICTS, Settings.PREF_USE_CONTACTS,
    Settings.PREF_BLOCK_POTENTIALLY_OFFENSIVE,
)
private val writingSettings = listOf(
    Settings.PREF_AUTO_CAP, Settings.PREF_KEY_USE_DOUBLE_SPACE_PERIOD, Settings.PREF_ALWAYS_INCOGNITO_MODE,
)
private val quickSettings = listOf(
    Settings.PREF_CLIPBOARD_ON_LETTERS, Settings.PREF_QUICK_TEXTS_ENABLED, Settings.PREF_QUICK_TEXTS, Settings.PREF_QUICK_DATE,
)
private val clipboardSettings = listOf(
    Settings.PREF_ENABLE_CLIPBOARD_HISTORY, Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME, Settings.PREF_SUGGEST_CLIPBOARD_CONTENT,
)
private val touchSettings = listOf(
    Settings.PREF_VIBRATE_ON, Settings.PREF_VIBRATION_DURATION_SETTINGS, Settings.PREF_SOUND_ON, Settings.PREF_KEYPRESS_SOUND_VOLUME,
    Settings.PREF_POPUP_ON,
)
private val gestureSettings = listOf(
    Settings.PREF_KEY_LONGPRESS_TIMEOUT, Settings.PREF_SPACE_HORIZONTAL_SWIPE, Settings.PREF_DELETE_SWIPE,
)

/** Settings that exist for the user, everything else in the code always has its default. Also used for the search. */
val shownSettings: Set<String> = (lookSettings + suggestionSettings + wordSettings + writingSettings + quickSettings
    + clipboardSettings + touchSettings + gestureSettings + listOf(
        Settings.PREF_TOOLBAR_KEYS, Settings.PREF_VOICE_MODE, SettingsWithoutKey.BACKUP_RESTORE,
        SettingsWithoutKey.DEVELOPER, SettingsWithoutKey.LICENSE,
        Settings.PREF_USE_APPS, Settings.PREF_SPELLCHECK_SUGGEST, // in the settings of the spell checker
    )).toSet()

@Composable
fun MainSettingsScreen(onClickBack: () -> Unit) {
    ReloadOnChange()
    val prefs = LocalContext.current.prefs()
    @Composable
    fun Page(@StringRes title: Int, icon: Int, destination: String, description: Int? = null, value: String? = null) = Preference(
        name = stringResource(title),
        description = description?.let { stringResource(it) },
        setValue = value,
        icon = icon,
        onClick = { SettingsDestination.navigateTo(destination) }
    )
    SearchSettingsScreen(onClickBack = onClickBack, title = stringResource(R.string.ime_settings), settings = emptyList()) {
        SettingsPage {
            SettingsCard {
                Page(R.string.page_look, R.drawable.ic_settings_appearance, SettingsDestination.Look, R.string.page_look_summary)
                SettingsDivider()
                Page(R.string.page_languages, R.drawable.ic_settings_languages, SettingsDestination.Languages, R.string.page_languages_summary)
                SettingsDivider()
                Page(R.string.toolbar_keys, R.drawable.ic_drag_indicator, SettingsDestination.Buttons, R.string.toolbar_keys_summary)
                SettingsDivider()
                Page(R.string.page_typing, R.drawable.ic_settings_correction, SettingsDestination.Typing, R.string.page_typing_summary)
                SettingsDivider()
                Page(R.string.page_quick, R.drawable.ic_quick_text, SettingsDestination.Quick, R.string.page_quick_summary)
                SettingsDivider()
                Page(R.string.voice_typing, R.drawable.sym_keyboard_voice_rounded, SettingsDestination.Voice,
                    value = stringResource(voiceModeName(prefs.getString(Settings.PREF_VOICE_MODE, Defaults.PREF_VOICE_MODE)!!)))
                SettingsDivider()
                Page(R.string.page_touch, R.drawable.ic_settings_gesture, SettingsDestination.Touch, R.string.page_touch_summary)
            }
            SettingsCard(Modifier.padding(top = 8.dp)) {
                Page(R.string.backup_restore_title, R.drawable.ic_backup_save, SettingsDestination.Backup)
                SettingsDivider()
                Page(R.string.settings_screen_about, R.drawable.ic_settings_about, SettingsDestination.About)
            }
        }
    }
}

@Composable
fun LookScreen(onClickBack: () -> Unit) {
    SimplePage(R.string.page_look, onClickBack) {
        Row(
            Modifier.fillMaxWidth().padding(start = 28.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.settings_screen_theme),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
            TextButton({ SettingsDestination.navigateTo(SettingsDestination.Themes) }) { Text(stringResource(R.string.settings_all_themes)) }
        }
        ThemeRow()
        Group(R.string.settings_group_size, lookSettings.take(3))
        Group(R.string.page_look_keys, lookSettings.drop(3))
    }
}

@Composable
fun TypingScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    val emojis = prefs.getBoolean(Settings.PREF_SUGGEST_EMOJIS, Defaults.PREF_SUGGEST_EMOJIS)
    SimplePage(R.string.page_typing, onClickBack) {
        Group(R.string.page_typing_suggestions, suggestionSettings.filter { emojis || it != Settings.PREF_MY_EMOJIS })
        Group(R.string.page_typing_words, wordSettings)
        Group(R.string.page_typing_writing, writingSettings)
    }
}

@Composable
fun QuickScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    val texts = prefs.getBoolean(Settings.PREF_QUICK_TEXTS_ENABLED, Defaults.PREF_QUICK_TEXTS_ENABLED)
    val history = prefs.getBoolean(Settings.PREF_ENABLE_CLIPBOARD_HISTORY, Defaults.PREF_ENABLE_CLIPBOARD_HISTORY)
    SimplePage(R.string.page_quick, onClickBack) {
        Group(R.string.page_quick_insert, quickSettings.filter { texts || it != Settings.PREF_QUICK_TEXTS })
        Group(R.string.settings_category_clipboard_history,
            clipboardSettings.filter { history || it != Settings.PREF_CLIPBOARD_HISTORY_RETENTION_TIME })
    }
}

@Composable
fun TouchScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    val vibrator = AudioAndHapticFeedbackManager.getInstance().hasVibrator()
    val vibrate = vibrator && prefs.getBoolean(Settings.PREF_VIBRATE_ON, Defaults.PREF_VIBRATE_ON)
    val sound = prefs.getBoolean(Settings.PREF_SOUND_ON, Defaults.PREF_SOUND_ON)
    SimplePage(R.string.page_touch, onClickBack) {
        Group(R.string.page_touch_keys, touchSettings.filter {
            when (it) {
                Settings.PREF_VIBRATE_ON -> vibrator
                Settings.PREF_VIBRATION_DURATION_SETTINGS -> vibrate
                Settings.PREF_KEYPRESS_SOUND_VOLUME -> sound
                else -> true
            }
        })
        Group(R.string.page_touch_gestures, gestureSettings)
    }
}

@StringRes
fun voiceModeName(mode: String) = when (mode) {
    helium314.keyboard.latin.voice.VoiceInput.MODE_AUTO -> R.string.voice_mode_auto
    helium314.keyboard.latin.voice.VoiceInput.MODE_OFFLINE -> R.string.voice_mode_offline
    helium314.keyboard.latin.voice.VoiceInput.MODE_ONLINE -> R.string.voice_mode_online
    else -> R.string.voice_mode_off
}

@Composable
private fun SimplePage(@StringRes title: Int, onClickBack: () -> Unit, content: @Composable () -> Unit) {
    ReloadOnChange()
    SearchSettingsScreen(onClickBack = onClickBack, title = stringResource(title), settings = emptyList()) {
        SettingsPage { content() }
    }
}

@Composable
private fun Group(@StringRes title: Int, keys: List<String>) {
    PreferenceCategory(stringResource(title))
    SettingsCard {
        keys.forEachIndexed { i, key ->
            if (i > 0) SettingsDivider()
            SettingsActivity.settingsContainer[key]?.Preference()
        }
    }
}

@Composable
private fun ReloadOnChange() {
    val b = (LocalContext.current.getActivity() as? SettingsActivity)?.prefChanged?.collectAsState()
    if ((b?.value ?: 0) < 0)
        Log.v("irrelevant", "stupid way to trigger recomposition on preference change")
}
