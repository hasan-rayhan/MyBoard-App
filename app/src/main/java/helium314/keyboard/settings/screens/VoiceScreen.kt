// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import helium314.keyboard.settings.dialogs.ConfirmationDialog
import helium314.keyboard.latin.voice.VoicePack
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.collectAsState
import androidx.compose.material3.TextButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Button
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import android.Manifest
import android.content.Intent
import android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ToolbarButtons
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.voice.VoiceInput
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.SettingsPage
import helium314.keyboard.settings.preferences.Preference
import helium314.keyboard.settings.preferences.PreferenceCategory
import helium314.keyboard.settings.preferences.SettingsCard
import helium314.keyboard.settings.preferences.SettingsDivider

/** Offline, online or automatic voice typing, and what is still missing for it to work */
@Composable
fun VoiceScreen(onClickBack: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    var mode by remember { mutableStateOf(prefs.getString(Settings.PREF_VOICE_MODE, Defaults.PREF_VOICE_MODE)!!) }
    var checks by remember { mutableIntStateOf(0) } // things may have changed when the user returns from another app
    LifecycleResumeEffect(Unit) {
        checks++
        onPauseOrDispose { }
    }
    val microphone = remember(checks) { VoiceInput.hasMicrophonePermission(ctx) }
    remember(checks) { VoicePack.updateState(ctx) }
    val pack by VoicePack.state.collectAsState()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        checks++
        if (!granted) // Android does not ask any more after it was denied twice
            runCatching { ctx.startActivity(Intent(ACTION_APPLICATION_DETAILS_SETTINGS, "package:${ctx.packageName}".toUri())) }
    }

    fun choose(new: String) {
        mode = new
        prefs.edit { putString(Settings.PREF_VOICE_MODE, new) }
        if (new != VoiceInput.MODE_OFF)
            ToolbarButtons.read(prefs).enable(ToolbarKey.VOICE, first = true).write(prefs)
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    }

    @Composable
    fun Choice(value: String, title: Int, summary: Int) = Preference(
        name = stringResource(title),
        description = stringResource(summary),
        onClick = { choose(value) }
    ) { RadioButton(selected = mode == value, onClick = { choose(value) }) }

    if (confirmDelete)
        ConfirmationDialog(
            onDismissRequest = { confirmDelete = false },
            onConfirmed = { VoicePack.delete(ctx) },
            confirmButtonText = stringResource(R.string.voice_pack_delete),
            content = { Text(stringResource(R.string.voice_pack_delete_question)) }
        )
    SearchSettingsScreen(onClickBack = onClickBack, title = stringResource(R.string.voice_typing), settings = emptyList()) {
        SettingsPage {
            SettingsCard {
                Choice(VoiceInput.MODE_OFF, R.string.voice_mode_off, R.string.voice_mode_off_summary)
                SettingsDivider()
                Choice(VoiceInput.MODE_AUTO, R.string.voice_mode_auto, R.string.voice_mode_auto_summary)
                SettingsDivider()
                Choice(VoiceInput.MODE_OFFLINE, R.string.voice_mode_offline, R.string.voice_mode_offline_summary)
                SettingsDivider()
                Choice(VoiceInput.MODE_ONLINE, R.string.voice_mode_online, R.string.voice_mode_online_summary)
            }
            if (mode == VoiceInput.MODE_OFF) return@SettingsPage
            val done = stringResource(R.string.voice_step_done)
            PreferenceCategory(stringResource(R.string.voice_steps))
            SettingsCard {
                if (mode != VoiceInput.MODE_ONLINE) {
                    PackPreference(pack, onDownload = { VoicePack.download(ctx) }, onDelete = { confirmDelete = true })
                    SettingsDivider()
                }
                Preference(
                    name = stringResource(R.string.voice_step_microphone),
                    setValue = if (microphone) done else null,
                    description = if (microphone) null else stringResource(R.string.voice_step_microphone_summary),
                    onClick = if (microphone) null else ({ permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) })
                )
            }
            Text(
                stringResource(R.string.voice_how),
                Modifier.padding(horizontal = 28.dp, vertical = 12.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

/** downloads the files for offline voice typing, shows the progress, and can delete them */
@Composable
private fun PackPreference(state: VoicePack.State, onDownload: () -> Unit, onDelete: () -> Unit) {
    val name = stringResource(R.string.voice_pack)
    val size = stringResource(R.string.voice_pack_size, VoicePack.sizeInMb)
    if (!VoicePack.isSupported) {
        Preference(name, null, description = stringResource(R.string.voice_pack_unsupported))
        return
    }
    when (state) {
        VoicePack.State.Ready -> Preference(name, null, setValue = stringResource(R.string.voice_step_done)) {
            TextButton(onDelete) { Text(stringResource(R.string.voice_pack_delete)) }
        }
        is VoicePack.State.Loading -> Column {
            Preference(name, null, setValue = stringResource(R.string.voice_pack_loading, state.percent)) {
                TextButton({ VoicePack.cancel() }) { Text(stringResource(R.string.voice_pack_stop)) }
            }
            LinearProgressIndicator({ state.percent / 100f }, Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp))
        }
        VoicePack.State.Installing -> Preference(name, null, setValue = stringResource(R.string.voice_pack_installing))
        else -> Preference(
            name = name,
            description = when ((state as? VoicePack.State.Failed)?.reason) {
                VoicePack.Reason.NETWORK -> stringResource(R.string.voice_pack_error_network)
                VoicePack.Reason.SPACE -> stringResource(R.string.voice_pack_error_space)
                VoicePack.Reason.BROKEN -> stringResource(R.string.voice_pack_error_broken)
                null -> size
            },
            onClick = onDownload
        ) { Button(onDownload) { Text(stringResource(R.string.voice_pack_download)) } }
    }
}
