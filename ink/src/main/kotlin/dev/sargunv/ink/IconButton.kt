package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.InkGlyphs
import dev.sargunv.ink.internal.minimumTouchTargetSize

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
)

/** Defaults for [IconButton]. */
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
  Box(
    modifier
      .minimumTouchTargetSize()
      .size(IconButtonDefaults.Size)
      .clip(CircleShape)
      .background(if (enabled) colors.containerColor else colors.disabledContainerColor)
      .clickable(
        onClick = onClick,
        enabled = enabled,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
      ),
    contentAlignment = Alignment.Center,
  ) {
    val contentColor = if (enabled) colors.contentColor else colors.disabledContentColor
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
      }
    }
  }
}
