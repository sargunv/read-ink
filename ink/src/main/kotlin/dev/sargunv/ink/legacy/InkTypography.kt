package dev.sargunv.ink.legacy

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The type scale of an [InkTheme], with Material 3's role names and sizes.
 *
 * Weights run one step heavier than Material's defaults (body text is medium, titles and labels are
 * semibold): thin strokes lose contrast on e-ink, especially under a front light.
 *
 * Use [withFontFamily] to apply a custom or downloaded font to every role. Instances with the same
 * styles are equal, so building typography during composition does not invalidate the theme.
 */
@Immutable
public class InkTypography(
  public val displayLarge: TextStyle = style(57, 64, -0.25, FontWeight.Medium),
  public val displayMedium: TextStyle = style(45, 52, 0.0, FontWeight.Medium),
  public val displaySmall: TextStyle = style(36, 44, 0.0, FontWeight.Medium),
  public val headlineLarge: TextStyle = style(32, 40, 0.0, FontWeight.Medium),
  public val headlineMedium: TextStyle = style(28, 36, 0.0, FontWeight.Medium),
  public val headlineSmall: TextStyle = style(24, 32, 0.0, FontWeight.Medium),
  public val titleLarge: TextStyle = style(22, 28, 0.0, FontWeight.SemiBold),
  public val titleMedium: TextStyle = style(16, 24, 0.15, FontWeight.SemiBold),
  public val titleSmall: TextStyle = style(14, 20, 0.1, FontWeight.SemiBold),
  public val bodyLarge: TextStyle = style(16, 24, 0.5, FontWeight.Medium),
  public val bodyMedium: TextStyle = style(14, 20, 0.25, FontWeight.Medium),
  public val bodySmall: TextStyle = style(12, 16, 0.4, FontWeight.Medium),
  public val labelLarge: TextStyle = style(14, 20, 0.1, FontWeight.SemiBold),
  public val labelMedium: TextStyle = style(12, 16, 0.5, FontWeight.SemiBold),
  public val labelSmall: TextStyle = style(11, 16, 0.5, FontWeight.SemiBold),
) {
  /** Returns a copy of this typography with the given styles replaced. */
  public fun copy(
    displayLarge: TextStyle = this.displayLarge,
    displayMedium: TextStyle = this.displayMedium,
    displaySmall: TextStyle = this.displaySmall,
    headlineLarge: TextStyle = this.headlineLarge,
    headlineMedium: TextStyle = this.headlineMedium,
    headlineSmall: TextStyle = this.headlineSmall,
    titleLarge: TextStyle = this.titleLarge,
    titleMedium: TextStyle = this.titleMedium,
    titleSmall: TextStyle = this.titleSmall,
    bodyLarge: TextStyle = this.bodyLarge,
    bodyMedium: TextStyle = this.bodyMedium,
    bodySmall: TextStyle = this.bodySmall,
    labelLarge: TextStyle = this.labelLarge,
    labelMedium: TextStyle = this.labelMedium,
    labelSmall: TextStyle = this.labelSmall,
  ): InkTypography =
    InkTypography(
      displayLarge = displayLarge,
      displayMedium = displayMedium,
      displaySmall = displaySmall,
      headlineLarge = headlineLarge,
      headlineMedium = headlineMedium,
      headlineSmall = headlineSmall,
      titleLarge = titleLarge,
      titleMedium = titleMedium,
      titleSmall = titleSmall,
      bodyLarge = bodyLarge,
      bodyMedium = bodyMedium,
      bodySmall = bodySmall,
      labelLarge = labelLarge,
      labelMedium = labelMedium,
      labelSmall = labelSmall,
    )

  /** Returns a copy of this typography with every style transformed by [transform]. */
  public fun map(transform: (TextStyle) -> TextStyle): InkTypography =
    InkTypography(
      displayLarge = transform(displayLarge),
      displayMedium = transform(displayMedium),
      displaySmall = transform(displaySmall),
      headlineLarge = transform(headlineLarge),
      headlineMedium = transform(headlineMedium),
      headlineSmall = transform(headlineSmall),
      titleLarge = transform(titleLarge),
      titleMedium = transform(titleMedium),
      titleSmall = transform(titleSmall),
      bodyLarge = transform(bodyLarge),
      bodyMedium = transform(bodyMedium),
      bodySmall = transform(bodySmall),
      labelLarge = transform(labelLarge),
      labelMedium = transform(labelMedium),
      labelSmall = transform(labelSmall),
    )

  /** Returns a copy of this typography that sets every style in [fontFamily]. */
  public fun withFontFamily(fontFamily: FontFamily): InkTypography = map {
    it.copy(fontFamily = fontFamily)
  }

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is InkTypography) return false
    return displayLarge == other.displayLarge &&
      displayMedium == other.displayMedium &&
      displaySmall == other.displaySmall &&
      headlineLarge == other.headlineLarge &&
      headlineMedium == other.headlineMedium &&
      headlineSmall == other.headlineSmall &&
      titleLarge == other.titleLarge &&
      titleMedium == other.titleMedium &&
      titleSmall == other.titleSmall &&
      bodyLarge == other.bodyLarge &&
      bodyMedium == other.bodyMedium &&
      bodySmall == other.bodySmall &&
      labelLarge == other.labelLarge &&
      labelMedium == other.labelMedium &&
      labelSmall == other.labelSmall
  }

  override fun hashCode(): Int {
    var result = displayLarge.hashCode()
    result = 31 * result + displayMedium.hashCode()
    result = 31 * result + displaySmall.hashCode()
    result = 31 * result + headlineLarge.hashCode()
    result = 31 * result + headlineMedium.hashCode()
    result = 31 * result + headlineSmall.hashCode()
    result = 31 * result + titleLarge.hashCode()
    result = 31 * result + titleMedium.hashCode()
    result = 31 * result + titleSmall.hashCode()
    result = 31 * result + bodyLarge.hashCode()
    result = 31 * result + bodyMedium.hashCode()
    result = 31 * result + bodySmall.hashCode()
    result = 31 * result + labelLarge.hashCode()
    result = 31 * result + labelMedium.hashCode()
    result = 31 * result + labelSmall.hashCode()
    return result
  }

  override fun toString(): String =
    "InkTypography(displayLarge=$displayLarge, displayMedium=$displayMedium, " +
      "displaySmall=$displaySmall, headlineLarge=$headlineLarge, " +
      "headlineMedium=$headlineMedium, headlineSmall=$headlineSmall, titleLarge=$titleLarge, " +
      "titleMedium=$titleMedium, titleSmall=$titleSmall, bodyLarge=$bodyLarge, " +
      "bodyMedium=$bodyMedium, bodySmall=$bodySmall, labelLarge=$labelLarge, " +
      "labelMedium=$labelMedium, labelSmall=$labelSmall)"
}

private fun style(size: Int, lineHeight: Int, tracking: Double, weight: FontWeight): TextStyle =
  TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = trackingOf(tracking, size),
  )

/** Converts Material-style tracking in sp to em, so it scales with custom font sizes. */
private fun trackingOf(trackingSp: Double, sizeSp: Int): TextUnit =
  (trackingSp / sizeSp).toFloat().em

internal val LocalInkTypography = staticCompositionLocalOf { InkTypography() }
