package dev.sargunv.ink.legacy

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * The color roles of an [InkTheme], named after their Material 3 counterparts where one exists.
 *
 * E-ink panels show a handful of gray levels (16 on most Boox devices), so the palette is
 * monochrome: black, white, and a few grays chosen to land exactly on panel levels so they render
 * without dithering. There are no tonal surfaces, elevation tints, or dynamic colors; separation
 * comes from [outline] borders and [outlineVariant] dividers. Dark themes invert black and white.
 *
 * Avoid alpha-blended colors on top of these roles: partial transparency renders as dithered gray.
 * Use [onSurfaceVariant] for secondary text and [disabled] for inactive content instead.
 *
 * Instances with the same values are equal, so building colors during composition does not
 * invalidate the theme.
 *
 * @property background Behind scrollable content and screens.
 * @property onBackground Text and icons on [background].
 * @property surface Containers such as bars, cards, dialogs, menus and sheets.
 * @property onSurface Primary text and icons on [surface].
 * @property surfaceVariant A light fill to set a region apart without a border, used sparingly.
 * @property onSurfaceVariant Secondary text and icons; still dark enough for comfortable reading.
 * @property primary Filled emphasis: primary buttons, selected chips and switches, indicators.
 * @property onPrimary Text and icons on [primary].
 * @property inverseSurface A container that stands out against [surface], such as a toast.
 * @property inverseOnSurface Text and icons on [inverseSurface].
 * @property outline Borders of components such as buttons, text fields and dialogs.
 * @property outlineVariant Hairline dividers between list items and regions.
 * @property error Error emphasis. Monochrome panels cannot show red, so this is a strong neutral
 *   and components signal errors with weight and borders as well as color.
 * @property onError Text and icons on [error].
 * @property disabled Content and borders of disabled components.
 * @property isDark Whether this is an inverted (light on dark) palette.
 */
@Immutable
public class InkColors(
  public val background: Color,
  public val onBackground: Color,
  public val surface: Color,
  public val onSurface: Color,
  public val surfaceVariant: Color,
  public val onSurfaceVariant: Color,
  public val primary: Color,
  public val onPrimary: Color,
  public val inverseSurface: Color,
  public val inverseOnSurface: Color,
  public val outline: Color,
  public val outlineVariant: Color,
  public val error: Color,
  public val onError: Color,
  public val disabled: Color,
  public val isDark: Boolean,
) {
  /** Returns a copy of these colors with the given roles replaced. */
  public fun copy(
    background: Color = this.background,
    onBackground: Color = this.onBackground,
    surface: Color = this.surface,
    onSurface: Color = this.onSurface,
    surfaceVariant: Color = this.surfaceVariant,
    onSurfaceVariant: Color = this.onSurfaceVariant,
    primary: Color = this.primary,
    onPrimary: Color = this.onPrimary,
    inverseSurface: Color = this.inverseSurface,
    inverseOnSurface: Color = this.inverseOnSurface,
    outline: Color = this.outline,
    outlineVariant: Color = this.outlineVariant,
    error: Color = this.error,
    onError: Color = this.onError,
    disabled: Color = this.disabled,
    isDark: Boolean = this.isDark,
  ): InkColors =
    InkColors(
      background = background,
      onBackground = onBackground,
      surface = surface,
      onSurface = onSurface,
      surfaceVariant = surfaceVariant,
      onSurfaceVariant = onSurfaceVariant,
      primary = primary,
      onPrimary = onPrimary,
      inverseSurface = inverseSurface,
      inverseOnSurface = inverseOnSurface,
      outline = outline,
      outlineVariant = outlineVariant,
      error = error,
      onError = onError,
      disabled = disabled,
      isDark = isDark,
    )

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is InkColors) return false
    return background == other.background &&
      onBackground == other.onBackground &&
      surface == other.surface &&
      onSurface == other.onSurface &&
      surfaceVariant == other.surfaceVariant &&
      onSurfaceVariant == other.onSurfaceVariant &&
      primary == other.primary &&
      onPrimary == other.onPrimary &&
      inverseSurface == other.inverseSurface &&
      inverseOnSurface == other.inverseOnSurface &&
      outline == other.outline &&
      outlineVariant == other.outlineVariant &&
      error == other.error &&
      onError == other.onError &&
      disabled == other.disabled &&
      isDark == other.isDark
  }

  override fun hashCode(): Int {
    var result = background.hashCode()
    result = 31 * result + onBackground.hashCode()
    result = 31 * result + surface.hashCode()
    result = 31 * result + onSurface.hashCode()
    result = 31 * result + surfaceVariant.hashCode()
    result = 31 * result + onSurfaceVariant.hashCode()
    result = 31 * result + primary.hashCode()
    result = 31 * result + onPrimary.hashCode()
    result = 31 * result + inverseSurface.hashCode()
    result = 31 * result + inverseOnSurface.hashCode()
    result = 31 * result + outline.hashCode()
    result = 31 * result + outlineVariant.hashCode()
    result = 31 * result + error.hashCode()
    result = 31 * result + onError.hashCode()
    result = 31 * result + disabled.hashCode()
    result = 31 * result + isDark.hashCode()
    return result
  }

  override fun toString(): String =
    "InkColors(background=$background, onBackground=$onBackground, surface=$surface, " +
      "onSurface=$onSurface, surfaceVariant=$surfaceVariant, onSurfaceVariant=$onSurfaceVariant, " +
      "primary=$primary, onPrimary=$onPrimary, inverseSurface=$inverseSurface, " +
      "inverseOnSurface=$inverseOnSurface, outline=$outline, outlineVariant=$outlineVariant, " +
      "error=$error, onError=$onError, disabled=$disabled, isDark=$isDark)"
}

