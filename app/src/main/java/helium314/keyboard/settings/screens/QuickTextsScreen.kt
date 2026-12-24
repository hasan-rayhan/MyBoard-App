// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import helium314.keyboard.latin.R
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.QuickTexts
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SearchScreen
import helium314.keyboard.settings.dialogs.ThreeButtonAlertDialog

/** Sentences of the user that can be inserted with the quick text button */
@Composable
fun QuickTextsScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    var texts by remember {
        mutableStateOf(QuickTexts.fromString(prefs.getString(Settings.PREF_QUICK_TEXTS, Defaults.PREF_QUICK_TEXTS)!!))
    }
    var selected: Int? by remember { mutableStateOf(null) } // -1 for a new text
    fun save(newTexts: List<String>) {
        texts = newTexts
        prefs.edit { putString(Settings.PREF_QUICK_TEXTS, QuickTexts.toString(newTexts)) }
    }
    SearchScreen(
        onClickBack = onClickBack,
        title = { Text(stringResource(R.string.my_quick_texts)) },
        filteredItems = { term -> texts.filter { it.contains(term.trim(), true) } },
        itemContent = { text ->
            Text(
                text,
                Modifier.fillMaxWidth().clickable { selected = texts.indexOf(text) }.padding(vertical = 14.dp, horizontal = 16.dp),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyLarge
            )
        },
        content = if (texts.isNotEmpty()) null else ({
            Text(
                stringResource(R.string.quick_texts_empty),
                Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        })
    )
    selected?.let { index ->
        val focusRequester = remember { FocusRequester() }
        var text by remember { mutableStateOf(texts.getOrNull(index).orEmpty()) }
        ThreeButtonAlertDialog(
            onDismissRequest = { selected = null },
            onConfirmed = { save(QuickTexts.put(texts, index, text)) },
            checkOk = { text.isNotBlank() },
            confirmButtonText = stringResource(R.string.save),
            neutralButtonText = if (index < 0) null else stringResource(R.string.delete),
            onNeutral = {
                save(QuickTexts.put(texts, index, ""))
                selected = null
            },
            title = { Text(stringResource(if (index < 0) R.string.quick_texts_add else R.string.my_quick_texts)) },
            content = {
                LaunchedEffect(index) { if (index < 0) focusRequester.requestFocus() }
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    maxLines = 6,
                    label = { Text(stringResource(R.string.quick_texts_text)) },
                )
            }
        )
    }
    ExtendedFloatingActionButton(
        onClick = { selected = -1 },
        text = { Text(stringResource(R.string.quick_texts_add)) },
        icon = { Icon(painterResource(R.drawable.ic_plus), null) },
        modifier = Modifier.wrapContentSize(Alignment.BottomEnd).padding(all = 12.dp).then(Modifier.safeDrawingPadding())
    )
}
