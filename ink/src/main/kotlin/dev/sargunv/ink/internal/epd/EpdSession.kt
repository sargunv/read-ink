package dev.sargunv.ink.internal.epd

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.AnyThread
import androidx.annotation.MainThread

/**
 * Process-wide panel policy on top of [Epd]: REGAL around transient windows, coalesced full
 * refreshes, and motion and fast mode bookkeeping. All methods must be called on the main thread.
 * Unbalanced calls are logged and ignored, never thrown, so a bookkeeping slip cannot crash the
 * app.
 *
 * The panel state these calls change is global to the device, not to a window, so one session is
 * shared by every window of the process.
 */
@MainThread
internal class EpdSession(
  private val epd: Epd,
  private val uptimeMillis: () -> Long = SystemClock::uptimeMillis,
  private val postDelayed: (delayMillis: Long, action: () -> Unit) -> Unit = { delay, action ->
    mainHandler.postDelayed(action, delay)
  },
  private val warn: (String) -> Unit = { Log.w(EpdLogTag, it) },
  private val debug: (String) -> Unit = { Log.d(EpdLogTag, it) },
) {
  /**
   * Something whose content is moving: it may hold fast mode, and it plans a settle refresh once
   * the motion ends. A full refresh about to flash ends its motion early.
   */
  fun interface MotionHolder {
    /**
     * Ends the motion now, with [endMotion], because a full refresh follows immediately. The holder
     * should not request its own settle refresh for the motion it was tracking.
     */
    fun releaseForFullRefresh()
  }

  private var transientWindows = 0
  private var lastFullRefreshAt: Long? = null
  /** The holders whose content is moving, and how each one's motion is drawn. */
  private val motionHolders = mutableMapOf<MotionHolder, Motion>()
  private var trailingRefreshReason: String? = null
  private val trailingRedraws = mutableListOf<() -> Unit>()

  val isEink: Boolean
    get() = epd.isEink

  /**
   * Records that a transient window (dialog, menu, sheet) is showing. The first one turns REGAL
   * off, as Onyx's own dialogs do when they show; REGAL is on by default for normal app updates.
   */
  fun transientWindowShown(reason: String) {
    if (transientWindows++ == 0) epd.setRegal(false, reason)
  }

  /**
   * Records that a window from [transientWindowShown] went away. When the last one is gone REGAL is
   * turned back on, as Onyx's dialogs do on dismiss. The change is delayed by
   * [RegalRestoreDelayMillis] so the frame that uncovers the content below a closing window still
   * draws with the window's waveform, and so a menu that opens a dialog does not toggle REGAL
   * twice.
   */
  fun transientWindowDismissed(reason: String) {
    postDelayed(RegalRestoreDelayMillis) {
      if (transientWindows <= 0) {
        warn("transientWindowDismissed without transientWindowShown")
        transientWindows = 0
        return@postDelayed
      }
      if (--transientWindows == 0) epd.setRegal(true, reason)
    }
  }

  /**
   * Requests a full GC refresh, then calls [redraw] so the window redraws and the refresh, which
   * applies to the panel's next update, takes effect.
   *
   * Any motion in progress is ended first ([MotionHolder.releaseForFullRefresh]), releasing its
   * fast mode hold: Onyx's apps clear the transient update before a GC, never issue one under it,
   * and the flash already clears the ghosting the fast frames left, so no settle refresh follows.
   *
   * A request within [FullRefreshCoalesceMillis] of the previous flash is deferred to the end of
   * that window rather than dropped, since it may be for content drawn after the flash. All
   * requests deferred to the same moment share one flash.
   */
  fun fullRefresh(reason: String, redraw: () -> Unit) {
    val now = uptimeMillis()
    val last = lastFullRefreshAt
    if (last != null && now - last < FullRefreshCoalesceMillis) {
      if (redraw !in trailingRedraws) trailingRedraws += redraw
      if (trailingRefreshReason == null) {
        val delayMillis = FullRefreshCoalesceMillis - (now - last)
        debug("applyGCOnce deferred ${delayMillis}ms (coalesced) reason=$reason")
        postDelayed(delayMillis) {
          val trailingReason = trailingRefreshReason ?: return@postDelayed
          val redraws = trailingRedraws.toList()
          trailingRefreshReason = null
          trailingRedraws.clear()
          issueFullRefresh(trailingReason, redraws)
        }
      }
      trailingRefreshReason = reason
      return
    }
    issueFullRefresh(reason, listOf(redraw))
  }

  private fun issueFullRefresh(reason: String, redraws: List<() -> Unit>) {
    motionHolders.keys.toList().forEach { it.releaseForFullRefresh() }
    lastFullRefreshAt = uptimeMillis()
    epd.applyGcOnce(reason)
    redraws.forEach { it() }
  }

  /** How moving content is drawn, as decided by [beginMotion]. */
  enum class Motion {
    /** In fast mode that this session applied and clears once the last holder's motion ends. */
    Fast,

    /**
     * In a persistent fast mode someone else chose ([FastMode.Persistent]). The waveform is left
     * alone, and nothing clears the ghosting the motion leaves unless the holder refreshes.
     */
    AlreadyFast,

    /**
     * In someone else's transient fast mode ([FastMode.Transient]), typically Boox's own handling
     * of a touch scroll, which leaves it and refreshes the panel itself when the motion ends.
     */
    HandledBySystem,
  }

  /**
   * Records that [holder]'s content started moving, and enters fast mode for it unless a fast mode
   * is already on: one this session applied for another holder, or one the user, the app's Boox
   * E-ink settings or the system chose. The holder must call [endMotion] when the motion ends
   * either way, and is released early by a full refresh.
   *
   * @return how the motion is drawn. Only for [Motion.Fast] does the holder hold fast mode; for the
   *   others it neither applied nor clears one.
   */
  fun beginMotion(holder: MotionHolder, reason: String): Motion {
    motionHolders[holder]?.let {
      return it
    }
    val motion =
      if (Motion.Fast in motionHolders.values) Motion.Fast
      else
        when (epd.fastMode(reason)) {
          FastMode.Off -> Motion.Fast.also { epd.applyTransientUpdate(reason) }
          FastMode.Persistent -> Motion.AlreadyFast
          FastMode.Transient -> Motion.HandledBySystem
        }
    motionHolders[holder] = motion
    return motion
  }

  /**
   * Records that motion from [beginMotion] ended. If [holder] held fast mode and was the last to,
   * the panel leaves it; [repaint] asks the panel to redraw the screen afterwards.
   */
  fun endMotion(holder: MotionHolder, repaint: Boolean, reason: String) {
    val motion = motionHolders.remove(holder)
    if (motion == null) {
      warn("endMotion without beginMotion")
      return
    }
    if (motion == Motion.Fast && Motion.Fast !in motionHolders.values) {
      epd.clearTransientUpdate(repaint, reason)
    }
  }

  /** Blocks until the panel finishes its current update. Safe to call off the main thread. */
  @AnyThread fun waitForUpdateFinished(reason: String) = epd.waitForUpdateFinished(reason)

  companion object {
    const val RegalRestoreDelayMillis: Long = 250
    const val FullRefreshCoalesceMillis: Long = 300

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** The session for the real device panel. */
    val Default: EpdSession by lazy { EpdSession(OnyxEpd.Detected) }
  }
}
