package dev.sargunv.ink.legacy

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Defaults for [HorizontalDivider] and [VerticalDivider]. */
public object DividerDefaults {
  /** A single physical pixel, the crispest line the panel can draw. */
  public val Thickness: Dp = Dp.Hairline

  /** The default divider color. */
  public val color: Color
    @Composable get() = InkTheme.colors.outlineVariant
}

/**
 * A horizontal line that separates content. Hairline dividers are the main way to structure a
 * screen on e-ink, in place of tonal surfaces and shadows.
 *
 * @param modifier the [Modifier] for this divider.
 * @param thickness the line thickness; [Dp.Hairline] is one physical pixel.
 * @param color the line color.
 */
@Composable
public fun HorizontalDivider(
  modifier: Modifier = Modifier,
  thickness: Dp = DividerDefaults.Thickness,
  color: Color = DividerDefaults.color,
) {
  Row(modifier.fillMaxWidth().height(resolve(thickness)).background(color)) {}
}

/**
 * A vertical line that separates content. See [HorizontalDivider].
 *
 * @param modifier the [Modifier] for this divider.
 * @param thickness the line thickness; [Dp.Hairline] is one physical pixel.
 * @param color the line color.
 */
@Composable
public fun VerticalDivider(
  modifier: Modifier = Modifier,
  thickness: Dp = DividerDefaults.Thickness,
  color: Color = DividerDefaults.color,
) {
  Column(modifier.fillMaxHeight().width(resolve(thickness)).background(color)) {}
}

@Composable
private fun resolve(thickness: Dp): Dp =
  if (thickness == Dp.Hairline) with(LocalDensity.current) { 1.toDp() } else thickness

@Preview
@Composable
private fun DividerPreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp)) {
        Text("Above")
        HorizontalDivider(Modifier.padding(vertical = 8.dp))
        Row(Modifier.height(24.dp)) {
          Text("Left")
          VerticalDivider(Modifier.padding(horizontal = 8.dp))
          Text("Right")
        }
      }
    }
  }
}
