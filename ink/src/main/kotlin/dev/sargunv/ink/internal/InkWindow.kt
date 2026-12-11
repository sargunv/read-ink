package dev.sargunv.ink.internal

import android.view.View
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import dev.sargunv.ink.LocalInkColors
import dev.sargunv.ink.LocalRowBoundaries
import dev.sargunv.ink.LocalWindowInkDisplay
import dev.sargunv.ink.RowBoundaries
import dev.sargunv.ink.WindowInkDisplay
import dev.sargunv.ink.internal.epd.EpdSession

/** The panel session ink uses. Tests replace it with one backed by a fake panel. */
internal val LocalEpdSession = staticCompositionLocalOf { EpdSession.Default }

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
  SystemBarsAppearance()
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
  ) {
    Box(propagateMinConstraints = true) {
      content()
      if (transientKind == null) NavigationButtonsBand()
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
