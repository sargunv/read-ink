package dev.sargunv.ink

import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import dev.sargunv.ink.internal.epd.EpdSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The e-ink panel as seen from the current window, for the rare cases where an app needs to steer
 * refreshes itself. Read it with [LocalInkDisplay].
 *
 * Most e-ink behavior is automatic: scrolling switches to fast mode and flashes once it settles,
 * dialogs, menus and sheets use the low-ghosting REGAL waveform, and press feedback is static. Use
 * this handle for app-specific moments such as a page turn or a large image appearing, or use
 * [FullRefreshEffect] to flash whenever some state changes.
 *
 * On devices without an Onyx e-ink panel every call is a no-op. Every panel call is logged at debug
 * level under the logcat tag `InkEpd`.
 */
@Stable
public sealed class InkDisplay {
  /** Whether this device has an Onyx (Boox) e-ink panel that ink can drive. */
  public abstract val isEink: Boolean

  /**
   * Flashes the screen with a full (GC) refresh to clear ghosting, as Boox apps do after
   * navigation, page turns, and large content changes. Requests closer together than a few hundred
   * milliseconds are merged into one flash.
   */
  public abstract fun requestFullRefresh()

  internal abstract fun requestFullRefresh(reason: String)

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

/**
 * Requests a full refresh after any of [keys] changes and the new content has been drawn. Nothing
 * happens on first composition.
 *
 * Use it for changes that replace most of the screen, which ghost badly on e-ink: the current
 * screen of a navigation host, the page of a reader, the item shown in a detail pane.
 *
 * ```
 * FullRefreshEffect(backStack.last())
 * ```
 */
@Composable
public fun FullRefreshEffect(vararg keys: Any?) {
  val display = LocalWindowInkDisplay.current
  val isInitial = remember { booleanArrayOf(true) }
  LaunchedEffect(keys = keys) {
    if (isInitial[0]) {
      isInitial[0] = false
      return@LaunchedEffect
    }
    // The first frame composes and lays out the new content; by the second it has been drawn.
    withFrameNanos {}
    withFrameNanos {}
    display.requestFullRefresh("FullRefreshEffect")
  }
}

internal class WindowInkDisplay(private val session: EpdSession, private val view: View?) :
  InkDisplay() {
  override val isEink: Boolean
    get() = session.isEink

  override fun requestFullRefresh() = requestFullRefresh("app request")

  override fun requestFullRefresh(reason: String) {
    if (session.fullRefresh(reason)) invalidateWindow()
  }

  /**
   * Redraws the whole window, so that a refresh requested with `applyGCOnce`, which applies to the
   * panel's next update, takes effect even if nothing else is changing on screen.
   */
  fun invalidateWindow() {
    if (session.isEink) view?.invalidate()
  }

  override suspend fun awaitUpdateFinished() {
    withContext(Dispatchers.IO) { session.waitForUpdateFinished("app request") }
  }
}

internal val LocalWindowInkDisplay =
  staticCompositionLocalOf<InkDisplay> { WindowInkDisplay(EpdSession.Default, view = null) }
