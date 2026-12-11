package me.ash.reader.ui.page.home.reading.tts

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.ToolbarItem
import dev.sargunv.ink.icons.InkIcons
import kotlin.math.roundToInt
import me.ash.reader.R
import me.ash.reader.infrastructure.android.TextToSpeechManager
import me.ash.reader.ui.ext.showToast

/**
 * Read aloud, as an item of the reader's toolbar. Idle it reads "Listen" with the `listen` glyph;
 * while reading it reads "Stop · 40%" with the `stop` glyph, the percentage changing once per
 * paragraph, as Paper draws a running process (4.4). Nothing spins. A long press opens the
 * system's text-to-speech settings.
 */
@Composable
fun RowScope.TtsButton(
    modifier: Modifier = Modifier,
    onClick: (TextToSpeechManager.State) -> Unit,
    state: TextToSpeechManager.State,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val settingsNotFound = stringResource(R.string.read_ink_reader_tts_settings_not_found)
    val reading = state as? TextToSpeechManager.State.Reading
    ToolbarItem(
        modifier = modifier,
        onClick = {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.ContextClick)
            onClick(state)
        },
        onLongClick = {
            try {
                val intent = Intent().apply {
                    action = "com.android.settings.TTS_SETTINGS"
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(intent)
            } catch (e: ActivityNotFoundException) {
                context.showToast(settingsNotFound)
            }
        },
        icon = if (reading != null) InkIcons.Stop else InkIcons.Listen,
        label =
            if (reading != null) {
                stringResource(
                    R.string.read_ink_reader_stop_progress,
                    ((reading.progress.takeIf { it.isFinite() } ?: 0f) * 100)
                        .roundToInt()
                        .coerceIn(0, 100),
                )
            } else {
                stringResource(R.string.read_ink_reader_listen)
            },
    )
}
