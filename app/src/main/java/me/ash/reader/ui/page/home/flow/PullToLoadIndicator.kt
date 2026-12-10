package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.Icon
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.Surface
import dev.sargunv.ink.legacy.Text
import me.ash.reader.R
import me.ash.reader.domain.data.FilterState
import me.ash.reader.ui.page.home.reading.PullToLoadState
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PulledUp
import me.ash.reader.ui.page.home.reading.PullToLoadState.Status.PullingUp

sealed interface LoadAction {
    class NextFeed(val feedName: String) : LoadAction {
        companion object {
            fun fromFilterState(filterState: FilterState): NextFeed {
                val name = filterState.group?.name ?: filterState.feed?.name.toString()
                return NextFeed(name)
            }
        }
    }

    object MarkAllAsRead : LoadAction
}

@Composable
fun BoxScope.PullToLoadIndicator(
    modifier: Modifier = Modifier,
    state: PullToLoadState,
    loadAction: LoadAction? = null,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val status = state.status

    val canLoadNext = loadAction != null

    LaunchedEffect(status) {
        when {
            canLoadNext && status == PulledUp -> {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            }

            else -> {}
        }
    }

    val alignment = Alignment.BottomCenter

    val visible = remember(status, canLoadNext) {
        when (status) {
            PullingUp, PulledUp -> {
                canLoadNext
            }

            else -> {
                false
            }
        }
    }

    if (visible && !state.isSettled) {
        Box(
            modifier = modifier
                .align(alignment)
                .padding(vertical = 80.dp)
        ) {
            // Appears at once when the pull passes the threshold: no fade or scale on e-ink.
            if (status == PulledUp) {
                when (loadAction) {
                    LoadAction.MarkAllAsRead -> MarkAsReadIndicator()
                    is LoadAction.NextFeed -> NextFeedIndicator(feedName = loadAction.feedName)
                    null -> {}
                }
            }
        }
    }
}

@Composable
private fun MarkAsReadIndicator(modifier: Modifier = Modifier) {
    LoadActionIndicator(
        imageVector = Icons.Rounded.DoneAll,
        text = stringResource(R.string.mark_all_as_read),
        modifier = modifier,
    )
}


@Composable
private fun NextFeedIndicator(feedName: String, modifier: Modifier = Modifier) {
    LoadActionIndicator(
        imageVector = Icons.Rounded.ArrowDownward,
        text = feedName,
        modifier = modifier,
    )
}

@Composable
private fun LoadActionIndicator(
    imageVector: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = InkTheme.shapes.extraLarge,
        border = BorderStroke(2.dp, InkTheme.colors.outline),
    ) {
        Row(
            modifier = Modifier
                .padding(start = 16.dp, end = 20.dp)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = imageVector,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text,
                style = InkTheme.typography.labelLarge,
            )
        }
    }
}

@Preview
@Composable
private fun PreviewMarkAsRead() {
    InkTheme { MarkAsReadIndicator() }
}

@Preview
@Composable
private fun PreviewNextFeed() {
    InkTheme { NextFeedIndicator("AndroidX Releases") }
}
