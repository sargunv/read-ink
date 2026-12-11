package dev.sargunv.ink.internal

import android.view.KeyEvent
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.tappableElement
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.ViewCompat
import androidx.core.view.ViewCompat.OnUnhandledKeyEventListenerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.findViewTreeLifecycleOwner
import dev.sargunv.ink.LocalInkColors
import dev.sargunv.ink.LocalRowBoundaries
import dev.sargunv.ink.LocalWindowInkDisplay
import dev.sargunv.ink.LocalWindowPageTurns
import dev.sargunv.ink.PageTurns
import dev.sargunv.ink.RowBoundaries
import dev.sargunv.ink.WindowInkDisplay
import dev.sargunv.ink.internal.epd.EpdSession

/** The panel session ink uses. Tests replace it with one backed by a fake panel. */
internal val LocalEpdSession = staticCompositionLocalOf { EpdSession.Default }

/**
 * Counts the paged content ([dev.sargunv.ink.PagedState] with [dev.sargunv.ink.PagingPolicy.paged])
 * composed in one window. While there is any, the framework's own scroll handling is off for the
 * window ([EpdSession.systemScrollRefresh]): it would take a vertical swipe that turns a page for a
 * scroll, draw it in fast mode and follow it with a full refresh, as no Onyx app's page turn does.
 */
internal class WindowScrollRefresh(private val session: EpdSession, private val view: View) {
  private var pagedContent = 0

  fun pagedContentShown() {
    if (pagedContent++ == 0) session.systemScrollRefresh(view, false, "paged content shown")
  }

  fun pagedContentGone() {
    if (pagedContent > 0 && --pagedContent == 0) {
      session.systemScrollRefresh(view, true, "paged content gone")
    }
  }
}

/**
 * The [WindowScrollRefresh] of the window in front at this point; null in a transient window, whose
 * menus and dialogs still scroll.
 */
internal val LocalWindowScrollRefresh = staticCompositionLocalOf<WindowScrollRefresh?> { null }

/**
 * The view of the window whose [InkWindow] is nearest above this point, or null. Composition locals
 * flow into `Dialog` and `Popup` content, so comparing it with `LocalView` tells whether the
 * current window has its own installation.
 */
internal val LocalInkWindowView = staticCompositionLocalOf<View?> { null }

/** Whether the current window already has an [InkWindow] installed above this point. */
@Composable
internal fun isInkWindowInstalled(): Boolean = LocalInkWindowView.current === LocalView.current

/**
 * Installs ink's per-window e-ink behavior around [content]: an [dev.sargunv.ink.InkDisplay] bound
 * to the window's view, the window's own [RowBoundaries], system bar icons that contrast with the
 * theme's background, and, with three-button navigation, a band of paper behind the navigation
 * buttons ([NavigationButtonsBand]).
 *
 * Compose renders each window (activity, dialog, popup) into its own view, so every window needs
 * its own installation. Each theme (`InkTheme`) installs one for any window that lacks one, and
 * ink's popups install one for theirs.
 *
 * Other windows (the activity's, a [dev.sargunv.ink.FullScreenWindow]) drawn in a dark theme turn
 * the panel's night mode on while their activity is resumed ([NightModeEffect]). They also route
 * page keys to the paged content in front ([PageKeyRouter], [PageKeysEffect]) and count page turns
 * ([PageTurns]); transient windows leave keys to the window behind them. While they show paged
 * content, the framework's scroll handling is off for them ([WindowScrollRefresh]).
 *
 * @param transientKind for transient windows (dialogs, menus, toasts), a name for logs. While the
 *   window is showing REGAL is turned off, as Onyx's own dialogs do. Null for other windows. No
 *   window gets a full refresh when it opens or closes: like Onyx's own dialogs and menus, it is a
 *   static surface of its own, so the panel's partial update changes only the pixels it covers.
 */
@Composable
internal fun InkWindow(transientKind: String?, content: @Composable () -> Unit) {
  val session = LocalEpdSession.current
  val view = LocalView.current
  val scope = rememberCoroutineScope()
  val display = remember(session, view, scope) { WindowInkDisplay(session, view, scope) }
  val rowBoundaries = remember(view) { RowBoundaries() }
  val pageKeys = remember(view) { if (transientKind == null) PageKeyRouter() else null }
  val pageTurns = remember(view) { PageTurns() }
  val scrollRefresh =
    remember(session, view) {
      if (transientKind == null) WindowScrollRefresh(session, view) else null
    }
  if (pageKeys != null) PageKeysEffect(view, pageKeys)
  // A menu or dialog over a page that turns on the volume keys takes them and does nothing, as
  // Boox's Reader does: neither a page turn behind it nor the system's volume panel over it.
  val behind = LocalPageKeyRouter.current
  if (transientKind != null && behind != null) {
    KeysEffect(view) { event ->
      PageKeyRouter.pageKeyOf(event.keyCode)?.second == true && behind.takesVolumeKeys()
    }
  }
  SystemBarsAppearance()
  if (transientKind == null) NightModeEffect(session, view, dark = !LocalInkColors.current.isLight)
  if (transientKind != null) {
    DisposableEffect(session) {
      session.transientWindowShown("$transientKind shown")
      onDispose { session.transientWindowDismissed("$transientKind dismissed") }
    }
  }
  CompositionLocalProvider(
    LocalWindowInkDisplay provides display,
    LocalInkWindowView provides view,
    LocalRowBoundaries provides rowBoundaries,
    LocalPageKeyRouter provides pageKeys,
    LocalWindowPageTurns provides pageTurns,
    LocalWindowScrollRefresh provides scrollRefresh,
  ) {
    Box(propagateMinConstraints = true) {
      content()
      if (transientKind == null) NavigationButtonsBand()
    }
  }
}

