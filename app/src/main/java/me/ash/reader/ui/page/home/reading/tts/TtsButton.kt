package me.ash.reader.ui.page.home.reading.tts

import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.ToolbarItem
import dev.sargunv.ink.icons.InkIcons
import kotlin.math.roundToInt
import me.ash.reader.R
import me.ash.reader.infrastructure.android.TextToSpeechManager

/**
 * Read aloud, as an item of the reader's toolbar. Idle it reads "Listen" with the `listen` glyph;
 * while reading it reads "Stop · 40%" with the `stop` glyph, the percentage changing once per
 * paragraph, as Paper draws a running process (4.4). Nothing spins.
 */
@Composable
fun RowScope.TtsButton(
    modifier: Modifier = Modifier,
    onClick: (TextToSpeechManager.State) -> Unit,
    state: TextToSpeechManager.State,
) {
    val hapticFeedback = LocalHapticFeedback.current
    val reading = state as? TextToSpeechManager.State.Reading
    ToolbarItem(
        modifier = modifier,
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick(state)
        },
        icon = if (reading != null) InkIcons.Stop else InkIcons.Listen,
        label =
            if (reading != null) {
                stringResource(
                    R.string.ink_reader_stop_progress,
                    ((reading.progress.takeIf { it.isFinite() } ?: 0f) * 100)
                        .roundToInt()
                        .coerceIn(0, 100),
                )
            } else {
                stringResource(R.string.ink_reader_listen)
            },
    )
}
