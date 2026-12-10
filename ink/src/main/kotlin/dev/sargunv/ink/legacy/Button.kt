package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs
import dev.sargunv.ink.legacy.internal.minimumTouchTargetSize

/**
 * The colors of a button in its enabled and disabled states.
 *
 * @property containerColor the background when enabled.
 * @property contentColor text and icons when enabled.
 * @property disabledContainerColor the background when disabled.
 * @property disabledContentColor text and icons when disabled.
 */
@Immutable
public class ButtonColors(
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
  ): ButtonColors =
    ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  internal fun containerColor(enabled: Boolean) =
    if (enabled) containerColor else disabledContainerColor

  internal fun contentColor(enabled: Boolean) = if (enabled) contentColor else disabledContentColor

  override fun equals(other: Any?): Boolean =
    this === other ||
      (other is ButtonColors &&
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

/** Defaults for [Button], [OutlinedButton] and [TextButton]. */
public object ButtonDefaults {
  /** Padding inside [Button] and [OutlinedButton]. */
  public val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 8.dp)

  /** Padding inside a [Button] or [OutlinedButton] that starts with an icon. */
  public val ButtonWithIconContentPadding: PaddingValues =
    PaddingValues(start = 16.dp, top = 8.dp, end = 24.dp, bottom = 8.dp)

  /** Padding inside [TextButton]. */
  public val TextButtonContentPadding: PaddingValues =
    PaddingValues(horizontal = 12.dp, vertical = 8.dp)

  /** The minimum width of a button. */
  public val MinWidth: Dp = 64.dp

  /** The minimum visual height of a button. The touch target is at least 48 dp regardless. */
  public val MinHeight: Dp = 40.dp

  /** The size of an icon inside a button. */
  public val IconSize: Dp = 18.dp

  /** The space between an icon and the label inside a button. */
  public val IconSpacing: Dp = 8.dp

  /** The default button shape. */
  public val shape: Shape
    @Composable get() = InkTheme.shapes.small

  /** Solid [InkColors.primary] when enabled; a light fill with gray content when disabled. */
  @Composable
  public fun buttonColors(
    containerColor: Color = InkTheme.colors.primary,
    contentColor: Color = InkTheme.colors.onPrimary,
    disabledContainerColor: Color = InkTheme.colors.surfaceVariant,
    disabledContentColor: Color = InkTheme.colors.disabled,
  ): ButtonColors =
    ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  /** The surface color with dark content, for [OutlinedButton]. */
  @Composable
  public fun outlinedButtonColors(
    containerColor: Color = InkTheme.colors.surface,
    contentColor: Color = InkTheme.colors.onSurface,
    disabledContainerColor: Color = InkTheme.colors.surface,
    disabledContentColor: Color = InkTheme.colors.disabled,
  ): ButtonColors =
    ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  /** Transparent with [InkColors.primary] content, for [TextButton]. */
  @Composable
  public fun textButtonColors(
    containerColor: Color = Color.Transparent,
    contentColor: Color = InkTheme.colors.primary,
    disabledContainerColor: Color = Color.Transparent,
    disabledContentColor: Color = InkTheme.colors.disabled,
  ): ButtonColors =
    ButtonColors(containerColor, contentColor, disabledContainerColor, disabledContentColor)

  /** The 1 dp border of an [OutlinedButton], gray when disabled. */
  @Composable
  public fun outlinedButtonBorder(enabled: Boolean = true): BorderStroke =
    BorderStroke(1.dp, if (enabled) InkTheme.colors.outline else InkTheme.colors.disabled)
}

/**
 * A filled button for the main action of a screen or dialog: solid black with a white label in the
 * light theme. While pressed it inverts, instantly, with no ripple or shape change.
 *
 * @param onClick called when the button is clicked.
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to input; disabled buttons use gray colors, not alpha.
 * @param shape the button shape.
 * @param colors the button colors; see [ButtonDefaults.buttonColors].
 * @param border an optional border.
 * @param contentPadding padding around [content].
 * @param interactionSource an optional source of the button's interactions, for observing them.
 * @param content the button content, usually a [Text] and optionally a leading [Icon].
 */
@Composable
public fun Button(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = ButtonDefaults.shape,
  colors: ButtonColors = ButtonDefaults.buttonColors(),
  border: BorderStroke? = null,
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable RowScope.() -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.minimumTouchTargetSize(),
    enabled = enabled,
    shape = shape,
    color = colors.containerColor(enabled),
    contentColor = colors.contentColor(enabled),
    border = border,
    interactionSource = interactionSource,
  ) {
    ProvideTextStyle(InkTheme.typography.labelLarge) {
      Row(
        Modifier.defaultMinSize(ButtonDefaults.MinWidth, ButtonDefaults.MinHeight)
          .padding(contentPadding),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
      )
    }
  }
}

/**
 * A button with a 1 dp outline and no fill, for secondary actions next to a [Button]. Outlines are
 * the natural e-ink way to mark a control without a large dark area. See [Button] for parameters.
 */
@Composable
public fun OutlinedButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = ButtonDefaults.shape,
  colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
  border: BorderStroke? = ButtonDefaults.outlinedButtonBorder(enabled),
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable RowScope.() -> Unit,
) {
  Button(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    shape = shape,
    colors = colors,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
  )
}

/**
 * A text-only button for low-emphasis actions, such as the confirm and dismiss actions of a dialog.
 * See [Button] for parameters.
 */
@Composable
public fun TextButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = ButtonDefaults.shape,
  colors: ButtonColors = ButtonDefaults.textButtonColors(),
  border: BorderStroke? = null,
  contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable RowScope.() -> Unit,
) {
  Button(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    shape = shape,
    colors = colors,
    border = border,
    contentPadding = contentPadding,
    interactionSource = interactionSource,
    content = content,
  )
}

@Preview
@Composable
private fun ButtonPreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(onClick = {}) { Text("Button") }
        Button(onClick = {}, contentPadding = ButtonDefaults.ButtonWithIconContentPadding) {
          Icon(InkGlyphs.Check, contentDescription = null, Modifier.size(ButtonDefaults.IconSize))
          Spacer(Modifier.size(ButtonDefaults.IconSpacing))
          Text("With icon")
        }
        Button(onClick = {}, enabled = false) { Text("Disabled") }
        OutlinedButton(onClick = {}) { Text("Outlined") }
        OutlinedButton(onClick = {}, enabled = false) { Text("Outlined disabled") }
        TextButton(onClick = {}) { Text("Text button") }
        TextButton(onClick = {}, enabled = false) { Text("Text disabled") }
      }
    }
  }
}
