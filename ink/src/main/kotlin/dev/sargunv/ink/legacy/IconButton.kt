package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs
import dev.sargunv.ink.legacy.internal.minimumTouchTargetSize

/**
 * The colors of an [IconButton] in its enabled and disabled states.
 *
 * @property containerColor the background when enabled, usually transparent.
 * @property contentColor the icon color when enabled.
 * @property disabledContainerColor the background when disabled.
 * @property disabledContentColor the icon color when disabled.
 */
@Immutable
public class IconButtonColors(
  public val containerColor: Color,
  public val contentColor: Color,
  public val disabledContainerColor: Color,
  public val disabledContentColor: Color,
) {
  /** Returns a copy of these colors with the given ones replaced. */
  public fun copy(
    containerColor: Color = this.containerColor,
    contentColor: Color = this.contentColor,
    disabledContainerColor: Color = this.disabledContainerColor,
    disabledContentColor: Color = this.disabledContentColor,
  ): IconButtonColors =
    IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  override fun equals(other: Any?): Boolean =
    this === other ||
      (other is IconButtonColors &&
        containerColor == other.containerColor &&
        contentColor == other.contentColor &&
        disabledContainerColor == other.disabledContainerColor &&
        disabledContentColor == other.disabledContentColor)

  override fun hashCode(): Int {
    var result = containerColor.hashCode()
    result = 31 * result + contentColor.hashCode()
    result = 31 * result + disabledContainerColor.hashCode()
    result = 31 * result + disabledContentColor.hashCode()
    return result
  }
}

/**
 * The colors of an [IconToggleButton] in its unchecked, checked and disabled states.
 *
 * @property containerColor the background when unchecked, usually transparent.
 * @property contentColor the icon color when unchecked.
 * @property checkedContainerColor the background when checked.
 * @property checkedContentColor the icon color when checked.
 * @property disabledContainerColor the background when disabled.
 * @property disabledContentColor the icon color when disabled.
 */
@Immutable
public class IconToggleButtonColors(
  public val containerColor: Color,
  public val contentColor: Color,
  public val checkedContainerColor: Color,
  public val checkedContentColor: Color,
  public val disabledContainerColor: Color,
  public val disabledContentColor: Color,
) {
  /** Returns a copy of these colors with the given ones replaced. */
  public fun copy(
    containerColor: Color = this.containerColor,
    contentColor: Color = this.contentColor,
    checkedContainerColor: Color = this.checkedContainerColor,
    checkedContentColor: Color = this.checkedContentColor,
    disabledContainerColor: Color = this.disabledContainerColor,
    disabledContentColor: Color = this.disabledContentColor,
  ): IconToggleButtonColors =
    IconToggleButtonColors(
      containerColor,
      contentColor,
      checkedContainerColor,
      checkedContentColor,
      disabledContainerColor,
      disabledContentColor,
    )

  override fun equals(other: Any?): Boolean =
    this === other ||
      (other is IconToggleButtonColors &&
        containerColor == other.containerColor &&
        contentColor == other.contentColor &&
        checkedContainerColor == other.checkedContainerColor &&
        checkedContentColor == other.checkedContentColor &&
        disabledContainerColor == other.disabledContainerColor &&
        disabledContentColor == other.disabledContentColor)

  override fun hashCode(): Int {
    var result = containerColor.hashCode()
    result = 31 * result + contentColor.hashCode()
    result = 31 * result + checkedContainerColor.hashCode()
    result = 31 * result + checkedContentColor.hashCode()
    result = 31 * result + disabledContainerColor.hashCode()
    result = 31 * result + disabledContentColor.hashCode()
    return result
  }
}

/** Defaults for [IconButton], [OutlinedIconButton] and [IconToggleButton]. */
public object IconButtonDefaults {
  /** The size of the circular button, inside a 48 dp touch target. */
  public val Size: Dp = 40.dp

  /** Transparent, with the current [LocalContentColor] for the icon and gray when disabled. */
  @Composable
  public fun iconButtonColors(
    containerColor: Color = Color.Transparent,
    contentColor: Color = LocalContentColor.current,
    disabledContainerColor: Color = Color.Transparent,
    disabledContentColor: Color = InkTheme.colors.disabled,
  ): IconButtonColors =
    IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  /**
   * The surface color with a dark icon, for [OutlinedIconButton]. Opaque, so the button stays
   * legible over images and other busy content.
   */
  @Composable
  public fun outlinedIconButtonColors(
    containerColor: Color = InkTheme.colors.surface,
    contentColor: Color = InkTheme.colors.onSurface,
    disabledContainerColor: Color = InkTheme.colors.surface,
    disabledContentColor: Color = InkTheme.colors.disabled,
  ): IconButtonColors =
    IconButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  /** The 1 dp ring of an [OutlinedIconButton], gray when disabled. */
  @Composable
  public fun outlinedIconButtonBorder(enabled: Boolean = true): BorderStroke =
    BorderStroke(1.dp, if (enabled) InkTheme.colors.outline else InkTheme.colors.disabled)

