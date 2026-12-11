package dev.sargunv.ink.internal

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat

/**
 * Whether the current theme's page is light, so system bar icons should be dark. Each theme
 * provides it from its own colors; [SystemBarsAppearance] reads it.
 */
internal val LocalLightSystemBars = staticCompositionLocalOf { true }

/**
 * Makes the system bar icons of the current window contrast with the theme's page (see
 * [LocalLightSystemBars]), and turns off the translucent scrim the system may draw behind the bars,
 * so they stay flat and legible.
 *
 * The activity sets the bars once from the device's day/night setting, which need not match the
 * app's theme, and dialog windows that draw behind the bars do not inherit them at all.
 */
@Composable
internal fun SystemBarsAppearance() {
  val view = LocalView.current
  val lightBackground = LocalLightSystemBars.current
  DisposableEffect(view, lightBackground) {
    val window = view.ownWindow()
    if (window != null) {
      WindowCompat.getInsetsController(window, view).apply {
        isAppearanceLightStatusBars = lightBackground
        isAppearanceLightNavigationBars = lightBackground
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isStatusBarContrastEnforced = false
        window.isNavigationBarContrastEnforced = false
      }
    }
    onDispose {}
  }
}

/**
 * The window this view is the content of: a dialog's window, or the activity's. Null for popups,
 * which do not cover the system bars.
 */
internal fun View.ownWindow(): Window? {
  (parent as? DialogWindowProvider)?.let {
    return it.window
  }
  val window = context.findActivity()?.window ?: return null
  return if (rootView === window.decorView) window else null
}

private tailrec fun Context.findActivity(): Activity? =
  when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
  }
