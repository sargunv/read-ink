package dev.sargunv.ink.internal.epd

import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.annotation.AnyThread
import androidx.annotation.MainThread

/**
 * Process-wide panel policy on top of [Epd]: REGAL around transient windows, the panel's night mode
 * while dark content is on screen, and explicit full refreshes. All methods except
 * [waitForUpdateFinished] must be called on the main thread. Unbalanced calls are logged and
 * ignored, never thrown, so a bookkeeping slip cannot crash the app.
 *
 * The panel state these calls change is global to the device, not to a window, so one session is
 * shared by every window of the process.
 *
 * Everything else is left to the framework and the user's per-app E-ink settings, as Onyx's own
 * apps do: no refresh on navigation, dialogs, menus or content changes, and no fast mode or settle
 * refresh around scrolling (the framework's own scroll handling covers every touch scroll). A
 * window whose content turns pages turns that scroll handling off ([systemScrollRefresh]).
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
  private var darkWindows = 0
  private var pendingDismissals = 0
  private val onDismissalsSettled = mutableListOf<() -> Unit>()

  val isEink: Boolean
    get() = epd.isEink

  /**
   * Records that a transient window (dialog, menu, toast) is showing. The first one turns REGAL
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
    pendingDismissals++
    postDelayed(RegalRestoreDelayMillis) {
      if (transientWindows <= 0) {
        warn("transientWindowDismissed without transientWindowShown")
        transientWindows = 0
      } else if (--transientWindows == 0) {
        epd.setRegal(true, reason)
      }
      if (--pendingDismissals == 0) {
        val actions = onDismissalsSettled.toList()
        onDismissalsSettled.clear()
        actions.forEach { it() }
      }
    }
  }

  /**
   * Runs [action] once every transient window that went away has finished going
   * ([transientWindowDismissed]'s delay has passed, so the frame that uncovered the content below
   * it has been drawn and REGAL is back as it was): at once if none is going away. A full refresh
   * waits for this so that it cleans the screen without the menu that requested it, rather than
   * flashing the menu and then drawing its removal as a partial update.
   */
  fun whenDismissalsSettled(action: () -> Unit) {
    if (pendingDismissals == 0) action() else onDismissalsSettled += action
  }

  /**
   * Records that a window drawn in a dark theme is in front (its activity is resumed). The first
   * one turns the panel's night mode on ([Epd.setNightMode]), as Boox's Reader does while it shows
   * a page in its night mode: the app draws dark itself, and the panel switches to the waveform
   * meant for light content on a dark page.
   */
  fun darkWindowShown(reason: String) {
    if (darkWindows++ == 0) epd.setNightMode(true, reason)
  }

  /**
   * Records that a window from [darkWindowShown] left the front or turned light. When the last one
   * goes, night mode is turned off at once: it is global to the device, so the next app's first
   * frames must not draw with it.
   */
  fun darkWindowHidden(reason: String) {
    if (darkWindows <= 0) {
      warn("darkWindowHidden without darkWindowShown")
      darkWindows = 0
      return
    }
    if (--darkWindows == 0) epd.setNightMode(false, reason)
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

  /**
   * Refreshes one rectangle of the screen, in screen pixels, with a full GC update of what is on
   * screen there now, and nothing else ([Epd.refreshRegion]). Call it once the content it is for
   * has reached the panel.
   */
  fun refreshRegion(left: Int, top: Int, width: Int, height: Int, reason: String) {
    if (width > 0 && height > 0) epd.refreshRegion(left, top, width, height, reason)
  }

  /**
   * Turns the framework's scroll handling (its fast mode during a vertical drag and its full
   * refresh after) off or back on for [view]'s window ([Epd.setSystemScrollRefresh]). Unlike the
   * rest of the session this is per window.
   */
  fun systemScrollRefresh(view: android.view.View, enabled: Boolean, reason: String) =
    epd.setSystemScrollRefresh(view, enabled, reason)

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