private val Black = Color(0xFF000000)
private val White = Color(0xFFFFFFFF)

/** Black on white, the native look of an e-ink panel. */
public fun lightInkColors(
  background: Color = White,
  onBackground: Color = Black,
  surface: Color = White,
  onSurface: Color = Black,
  surfaceVariant: Color = Color(0xFFEEEEEE),
  onSurfaceVariant: Color = Color(0xFF444444),
  primary: Color = Black,
  onPrimary: Color = White,
  inverseSurface: Color = Black,
  inverseOnSurface: Color = White,
  outline: Color = Black,
  outlineVariant: Color = Color(0xFF999999),
  error: Color = Black,
  onError: Color = White,
  disabled: Color = Color(0xFF888888),
): InkColors =
  InkColors(
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    primary = primary,
    onPrimary = onPrimary,
    inverseSurface = inverseSurface,
    inverseOnSurface = inverseOnSurface,
    outline = outline,
    outlineVariant = outlineVariant,
    error = error,
    onError = onError,
    disabled = disabled,
    isDark = false,
  )

/** White on black: the light palette inverted, for reading in the dark with a front light. */
public fun darkInkColors(
  background: Color = Black,
  onBackground: Color = White,
  surface: Color = Black,
  onSurface: Color = White,
  surfaceVariant: Color = Color(0xFF222222),
  onSurfaceVariant: Color = Color(0xFFBBBBBB),
  primary: Color = White,
  onPrimary: Color = Black,
  inverseSurface: Color = White,
  inverseOnSurface: Color = Black,
  outline: Color = White,
  outlineVariant: Color = Color(0xFF666666),
  error: Color = White,
  onError: Color = Black,
  disabled: Color = Color(0xFF777777),
): InkColors =
  InkColors(
    background = background,
    onBackground = onBackground,
    surface = surface,
    onSurface = onSurface,
    surfaceVariant = surfaceVariant,
    onSurfaceVariant = onSurfaceVariant,
    primary = primary,
    onPrimary = onPrimary,
    inverseSurface = inverseSurface,
    inverseOnSurface = inverseOnSurface,
    outline = outline,
    outlineVariant = outlineVariant,
    error = error,
    onError = onError,
    disabled = disabled,
    isDark = true,
  )

/**
 * The content color that pairs with [backgroundColor] in these colors, or [Color.Unspecified] if
 * [backgroundColor] is not one of the container roles.
 */
public fun InkColors.contentColorFor(backgroundColor: Color): Color =
  when (backgroundColor) {
    background -> onBackground
    surface -> onSurface
    surfaceVariant -> onSurfaceVariant
    primary -> onPrimary
    inverseSurface -> inverseOnSurface
    error -> onError
    else -> Color.Unspecified
  }

/**
 * The content color that pairs with [backgroundColor] in the current theme, falling back to the
 * current [LocalContentColor] for colors outside the theme.
 */
@Composable
@ReadOnlyComposable
public fun contentColorFor(backgroundColor: Color): Color =
  InkTheme.colors.contentColorFor(backgroundColor).takeOrElse { LocalContentColor.current }

internal val LocalInkColors = staticCompositionLocalOf { lightInkColors() }

@Preview
@Composable
private fun InkColorsPreview() {
  Column {
    for (colors in listOf(lightInkColors(), darkInkColors())) {
      Row(Modifier.background(colors.background).padding(8.dp)) {
        listOf(
            colors.surface to colors.onSurface,
            colors.surfaceVariant to colors.onSurfaceVariant,
            colors.primary to colors.onPrimary,
            colors.outlineVariant to colors.onSurface,
            colors.disabled to colors.onSurface,
          )
          .forEach { (container, content) ->
            Box(
              Modifier.padding(4.dp).size(48.dp).border(1.dp, colors.outline).background(container),
              contentAlignment = Alignment.Center,
            ) {
              BasicText("Aa", style = TextStyle(color = content))
            }
          }
      }
    }
  }
}
