// SPDX-License-Identifier: GPL-3.0-only
package helium314.keyboard.settings

import helium314.keyboard.settings.screens.TouchScreen
import helium314.keyboard.settings.screens.QuickScreen
import helium314.keyboard.settings.screens.TypingScreen
import helium314.keyboard.settings.screens.LookScreen
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.FastOutSlowInEasing
import helium314.keyboard.settings.preferences.BackupScreen
import helium314.keyboard.settings.screens.VoiceScreen
import helium314.keyboard.settings.screens.ButtonsScreen
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import helium314.keyboard.latin.common.LocaleUtils.constructLocale
import helium314.keyboard.latin.settings.SettingsSubtype.Companion.toSettingsSubtype
import helium314.keyboard.latin.settings.getTransitionAnimationScale
import helium314.keyboard.settings.screens.AboutScreen
import helium314.keyboard.settings.screens.ColorsScreen
import helium314.keyboard.settings.screens.DebugScreen
import helium314.keyboard.settings.screens.LanguageScreen
import helium314.keyboard.settings.screens.MainSettingsScreen
import helium314.keyboard.settings.screens.MyEmojisScreen
import helium314.keyboard.settings.screens.PersonalDictionariesScreen
import helium314.keyboard.settings.screens.PersonalDictionaryScreen
import helium314.keyboard.settings.screens.QuickTextsScreen
import helium314.keyboard.settings.screens.SubtypeScreen
import helium314.keyboard.settings.screens.ThemeScreen
import helium314.keyboard.settings.screens.gesturedata.GestureDataScreen
import helium314.keyboard.settings.screens.gesturedata.ReviewScreen
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

@Composable
fun SettingsNavHost(
    onClickBack: () -> Unit,
    startDestination: String? = null,
    openScreen: String? = null, // opened on top of the start destination, so going back leads there
) {
    val navController = rememberNavController()
    val dir = if (LocalLayoutDirection.current == LayoutDirection.Ltr) 1 else -1
    val target = SettingsDestination.navTarget.collectAsState()

    // duration does not change when system setting changes, but that's rare enough to not care
    // the new page moves only a little while it appears, which is calmer and needs less drawing than moving whole pages
    val scale = getTransitionAnimationScale(LocalContext.current)
    val slide = tween<IntOffset>((280 * scale).toInt(), easing = FastOutSlowInEasing)
    val appear = tween<Float>((200 * scale).toInt(), delayMillis = (50 * scale).toInt())
    val disappear = tween<Float>((90 * scale).toInt())

    var screenOpened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(openScreen) {
        if (openScreen == null || screenOpened) return@LaunchedEffect
        screenOpened = true
        navController.navigate(openScreen)
    }

    fun goBack() {
        if (!navController.popBackStack()) onClickBack()
    }

    NavHost(
        navController = navController,
        startDestination = startDestination ?: SettingsDestination.Settings,
        enterTransition = { slideInHorizontally(slide) { it / 8 * dir } + fadeIn(appear) },
        exitTransition = { fadeOut(disappear) },
        popEnterTransition = { slideInHorizontally(slide) { -it / 8 * dir } + fadeIn(appear) },
        popExitTransition = { fadeOut(disappear) }
    ) {
        composable(SettingsDestination.Settings) {
            MainSettingsScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Themes) {
            ThemeScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.About) {
            AboutScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.DataGathering) {
            GestureDataScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.DataReview) {
            ReviewScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Debug) {
            DebugScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.PersonalDictionary + "{locale}") {
            val locale = it.arguments?.getString("locale")?.takeIf { loc -> loc.isNotBlank() }?.constructLocale()
            PersonalDictionaryScreen(
                onClickBack = ::goBack,
                locale = locale
            )
        }
        composable(SettingsDestination.PersonalDictionaries) {
            PersonalDictionariesScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.QuickTexts) {
            QuickTextsScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Look) {
            LookScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Typing) {
            TypingScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Quick) {
            QuickScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Touch) {
            TouchScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Buttons) {
            ButtonsScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Voice) {
            VoiceScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Backup) {
            BackupScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.MyEmojis) {
            MyEmojisScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Languages) {
            LanguageScreen(onClickBack = ::goBack)
        }
        composable(SettingsDestination.Colors + "{theme}") {
            ColorsScreen(isNight = false, theme = it.arguments?.getString("theme"), onClickBack = ::goBack)
        }
        composable(SettingsDestination.ColorsNight + "{theme}") {
            ColorsScreen(isNight = true, theme = it.arguments?.getString("theme"), onClickBack = ::goBack)
        }
        composable(SettingsDestination.Subtype + "{subtype}") {
            SubtypeScreen(initialSubtype = it.arguments?.getString("subtype")!!.toSettingsSubtype(), onClickBack = ::goBack)
        }
    }
    if (target.value != SettingsDestination.Settings/* && target.value != navController.currentBackStackEntry?.destination?.route*/)
        navController.navigate(route = target.value)
}

object SettingsDestination {
    const val Settings = "settings"
    const val About = "about"
    const val Themes = "themes"
    const val DataGathering = "data_gathering" // remove when data gathering phase is done (end of 2026 latest)
    const val DataReview = "data_review" // remove when data gathering phase is done (end of 2026 latest)
    const val Debug = "debug"
    const val Colors = "colors/"
    const val ColorsNight = "colors_night/"
    const val PersonalDictionaries = "personal_dictionaries"
    const val PersonalDictionary = "personal_dictionary/"
    const val MyEmojis = "my_emojis"
    const val QuickTexts = "quick_texts"
    const val Look = "look"
    const val Typing = "typing"
    const val Quick = "quick"
    const val Touch = "touch"
    const val Buttons = "buttons"
    const val Voice = "voice"
    const val Backup = "backup"
    const val Languages = "languages"
    const val Subtype = "subtype/"
    val navTarget = MutableStateFlow(Settings)

    private val navScope = CoroutineScope(Dispatchers.Default)
    fun navigateTo(target: String) {
        if (navTarget.value == target) {
            // triggers recompose twice, but that's ok as it's a rare event
            navTarget.value = Settings
            navScope.launch { delay(10); navTarget.value = target }
        } else
            navTarget.value = target
        navScope.launch { delay(50); navTarget.value = Settings }
    }
}
