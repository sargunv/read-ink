package dev.sargunv.ink.internal

import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import dev.sargunv.ink.FlashDistance
import dev.sargunv.ink.LocalWindowInkDisplay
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
 * Installs ink's per-window e-ink behavior around [content]: a [MotionRefreshController] on the
 * window's nested scroll chain, an [dev.sargunv.ink.InkDisplay] bound to the window's view, and
 * system bar icons that contrast with the theme's background.
 *
 * Compose renders each window (activity, dialog, popup) into its own view with its own nested
 * scroll tree, so every window needs its own installation. [dev.sargunv.ink.InkTheme] installs one
 * for any window that lacks one; ink's dialogs, menus and sheets install one for theirs.
 *
 * @param transientKind for transient windows (dialogs, menus, sheets), a name for logs. While the
 *   window is showing REGAL is turned off, as Onyx's own dialogs do. Null for other windows.
 */
@Composable
internal fun InkWindow(transientKind: String?, content: @Composable () -> Unit) {
  val session = LocalEpdSession.current
  val view = LocalView.current
  val scope = rememberCoroutineScope()
  val flashDistancePx = with(LocalDensity.current) { FlashDistance.toPx() }
  val display =
    remember(session, view, scope, flashDistancePx) {
      WindowInkDisplay(session, view, scope, flashDistancePx)
    }
  DisposableEffect(display) { onDispose { display.dispose() } }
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
  ) {
    Box(Modifier.nestedScroll(display.motion), propagateMinConstraints = true) { content() }
  }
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
