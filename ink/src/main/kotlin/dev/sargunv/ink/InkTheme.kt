package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import dev.sargunv.ink.internal.InkIndication
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.LocalInkWindowInstalled

/**
 * Applies the ink design system to [content]: monochrome [colors], [typography] and [shapes], plus
 * the e-ink behaviors every screen should have.
 *
 * Read the current values with [InkTheme.colors], [InkTheme.typography] and [InkTheme.shapes]. Nest
 * another `InkTheme` to override part of the theme for a subtree; parameters default to the
 * enclosing theme's values.
 *
 * Besides the theme values, `InkTheme` sets up e-ink behavior for everything inside it:
 * - **Static press feedback.** Clickable elements invert while pressed instead of showing a ripple.
 * - **No overscroll effect.** Lists stop at their edges instead of stretching.
 * - **Fast mode while scrolling.** The outermost `InkTheme` of a window watches every scrollable
 *   inside it. Once content moves a few pixels the panel switches to its fast waveform, and about a
 *   second after scrolling stops it returns to normal and flashes once to clear ghosting. It backs
 *   off when the user or system already chose a fast refresh mode.
 *
 * On devices without an Onyx e-ink panel the panel calls are no-ops, so the same UI runs anywhere.
 * Ink's own windows (dialogs, menus, sheets) set up the same behavior for themselves; content in a
 * plain `Dialog` or `Popup` does not get fast mode, so prefer ink's components for new windows.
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
  val selectionColors =
    remember(colors) {
      TextSelectionColors(
        handleColor = colors.primary,
        backgroundColor = if (colors.isDark) Color(0xFF555555) else Color(0xFFBBBBBB),
      )
    }
  CompositionLocalProvider(
    LocalInkColors provides colors,
    LocalInkTypography provides typography,
    LocalInkShapes provides shapes,
    LocalIndication provides InkIndication,
    LocalOverscrollFactory provides null,
    LocalTextSelectionColors provides selectionColors,
  ) {
    ProvideTextStyle(typography.bodyLarge) {
      if (LocalInkWindowInstalled.current) {
        content()
      } else {
        CompositionLocalProvider(LocalContentColor provides colors.onBackground) {
          InkWindow(transientKind = null, content = content)
        }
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
