package dev.sargunv.ink.internal

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Whether this source is pressed, held for at least [InkIndication.MinPressMillis] after the press
 * starts, so a quick tap still shows its inverted state on a slow panel. For components that draw
 * their own pressed state (with `invertedBlock` and `InvertedScope`) instead of the theme's
 * indication.
 */
@Composable
internal fun InteractionSource.collectIsHeldPressedAsState(): State<Boolean> {
  val pressed = remember(this) { mutableStateOf(false) }
  LaunchedEffect(this) { trackHeldPress(pressed) }
  return pressed
}

private suspend fun InteractionSource.trackHeldPress(pressed: MutableState<Boolean>) {
  coroutineScope {
    val presses = mutableSetOf<PressInteraction.Press>()
    var pressedAtNanos = 0L
    var releaseJob: Job? = null
    interactions.collect { interaction ->
      when (interaction) {
        is PressInteraction.Press -> presses += interaction
        is PressInteraction.Release -> presses -= interaction.press
        is PressInteraction.Cancel -> presses -= interaction.press
        else -> return@collect
      }
      releaseJob?.cancel()
      if (presses.isNotEmpty()) {
        if (!pressed.value) pressedAtNanos = System.nanoTime()
        pressed.value = true
      } else if (pressed.value) {
        releaseJob = launch {
          val heldMillis = (System.nanoTime() - pressedAtNanos) / 1_000_000
          delay(InkIndication.MinPressMillis - heldMillis)
          pressed.value = false
        }
      }
    }
  }
}
