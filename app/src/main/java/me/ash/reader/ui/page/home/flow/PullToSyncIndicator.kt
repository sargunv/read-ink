package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceIn
import dev.sargunv.ink.CircularProgressIndicator
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LoadingIndicator
import dev.sargunv.ink.Surface
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import me.ash.reader.ui.page.home.reading.PullToLoadState

/**
 * Shows how far the list has been pulled towards a sync, then a static busy glyph while syncing.
 *
 * Nothing moves, scales or fades: the indicator sits still and the ring fills in steps, as each
 * redraw costs an e-ink refresh.
 */
@Composable
fun BoxScope.PullToSyncIndicator(
    pullToLoadState: PullToLoadState,
    modifier: Modifier = Modifier,
    isSyncing: Boolean,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val currentIsSyncing by rememberUpdatedState(isSyncing)

    val isPullingDown by remember(pullToLoadState) {
        derivedStateOf { pullToLoadState.progress > 0f }
    }

    LaunchedEffect(pullToLoadState) {
        snapshotFlow { pullToLoadState.progress }.map { it > 1f }.distinctUntilChanged().collect {
            if (it && !currentIsSyncing) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }
        }
    }

    if (!isSyncing && !isPullingDown) return

    Surface(
        modifier = modifier
            .statusBarsPadding()
            .padding(top = 72.dp)
            .align(Alignment.TopCenter)
            .size(48.dp),
        shape = CircleShape,
        border = BorderStroke(2.dp, InkTheme.colors.outline),
    ) {
        Box(
            modifier = Modifier, contentAlignment = Alignment.Center
        ) {
            if (isSyncing) {
                LoadingIndicator(modifier = Modifier.size(34.dp))
            } else {
                CircularProgressIndicator(
                    progress = { pullToLoadState.progress.fastCoerceIn(0f, 1f) },
                    modifier = Modifier.size(34.dp),
                )
            }
        }
    }
}
