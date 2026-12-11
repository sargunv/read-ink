package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import dev.sargunv.ink.internal.InkIndication
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.LocalLightSystemBars
import dev.sargunv.ink.internal.isInkWindowInstalled

/**
 * Applies the Paper design system to [content]: [colors], [type] and [stroke], plus the e-ink
 * behaviors every screen should have.
 *
 * Read the current values with [InkTheme.colors], [InkTheme.type], [InkTheme.stroke],
 * [InkTheme.space] and [InkTheme.size]. Nest another `InkTheme` to override part of the theme for a
 * subtree, for example `InkTheme(type = InkTheme.type.copy(boldShift = 1))` around article text;
 * parameters default to the enclosing theme's values. A nested theme with different colors also
 * resets [LocalContentColor] to its [InkColors.ink].
 *
 * Pass values that are stable across recompositions (or equal ones: the theme classes compare by
 * value). Theme values are read throughout the tree, and a changed value recomposes all of it.
 *
 * Besides the theme values, `InkTheme` sets up e-ink behavior for everything inside it:
 * - **Inverted press feedback.** A clickable element is drawn inverted, instantly and as a whole,
 *   while pressed, and for at least 80 ms, instead of showing a ripple. A pure black and white
 *   change is what the panel draws fastest. Components that draw their own pressed state (rows with
 *   [invertedBlock], for instance) pass `indication = null`.
 * - **No overscroll effect.** Lists stop at their edges instead of stretching.
 * - **System bars that follow the theme.** The outermost `InkTheme` of the activity window, and
 *   ink's popups, make the status and navigation bar icons contrast with [InkColors.paper] and
 *   remove the system's translucent scrim behind the bars.
 * - **Static transient windows.** Ink's popups turn the panel's REGAL waveform off while they show,
 *   as Onyx's own dialogs do, and request no refresh when they open or close.
 * - **Panel night mode for dark themes.** While the outermost `InkTheme` of the activity window (or
 *   of a [FullScreenWindow]) is dark and the activity is resumed, the panel draws with its
 *   night-mode waveform for light content on a dark page, as Boox's Reader does in its Night. It is
 *   turned off on pause, when the theme turns light and when the window goes, since it is global to
 *   the device. No pixel changes and no refresh is requested. Boox itself has no dark mode for an
 *   app to follow, so pick [darkInk] from the system's `uiMode` or the user's choice.
 *
 * Refreshing is left to the system and the user's per-app E-ink settings, as in Onyx's own apps:
 * nothing inside `InkTheme` requests a full refresh on its own. See [InkDisplay] for the rare
 * explicit one. On devices without an Onyx e-ink panel the panel calls are no-ops, so the same UI
 * runs anywhere.
 *
 * `InkTheme` draws nothing itself; give the screen a [InkColors.paper] background.
 *
 * The outermost `InkTheme` of a window places [content] in a `Box` that passes its constraints
 * through, so give it a single root layout, as with `setContent`.
 *
 * @param colors the inks; [lightInk] or [darkInk].
 * @param type the type roles and the families they use.
 * @param stroke the stroke widths in device pixels; by default [InkStroke.forDensity] for the
 *   screen.
 * @param content the themed content.
 */
@Composable
public fun InkTheme(
  colors: InkColors = InkTheme.colors,
  type: InkType = InkTheme.type,
  stroke: InkStroke = InkTheme.stroke,
  content: @Composable () -> Unit,
) {
  val installsWindow = !isInkWindowInstalled()
  val providesContentColor = installsWindow || colors != LocalInkColors.current
  val density = LocalDensity.current
  val size = LocalInkSize.current ?: remember(density) { InkSize.forDensity(density) }
  val selectionColors =
    remember(colors) {
      TextSelectionColors(handleColor = colors.ink, backgroundColor = colors.line)
    }
  CompositionLocalProvider(
    LocalInkColors provides colors,
    LocalInkType provides type,
    LocalInkStroke provides stroke,
    LocalInkSize provides size,
    LocalIconStroke provides stroke.iconPx,
    LocalIndication provides PaperIndication,
    LocalOverscrollFactory provides null,
    LocalTextSelectionColors provides selectionColors,
    LocalLightSystemBars provides colors.isLight,
  ) {
    ProvideTextStyle(type.item) {
      val themed: @Composable () -> Unit =
        if (installsWindow) {
          { InkWindow(transientKind = null, content = content) }
        } else {
          content
        }
      if (providesContentColor) {
        CompositionLocalProvider(LocalContentColor provides colors.ink, content = themed)
      } else {
        themed()
      }
    }
  }
}

