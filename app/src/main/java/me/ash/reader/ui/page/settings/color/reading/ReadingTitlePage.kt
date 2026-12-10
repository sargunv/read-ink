package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingSubheadBold
import me.ash.reader.infrastructure.preference.LocalReadingSubheadUpperCase
import me.ash.reader.infrastructure.preference.LocalReadingTitleAlign
import me.ash.reader.infrastructure.preference.LocalReadingTitleBold
import me.ash.reader.infrastructure.preference.LocalReadingTitleUpperCase
import me.ash.reader.infrastructure.preference.ReadingThemePreference
import me.ash.reader.infrastructure.preference.ReadingTitleAlignPreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption

/**
 * How the reader sets an article's title and its subheads: weight, case and the title's alignment
 * (a menu). Upstream's subhead alignment was never available, so it has no control here.
 */
@Composable
fun ReadingTitlePage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val titleBold = LocalReadingTitleBold.current
    val subtitleBold = LocalReadingSubheadBold.current
    val titleAlign = LocalReadingTitleAlign.current
    val titleUpperCase = LocalReadingTitleUpperCase.current
    val subheadUpperCase = LocalReadingSubheadUpperCase.current

    RYScaffold(
        title = stringResource(R.string.title),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item {
                SectionHeading(
                    text = stringResource(R.string.title),
                    contentPadding = SectionHeadingDefaults.FirstContentPadding,
                )
                SettingsRow(
                    title = stringResource(R.string.bold),
                    onClick = {
                        (!titleBold).put(context, scope)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    end = SettingsRowEnd.Switch(titleBold.value),
                )
                SettingsRow(
                    title = stringResource(R.string.upper_case),
                    onClick = {
                        (!titleUpperCase).put(context, scope)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    end = SettingsRowEnd.Switch(titleUpperCase.value),
                )
                ChoiceMenuRow(
                    title = stringResource(R.string.alignment),
                    options = ReadingTitleAlignPreference.values.map {
                        RadioDialogOption(
                            text = it.toDesc(context),
                            selected = it == titleAlign,
                        ) {
                            it.put(context, scope)
                            ReadingThemePreference.Custom.put(context, scope)
                        }
                    },
                    showHairline = false,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.subhead))
                SettingsRow(
                    title = stringResource(R.string.bold),
                    onClick = {
                        (!subtitleBold).put(context, scope)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    end = SettingsRowEnd.Switch(subtitleBold.value),
                )
                SettingsRow(
                    title = stringResource(R.string.upper_case),
                    onClick = {
                        (!subheadUpperCase).put(context, scope)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    end = SettingsRowEnd.Switch(subheadUpperCase.value),
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
