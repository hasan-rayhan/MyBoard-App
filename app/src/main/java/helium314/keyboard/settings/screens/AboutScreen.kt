// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import helium314.keyboard.settings.preferences.SettingsDivider
import helium314.keyboard.settings.preferences.SettingsCard
import helium314.keyboard.settings.SettingsPage
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.IconOrImage
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import helium314.keyboard.latin.BuildConfig
import helium314.keyboard.latin.R
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.Setting
import helium314.keyboard.settings.SettingsWithoutKey
import helium314.keyboard.settings.preferences.Preference

private const val DEVELOPER_URL = "https://www.facebook.com/NotionStudioBD"

@Composable
fun AboutScreen(
    onClickBack: () -> Unit,
) {
    SearchSettingsScreen(
        onClickBack = onClickBack,
        title = stringResource(R.string.settings_screen_about),
        settings = emptyList(),
    ) {
        SettingsPage {
            Column(
                Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconOrImage(R.mipmap.ic_launcher_round, null, 88)
                Text(stringResource(R.string.english_ime_name), style = MaterialTheme.typography.headlineSmall)
                Text(
                    stringResource(R.string.version_text, BuildConfig.VERSION_NAME),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            SettingsCard {
                Preference(
                    name = stringResource(R.string.about_privacy),
                    description = stringResource(R.string.about_privacy_summary),
                    onClick = null,
                    icon = R.drawable.ic_setup_check
                )
                SettingsDivider()
                SettingsActivity.settingsContainer[SettingsWithoutKey.DEVELOPER]?.Preference()
                SettingsDivider()
                SettingsActivity.settingsContainer[SettingsWithoutKey.LICENSE]?.Preference()
            }
        }
    }
}

fun createAboutSettings(context: Context) = listOf(
    Setting(context, SettingsWithoutKey.APP, R.string.english_ime_name) {
        Preference(
            name = it.title,
            description = stringResource(R.string.version_text, BuildConfig.VERSION_NAME),
            onClick = null,
            icon = R.mipmap.ic_launcher_round
        )
    },
    Setting(context, SettingsWithoutKey.DEVELOPER, R.string.about_developer, R.string.about_developer_link) {
        val ctx = LocalContext.current
        Preference(
            name = it.title,
            description = it.description,
            onClick = {
                // opened by the browser or Facebook app, the keyboard itself has no internet access
                val intent = Intent(Intent.ACTION_VIEW, DEVELOPER_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { ctx.startActivity(intent) }
            },
            icon = R.drawable.ic_settings_about_community
        )
    },
    Setting(context, SettingsWithoutKey.LICENSE, R.string.license, R.string.gnu_gpl) {
        Preference(
            name = it.title,
            description = it.description,
            onClick = null,
            icon = R.drawable.ic_settings_about_license
        )
    },
)
