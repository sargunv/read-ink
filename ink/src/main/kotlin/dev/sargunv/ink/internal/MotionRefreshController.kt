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
 * Flings that follow each other within [settleDelayMillis] settle once, after the last one. Motion
 * that resumes within [burstWindowMillis] after a settle (someone skimming a list with repeated
 * flings) waits twice as long for its own settle, so the flings after it merge more readily. The
 * first fling of such a run has already settled and flashed by then: a settle cannot know that
 * another fling will follow.
 *
 * A full refresh requested during motion ends the motion at once (see [releaseForFullRefresh]): the
 * panel leaves fast mode before the flash and no settle follows.
 *
 * If a persistent fast mode is already on (the app's Boox E-ink setting or the user's system-wide
 * choice), the controller leaves the waveform alone for that gesture but still flashes once after a
 * large move: the panel drew the motion with the fast waveform all the same, and nothing else
 * clears that ghosting. If instead Boox's own scroll handling has the panel in a transient fast
 * mode, Boox leaves it and refreshes the panel itself when the scroll ends, so the controller does
 * nothing for that gesture rather than flash a second time.
 */
@MainThread
internal class MotionRefreshController(
  private val session: EpdSession,
  private val scope: CoroutineScope,
  private val flashDistancePx: Float,
  private val triggerDistancePx: Float = DefaultTriggerDistancePx,
  private val settleDelayMillis: Long = DefaultSettleDelayMillis,
  private val watchdogMillis: Long = DefaultWatchdogMillis,
  private val burstWindowMillis: Long = DefaultBurstWindowMillis,
  private val onSettled: () -> Unit = {},
) : NestedScrollConnection, EpdSession.MotionHolder {

  private enum class Phase {
    /** No motion since the last settle. */
    Idle,
    /** Moving, but less than the trigger distance so far. */
    Starting,
    /** Moving in fast mode, owned by this controller. */
    Fast,
    /**
     * Moving under a persistent fast mode someone else chose: the waveform is left alone for this
     * gesture, but a large move still flashes once settled.
     */
    AlreadyFast,
    /** Moving while Boox's own scroll handling owns the waveform and the refresh after it. */
    HandledBySystem,
  }

  /** Whether [beginMotion][EpdSession.beginMotion] was called for the current motion. */
  private val Phase.isMoving: Boolean
    get() = this != Phase.Idle && this != Phase.Starting

  private var phase = Phase.Idle
  private var distance = 0f
  private var settleJob: Job? = null

  /** Pixels of the next reported scroll that are not content motion; see [discount]. */
  private var discounted = 0f

  /** Whether the last settle was recent, so new motion is likely part of a burst. */
  private var recentlySettled = false
  private var recentlySettledJob: Job? = null

  /** Whether the current motion started soon after a settle; it then settles more slowly. */
  private var inBurst = false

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
    val moved = abs(consumed.x) + abs(consumed.y) - discounted
    discounted = 0f
    onMotion(moved)
    return Offset.Zero
  }

  /**
   * Excludes [deltaPx] from the scroll that is being dispatched, because a descendant consumed it
   * without moving anything (a pull-to-refresh gesture). Call it from that descendant's
   * `onPostScroll`, which runs before this controller's for the same scroll.
   */
  fun discount(deltaPx: Float) {
    discounted += abs(deltaPx)
  }

  override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
    // Called when a drag is released (with or without fling velocity) and the fling finishes.
    onMotionEnded()
    return Velocity.Zero
  }

  /** Records [deltaPx] pixels of motion. */
  fun onMotion(deltaPx: Float) {
    val delta = abs(deltaPx)
    if (delta <= 0f || delta.isNaN()) return
    distance += delta
    if (phase == Phase.Idle || phase == Phase.Starting) {
      if (phase == Phase.Idle) inBurst = recentlySettled
      phase = Phase.Starting
      if (distance >= triggerDistancePx) {
        phase =
          when (session.beginMotion(this, "motion")) {
            EpdSession.Motion.Fast -> Phase.Fast
            EpdSession.Motion.AlreadyFast -> Phase.AlreadyFast
            EpdSession.Motion.HandledBySystem -> Phase.HandledBySystem
          }
      }
    }
    scheduleSettle(if (endReported) settleDelay() else watchdogMillis)
  }

  /** Records that motion stopped; the panel settles unless motion resumes soon. */
  fun onMotionEnded() {
    if (phase == Phase.Idle) return
    endReported = true
    scheduleSettle(settleDelay())
  }

  private fun settleDelay() = if (inBurst) settleDelayMillis * 2 else settleDelayMillis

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
    reset()
    if (!wasPhase.isMoving) return
    markSettled()
    val large = moved >= flashDistancePx
    when {
      // Boox leaves its own fast mode and refreshes the panel as the user's settings ask.
      wasPhase == Phase.HandledBySystem ->
        session.endMotion(this, repaint = false, reason = "motion settled (handled by system)")
      wasPhase == Phase.AlreadyFast -> {
        session.endMotion(this, repaint = false, reason = "motion settled")
        if (large) session.fullRefresh("motion settled (fast mode was already on)", onSettled)
      }
      large -> {
        // As Onyx's snap helper does: leave fast mode, then flash, in one step.
        session.endMotion(this, repaint = false, reason = "motion settled")
        session.fullRefresh("motion settled", onSettled)
      }
      else -> {
        session.endMotion(this, repaint = true, reason = "small motion settled")
        onSettled()
      }
    }
  }

  /**
   * Ends the motion now because a full refresh is about to flash the panel: leaves fast mode
   * without a repaint (the flash repaints) and drops the pending settle, so the screen does not
   * flash twice.
   */
  override fun releaseForFullRefresh() {
    val wasPhase = phase
    reset()
    if (!wasPhase.isMoving) return
    markSettled()
    session.endMotion(this, repaint = false, reason = "full refresh")
  }

  /** Leaves fast mode immediately, for example when the window goes away mid-scroll. */
  fun dispose() {
    val wasPhase = phase
    reset()
    recentlySettledJob?.cancel()
    if (wasPhase.isMoving) {
      session.endMotion(this, repaint = true, "window disposed")
    }
  }

  private fun reset() {
    settleJob?.cancel()
    settleJob = null
    phase = Phase.Idle
    distance = 0f
    discounted = 0f
    endReported = false
    inBurst = false
  }

  private fun markSettled() {
    recentlySettled = true
    recentlySettledJob?.cancel()
    recentlySettledJob = scope.launch {
      delay(burstWindowMillis)
      recentlySettled = false
    }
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

    /** Motion starting this soon after a settle counts as part of a burst. */
    const val DefaultBurstWindowMillis: Long = 1500
  }
}
