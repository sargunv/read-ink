package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup

/**
 * How the reader sets videos. Upstream never implemented these settings, so the rows are disabled
 * and say so; the Reading view does not link here.
 */
@Composable
fun ReadingVideoPage(
    onBack: () -> Unit,
) {
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.videos),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState)
                .padding(top = 8.dp)
                .paged(pagedState)
        ) {
            item {
                SettingsRow(
                    title = stringResource(R.string.rounded_corners),
                    onClick = {},
                    enabled = false,
                    disabledReason = stringResource(R.string.coming_soon),
                )
                SettingsRow(
                    title = stringResource(R.string.horizontal_padding),
                    onClick = {},
                    enabled = false,
                    disabledReason = stringResource(R.string.coming_soon),
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
