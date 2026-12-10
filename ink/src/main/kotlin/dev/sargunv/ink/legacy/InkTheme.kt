package dev.sargunv.ink.legacy

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.luminance
import dev.sargunv.ink.InkDisplay
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.internal.InkIndication
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.LocalLightSystemBars
import dev.sargunv.ink.internal.isInkWindowInstalled

/**
 * Applies the ink design system to [content]: monochrome [colors], [typography] and [shapes], plus
 * the e-ink behaviors every screen should have.
 *
 * Read the current values with [InkTheme.colors], [InkTheme.typography] and [InkTheme.shapes]. Nest
 * another `InkTheme` to override part of the theme for a subtree; parameters default to the
 * enclosing theme's values. A nested theme with different colors also resets [LocalContentColor] to
 * its `onBackground`, so text inside it is readable without a [Surface].
 *
 * Pass values that are stable across recompositions (or equal ones: the theme classes compare by
 * value). Theme values are read throughout the tree, and a changed value recomposes all of it.
 *
 * Besides the theme values, `InkTheme` sets up e-ink behavior for everything inside it:
 * - **Static press feedback.** Clickable elements invert while pressed instead of showing a ripple.
 * - **No overscroll effect.** Lists stop at their edges instead of stretching.
 * - **System bars that follow the theme.** The outermost `InkTheme` of the activity window, and
 *   ink's dialogs and sheets, make the status and navigation bar icons contrast with
 *   [InkColors.background] and remove the system's translucent scrim behind the bars, whatever the
 *   device's own day/night setting.
 *
 * Refreshing is left to the system and the user's per-app E-ink settings, as in Onyx's own apps:
 * nothing inside `InkTheme` requests a full refresh on its own. See [InkDisplay] for the rare
 * explicit one.
 *
 * On devices without an Onyx e-ink panel the panel calls are no-ops, so the same UI runs anywhere.
 * Ink's own windows (dialogs, menus, sheets) set up the same behavior for themselves. Content in a
 * plain `Dialog` or `Popup` gets its own [LocalInkDisplay] only if it is wrapped in an `InkTheme`
 * of its own; prefer ink's components for new windows.
 *
 * The outermost `InkTheme` of a window places [content] in a `Box` that passes its constraints
 * through, so give it a single root layout, as with `setContent`.
 */
@Composable
public fun InkTheme(
  colors: InkColors = InkTheme.colors,
  typography: InkTypography = InkTheme.typography,
  shapes: InkShapes = InkTheme.shapes,
  content: @Composable () -> Unit,
) {
  val installsWindow = !isInkWindowInstalled()
  val providesContentColor = installsWindow || colors != LocalInkColors.current
  val selectionColors =
    remember(colors) {
      TextSelectionColors(handleColor = colors.primary, backgroundColor = colors.outlineVariant)
    }
  CompositionLocalProvider(
    LocalInkColors provides colors,
    LocalInkTypography provides typography,
    LocalInkShapes provides shapes,
    LocalIndication provides LegacyIndication,
    LocalOverscrollFactory provides null,
    LocalTextSelectionColors provides selectionColors,
    LocalLightSystemBars provides (colors.background.luminance() > 0.5f),
  ) {
    ProvideTextStyle(typography.bodyLarge) {
      val themed: @Composable () -> Unit =
        if (installsWindow) {
          { InkWindow(transientKind = null, content = content) }
        } else {
          content
        }
      if (providesContentColor) {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground, content = themed)
      } else {
        themed()
      }
    }
  }
}

/** Accessors for the values of the nearest [InkTheme]. */
public object InkTheme {
  /** The current theme's [InkColors]. */
  public val colors: InkColors
    @Composable @ReadOnlyComposable get() = LocalInkColors.current

  /** The current theme's [InkTypography]. */
  public val typography: InkTypography
    @Composable @ReadOnlyComposable get() = LocalInkTypography.current

  /** The current theme's [InkShapes]. */
  public val shapes: InkShapes
    @Composable @ReadOnlyComposable get() = LocalInkShapes.current
}

private val LegacyIndication = InkIndication(LocalContentColor)
