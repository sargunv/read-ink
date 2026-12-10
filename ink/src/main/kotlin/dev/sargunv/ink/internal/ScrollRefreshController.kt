package dev.sargunv.ink.internal

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.unit.Velocity
import dev.sargunv.ink.internal.epd.EpdSession
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Applies the Boox "fast while moving" idiom to every scrollable below it in the nested scroll
 * chain.
 *
 * Installed at the root of each window, it observes the scroll deltas that descendants (lazy lists,
 * scrollable columns, pagers) report after consuming them. Once motion passes [triggerDistancePx]
 * it switches the panel to fast mode, so scrolling frames use the quick A2-like waveform. When the
 * gesture and any fling end and no motion follows for [settleDelayMillis], it leaves fast mode and
 * requests one full refresh to clear the ghosting the fast frames left behind.
 *
 * If the user or system already runs a fast mode, the controller backs off for that gesture and
 * neither changes the waveform nor flashes.
 *
 * Programmatic scrolls (`scrollToItem`, `animateScrollToItem`) do not pass through nested scroll
 * and are not observed; screens should pair them with an explicit full refresh.
 */
internal class ScrollRefreshController(
  private val session: EpdSession,
  private val scope: CoroutineScope,
  private val triggerDistancePx: Float = DefaultTriggerDistancePx,
  private val settleDelayMillis: Long = DefaultSettleDelayMillis,
  private val onSettled: () -> Unit = {},
) : NestedScrollConnection {

  private enum class Phase {
    /** No motion since the last settle. */
    Idle,
    /** Moving, but less than the trigger distance so far. */
    Starting,
    /** Moving in fast mode, owned by this controller. */
    Fast,
    /** Moving, but the system was already in a fast mode, so this gesture is left alone. */
    BackedOff,
  }

  private var phase = Phase.Idle
  private var distance = 0f
  private var settleJob: Job? = null

  override fun onPostScroll(
    consumed: Offset,
    available: Offset,
    source: NestedScrollSource,
  ): Offset {
    val delta = abs(consumed.x) + abs(consumed.y)
    if (delta > 0f) onMotion(delta)
    return Offset.Zero
  }

  override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
    // Called when a drag is released (with or without fling velocity) and the fling finishes.
    onMotionEnded()
    return Velocity.Zero
  }

  private fun onMotion(delta: Float) {
    settleJob?.cancel()
    settleJob = null
    when (phase) {
      Phase.Idle,
      Phase.Starting -> {
        distance += delta
        phase = Phase.Starting
        if (distance >= triggerDistancePx) {
          phase = if (session.enterFastMode("scroll")) Phase.Fast else Phase.BackedOff
        }
      }
      Phase.Fast,
      Phase.BackedOff -> Unit
    }
  }

  private fun onMotionEnded() {
    if (phase == Phase.Idle) return
    settleJob?.cancel()
    settleJob = scope.launch {
      delay(settleDelayMillis)
      settle()
    }
  }

  private fun settle() {
    val wasPhase = phase
    phase = Phase.Idle
    distance = 0f
    settleJob = null
    if (wasPhase == Phase.Fast) {
      session.exitFastMode(repaint = false, reason = "scroll settled")
      if (session.fullRefresh("scroll settled")) onSettled()
    }
  }

  /** Leaves fast mode immediately, for example when the window goes away mid-scroll. */
  fun dispose() {
    settleJob?.cancel()
    settleJob = null
    if (phase == Phase.Fast) session.exitFastMode(repaint = true, reason = "window disposed")
    phase = Phase.Idle
    distance = 0f
  }

  companion object {
    /** Motion needed before fast mode starts; Onyx's own controller uses 5 pixels. */
    const val DefaultTriggerDistancePx: Float = 5f

    /** Quiet time after motion ends before the settle refresh; Onyx's snap helper uses 1100 ms. */
    const val DefaultSettleDelayMillis: Long = 1000
  }
}
