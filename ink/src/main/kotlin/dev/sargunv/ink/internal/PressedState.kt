package dev.sargunv.ink.internal

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalViewConfiguration
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Whether this source shows as pressed, by [followPresses]. For components that draw their own
 * pressed state (with `invertedBlock` and `InvertedScope`) instead of the theme's indication.
 */
@Composable
internal fun InteractionSource.collectIsHeldPressedAsState(): State<Boolean> {
  val pressed = remember(this) { mutableStateOf(false) }
  val holdMillis by rememberUpdatedState(LocalViewConfiguration.current.longPressTimeoutMillis)
  LaunchedEffect(this) { followPresses({ holdMillis }) { pressed.value = it } }
  return pressed
}

/**
 * Follows this source's presses for e-ink press feedback, calling [show] when the pressed state
 * should appear or go.
 *
 * A touch is not shown while it may still become a swipe: on e-ink each change is a panel update,
 * so a press drawn and then cancelled by the swipe that follows is two updates of noise. A press
 * shows once it is surely one: when it is released as a tap (held then for at least
 * [InkIndication.MinPressMillis], so a quick tap still shows on a slow panel), or once the finger
 * has been held for [holdMillis] (the long-press timeout), until it lifts. A press cancelled before
 * then (a swipe, or a list that scrolled) never shows.
 */
internal suspend fun InteractionSource.followPresses(
  holdMillis: () -> Long,
  show: (Boolean) -> Unit,
) {
  coroutineScope {
    val presses = mutableSetOf<PressInteraction.Press>()
    var shown = false
    var job: Job? = null
    fun set(value: Boolean) {
      if (shown != value) {
        shown = value
        show(value)
      }
    }
    interactions.collect { interaction ->
      when (interaction) {
        is PressInteraction.Press -> {
          presses += interaction
          if (presses.size == 1 && !shown) {
            job?.cancel()
            job = launch {
              delay(holdMillis())
              set(true)
            }
          }
        }
        is PressInteraction.Release -> {
          if (!presses.remove(interaction.press) || presses.isNotEmpty()) return@collect
          job?.cancel()
          if (shown) {
            // Held past the long-press timeout: shown long enough already.
            set(false)
          } else {
            set(true)
            job = launch {
              delay(InkIndication.MinPressMillis)
              set(false)
            }
          }
        }
        is PressInteraction.Cancel -> {
          if (!presses.remove(interaction.press) || presses.isNotEmpty()) return@collect
          job?.cancel()
          set(false)
        }
        else -> {}
      }
    }
  }
}
