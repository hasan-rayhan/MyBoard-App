// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import helium314.keyboard.keyboard.KeyboardTheme
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.ColorType
import helium314.keyboard.latin.common.Colors
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.Log
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.getStringResourceOrName
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.SettingsActivity
import helium314.keyboard.settings.contentTextDirectionStyle

/** All themes as small keyboards. A tap applies the theme, and the text field shows the real keyboard. */
@Composable
fun ThemeScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    UpdateOnPreferenceChange()
    val themes = selectableThemes()
    SearchSettingsScreen(
        onClickBack = onClickBack,
        title = stringResource(R.string.settings_screen_theme),
        settings = emptyList(),
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(140.dp),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(themes) { ThemeCard(it) }
                if (canFollowDevice)
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(stringResource(R.string.settings_theme_auto_summary),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SettingsActivity.settingsContainer[Settings.PREF_THEME_KEY_BORDERS]?.Preference()
                }
            }
            var text by remember { mutableStateOf("") }
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.settings_try_typing)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                textStyle = contentTextDirectionStyle,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }
    }
}

/** One row of themes for the main screen */
@Composable
fun ThemeRow() {
    UpdateOnPreferenceChange()
    val selected = KeyboardTheme.getSelectedTheme(LocalContext.current.prefs())
    // selected theme is visible without scrolling
    val themes = selectableThemes().let { all -> if (all.indexOf(selected) > 2) listOf(selected) + (all - selected) else all }
    val order = remember { themes } // but does not jump around when tapping one
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(order) { ThemeCard(it, Modifier.width(128.dp)) }
    }
}

private val canFollowDevice get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P

@Composable
private fun selectableThemes(): List<String?> {
    val themes = KeyboardTheme.getSelectableThemes(LocalContext.current.prefs())
    return if (canFollowDevice) listOf<String?>(null) + themes else themes
}

@Composable
private fun UpdateOnPreferenceChange() {
    val b = (LocalContext.current.getActivity() as? SettingsActivity)?.prefChanged?.collectAsState()
    if ((b?.value ?: 0) < 0)
        Log.v("irrelevant", "stupid way to trigger recomposition on preference change")
}

/** [theme] null is the automatic one, shown half light and half dark */
@Composable
private fun ThemeCard(theme: String?, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val prefs = ctx.prefs()
    val isSelected = KeyboardTheme.getSelectedTheme(prefs) == theme
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier
            .semantics { selected = isSelected }
            .clip(shape)
            .clickable(role = Role.RadioButton) { KeyboardTheme.selectTheme(prefs, theme) }
    ) {
        val border = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        Row(Modifier.fillMaxWidth().height(84.dp).clip(shape).border(if (isSelected) 3.dp else 1.dp, border, shape)) {
            val parts = if (theme == null) listOf(KeyboardTheme.THEME_LIGHT, KeyboardTheme.THEME_DARK) else listOf(theme)
            parts.forEach { name ->
                val colors = remember(name) { KeyboardTheme.getColorsForPreview(ctx, name) }
                SmallKeyboard(colors, if (theme == null) 3 else 6, Modifier.weight(1f))
            }
        }
        Text(
            text = theme?.getStringResourceOrName("theme_name_", ctx) ?: stringResource(R.string.theme_name_auto),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
        )
    }
}

@Composable
private fun SmallKeyboard(colors: Colors, columns: Int, modifier: Modifier) {
    val key = Color(colors.get(ColorType.KEY_BACKGROUND))
    val functional = Color(colors.get(ColorType.FUNCTIONAL_KEY_BACKGROUND))
    val accent = Color(colors.get(ColorType.ACTION_KEY_BACKGROUND))
    val text = Color(colors.get(ColorType.KEY_TEXT))
    Column(
        modifier.fillMaxHeight().background(Color(colors.get(ColorType.MAIN_BACKGROUND))).padding(9.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        repeat(2) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(columns) { SmallKey(key, text, Modifier.weight(1f)) }
            }
        }
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            SmallKey(functional, null, Modifier.weight(1f))
            SmallKey(key, null, Modifier.weight(columns - 1.5f))
            SmallKey(accent, null, Modifier.weight(1.2f))
        }
    }
}

@Composable
private fun SmallKey(color: Color, dot: Color?, modifier: Modifier) {
    Box(modifier.fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(color), contentAlignment = Alignment.Center) {
        if (dot != null) Box(Modifier.width(5.dp).height(5.dp).clip(RoundedCornerShape(3.dp)).background(dot))
    }
}
