package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Surface
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.Idle
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PulledDown
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PulledUp
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PullingDown
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PullingUp

/**
 * Shows that a pull will switch articles. On e-ink it does not follow the finger: it appears in a
 * fixed place, outlined while pulling and filled once a release would load the article, so the
 * panel only redraws it when that changes.
 */
@Composable
fun BoxScope.PullToLoadIndicator(
    modifier: Modifier = Modifier,
    state: PullToLoadState,
    canLoadPrevious: Boolean = true,
    canLoadNext: Boolean = true
) {
    val hapticFeedback = LocalHapticFeedback.current
    val status = state.status

    LaunchedEffect(status) {
        when {
            canLoadPrevious && status == PulledDown -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }

            canLoadNext && status == PulledUp -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }

            else -> {}
        }
    }

    val isArmed = status == PulledDown || status == PulledUp

    val imageVector = when (status) {
        PulledDown, PullingDown -> Icons.Rounded.KeyboardArrowUp
        else -> Icons.Rounded.KeyboardArrowDown
    }

    val alignment = when (status) {
        PulledUp, PullingUp -> Alignment.BottomCenter
        else -> Alignment.TopCenter
    }

    val visible = remember(status, canLoadPrevious, canLoadNext) {
        when (status) {
            Idle -> {
                false
            }

            PullingUp, PulledUp -> {
                canLoadNext
            }

            PulledDown, PullingDown -> {
                canLoadPrevious
            }
        }
    }

    if (visible && !state.isSettled) {
        Surface(
            modifier = modifier
                .align(alignment)
                .padding(vertical = 80.dp),
            color = if (isArmed) InkTheme.colors.primary else InkTheme.colors.surface,
            shape = CircleShape,
            border = BorderStroke(1.dp, InkTheme.colors.outline),
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                modifier = Modifier
                    .padding(4.dp)
                    .size(32.dp)
            )
        }
    }

}
