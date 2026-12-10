package dev.sargunv.ink

import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.AndroidUiDispatcher
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.MotionRefreshController
import dev.sargunv.ink.internal.epd.EpdSession
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

/**
 * The e-ink panel as seen from the current window, for the cases where an app needs to steer
 * refreshes itself. Read it with [LocalInkDisplay].
 *
 * Most e-ink behavior is automatic: Compose scrolling switches to fast mode and flashes once it
 * settles, dialogs, menus and sheets get the waveform Onyx's own dialogs use, and press feedback is
 * static. Use this handle for app-specific moments such as a page turn or a large image appearing
 * (or [FullRefreshEffect] to flash whenever some state changes), and to report motion that Compose
 * scrolling does not see.
 *
 * On devices without an Onyx e-ink panel every call is a no-op. Every panel call is logged at debug
 * level under the logcat tag `InkEpd`. Methods may be called from any thread; panel work is moved
 * to the main thread.
 */
@Stable
public sealed class InkDisplay {
  /** Whether this device has an Onyx (Boox) e-ink panel that ink can drive. */
  public abstract val isEink: Boolean

  /**
   * Flashes the screen with a full (GC) refresh to clear ghosting, as Boox apps do after
   * navigation, page turns, and large content changes. It also ends fast mode left on by recent
   * motion, so the new content is not drawn with the fast waveform and no second flash follows when
   * that motion would have settled. A request within a few hundred milliseconds of the previous
   * flash is deferred to the end of that window, and requests deferred together share one flash.
   */
  public abstract fun requestFullRefresh()

  internal abstract fun requestFullRefresh(reason: String)

  /**
   * Reports [deltaPx] pixels of continuous motion that ink cannot observe itself: a scrolling
   * `WebView` or other Android view, a `draggable` or swipe gesture, pinch zoom, or a programmatic
   * scroll animation. Ink treats it like a Compose scroll: after a few pixels the panel switches to
   * its fast waveform, and once motion ends it returns to normal and, after a large move, flashes
   * once to clear ghosting.
   *
   * Call [reportMotionEnded] when the motion stops. If it is never called, motion that stays quiet
   * for a few seconds settles anyway. For example, for a `WebView`:
   * ```
   * webView.setOnScrollChangeListener { _, _, y, _, oldY -> display.reportMotion((y - oldY).toFloat()) }
   * // and, from its touch listener, on ACTION_UP or ACTION_CANCEL:
   * display.reportMotionEnded()
   * ```
   */
  public abstract fun reportMotion(deltaPx: Float)

