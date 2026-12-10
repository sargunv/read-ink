package dev.sargunv.ink.internal.epd

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.AnyThread
import androidx.annotation.MainThread

/**
 * Process-wide panel policy on top of [Epd]: REGAL around transient windows, coalesced full
 * refreshes, and fast mode bookkeeping. All methods must be called on the main thread. Unbalanced
 * calls are logged and ignored, never thrown, so a bookkeeping slip cannot crash the app.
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
  /** Something that holds fast mode, and can give it up when a full refresh is about to flash. */
  fun interface FastModeHolder {
    /**
     * Gives up the hold now, with [exitFastMode], because a full refresh follows immediately. The
     * holder should not request its own settle refresh for the motion it was tracking.
     */
    fun releaseForFullRefresh()
  }

  private var transientWindows = 0
  private var lastFullRefreshAt: Long? = null
  private val fastModeHolders = mutableListOf<FastModeHolder>()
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
   * Any fast mode hold is released first ([FastModeHolder.releaseForFullRefresh]): Onyx's apps
   * clear the transient update before a GC, never issue one under it, and the flash already clears
   * the ghosting the fast frames left.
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
    fastModeHolders.toList().forEach { it.releaseForFullRefresh() }
    lastFullRefreshAt = uptimeMillis()
    epd.applyGcOnce(reason)
    redraws.forEach { it() }
  }

  /**
   * Enters fast mode for continuous motion on behalf of [holder], unless the user or system already
   * chose a fast mode.
   *
   * @return whether this call took a fast mode hold that must be returned with [exitFastMode].
   */
  fun enterFastMode(holder: FastModeHolder, reason: String): Boolean {
    if (holder in fastModeHolders) return true
    if (fastModeHolders.isEmpty() && epd.isFastModeActive(reason)) return false
    fastModeHolders += holder
    if (fastModeHolders.size == 1) epd.applyTransientUpdate(reason)
    return true
  }

  /** Returns a hold [holder] took with [enterFastMode]. */
  fun exitFastMode(holder: FastModeHolder, repaint: Boolean, reason: String) {
    if (!fastModeHolders.remove(holder)) {
      warn("exitFastMode without enterFastMode")
      return
    }
    if (fastModeHolders.isEmpty()) epd.clearTransientUpdate(repaint, reason)
  }

  /** Blocks until the panel finishes its current update. Safe to call off the main thread. */
  @AnyThread fun waitForUpdateFinished(reason: String) = epd.waitForUpdateFinished(reason)

  companion object {
    const val RegalRestoreDelayMillis: Long = 250
    const val FullRefreshCoalesceMillis: Long = 300

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** The session for the real device panel. */
    val Default: EpdSession by lazy { EpdSession(OnyxEpd.detect()) }
  }
}
