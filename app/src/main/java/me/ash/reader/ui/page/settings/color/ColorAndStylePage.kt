package me.ash.reader.ui.page.settings.color

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.infrastructure.preference.LanguagesPreference
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.LocalLanguages
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.page.settings.languages.LanguagesPage
import java.util.Locale

/**
 * Appearance: the theme (Light, Dark or Follow system, in an anchored menu) and the app's
 * language, which opens [navigateToLanguages], or the languages page in place of this one when the
 * app gives no route for it.
 *
 * E-ink panels show only grays and Paper's interface faces are fixed, so upstream's palettes,
 * custom primary color and basic fonts have no controls here; their preferences stay stored. The
 * feeds, article list and reading page styles open from the settings home, so
 * [navigateToDarkTheme], [navigateToFeedsPageStyle], [navigateToFlowPageStyle] and
 * [navigateToReadingPageStyle] are not used.
 */
@Composable
fun ColorAndStylePage(
    onBack: () -> Unit,
    @Suppress("UNUSED_PARAMETER") navigateToDarkTheme: () -> Unit,
    @Suppress("UNUSED_PARAMETER") navigateToFeedsPageStyle: () -> Unit,
    @Suppress("UNUSED_PARAMETER") navigateToFlowPageStyle: () -> Unit,
    @Suppress("UNUSED_PARAMETER") navigateToReadingPageStyle: () -> Unit,
    navigateToLanguages: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val darkTheme = LocalDarkTheme.current
    val languages = LocalLanguages.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    var languagesInPlace by rememberSaveable { mutableStateOf(false) }

    if (languagesInPlace) {
        BackHandler { languagesInPlace = false }
        LanguagesPage(onBack = { languagesInPlace = false })
        return
    }

    RYScaffold(
        title = stringResource(R.string.ink_settings_appearance),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState),
            state = listState,
        ) {
            item {
                ChoiceMenuRow(
                    title = stringResource(R.string.ink_settings_theme),
                    options = themeOptions().map { (theme, name) ->
                        RadioDialogOption(
                            text = name,
                            selected = theme == darkTheme,
                        ) {
                            theme.put(context, scope)
                        }
                    },
                )
                // Boox's per-app dark mode can't be read without the Onyx SDK, which :ink keeps
                // to itself, so "Match Boox dark mode" waits for :ink to report it.
            }
            item {
                SettingsRow(
                    title = stringResource(R.string.ink_settings_language),
                    onClick = navigateToLanguages ?: { languagesInPlace = true },
                    description = languages.run {
                        if (this == LanguagesPreference.UseDeviceLanguages ||
                            toLocale() != Locale.getDefault()
                        ) {
                            stringResource(R.string.use_device_languages)
                        } else {
                            toDesc()
                        }
                    },
                    end = SettingsRowEnd.Chevron,
                    showHairline = false,
                )
            }
            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

/**
 * The themes in Paper's order (Light, Dark, Follow system) with their names. Dark mode on e-ink is
 * a straight inversion, so upstream's AMOLED option is not offered.
 */
@Composable
internal fun themeOptions(): List<Pair<DarkThemePreference, String>> =
    listOf(
        DarkThemePreference.OFF to stringResource(R.string.ink_settings_theme_light),
        DarkThemePreference.ON to stringResource(R.string.ink_settings_theme_dark),
        DarkThemePreference.UseDeviceTheme to stringResource(R.string.ink_settings_theme_system),
    )