  /**
   * Transparent when unchecked and a solid [InkColors.primary] disc with a light icon when checked,
   * the same inversion ink uses for other selected states.
   */
  @Composable
  public fun iconToggleButtonColors(
    containerColor: Color = Color.Transparent,
    contentColor: Color = LocalContentColor.current,
    checkedContainerColor: Color = InkTheme.colors.primary,
    checkedContentColor: Color = InkTheme.colors.onPrimary,
    disabledContainerColor: Color = Color.Transparent,
    disabledContentColor: Color = InkTheme.colors.disabled,
  ): IconToggleButtonColors =
    IconToggleButtonColors(
      containerColor,
      contentColor,
      checkedContainerColor,
      checkedContentColor,
      disabledContainerColor,
      disabledContentColor,
    )
}

/**
 * A circular button holding an [Icon]. While pressed the circle inverts (a black disc with a white
 * glyph in the light theme), instantly and without a ripple.
 *
 * @param onClick called when the button is clicked.
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to input.
 * @param colors the button colors; see [IconButtonDefaults.iconButtonColors].
 * @param interactionSource an optional source of the button's interactions, for observing them.
 * @param content the icon to show.
 */
@Composable
public fun IconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  IconButtonLayout(
    modifier = modifier,
    interaction =
      Modifier.clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
      ),
    shape = CircleShape,
    containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor,
    contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
    border = null,
    content = content,
  )
}

/**
 * An [IconButton] drawn as an opaque disc with a thin ring. Use it where a plain icon button would
 * be lost against its background, such as over a photo, or to give an icon action more weight. Like
 * [IconButton] it inverts while pressed.
 *
 * The ring follows [shape] around the visible button, not the larger touch target. Making the
 * button bigger with `Modifier.size` grows the ring with it.
 *
 * @param onClick called when the button is clicked.
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to input.
 * @param shape the button shape.
 * @param colors the button colors; see [IconButtonDefaults.outlinedIconButtonColors].
 * @param border the ring; see [IconButtonDefaults.outlinedIconButtonBorder].
 * @param interactionSource an optional source of the button's interactions, for observing them.
 * @param content the icon to show.
 */
@Composable
public fun OutlinedIconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = CircleShape,
  colors: IconButtonColors = IconButtonDefaults.outlinedIconButtonColors(),
  border: BorderStroke? = IconButtonDefaults.outlinedIconButtonBorder(enabled),
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  IconButtonLayout(
    modifier = modifier,
    interaction =
      Modifier.clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
      ),
    shape = shape,
    containerColor = if (enabled) colors.containerColor else colors.disabledContainerColor,
    contentColor = if (enabled) colors.contentColor else colors.disabledContentColor,
    border = border,
    content = content,
  )
}

/**
 * An icon button with an on/off state, for actions that stay engaged such as a search or selection
 * mode. When [checked] the button is a solid inverted disc, so the state reads at a glance without
 * relying on color, and the change is instant. Accessibility services announce it as checked or not
 * checked.
 *
 * @param checked whether the button is on.
 * @param onCheckedChange called with the new state when the button is clicked.
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to input.
 * @param colors the button colors; see [IconButtonDefaults.iconToggleButtonColors].
 * @param interactionSource an optional source of the button's interactions, for observing them.
 * @param content the icon to show.
 */
@Composable
public fun IconToggleButton(
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  colors: IconToggleButtonColors = IconButtonDefaults.iconToggleButtonColors(),
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  IconButtonLayout(
    modifier = modifier,
    interaction =
      Modifier.toggleable(
        value = checked,
        onValueChange = onCheckedChange,
        enabled = enabled,
        role = Role.Checkbox,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
      ),
    shape = CircleShape,
    containerColor =
      when {
        !enabled -> colors.disabledContainerColor
        checked -> colors.checkedContainerColor
        else -> colors.containerColor
      },
    contentColor =
      when {
        !enabled -> colors.disabledContentColor
        checked -> colors.checkedContentColor
        else -> colors.contentColor
      },
    border = null,
    content = content,
  )
}

/**
 * The shared box of the icon buttons. [interaction] (the click or toggle handling) is applied after
 * the shape, so press feedback inverts only the visible button and not the touch target around it.
 */
@Composable
private fun IconButtonLayout(
  modifier: Modifier,
  interaction: Modifier,
  shape: Shape,
  containerColor: Color,
  contentColor: Color,
  border: BorderStroke?,
  content: @Composable () -> Unit,
) {
  Box(
    modifier
      .minimumTouchTargetSize()
      .size(IconButtonDefaults.Size)
      .surface(shape, containerColor, border)
      .then(interaction),
    contentAlignment = Alignment.Center,
  ) {
    CompositionLocalProvider(LocalContentColor provides contentColor, content = content)
  }
}

@Preview
@Composable
private fun IconButtonPreview() {
  InkTheme {
    Surface {
      Row {
        IconButton(onClick = {}) { Icon(InkGlyphs.Check, contentDescription = "Done") }
        IconButton(onClick = {}, enabled = false) {
          Icon(InkGlyphs.Check, contentDescription = "Done")
        }
        OutlinedIconButton(onClick = {}) { Icon(InkGlyphs.Check, contentDescription = "Done") }
        IconToggleButton(checked = true, onCheckedChange = {}) {
          Icon(InkGlyphs.Check, contentDescription = "Done")
        }
      }
    }
  }
}
