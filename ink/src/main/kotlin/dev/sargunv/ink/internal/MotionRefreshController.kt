package dev.sargunv.ink.internal

import androidx.annotation.MainThread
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
 * Applies the Boox "fast while moving" idiom to continuous motion in one window.
 *
 * Installed at the root of each window as a [NestedScrollConnection], it observes the scroll deltas
 * that descendants (lazy lists, scrollable columns, pagers) report after consuming them. Other
 * motion (a WebView, drags, zoom) is reported through [onMotion] and [onMotionEnded].
 *
 * Once motion passes [triggerDistancePx] it switches the panel to fast mode, so moving frames use
 * the quick A2-like waveform. When motion ends (a drag and its fling finish, or [onMotionEnded])
 * and none follows for [settleDelayMillis], it leaves fast mode. If the content moved at least
 * [flashDistancePx] it also requests one full refresh to clear the ghosting the fast frames left
 * behind; after a small nudge it only repaints, so the screen does not flash for a few pixels.
 *
 * Motion that continues after its end was reported, such as a `WebView` fling after the finger
 * lifts, keeps postponing the settle by [settleDelayMillis].
 *
 * A fling can end without notice: a programmatic scroll can cancel it, or the scrollable can leave
 * composition mid-fling. So motion that simply stops for [watchdogMillis] settles too, and fast
 * mode never outlives the motion that started it.
 *
 * If the user or system already runs a fast mode, the controller backs off for that gesture and
 * neither changes the waveform nor flashes.
 */
@MainThread
internal class MotionRefreshController(
  private val session: EpdSession,
  private val scope: CoroutineScope,
  private val flashDistancePx: Float,
  private val triggerDistancePx: Float = DefaultTriggerDistancePx,
  private val settleDelayMillis: Long = DefaultSettleDelayMillis,
  private val watchdogMillis: Long = DefaultWatchdogMillis,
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

  /**
   * Whether the end of motion was reported; motion after it (a fling) settles on the short delay.
   */
  private var endReported = false

  override fun onPostScroll(
    consumed: Offset,
    available: Offset,
    source: NestedScrollSource,
  ): Offset {
    // A drag (not a fling's side-effect scroll) starts a new gesture.
    if (source == NestedScrollSource.UserInput) endReported = false
    onMotion(abs(consumed.x) + abs(consumed.y))
    return Offset.Zero
  }

  override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
    // Called when a drag is released (with or without fling velocity) and the fling finishes.
    onMotionEnded()
    return Velocity.Zero
  }

  /** Records [deltaPx] pixels of motion. */
  fun onMotion(deltaPx: Float) {
    val delta = abs(deltaPx)
    if (delta == 0f || delta.isNaN()) return
    distance += delta
    if (phase == Phase.Idle || phase == Phase.Starting) {
      phase = Phase.Starting
      if (distance >= triggerDistancePx) {
        phase = if (session.enterFastMode("motion")) Phase.Fast else Phase.BackedOff
      }
    }
    scheduleSettle(if (endReported) settleDelayMillis else watchdogMillis)
  }

  /** Records that motion stopped; the panel settles unless motion resumes soon. */
  fun onMotionEnded() {
    if (phase == Phase.Idle) return
    endReported = true
    scheduleSettle(settleDelayMillis)
  }

  private fun scheduleSettle(delayMillis: Long) {
    settleJob?.cancel()
    settleJob = scope.launch {
      delay(delayMillis)
      settle()
    }
  }

  private fun settle() {
    val wasPhase = phase
    val moved = distance
    phase = Phase.Idle
    distance = 0f
    endReported = false
    settleJob = null
    if (wasPhase != Phase.Fast) return
    if (moved >= flashDistancePx) {
      session.exitFastMode(repaint = false, reason = "motion settled")
      session.fullRefresh("motion settled")
    } else {
      session.exitFastMode(repaint = true, reason = "small motion settled")
    }
    onSettled()
  }

  /** Leaves fast mode immediately, for example when the window goes away mid-scroll. */
  fun dispose() {
    settleJob?.cancel()
    settleJob = null
    if (phase == Phase.Fast) session.exitFastMode(repaint = true, reason = "window disposed")
    phase = Phase.Idle
    distance = 0f
    endReported = false
  }

  companion object {
    /** Motion needed before fast mode starts; Onyx's own controller uses 5 pixels. */
    const val DefaultTriggerDistancePx: Float = 5f

    /** Quiet time after motion ends before the settle refresh; Onyx's snap helper uses 1100 ms. */
    const val DefaultSettleDelayMillis: Long = 1000

    /**
     * Quiet time after which motion that never reported an end settles anyway. Onyx's fast mode
     * controller uses 3 seconds; it is longer than [DefaultSettleDelayMillis] so a finger resting
     * mid-drag is not interrupted too eagerly.
     */
    const val DefaultWatchdogMillis: Long = 3000
  }
}
