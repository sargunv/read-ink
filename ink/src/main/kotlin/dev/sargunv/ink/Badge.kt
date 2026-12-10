package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.InkGlyphs

/**
 * A small status marker: a dot when [content] is null, or a pill holding a short count or label.
 *
 * Badges use solid [InkColors.primary] rather than an error red, which a monochrome panel cannot
 * show, and carry a thin ring in the surface color so they stay distinct on top of dark icons.
 *
 * @param modifier the [Modifier] for this badge.
 * @param containerColor the badge fill.
 * @param contentColor the color of [content].
 * @param content the badge text, usually a short [Text], or null for a dot.
 */
@Composable
public fun Badge(
  modifier: Modifier = Modifier,
  containerColor: Color = InkTheme.colors.primary,
  contentColor: Color = contentColorFor(containerColor),
  content: (@Composable RowScope.() -> Unit)? = null,
) {
  val ring = InkTheme.colors.surface
  if (content == null) {
    Box(
      modifier
        .size(10.dp)
        .clip(CircleShape)
        .background(containerColor)
        .border(1.dp, ring, CircleShape),
    )
  } else {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
      ProvideTextStyle(InkTheme.typography.labelSmall) {
        Row(
          modifier
            .defaultMinSize(minWidth = 18.dp, minHeight = 18.dp)
            .clip(CircleShape)
            .background(containerColor)
            .border(1.dp, ring, CircleShape)
            .padding(horizontal = 5.dp),
          horizontalArrangement = Arrangement.Center,
          verticalAlignment = Alignment.CenterVertically,
          content = content,
        )
      }
    }
  }
}

/**
 * Places [badge] over the top-end corner of [content], usually an [Icon]. The badge overflows the
 * content's bounds and does not change its size.
 *
 * @param badge the badge, usually a [Badge].
 * @param modifier the [Modifier] for this box.
 * @param content the content the badge annotates.
 */
@Composable
public fun BadgedBox(
  badge: @Composable BoxScope.() -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable BoxScope.() -> Unit,
) {
  Layout(
    content = {
      Box(contentAlignment = Alignment.Center, content = content)
      Box(content = badge)
    },
    modifier = modifier,
  ) { measurables, constraints ->
    val contentPlaceable = measurables[0].measure(constraints)
    val badgePlaceable = measurables[1].measure(constraints.copy(minWidth = 0, minHeight = 0))
    val half = badgePlaceable.height / 2
    layout(contentPlaceable.width, contentPlaceable.height) {
      contentPlaceable.placeRelative(0, 0)
      badgePlaceable.placeRelative(contentPlaceable.width - half, -half)
    }
  }
}

@Preview
@Composable
private fun BadgePreview() {
  InkTheme {
    Surface {
      Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
        BadgedBox(badge = { Badge() }) { Icon(InkGlyphs.Check, contentDescription = null) }
        BadgedBox(badge = { Badge { Text("12") } }) {
          Icon(InkGlyphs.Check, contentDescription = null)
        }
      }
    }
  }
}
