package dev.sargunv.ink

import android.view.View
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.platform.AndroidUiDispatcher
import dev.sargunv.ink.internal.epd.Epd
import dev.sargunv.ink.internal.epd.EpdSession
import dev.sargunv.ink.internal.epd.RefreshSettings
import kotlin.coroutines.resume
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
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

  /**
   * Reads the Boox refresh mode the app runs in right now, for an E-ink display settings page that
   * says which mode the app is in and recommends HD, or for a setting whose default depends on it
   * (Paper turns "Clean up after long scrolls" on by default in [InkRefreshMode.Speed] only).
   *
   * The mode is the user's per-app choice in Boox's E-ink settings and can change while the app
   * runs, so read it again when it matters (when a settings page resumes, for instance) rather than
   * keeping it. If a transient update is in progress (the system draws scrolls in a fast mode),
   * this waits for it to finish and reads again, for at most about a second; if the update outlasts
   * that, it returns the last mode it read outside one, or [InkRefreshMode.Unknown] if none.
   * Returns [InkRefreshMode.Unknown] at once on devices without an Onyx panel.
   */
  public abstract suspend fun refreshMode(): InkRefreshMode

  /**
   * Whether [openRefreshSettings] can open Boox's per-app E-ink settings on this device: false on
   * devices without an Onyx panel, and where no known way to open them resolves. Check it before
   * drawing a control that navigates there; when it is false, tell the user where to find the
   * setting instead.
   */
  public abstract val canOpenRefreshSettings: Boolean

  /**
   * Opens Boox's per-app E-ink settings for this app (E-ink Center), where the user picks its
   * refresh mode, and returns true; returns false where the device offers no known way to open them
   * ([canOpenRefreshSettings]), and on devices without an Onyx panel. When it returns false, tell
   * the user where to find the setting instead (on a BOOX Palma: Control Center, EinkWise, Refresh
   * Mode; or long-press the app's icon, Optimize).
   */
  public abstract fun openRefreshSettings(): Boolean
}

/**
 * The Boox refresh mode an app runs in, from [InkDisplay.refreshMode]. Boox lets the user pick it
 * per app; third-party apps start in Speed, Boox's own apps run in HD.
 */
public enum class InkRefreshMode {
  /** Not a Boox device, or the mode could not be read. */
  Unknown,

  /**
   * HD, Regal or Regal+: the system picks each update's waveform and draws gray levels. What Paper
   * is designed for, and what to recommend.
   */
  Standard,

  /**
   * Speed, or another fast mode chosen for this app: every update is drawn with the 1-bit A2
   * waveform, so gray text and hairlines dither or drop out, and ghosts stay until a full refresh.
   */
  Speed,

  /** A fast mode the user turned on for the whole device, which overrides the app's own mode. */
  SystemSpeed,
}

/**
 * The [InkDisplay] for the current window. [InkTheme] and ink's dialogs, menus and toasts provide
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
        // Let the content that prompted the request draw, the pressed item's hold end and its
        // release draw, and a menu that the request closed go away, then let the panel finish
        // drawing all that, so the flash lands on the screen as it now is. Waiting only for this
        // window's frames is not enough: the panel looks idle until the compositor pushes the
        // popup's removal, so the flash would come first and the removal be drawn over it.
        withFrameNanos {}
        withFrameNanos {}
        delay(RefreshSettleMillis)
        withFrameNanos {}
        suspendCancellableCoroutine { cont ->
          session.whenDismissalsSettled { if (cont.isActive) cont.resume(Unit) }
        }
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

  /** The last mode read outside a transient update, for when one outlasts [refreshMode]'s wait. */
  @Volatile private var lastSettledMode: InkRefreshMode? = null

  override suspend fun refreshMode(): InkRefreshMode {
    if (!session.isEink) return InkRefreshMode.Unknown
    return withContext(Dispatchers.IO) {
      // The system's fast scroll handling can report the transient index for a while after a
      // fling, even once the panel says it is idle: wait for the panel once, then read again
      // until it ends, for at most about a second in all. Waiting for the panel blocks, and the
      // system can keep it busy during a fling, so the bound is a deadline rather than a count.
      var index = session.fastModeIndex("refresh mode")
      if (index == TransientFastModeIndex) {
        val deadline = System.nanoTime() + TransientWaitMillis * 1_000_000
        session.waitForUpdateFinished("refresh mode")
        index = session.fastModeIndex("refresh mode")
        while (index == TransientFastModeIndex && System.nanoTime() < deadline) {
          delay(TransientRetryMillis)
          index = session.fastModeIndex("refresh mode")
        }
      }
      if (index == TransientFastModeIndex) {
        lastSettledMode ?: InkRefreshMode.Unknown
      } else {
        refreshModeOf(index).also { if (it != InkRefreshMode.Unknown) lastSettledMode = it }
      }
    }
  }

  override val canOpenRefreshSettings: Boolean
    get() {
      val context = view?.context ?: return false
      return RefreshSettings.canOpen(context, session.isEink)
    }

  override fun openRefreshSettings(): Boolean {
    val context = view?.context ?: return false
    return RefreshSettings.open(context, session.isEink)
  }
}

/** The [InkRefreshMode] for a panel fast mode index ([Epd.fastModeIndex]). */
internal fun refreshModeOf(fastModeIndex: Int?): InkRefreshMode =
  when (fastModeIndex) {
    0 -> InkRefreshMode.Standard
    1 -> InkRefreshMode.SystemSpeed
    2 -> InkRefreshMode.Speed
    else -> InkRefreshMode.Unknown
  }

/**
 * How long a full refresh request waits before checking that the panel is idle: the pressed state's
 * minimum hold ([dev.sargunv.ink.internal.InkIndication.MinPressMillis], which can start at the
 * release, since a tap in a scrolling container shows its press late) plus the frames for the
 * release to reach the panel. On a BOOX Palma a tapped settings row's release reached the panel
 * about 210 ms after the click, so 150 ms raced it.
 */
internal const val RefreshSettleMillis: Long = 250

/** The fast mode index while a transient update (such as the system's scroll handling) draws. */
private const val TransientFastModeIndex = 3

/** How long [InkDisplay.refreshMode] keeps reading while the index is transient. */
private const val TransientWaitMillis = 1_000L

/** The pause between those reads after the first. */
private const val TransientRetryMillis = 50L

internal val LocalWindowInkDisplay =
  staticCompositionLocalOf<InkDisplay> {
    // Outside any ink window: still drives the panel, but cannot redraw a window.
    WindowInkDisplay(
      EpdSession.Default,
      view = null,
      scope = CoroutineScope(SupervisorJob() + AndroidUiDispatcher.Main),
    )
  }
