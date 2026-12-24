// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import helium314.keyboard.latin.R
import helium314.keyboard.latin.utils.Theme
import helium314.keyboard.latin.utils.UncachedInputMethodManagerUtils
import helium314.keyboard.latin.utils.getActivity
import helium314.keyboard.latin.utils.previewDark
import kotlinx.coroutines.delay

private const val ENABLE = 0
private const val SELECT = 1
private const val DONE = 2
private const val REQUEST_ENABLE = 71

/**
 * One page with two steps and one button. It notices by itself when a step is done: the system settings are closed after the
 * keyboard was enabled, and the list of keyboards opens for the second step.
 */
@Composable
fun WelcomeWizard(
    close: () -> Unit,
    finish: () -> Unit
) {
    val ctx = LocalContext.current
    val imm = remember { ctx.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager }
    fun currentStep(): Int = when {
        !UncachedInputMethodManagerUtils.isThisImeEnabled(ctx, imm) -> ENABLE
        !UncachedInputMethodManagerUtils.isThisImeCurrent(ctx, imm) -> SELECT
        else -> DONE
    }
    var step by rememberSaveable { mutableIntStateOf(currentStep()) }
    var openPicker by rememberSaveable { mutableStateOf(false) }
    val focused = LocalWindowInfo.current.isWindowFocused

    LaunchedEffect(Unit) {
        while (true) {
            val new = currentStep()
            if (step == ENABLE && new == SELECT) {
                ctx.getActivity()?.finishActivity(REQUEST_ENABLE) // back from the system settings
                openPicker = true
            }
            step = new
            delay(300)
        }
    }
    LaunchedEffect(openPicker, focused) {
        if (!openPicker || !focused) return@LaunchedEffect
        delay(500) // so it's visible that the first step is done
        openPicker = false
        if (step == SELECT) imm.showInputMethodPicker()
    }
    WelcomePage(
        step,
        onAction = {
            when (step) {
                ENABLE -> openInputMethodSettings(ctx)
                SELECT -> imm.showInputMethodPicker()
                else -> finish()
            }
        },
        onSettings = close
    )
}

private fun openInputMethodSettings(ctx: Context) {
    val intent = Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addCategory(Intent.CATEGORY_DEFAULT)
    val activity: Activity? = ctx.getActivity()
    @Suppress("DEPRECATION") // the new way can't close the opened settings
    runCatching { activity?.startActivityForResult(intent, REQUEST_ENABLE) ?: ctx.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
private fun WelcomePage(step: Int, onAction: () -> Unit, onSettings: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.union(WindowInsets.ime)).padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                Modifier.weight(1f).widthIn(max = 480.dp).fillMaxWidth().verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(Modifier.height(24.dp))
                IconOrImage(R.mipmap.ic_launcher_round, null, 88)
                Spacer(Modifier.height(20.dp))
                AnimatedContent(
                    targetState = step == DONE,
                    transitionSpec = { (fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 6 }) togetherWith fadeOut(tween(150)) },
                    label = "welcome"
                ) { done ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            stringResource(if (done) R.string.welcome_done else R.string.welcome_title),
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            stringResource(if (done) R.string.welcome_done_summary else R.string.welcome_summary),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(28.dp))
                        if (done) TryField()
                        else Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            StepRow(1, stringResource(R.string.welcome_step_enable), active = step == ENABLE, done = step > ENABLE)
                            StepRow(2, stringResource(R.string.welcome_step_select), active = step == SELECT, done = false)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
            Button(onAction, Modifier.widthIn(max = 480.dp).fillMaxWidth().heightIn(min = 56.dp), shape = RoundedCornerShape(18.dp)) {
                Text(
                    stringResource(when (step) {
                        ENABLE -> R.string.welcome_button_enable
                        SELECT -> R.string.welcome_button_select
                        else -> R.string.welcome_button_done
                    }),
                    style = MaterialTheme.typography.titleMedium
                )
            }
            TextButton(onSettings, Modifier.padding(vertical = 8.dp), enabled = step != ENABLE) {
                // keeps its place, so the button above does not move
                Text(if (step == ENABLE) "" else stringResource(R.string.welcome_settings))
            }
        }
    }
}

@Composable
private fun TryField() {
    var text by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(
        value = text,
        onValueChange = { text = it },
        placeholder = { Text(stringResource(R.string.settings_try_typing)) },
        shape = RoundedCornerShape(18.dp),
        textStyle = contentTextDirectionStyle,
        maxLines = 3,
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun StepRow(number: Int, text: String, active: Boolean, done: Boolean) {
    val colors = MaterialTheme.colorScheme
    val background by animateColorAsState(if (active) colors.surface else colors.surface.copy(alpha = 0.4f), tween(300))
    val circle by animateColorAsState(if (active || done) colors.primary else colors.outlineVariant, tween(300))
    val textColor by animateColorAsState(if (active) colors.onSurface else colors.onSurfaceVariant, tween(300))
    Row(
        Modifier.fillMaxWidth().background(background, RoundedCornerShape(18.dp)).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(Modifier.size(32.dp).background(circle, CircleShape), contentAlignment = Alignment.Center) {
            if (done) Icon(painterResource(R.drawable.ic_setup_check), stringResource(R.string.voice_step_done), Modifier.size(20.dp), tint = colors.onPrimary)
            else Text(stringResource(if (number == 1) R.string.welcome_number_1 else R.string.welcome_number_2),
                color = if (active) colors.onPrimary else colors.onSurfaceVariant, style = MaterialTheme.typography.titleSmall)
        }
        Text(text, Modifier.weight(1f), color = textColor, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium))
    }
}

@Preview
@Composable
private fun Preview() {
    Theme(previewDark) { WelcomePage(ENABLE, {}, {}) }
}
