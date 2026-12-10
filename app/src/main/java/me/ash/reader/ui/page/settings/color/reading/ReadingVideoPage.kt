package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.SettingsRow
import me.ash.reader.R
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold

/**
 * How the reader sets videos. Upstream never implemented these settings, so the rows are disabled
 * and say so; the Reading view does not link here.
 */
@Composable
fun ReadingVideoPage(
    onBack: () -> Unit,
) {
    RYScaffold(
        title = stringResource(R.string.videos),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = 8.dp)
        ) {
            item {
                SettingsRow(
                    title = stringResource(R.string.rounded_corners),
                    onClick = {},
                    enabled = false,
                    disabledReason = stringResource(R.string.ink_settings_not_available_yet),
                )
                SettingsRow(
                    title = stringResource(R.string.horizontal_padding),
                    onClick = {},
                    enabled = false,
                    disabledReason = stringResource(R.string.ink_settings_not_available_yet),
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
