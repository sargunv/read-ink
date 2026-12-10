package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs

/** Defaults for [FloatingActionButton] and [ExtendedFloatingActionButton]. */
public object FloatingActionButtonDefaults {
  /** The size of a [FloatingActionButton]. */
  public val Size: Dp = 56.dp

  /** The default shape. */
  public val shape: Shape
    @Composable get() = InkTheme.shapes.large

  /** The default border, which stands in for the shadow a floating button has elsewhere. */
  @Composable public fun border(): BorderStroke = BorderStroke(2.dp, InkTheme.colors.outline)
}

/**
 * A prominent button that floats above content, usually placed by [Scaffold].
 *
 * It has a 2 dp border instead of a shadow, and appears and disappears instantly. Floating buttons
 * cover content and stay put while it scrolls underneath, which ghosts on e-ink; prefer a top bar
 * action unless the action really is the screen's primary one.
 *
 * @param onClick called when the button is clicked.
 * @param modifier the [Modifier] for this button.
 * @param shape the button shape.
 * @param containerColor the background color.
 * @param contentColor the icon color.
 * @param border the border; null for none.
 * @param interactionSource an optional source of the button's interactions, for observing them.
 * @param content the button content, usually an [Icon].
 */
@Composable
public fun FloatingActionButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  shape: Shape = FloatingActionButtonDefaults.shape,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  border: BorderStroke? = FloatingActionButtonDefaults.border(),
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
    shape = shape,
    color = containerColor,
    contentColor = contentColor,
    border = border,
    interactionSource = interactionSource,
  ) {
    Box(
      Modifier.defaultMinSize(FloatingActionButtonDefaults.Size, FloatingActionButtonDefaults.Size),
      contentAlignment = Alignment.Center,
    ) {
      content()
    }
  }
}

/**
 * A [FloatingActionButton] with a text label next to its icon. When [expanded] is false only the
 * icon shows; the change is instant. See [FloatingActionButton] for the other parameters.
 *
 * @param text the label.
 * @param icon the leading icon.
 * @param expanded whether to show the label.
 */
@Composable
public fun ExtendedFloatingActionButton(
  text: @Composable () -> Unit,
  icon: @Composable () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  expanded: Boolean = true,
  shape: Shape = FloatingActionButtonDefaults.shape,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  border: BorderStroke? = FloatingActionButtonDefaults.border(),
  interactionSource: MutableInteractionSource? = null,
) {
  FloatingActionButton(
    onClick = onClick,
    modifier = modifier,
    shape = shape,
    containerColor = containerColor,
    contentColor = contentColor,
    border = border,
    interactionSource = interactionSource,
  ) {
    Row(
      Modifier.padding(horizontal = if (expanded) 16.dp else 0.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      icon()
      if (expanded) {
        Spacer(Modifier.width(12.dp))
        ProvideTextStyle(InkTheme.typography.labelLarge) { text() }
      }
    }
  }
}

@Preview
@Composable
private fun FloatingActionButtonPreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        FloatingActionButton(onClick = {}) { Icon(InkGlyphs.ArrowDown, contentDescription = null) }
        ExtendedFloatingActionButton(
          text = { Text("Continue") },
          icon = { Icon(InkGlyphs.Check, contentDescription = null, Modifier.size(24.dp)) },
          onClick = {},
        )
      }
    }
  }
}
