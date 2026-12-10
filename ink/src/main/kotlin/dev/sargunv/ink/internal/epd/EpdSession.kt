package dev.sargunv.ink.internal.epd

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.AnyThread
import androidx.annotation.MainThread

/**
 * Process-wide panel policy on top of [Epd]: REGAL around transient windows, and explicit full
 * refreshes. All methods except [waitForUpdateFinished] must be called on the main thread.
 * Unbalanced calls are logged and ignored, never thrown, so a bookkeeping slip cannot crash the
 * app.
 *
 * The panel state these calls change is global to the device, not to a window, so one session is
 * shared by every window of the process.
 *
 * Everything else is left to the framework and the user's per-app E-ink settings, as Onyx's own
 * apps do: no refresh on navigation, dialogs, menus or content changes, and no fast mode or settle
 * refresh around scrolling (the framework's own scroll handling covers every touch scroll).
 */
@MainThread
internal class EpdSession(
  private val epd: Epd,
  private val postDelayed: (delayMillis: Long, action: () -> Unit) -> Unit = { delay, action ->
    mainHandler.postDelayed(action, delay)
  },
  private val warn: (String) -> Unit = { Log.w(EpdLogTag, it) },
) {
  private var transientWindows = 0

  val isEink: Boolean
    get() = epd.isEink

  /**
   * Records that a transient window (dialog, menu, sheet) is showing. The first one turns REGAL
   * off, as Onyx's own dialogs do when they show.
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
   * Makes the panel's next update a full GC refresh, then calls [redraw] so the window redraws and
   * the refresh takes effect even if nothing else is changing. Call it only once the content it is
   * for has been drawn (see [waitForUpdateFinished]): a GC issued before the new content draws
   * flashes the old screen and leaves the new one to be drawn after it.
   */
  fun fullRefresh(reason: String, redraw: () -> Unit) {
    epd.applyGcOnce(reason)
    redraw()
  }

  /** Blocks until the panel finishes its current update. Safe to call off the main thread. */
  @AnyThread fun waitForUpdateFinished(reason: String) = epd.waitForUpdateFinished(reason)

  /** The panel's fast mode ([Epd.fastModeIndex]). Safe to call off the main thread. */
  @AnyThread fun fastModeIndex(reason: String): Int? = epd.fastModeIndex(reason)

  companion object {
    const val RegalRestoreDelayMillis: Long = 250

    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }

    /** The session for the real device panel. */
    val Default: EpdSession by lazy { EpdSession(OnyxEpd.Detected) }
  }
}
