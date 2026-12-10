package dev.sargunv.ink

import android.view.View
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.AndroidUiDispatcher
import dev.sargunv.ink.internal.epd.EpdSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The e-ink panel as seen from the current window, for the rare cases where an app needs to steer
 * it. Read it with [LocalInkDisplay].
 *
 * Ink leaves refreshing to the system, as Onyx's own apps do: navigation, dialogs, menus, scrolling
 * and content changes draw as ordinary partial updates, and the user's per-app E-ink settings
 * (refresh mode, full refresh every N taps, the Smart Button's full refresh) deal with ghosting.
 * Most apps never need this handle.
 *
 * On devices without an Onyx e-ink panel every call is a no-op. Every panel call is logged at debug
 * level under the logcat tag `InkEpd`. Methods may be called from any thread.
 */
@Stable
public sealed class InkDisplay {
  /** Whether this device has an Onyx (Boox) e-ink panel that ink can drive. */
  public abstract val isEink: Boolean

  /**
   * Flashes the screen once with a full (GC) refresh to clear ghosting. Use it for an explicit user
   * action, such as a "Refresh screen" button, or an opt-in setting like a reader's "full refresh
   * every N pages".
   *
   * Do not call it for navigation, dialogs, menus, scrolling, image loads or other content changes:
   * Onyx's own apps never flash for those, and each flash costs about half a second of black and
   * white on screen.
   *
   * The flash waits until the current content has been drawn and the panel has finished updating,
   * so it never flashes a screen that is going away. Requests made while one is waiting share it.
   */
  public abstract fun requestFullRefresh()

  /**
   * Suspends until the panel finishes the update in progress. Call it before dismissing a progress
   * dialog or other short-lived UI, so it does not vanish mid-update and leave a ghost.
   */
  public abstract suspend fun awaitUpdateFinished()
}

/**
 * The [InkDisplay] for the current window. [InkTheme] and ink's dialogs, menus and sheets provide
 * it; outside of them it still works but cannot redraw the window after a refresh request.
 */
public val LocalInkDisplay: CompositionLocal<InkDisplay>
  get() = LocalWindowInkDisplay

/** The [InkDisplay] for one window. [scope] must have a frame clock, as composition scopes do. */
internal class WindowInkDisplay(
  private val session: EpdSession,
  private val view: View?,
  private val scope: CoroutineScope,
) : InkDisplay() {
  /** Whether a [requestFullRefresh] is waiting for the panel. Only touched on the main thread. */
  private var refreshPending = false

  override val isEink: Boolean
    get() = session.isEink

  override fun requestFullRefresh() {
    scope.launch {
      if (refreshPending) return@launch
      refreshPending = true
      try {
        // Let the content that prompted the request (and the release of a pressed button) draw,
        // then let the panel finish drawing it, so the flash lands on the screen as it now is.
        withFrameNanos {}
        withFrameNanos {}
        withContext(Dispatchers.IO) { session.waitForUpdateFinished("full refresh requested") }
        session.fullRefresh("app request", ::invalidateWindow)
      } finally {
        refreshPending = false
      }
    }
  }

  /**
   * Redraws the whole window, so that a refresh requested with `applyGCOnce`, which applies to the
   * panel's next update, takes effect even if nothing else is changing on screen.
   */
  private fun invalidateWindow() {
    if (session.isEink) view?.invalidate()
  }

  override suspend fun awaitUpdateFinished() {
    withContext(Dispatchers.IO) { session.waitForUpdateFinished("app request") }
  }
}

internal val LocalWindowInkDisplay =
  staticCompositionLocalOf<InkDisplay> {
    // Outside any ink window: still drives the panel, but cannot redraw a window.
    WindowInkDisplay(
      EpdSession.Default,
      view = null,
      scope = CoroutineScope(SupervisorJob() + AndroidUiDispatcher.Main),
    )
  }
