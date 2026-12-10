package dev.sargunv.ink

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Defaults for [OutlinedCard]. */
public object CardDefaults {
  /** The default card shape, the theme's largest corner radius. */
  public val shape: Shape
    @Composable get() = InkTheme.shapes.extraLarge

  /** The 1 dp border of an [OutlinedCard]. */
  @Composable
  public fun outlinedCardBorder(): BorderStroke = BorderStroke(1.dp, InkTheme.colors.outline)
}

/**
 * A container that groups related content on a [InkColors.surface] background, set apart by a
 * hairline border instead of the elevation or tonal fill a Material card would use (both render as
 * dithered gray on e-ink). Content is laid out in a column.
 *
 * @param modifier the [Modifier] for this card.
 * @param shape the card shape, used to clip the content and draw the border.
 * @param border the border; see [CardDefaults.outlinedCardBorder].
 * @param content the content of the card.
 */
@Composable
public fun OutlinedCard(
  modifier: Modifier = Modifier,
  shape: Shape = CardDefaults.shape,
  border: BorderStroke = CardDefaults.outlinedCardBorder(),
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = InkTheme.colors
  CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
    Column(modifier.surface(shape, colors.surface, border), content = content)
  }
}

/**
 * A clickable [OutlinedCard]. While pressed the whole card draws inverted, instantly, so prefer it
 * for small cards; a large card is better left static with its own buttons inside. See the
 * non-clickable overload for the other parameters.
 *
 * @param onClick called when the card is clicked.
 * @param enabled whether the card responds to input.
 * @param interactionSource an optional source of the card's interactions, for observing them.
 */
@Composable
public fun OutlinedCard(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  shape: Shape = CardDefaults.shape,
  border: BorderStroke = CardDefaults.outlinedCardBorder(),
  interactionSource: MutableInteractionSource? = null,
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = InkTheme.colors
  CompositionLocalProvider(LocalContentColor provides colors.onSurface) {
    Column(
      modifier
        .surface(shape, colors.surface, border)
        .clickable(
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          enabled = enabled,
          role = Role.Button,
          onClick = onClick,
        ),
      content = content,
    )
  }
}

@Preview
@Composable
private fun OutlinedCardPreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp)) {
        OutlinedCard {
          Text("Outlined card", Modifier.padding(16.dp), style = InkTheme.typography.titleMedium)
          Text("Grouped content", Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp))
        }
        OutlinedCard(onClick = {}, modifier = Modifier.padding(top = 16.dp)) {
          Text("Clickable card", Modifier.padding(16.dp))
        }
      }
    }
  }
}
