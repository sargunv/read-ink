package dev.sargunv.ink.internal.epd

import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.annotation.AnyThread
import androidx.annotation.MainThread

/**
 * Process-wide panel policy on top of [Epd]: reference-counted REGAL, coalesced full refreshes, and
 * fast mode bookkeeping. All methods must be called on the main thread.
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
) {
  private var regalHolders = 0
  private var lastFullRefreshAt: Long? = null
  private var fastModeHolders = 0

  val isEink: Boolean
    get() = epd.isEink

  /** Enables REGAL while at least one transient window (dialog, menu, sheet) is showing. */
  fun acquireRegal(reason: String) {
    if (regalHolders++ == 0) epd.setRegal(true, reason)
  }

  /**
   * Releases a hold taken with [acquireRegal]. The release is delayed by [RegalReleaseDelayMillis]
   * so the frame that uncovers the content below a closing window still uses REGAL.
   */
  fun releaseRegal(reason: String) {
    postDelayed(RegalReleaseDelayMillis) {
      check(regalHolders > 0) { "releaseRegal without acquireRegal" }
      if (--regalHolders == 0) epd.setRegal(false, reason)
    }
  }

  /**
   * Requests a full GC refresh. Requests within [FullRefreshCoalesceMillis] of the previous one are
   * dropped, so a navigation and a scroll settling at the same time flash only once.
   *
   * @return whether a refresh was issued.
   */
  fun fullRefresh(reason: String): Boolean {
    val now = uptimeMillis()
    val last = lastFullRefreshAt
    if (last != null && now - last < FullRefreshCoalesceMillis) return false
    lastFullRefreshAt = now
    epd.applyGcOnce(reason)
    return true
  }

  /**
   * Enters fast mode for continuous motion, unless the user or system already chose a fast mode.
   *
   * @return whether this call took a fast mode hold that must be returned with [exitFastMode].
   */
  fun enterFastMode(reason: String): Boolean {
    if (fastModeHolders == 0 && epd.isFastModeActive(reason)) return false
    if (fastModeHolders++ == 0) epd.applyTransientUpdate(reason)
    return true
  }

  /** Returns a hold taken with [enterFastMode]. */
  fun exitFastMode(repaint: Boolean, reason: String) {
    check(fastModeHolders > 0) { "exitFastMode without enterFastMode" }
    if (--fastModeHolders == 0) epd.clearTransientUpdate(repaint, reason)
  }

  /** Blocks until the panel finishes its current update. Safe to call off the main thread. */
  @AnyThread fun waitForUpdateFinished(reason: String) = epd.waitForUpdateFinished(reason)

  companion object {
    const val RegalReleaseDelayMillis: Long = 250
    const val FullRefreshCoalesceMillis: Long = 300

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** The session for the real device panel. */
    val Default: EpdSession by lazy { EpdSession(OnyxEpd.detect()) }
  }
}
