// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.unit.dp
import androidx.core.content.edit
import helium314.keyboard.keyboard.emoji.EmojiForText
import helium314.keyboard.keyboard.emoji.MyEmojis
import helium314.keyboard.latin.R
import helium314.keyboard.latin.common.isEmoji
import helium314.keyboard.latin.settings.Defaults
import helium314.keyboard.latin.settings.Settings
import helium314.keyboard.latin.utils.prefs
import helium314.keyboard.settings.SearchScreen
import helium314.keyboard.settings.dialogs.ThreeButtonAlertDialog

/** Words of the user with the emojis that are suggested when writing them */
@Composable
fun MyEmojisScreen(onClickBack: () -> Unit) {
    val prefs = LocalContext.current.prefs()
    var words by remember {
        mutableStateOf(MyEmojis.fromString(prefs.getString(Settings.PREF_MY_EMOJIS, Defaults.PREF_MY_EMOJIS)!!))
    }
    var selectedWord: String? by remember { mutableStateOf(null) } // empty for adding a word
    fun save(newWords: Map<String, List<String>>) {
        words = newWords
        prefs.edit { putString(Settings.PREF_MY_EMOJIS, MyEmojis.toString(newWords)) }
    }
    SearchScreen(
        onClickBack = onClickBack,
        title = { Text(stringResource(R.string.my_emojis)) },
        filteredItems = { term -> words.toList().filter { it.first.contains(term.trim(), true) || term.trim() in it.second }.sortedBy { it.first } },
        itemContent = { (word, emojis) ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedWord = word }
                    .padding(vertical = 12.dp, horizontal = 16.dp)
            ) {
                Text(word, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                if (emojis.isEmpty())
                    Text(
                        stringResource(R.string.my_emojis_none),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                else
                    Text(emojis.joinToString(" "), style = MaterialTheme.typography.titleLarge)
            }
        },
        content = if (words.isNotEmpty()) null else ({
            Text(
                stringResource(R.string.my_emojis_empty),
                Modifier.padding(16.dp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        })
    )
    selectedWord?.let { old ->
        EditDialog(
            word = old,
            emojis = words[old].orEmpty(),
            onSave = { word, emojis -> save(MyEmojis.put(words, old, word, emojis)) },
            onDelete = { save(words - old) },
            onDismissRequest = { selectedWord = null }
        )
    }
    ExtendedFloatingActionButton(
        onClick = { selectedWord = "" },
        text = { Text(stringResource(R.string.my_emojis_add)) },
        icon = { Icon(painterResource(R.drawable.ic_plus), null) },
        modifier = Modifier.wrapContentSize(Alignment.BottomEnd).padding(all = 12.dp).then(Modifier.safeDrawingPadding())
    )
}

@Composable
private fun EditDialog(
    word: String,
    emojis: List<String>,
    onSave: (String, List<String>) -> Unit,
    onDelete: () -> Unit,
    onDismissRequest: () -> Unit
) {
    val ctx = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    var wordText by remember { mutableStateOf(word) }
    var emojiText by remember { mutableStateOf(emojis.joinToString(" ")) }
    val newWord = MyEmojis.cleanPhrase(wordText)
    val newEmojis = MyEmojis.findEmojis(emojiText) { isEmoji(it) }
    val onlyOtherText = newEmojis.isEmpty() && emojiText.isNotBlank()
    ThreeButtonAlertDialog(
        onDismissRequest = onDismissRequest,
        onConfirmed = { onSave(newWord, newEmojis) },
        checkOk = { newWord.isNotEmpty() && !onlyOtherText },
        confirmButtonText = stringResource(R.string.save),
        neutralButtonText = if (word.isEmpty()) null else stringResource(R.string.delete),
        onNeutral = {
            onDelete()
            onDismissRequest()
        },
        title = { Text(stringResource(if (word.isEmpty()) R.string.my_emojis_add else R.string.my_emojis)) },
        scrollContent = true,
        content = {
            LaunchedEffect(word) { if (word.isEmpty()) focusRequester.requestFocus() }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = wordText,
                    onValueChange = { wordText = it },
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    singleLine = true,
                    label = { Text(stringResource(R.string.my_emojis_word)) },
                )
                if (newWord.isEmpty() && wordText.isNotBlank())
                    Text(stringResource(R.string.my_emojis_word_invalid), color = MaterialTheme.colorScheme.error)
                val current = if (newWord.isEmpty()) emptyList() else EmojiForText.get(ctx).find(newWord, true)
                if (current.isNotEmpty())
                    Text(stringResource(R.string.my_emojis_current, current.joinToString(" ")))
                TextField(
                    value = emojiText,
                    onValueChange = { emojiText = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(R.string.my_emojis_emojis)) },
                )
                if (onlyOtherText)
                    Text(stringResource(R.string.my_emojis_only), color = MaterialTheme.colorScheme.error)
                else if (newEmojis.isEmpty())
                    Text(stringResource(R.string.my_emojis_none_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    )
}