/**
 * Sends [view]'s window's page keys to [router], before the view hierarchy sees them: the window's
 * callback is wrapped, as the activity's own key handling is reached. Compose would otherwise take
 * Page Down and Page Up first, to move focus into the page on the first presses after a touch and
 * then to scroll a focused list by a screen not snapped to rows. A focused text field keeps them
 * (they move its cursor); keys it leaves still reach [router] through an unhandled key listener,
 * which runs after the view hierarchy and before the system takes a volume key as a volume change.
 */
@Composable
private fun PageKeysEffect(view: View, router: PageKeyRouter) {
  KeysEffect(
    view,
    early = { event ->
      PageKeyRouter.pageKeyOf(event.keyCode) != null &&
        !view.onCheckIsTextEditor() &&
        router.onKeyEvent(event)
    },
    late = router::onKeyEvent,
  )
}

/**
 * Offers [view]'s window's key events to [early] before the view hierarchy sees them (where the
 * window has a callback to wrap), and those it leaves to [late] after it, before the system takes a
 * volume key as a volume change. Each returns whether it took the event.
 */
@Composable
private fun KeysEffect(
  view: View,
  late: (KeyEvent) -> Boolean = { false },
  early: (KeyEvent) -> Boolean,
) {
  val currentEarly by rememberUpdatedState(early)
  val currentLate by rememberUpdatedState(late)
  DisposableEffect(view) {
    val listener = OnUnhandledKeyEventListenerCompat { _, event ->
      currentEarly(event) || currentLate(event)
    }
    ViewCompat.addOnUnhandledKeyEventListener(view, listener)
    val window = view.ownWindow()
    val original = window?.callback
    val callback =
      if (window != null && original != null) {
        PageKeysCallback(original) { event -> currentEarly(event) }
      } else {
        null
      }
    if (callback != null) window?.callback = callback
    onDispose {
      ViewCompat.removeOnUnhandledKeyEventListener(view, listener)
      if (callback != null) {
        callback.enabled = false
        if (window?.callback === callback) window.callback = original
      }
    }
  }
}

/** A window callback that offers key events to [onKey] before passing them on to [original]. */
private class PageKeysCallback(
  private val original: Window.Callback,
  private val onKey: (KeyEvent) -> Boolean,
) : Window.Callback by original {
  /** Cleared once the window no longer routes page keys; another callback may still wrap this. */
  var enabled = true

  override fun dispatchKeyEvent(event: KeyEvent): Boolean =
    (enabled && onKey(event)) || original.dispatchKeyEvent(event)
}

/**
 * Turns the panel's night mode on while this window shows a dark theme and its activity is resumed,
 * and off when it pauses, turns light or leaves the composition ([EpdSession.darkWindowShown]).
 *
 * This is what Boox's Reader does in its night mode: it draws the page dark itself and switches the
 * panel to its waveform for light content on a dark page. Boox has no dark mode of its own to
 * follow (no system or per-app setting, and the framework refuses AOSP color inversion), so ink
 * never sees content another layer has inverted; it only tells the panel what it draws. The mode is
 * global to the device, which is why it follows the activity's resumed state: the next app must not
 * draw with it.
 */
@Composable
private fun NightModeEffect(session: EpdSession, view: View, dark: Boolean) {
  DisposableEffect(session, view, dark) {
    val lifecycle = view.findViewTreeLifecycleOwner()?.lifecycle
    if (!dark || lifecycle == null) return@DisposableEffect onDispose {}
    var shown = false
    fun update(resumed: Boolean, reason: String) {
      if (resumed == shown) return
      shown = resumed
      if (resumed) session.darkWindowShown(reason) else session.darkWindowHidden(reason)
    }
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_RESUME -> update(true, "dark window resumed")
        Lifecycle.Event.ON_PAUSE -> update(false, "dark window paused")
        else -> {}
      }
    }
    // Adding the observer replays the events up to the current state, ON_RESUME included.
    lifecycle.addObserver(observer)
    onDispose {
      lifecycle.removeObserver(observer)
      update(false, "dark window gone or turned light")
    }
  }
}

/**
 * Paper behind the three navigation buttons, where the system draws them over the page. From
 * Android 15 apps draw behind the navigation bar, and ink turns off the system's translucent scrim
 * (which dithers on e-ink), so without this a list would scroll under the back, home and recents
 * glyphs. Gesture navigation has no buttons (no tappable inset), so nothing is drawn there. The
 * band never changes, so it adds no panel updates.
 */
@Composable
private fun NavigationButtonsBand() {
  Box(
    Modifier.fillMaxSize()
      .wrapContentHeight(Alignment.Bottom)
      .fillMaxWidth()
      .windowInsetsBottomHeight(WindowInsets.tappableElement)
      .background(LocalInkColors.current.paper),
  )
}

/**
 * Turns off the platform dialog window's enter and exit animations and its dimmed backdrop. Both
 * animate over many frames, which an e-ink panel shows as smearing and ghosting.
 *
 * It also makes the window resize for the keyboard instead of panning. Compose content does not
 * tell the platform it can scroll, so a tall dialog would otherwise slide up under the status bar
 * and behind the keyboard; resized, a dialog's scrollable body shrinks to fit.
 */
@Composable
internal fun StaticDialogWindow() {
  val view = LocalView.current
  SideEffect {
    val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
    window.setWindowAnimations(0)
    window.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    val state = window.attributes.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_STATE
    @Suppress("DEPRECATION") // Still how a window that fits system windows resizes for the IME.
    window.setSoftInputMode(state or WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
  }
}
