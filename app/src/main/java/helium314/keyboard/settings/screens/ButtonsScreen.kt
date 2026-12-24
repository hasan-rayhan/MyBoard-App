// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import helium314.keyboard.keyboard.KeyboardSwitcher
import helium314.keyboard.keyboard.internal.KeyboardIconsSet
import helium314.keyboard.keyboard.internal.keyboard_parser.BottomRow
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.ToolbarButtons
import helium314.keyboard.latin.utils.ToolbarKey
import helium314.keyboard.latin.utils.getStringResourceOrName
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.latin.voice.VoiceInput
import helium314.keyboard.settings.GetIconOrEmpty
import helium314.keyboard.settings.SearchSettingsScreen
import helium314.keyboard.settings.preferences.PreferenceCategory
import sh.calvin.reorderable.ReorderableCollectionItemScope
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private const val TOP = "top_"
private const val BOTTOM = "bottom_"

/** The buttons above the keys and the keys next to space, moved by dragging. Changes are used immediately. */
@Composable
fun ButtonsScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    fun hidden(): Set<ToolbarKey> = buildSet {
        add(ToolbarKey.BACKGROUND_GATHERING)
        add(ToolbarKey.CLOSE_HISTORY)
        if (prefs.getString(Settings.PREF_VOICE_MODE, Defaults.PREF_VOICE_MODE) == VoiceInput.MODE_OFF) add(ToolbarKey.VOICE)
        if (!prefs.getBoolean(Settings.PREF_QUICK_TEXTS_ENABLED, Defaults.PREF_QUICK_TEXTS_ENABLED)
            && !prefs.getBoolean(Settings.PREF_QUICK_DATE, Defaults.PREF_QUICK_DATE)) add(ToolbarKey.QUICK_TEXT)
    }
    fun readBottom() = BottomRow.parse(prefs.getString(Settings.PREF_BOTTOM_ROW_ORDER, Defaults.PREF_BOTTOM_ROW_ORDER)!!)
    var toolbar by remember { mutableStateOf(ToolbarButtons.read(prefs)) }
    var bottom by remember { mutableStateOf(readBottom()) }
    val hidden = remember { hidden() }
    val shown = toolbar.enabled.filterNot { it in hidden }
    val available = toolbar.disabled.filterNot { it in hidden }

    fun saveToolbar(new: ToolbarButtons) {
        toolbar = new
        new.write(prefs)
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    }
    fun saveBottom(new: List<String>) {
        bottom = new
        prefs.edit { putString(Settings.PREF_BOTTOM_ROW_ORDER, new.joinToString(";")) }
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    }

    SearchSettingsScreen(onClickBack = onClickBack, title = stringResource(R.string.toolbar_keys), settings = emptyList()) {
        val listState = rememberLazyListState()
        val reorderState = rememberReorderableLazyListState(listState) { from, to ->
            val fromKey = from.key as? String ?: return@rememberReorderableLazyListState
            val toKey = to.key as? String ?: return@rememberReorderableLazyListState
            if (fromKey.startsWith(TOP) && toKey.startsWith(TOP))
                saveToolbar(toolbar.move(ToolbarKey.valueOf(fromKey.removePrefix(TOP)), ToolbarKey.valueOf(toKey.removePrefix(TOP))))
            else if (fromKey.startsWith(BOTTOM) && toKey.startsWith(BOTTOM))
                saveBottom(bottom.toMutableList().apply { add(bottom.indexOf(toKey.removePrefix(BOTTOM)), removeAt(bottom.indexOf(fromKey.removePrefix(BOTTOM)))) })
        }
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)) { innerPadding ->
            LazyColumn(
                Modifier.fillMaxSize().padding(innerPadding),
                state = listState,
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                item(key = "title_top") {
                    PreferenceCategory(stringResource(R.string.buttons_top))
                    Hint(stringResource(R.string.buttons_top_hint))
                }
                items(shown, key = { TOP + it.name }) { key ->
                    ReorderableItem(reorderState, key = TOP + key.name) { dragging ->
                        ButtonRow(key.name, buttonName(key.name), dragging) {
                            IconButton(onClick = { saveToolbar(toolbar.disable(key)) }) {
                                Icon(painterResource(R.drawable.ic_close), stringResource(R.string.buttons_remove, buttonName(key.name)))
                            }
                        }
                    }
                }
                item(key = "title_bottom") {
                    PreferenceCategory(stringResource(R.string.buttons_bottom))
                    Hint(stringResource(R.string.buttons_bottom_hint))
                }
                items(bottom, key = { BOTTOM + it }) { key ->
                    ReorderableItem(reorderState, key = BOTTOM + key) { dragging ->
                        val name = when (key) {
                            BottomRow.COMMA -> stringResource(R.string.buttons_comma)
                            BottomRow.PERIOD -> stringResource(R.string.buttons_period)
                            BottomRow.SPACE -> stringResource(R.string.buttons_space)
                            BottomRow.LANGUAGE -> stringResource(R.string.show_language_switch_key)
                            else -> stringResource(R.string.show_emoji_key)
                        }
                        val icon = when (key) {
                            BottomRow.LANGUAGE -> KeyboardIconsSet.NAME_LANGUAGE_SWITCH_KEY
                            BottomRow.SPACE -> KeyboardIconsSet.NAME_SPACE_KEY
                            BottomRow.EMOJI -> ToolbarKey.EMOJI.name
                            else -> null
                        }
                        ButtonRow(icon, name, dragging, when (key) { BottomRow.COMMA -> ","; BottomRow.PERIOD -> "।"; else -> null }) {
                            if (key == BottomRow.EMOJI)
                                KeySwitch(Settings.PREF_SHOW_EMOJI_KEY, Defaults.PREF_SHOW_EMOJI_KEY)
                            else if (key == BottomRow.LANGUAGE)
                                KeySwitch(Settings.PREF_SHOW_LANGUAGE_SWITCH_KEY, Defaults.PREF_SHOW_LANGUAGE_SWITCH_KEY)
                        }
                    }
                }
                item(key = "title_more") {
                    PreferenceCategory(stringResource(R.string.buttons_more))
                    Hint(stringResource(R.string.buttons_more_hint))
                }
                items(available, key = { "more_" + it.name }) { key ->
                    Surface(
                        Modifier.fillMaxWidth().padding(horizontal = 12.dp).animateItem(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            Modifier.clickable { saveToolbar(toolbar.enable(key)) }.heightIn(min = 52.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KeyboardIconsSet.instance.GetIconOrEmpty(key.name)
                            Text(buttonName(key.name), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                            Icon(painterResource(R.drawable.ic_plus), null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                item(key = "reset") {
                    TextButton(
                        onClick = {
                            prefs.edit { remove(Settings.PREF_TOOLBAR_KEYS); remove(Settings.PREF_BOTTOM_ROW_ORDER) }
                            toolbar = ToolbarButtons.read(prefs)
                            bottom = readBottom()
                            KeyboardSwitcher.getInstance().setThemeNeedsReload()
                        },
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    ) { Text(stringResource(R.string.buttons_reset)) }
                }
            }
        }
    }
}

@Composable
private fun buttonName(name: String) = name.lowercase().getStringResourceOrName("", LocalContext.current)

@Composable
private fun Hint(text: String) = Text(
    text,
    Modifier.padding(start = 28.dp, end = 16.dp, bottom = 6.dp),
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    style = MaterialTheme.typography.bodyMedium
)

@Composable
private fun ReorderableCollectionItemScope.ButtonRow(
    icon: String?,
    name: String,
    dragging: Boolean,
    label: String? = null,
    end: @Composable () -> Unit
) {
    val elevation by animateDpAsState(if (dragging) 6.dp else 0.dp)
    Surface(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = elevation
    ) {
        Row(
            // the handle can be dragged immediately, the rest of the row after a long press
            Modifier.longPressDraggableHandle().heightIn(min = 52.dp).padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_drag_indicator),
                stringResource(R.string.buttons_drag),
                Modifier.draggableHandle(),
                tint = MaterialTheme.colorScheme.primary
            )
            if (label == null) KeyboardIconsSet.instance.GetIconOrEmpty(icon)
            else Text(label, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            end()
        }
    }
}

@Composable
private fun KeySwitch(pref: String, default: Boolean) {
    val prefs = LocalContext.current.prefs()
    var checked by remember { mutableStateOf(prefs.getBoolean(pref, default)) }
    Switch(checked, onCheckedChange = {
        checked = it
        prefs.edit { putBoolean(pref, it) }
        KeyboardSwitcher.getInstance().setThemeNeedsReload()
    })
}
