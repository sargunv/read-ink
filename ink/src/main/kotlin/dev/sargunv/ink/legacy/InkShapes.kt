package dev.sargunv.ink.legacy

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp

/**
 * Corner shapes of an [InkTheme], from smallest to largest, named like Material 3's.
 *
 * Boox's own UI uses nearly square corners, and outlines carry more of the design than fills, so
 * the default radii are small: 2, 4, 6, 8 and 12 dp. Instances with the same shapes are equal.
 *
 * @property extraSmall Tiny elements such as badges and text field outlines.
 * @property small Buttons, chips and menus.
 * @property medium Cards.
 * @property large Floating action buttons and bottom sheets.
 * @property extraLarge Dialogs.
 */
@Immutable
public class InkShapes(
  public val extraSmall: CornerBasedShape = RoundedCornerShape(2.dp),
  public val small: CornerBasedShape = RoundedCornerShape(4.dp),
  public val medium: CornerBasedShape = RoundedCornerShape(6.dp),
  public val large: CornerBasedShape = RoundedCornerShape(8.dp),
  public val extraLarge: CornerBasedShape = RoundedCornerShape(12.dp),
) {
  /** Returns a copy of these shapes with the given ones replaced. */
  public fun copy(
    extraSmall: CornerBasedShape = this.extraSmall,
    small: CornerBasedShape = this.small,
    medium: CornerBasedShape = this.medium,
    large: CornerBasedShape = this.large,
    extraLarge: CornerBasedShape = this.extraLarge,
  ): InkShapes = InkShapes(extraSmall, small, medium, large, extraLarge)

  override fun equals(other: Any?): Boolean {
    if (this === other) return true
    if (other !is InkShapes) return false
    return extraSmall == other.extraSmall &&
      small == other.small &&
      medium == other.medium &&
      large == other.large &&
      extraLarge == other.extraLarge
  }

  override fun hashCode(): Int {
    var result = extraSmall.hashCode()
    result = 31 * result + small.hashCode()
    result = 31 * result + medium.hashCode()
    result = 31 * result + large.hashCode()
    result = 31 * result + extraLarge.hashCode()
    return result
  }

  override fun toString(): String =
    "InkShapes(extraSmall=$extraSmall, small=$small, medium=$medium, large=$large, " +
      "extraLarge=$extraLarge)"
}

internal val LocalInkShapes = staticCompositionLocalOf { InkShapes() }
