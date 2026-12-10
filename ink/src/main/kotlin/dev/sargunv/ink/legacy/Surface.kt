package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.isTraversalGroup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * A container that clips [content] to [shape], fills it with [color], and sets [contentColor] for
 * text and icons inside.
 *
 * There is no elevation: on e-ink, shadows and tonal tints render as muddy dithered gray. Separate
 * a surface from its surroundings with a [border] instead. A surface also blocks touches from
 * reaching whatever lies beneath it.
 *
 * @param modifier the [Modifier] for this surface.
 * @param shape the shape to clip to and to draw the background and border in.
 * @param color the background color.
 * @param contentColor the color for content inside; defaults to the theme pair of [color].
 * @param border an optional border, the e-ink substitute for elevation.
 * @param content the content of this surface.
 */
@Composable
public fun Surface(
  modifier: Modifier = Modifier,
  shape: Shape = RectangleShape,
  color: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(color),
  border: BorderStroke? = null,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Box(
      modifier
        .surface(shape, color, border)
        .semantics(mergeDescendants = false) { isTraversalGroup = true }
        .pointerInput(Unit) {},
      propagateMinConstraints = true,
    ) {
      content()
    }
  }
}

/**
 * A clickable [Surface]. While pressed it draws inverted, instantly, instead of showing a ripple.
 * See the non-clickable overload for the other parameters.
 *
 * @param onClick called when the surface is clicked.
 * @param enabled whether the surface responds to input.
 * @param interactionSource an optional source of the surface's interactions, for observing them.
 */
@Composable
public fun Surface(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = RectangleShape,
  color: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(color),
  border: BorderStroke? = null,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  CompositionLocalProvider(LocalContentColor provides contentColor) {
    Box(
      modifier
        .surface(shape, color, border)
        .clickable(
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        ),
      propagateMinConstraints = true,
    ) {
      content()
    }
  }
}

internal fun Modifier.surface(shape: Shape, color: Color, border: BorderStroke?): Modifier =
  this.then(if (border != null) Modifier.border(border, shape) else Modifier)
    .background(color, shape)
    .clip(shape)

@Preview
@Composable
private fun SurfacePreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp)) {
        Surface(
          shape = InkTheme.shapes.medium,
          border = BorderStroke(1.dp, InkTheme.colors.outline),
        ) {
          Text("Bordered surface", Modifier.padding(16.dp))
        }
        Surface(
          onClick = {},
          modifier = Modifier.padding(top = 16.dp),
          shape = InkTheme.shapes.medium,
          color = InkTheme.colors.primary,
        ) {
          Text("Clickable primary surface", Modifier.padding(16.dp))
        }
      }
    }
  }
}
