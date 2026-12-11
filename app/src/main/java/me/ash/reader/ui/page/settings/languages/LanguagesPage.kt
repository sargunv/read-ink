package me.ash.reader.ui.page.settings.languages

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LanguagesPreference
import me.ash.reader.infrastructure.preference.LocalLanguages
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.openURL
import java.util.Locale

/**
 * The app's language: a row that opens the translation project, then the languages as a list of
 * options with a check on the current one and no hairlines between them.
 */
@Composable
fun LanguagesPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentLocale = Locale.getDefault()

    val languages = LocalLanguages.current.run {
        if (toLocale() == currentLocale) this
        else LanguagesPreference.default
    }

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.languages),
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
                SettingsRow(
                    title = stringResource(R.string.help_translate),
                    onClick = {
                        context.openURL(
                            resources.getString(R.string.translatable_url),
                            OpenLinkPreference.AutoPreferCustomTabs
                        )
                    },
                    description = stringResource(R.string.read_ink_settings_help_translate_desc),
                    end = SettingsRowEnd.Chevron,
                )
            }
            items(LanguagesPreference.values, key = { it.value }) {
                SettingsRow(
                    title = it.toDesc(),
                    onClick = { it.put(context, scope) },
                    end = SettingsRowEnd.Check(it == languages),
                    titleStyle = InkTheme.type.item,
                    showHairline = false,
                )
            }
            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
