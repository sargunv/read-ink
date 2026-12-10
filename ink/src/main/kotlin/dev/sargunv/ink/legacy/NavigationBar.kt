package dev.sargunv.ink.legacy

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs

/** Defaults for [NavigationBar] and [NavigationBarItem]. */
public object NavigationBarDefaults {
  /** The minimum height of the bar, excluding insets. */
  public val MinHeight: Dp = 64.dp

  /** The insets a navigation bar pads for: the system navigation bar and horizontal cutouts. */
  public val windowInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
}

/**
 * A bar of top-level destinations or filters along the bottom of a screen, with a hairline divider
 * along its top edge. Fill it with [NavigationBarItem]s.
 *
 * @param modifier the [Modifier] for this bar.
 * @param containerColor the background color.
 * @param contentColor the color for item icons and labels.
 * @param windowInsets the insets to pad for.
 * @param showDivider whether to draw the top divider.
 * @param content the items.
 */
@Composable
public fun NavigationBar(
  modifier: Modifier = Modifier,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  windowInsets: WindowInsets = NavigationBarDefaults.windowInsets,
  showDivider: Boolean = true,
  content: @Composable RowScope.() -> Unit,
) {
  Surface(modifier = modifier, color = containerColor, contentColor = contentColor) {
    Column {
      if (showDivider) HorizontalDivider(color = InkTheme.colors.outline)
      Row(
        Modifier.windowInsetsPadding(windowInsets)
          .fillMaxWidth()
          .defaultMinSize(minHeight = NavigationBarDefaults.MinHeight)
          .selectableGroup(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
      )
    }
  }
}

/**
 * A destination in a [NavigationBar].
 *
 * The selected item's icon sits in a solid pill with inverted colors and its label is bold, so the
 * selection reads without color. The indicator moves instantly when the selection changes.
 *
 * @param selected whether this item is selected.
 * @param onClick called when the item is clicked.
 * @param icon the item icon; consider a filled glyph when [selected] and an outlined one otherwise.
 * @param modifier the [Modifier] for this item.
 * @param enabled whether the item responds to input.
 * @param label the item label, styled with `labelMedium`.
 * @param alwaysShowLabel whether to show [label] when not [selected].
 * @param interactionSource an optional source of the item's interactions, for observing them.
 */
@Composable
public fun RowScope.NavigationBarItem(
  selected: Boolean,
  onClick: () -> Unit,
  icon: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  label: (@Composable () -> Unit)? = null,
  alwaysShowLabel: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val colors = InkTheme.colors
  val baseColor = if (enabled) LocalContentColor.current else colors.disabled
  Column(
    modifier
      .selectable(
        selected = selected,
        onClick = onClick,
        enabled = enabled,
        role = Role.Tab,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
      )
      .weight(1f)
      .padding(vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    val indicatorColor = if (enabled) colors.primary else colors.disabled
    Box(
      Modifier.size(width = 64.dp, height = 32.dp)
        .clip(CircleShape)
        .then(if (selected) Modifier.background(indicatorColor) else Modifier),
      contentAlignment = Alignment.Center,
    ) {
      CompositionLocalProvider(
        LocalContentColor provides if (selected) colors.onPrimary else baseColor,
        content = icon,
      )
    }
    if (label != null && (selected || alwaysShowLabel)) {
      Spacer(Modifier.height(4.dp))
      CompositionLocalProvider(LocalContentColor provides baseColor) {
        ProvideTextStyle(
          InkTheme.typography.labelMedium.copy(
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
          ),
          label,
        )
      }
    }
  }
}

@Preview
@Composable
private fun NavigationBarPreview() {
  InkTheme {
    NavigationBar {
      NavigationBarItem(
        selected = true,
        onClick = {},
        icon = { Icon(InkGlyphs.Check, contentDescription = null) },
        label = { Text("All") },
      )
      NavigationBarItem(
        selected = false,
        onClick = {},
        icon = { Icon(InkGlyphs.ArrowDown, contentDescription = null) },
        label = { Text("Recent") },
      )
    }
  }
}
