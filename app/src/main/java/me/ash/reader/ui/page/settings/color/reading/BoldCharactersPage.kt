package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.Specimen
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingBoldCharacters
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.component.webview.RYWebView

/**
 * Bold characters (the WebView renderer bolds the first letters of each word): a live specimen
 * drawn by the renderer itself, then the switch.
 */
@Composable
fun BoldCharactersPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val boldCharacters = LocalReadingBoldCharacters.current

    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.bold_characters),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
            state = listState,
        ) {
            item {
                Specimen {
                    // The specimen already sets the text on the gutter: no reading margin inside.
                    CompositionLocalProvider(LocalReadingTextHorizontalPadding provides 0) {
                        RYWebView(
                            content = stringResource(R.string.bold_characters_preview),
                        )
                    }
                }
            }

            item {
                SettingsRow(
                    title = stringResource(R.string.use_bold_characters),
                    onClick = { (!boldCharacters).put(context, scope) },
                    end = SettingsRowEnd.Switch(boldCharacters.value),
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