/** Accessors for the values of the nearest [InkTheme]. */
public object InkTheme {
  /** The current theme's [InkColors]. Inside an [InvertedScope], the inverted colors. */
  public val colors: InkColors
    @Composable @ReadOnlyComposable get() = LocalInkColors.current

  /** The current theme's [InkType]. */
  public val type: InkType
    @Composable @ReadOnlyComposable get() = LocalInkType.current

  /** The current theme's [InkStroke]; outside any theme, [InkStroke.forDensity] for the screen. */
  public val stroke: InkStroke
    @Composable
    @ReadOnlyComposable
    get() = LocalInkStroke.current ?: InkStroke.forDensity(LocalDensity.current)

  /** Paper's [InkSpace]. */
  public val space: InkSpace
    @Composable @ReadOnlyComposable get() = DefaultSpace

  /** Paper's [InkSize] for the screen's density. */
  public val size: InkSize
    @Composable
    @ReadOnlyComposable
    get() = LocalInkSize.current ?: InkSize.forDensity(LocalDensity.current)
}

/**
 * The color for text and glyphs at this point in the hierarchy. [InkTheme] sets it to
 * [InkColors.ink], [InvertedScope] to the inverted ink, and [Text] and [Icon] read it when no color
 * is given.
 */
public val LocalContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Black }

/**
 * The text style [Text] uses by default. [InkTheme] sets it to [InkType.item], and components set
 * the role they need, for example [InkType.action] inside buttons.
 */
public val LocalTextStyle: ProvidableCompositionLocal<TextStyle> =
  compositionLocalOf(structuralEqualityPolicy()) { TextStyle.Default }

/** Merges [value] into the current [LocalTextStyle] for [content]. */
@Composable
public fun ProvideTextStyle(value: TextStyle, content: @Composable () -> Unit) {
  val merged = LocalTextStyle.current.merge(value)
  CompositionLocalProvider(LocalTextStyle provides merged, content = content)
}

/**
 * Draws [content] as the inside of an inverted element, such as a pressed row, button or menu item:
 * [InkTheme.colors] become [InkColors.inverted] (paper on ink) and [LocalContentColor] the inverted
 * ink, so every part of the content, gray text included, knocks out cleanly in [InkColors.paper].
 *
 * The element draws its own ink background (for a row, [invertedBlock]). Because the colors
 * themselves change, nothing is blended, so the result is exactly two panel levels, the fastest
 * update an e-ink panel can draw.
 *
 * Toggling [inverted] keeps [content] composed, with its remembered state (an image request, for
 * instance): only the colors it reads change. Content that must not invert, such as a photo, can
 * provide the page's colors again with [UninvertedScope].
 *
 * @param inverted whether to invert; pass the element's pressed or selected state. When false,
 *   [content] is drawn with the current colors.
 * @param content the element's content.
 */
@Composable
public fun InvertedScope(inverted: Boolean = true, content: @Composable () -> Unit) {
  // The same structure either way, so a press never disposes and recreates the content's state.
  val base = LocalInkColors.current
  val colors = if (inverted) base.inverted() else base
  CompositionLocalProvider(
    LocalInkColors provides colors,
    LocalContentColor provides colors.ink,
    LocalPageColors provides (LocalPageColors.current ?: base),
    content = content,
  )
}

/**
 * Draws [content] with the colors of the page around the nearest [InvertedScope], for content of an
 * inverted element that keeps its own look, such as a photo in a pressed row. Outside an inverted
 * scope it changes nothing.
 */
@Composable
public fun UninvertedScope(content: @Composable () -> Unit) {
  val page = LocalPageColors.current ?: LocalInkColors.current
  CompositionLocalProvider(
    LocalInkColors provides page,
    LocalContentColor provides page.ink,
    content = content,
  )
}

internal val LocalInkColors = staticCompositionLocalOf { lightInk() }

internal val LocalInkType = staticCompositionLocalOf { InkType() }

/** The colors around the outermost [InvertedScope]; null outside any. */
internal val LocalPageColors = staticCompositionLocalOf<InkColors?> { null }

/** Null outside any [InkTheme], where strokes come from the density. */
internal val LocalInkStroke = staticCompositionLocalOf<InkStroke?> { null }

/** Null outside any [InkTheme], where sizes come from the density. */
internal val LocalInkSize = staticCompositionLocalOf<InkSize?> { null }

private val DefaultSpace = InkSpace()

private val PaperIndication = InkIndication(LocalContentColor)
