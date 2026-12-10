package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.PullToRefreshDefaults
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import me.ash.reader.ui.page.home.reading.PullToLoadState

/**
 * Shows how far the list has been pulled towards a sync, then a static busy glyph while syncing,
 * using ink's fixed pull indicator.
 */
@Composable
fun BoxScope.PullToSyncIndicator(
    pullToLoadState: PullToLoadState,
    modifier: Modifier = Modifier,
    isSyncing: Boolean,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val currentIsSyncing by rememberUpdatedState(isSyncing)

    LaunchedEffect(pullToLoadState) {
        snapshotFlow { pullToLoadState.progress }.map { it > 1f }.distinctUntilChanged().collect {
            if (it && !currentIsSyncing) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }
        }
    }

    PullToRefreshDefaults.Indicator(
        progress = { pullToLoadState.progress },
        isRefreshing = isSyncing,
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 64.dp)
            .align(Alignment.TopCenter),
    )
}