  /**
   * Reports that motion from [reportMotion] stopped. The panel settles about a second later unless
   * more motion arrives, so it is fine to call this when a finger lifts even if a fling follows.
   */
  public abstract fun reportMotionEnded()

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
 *
 * Pass [enabled] to skip changes that should not flash, such as a switch to a loading placeholder
 * that will soon be replaced. It is read when [keys] change: a change while disabled is skipped,
 * and the next change while enabled flashes.
 *
 * ```
 * FullRefreshEffect(page.id, page.content, enabled = page.content !is Loading)
 * ```
 */
@Composable
public fun FullRefreshEffect(vararg keys: Any?, enabled: Boolean = true) {
  val display = LocalWindowInkDisplay.current
  val isInitial = remember { booleanArrayOf(true) }
  LaunchedEffect(keys = keys) {
    if (isInitial[0]) {
      isInitial[0] = false
      return@LaunchedEffect
    }
    if (!enabled) return@LaunchedEffect
    // The first frame composes and lays out the new content; by the second it has been drawn.
    withFrameNanos {}
    withFrameNanos {}
    display.requestFullRefresh("FullRefreshEffect")
  }
}

/** Defaults for [ReportMotionEffect]. */
public object ReportMotionDefaults {
  /** How long the reported bounds must stay still before the motion counts as ended. */
  public const val IdleMillis: Long = 300L
}

/**
 * Reports changes in [bounds] to the panel as motion, for content moved by gestures that ink cannot
 * observe itself: pinch zoom, pan and double-tap zoom on an image, or a custom drag. Like a Compose
 * scroll, the panel switches to its fast waveform while the content moves and, once it rests for
 * [idleMillis], returns to normal and flashes after a large move.
 *
 * [bounds] is read as snapshot state, typically the transformed bounds of the content in pixels.
 * Each change reports the distance its edges moved. To track a plain offset, pass `Rect(offset,
 * Size.Zero)`.
 *
 * ```
 * ReportMotionEffect { zoomState.contentBounds }
 * ```
 *
 * @param enabled whether to report motion, for example only once the content has loaded.
 * @param idleMillis how long [bounds] must stay still before the motion ends.
 * @param bounds the current bounds of the moving content.
 */
@Composable
public fun ReportMotionEffect(
  enabled: Boolean = true,
  idleMillis: Long = ReportMotionDefaults.IdleMillis,
  bounds: () -> Rect,
) {
  val display = LocalWindowInkDisplay.current
  val currentBounds by rememberUpdatedState(bounds)
  LaunchedEffect(display, enabled, idleMillis) {
    if (!enabled) return@LaunchedEffect
    var previous: Rect? = null
    var moving = false
    try {
      snapshotFlow { currentBounds() }
        .collectLatest { current ->
          val last = previous
          previous = current
          if (last == null) return@collectLatest
          val distance =
            abs(current.left - last.left) +
              abs(current.top - last.top) +
              abs(current.right - last.right) +
              abs(current.bottom - last.bottom)
          if (distance == 0f) return@collectLatest
          moving = true
          display.reportMotion(distance)
          delay(idleMillis)
          moving = false
          display.reportMotionEnded()
        }
    } finally {
      // Removed or disabled mid-motion: let the panel settle now rather than after its timeout.
      if (moving) display.reportMotionEnded()
    }
  }
}

/**
 * The [InkDisplay] for one window, which also owns that window's [MotionRefreshController]. Call
 * [dispose] when the window goes away.
 */
internal class WindowInkDisplay(
  private val session: EpdSession,
  private val view: View?,
  scope: CoroutineScope,
  flashDistancePx: Float,
) : InkDisplay() {
  private val redraw: () -> Unit = ::invalidateWindow

  val motion = MotionRefreshController(session, scope, flashDistancePx, onSettled = redraw)

  override val isEink: Boolean
    get() = session.isEink

  override fun requestFullRefresh() = requestFullRefresh("app request")

  // The session ends any fast mode (in this or another window) before it flashes.
  override fun requestFullRefresh(reason: String) = onMainThread {
    session.fullRefresh(reason, redraw)
  }

  override fun reportMotion(deltaPx: Float) = onMainThread { motion.onMotion(deltaPx) }

  override fun reportMotionEnded() = onMainThread { motion.onMotionEnded() }

  /**
   * Redraws the whole window, so that a refresh requested with `applyGCOnce`, which applies to the
   * panel's next update, takes effect even if nothing else is changing on screen.
   */
  fun invalidateWindow() {
    if (session.isEink) view?.invalidate()
  }

  fun dispose() = motion.dispose()

  override suspend fun awaitUpdateFinished() {
    withContext(Dispatchers.IO) { session.waitForUpdateFinished("app request") }
  }

  private inline fun onMainThread(crossinline block: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) block() else mainHandler.post { block() }
  }

  private companion object {
    val mainHandler by lazy { Handler(Looper.getMainLooper()) }
  }
}

/** Flash only after motion of at least this distance; smaller nudges just repaint. */
internal val FlashDistance = 200.dp

internal val LocalWindowInkDisplay =
  staticCompositionLocalOf<InkDisplay> {
    // Outside any ink window: still drives the panel, but cannot redraw a window.
    WindowInkDisplay(
      EpdSession.Default,
      view = null,
      scope = CoroutineScope(SupervisorJob() + AndroidUiDispatcher.Main),
      flashDistancePx = Float.MAX_VALUE,
    )
  }
