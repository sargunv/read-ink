package me.ash.reader.ui.page.settings.color

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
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
import java.util.Locale

/**
 * Appearance: the theme (Light, Dark or Use device theme, in an anchored menu) and the app's
 * language, which opens [navigateToLanguages].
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
    navigateToLanguages: () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = LocalDarkTheme.current
    val languages = LocalLanguages.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)
    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.appearance),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState)
                .paged(pagedState),
            state = listState,
        ) {
            item {
                ChoiceMenuRow(
                    title = stringResource(R.string.theme),
                    options = themeOptions().map { (theme, name) ->
                        RadioDialogOption(
                            text = name,
                            selected = theme == darkTheme,
                        ) {
                            theme.put(context, scope)
                        }
                    },
                )
                // Boox has no dark mode to follow, system-wide or per app (docs/boox-epd.md#dark-mode):
                // "Use device theme" follows uiMode, and Light / Dark is the real control.
            }
            item {
                SettingsRow(
                    title = stringResource(R.string.languages),
                    onClick = navigateToLanguages,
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
 * The themes in Paper's order (Light, Dark, Use device theme) with their names. Dark mode on
 * e-ink is a straight inversion, so upstream's AMOLED option is not offered.
 */
@Composable
internal fun themeOptions(): List<Pair<DarkThemePreference, String>> =
    listOf(
        DarkThemePreference.OFF to stringResource(R.string.read_ink_settings_theme_light),
        DarkThemePreference.ON to stringResource(R.string.read_ink_settings_theme_dark),
        DarkThemePreference.UseDeviceTheme to stringResource(R.string.use_device_theme),
    )
