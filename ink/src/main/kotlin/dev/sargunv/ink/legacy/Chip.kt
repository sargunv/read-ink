package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs
import dev.sargunv.ink.legacy.internal.minimumTouchTargetSize

/** Defaults for [FilterChip]. */
public object FilterChipDefaults {
  /** The visual height of a chip. The touch target is at least 48 dp regardless. */
  public val Height: Dp = 32.dp

  /** The size of a chip's leading and trailing icons. */
  public val IconSize: Dp = 18.dp

  /** The default chip shape. */
  public val shape: Shape
    @Composable get() = InkTheme.shapes.small
}

/**
 * A toggleable chip for filters and multiple-choice options.
 *
 * Unselected, it is outlined with dark text; selected, it is solid [InkColors.primary] with light
 * text. The change is instant, and the chip inverts while pressed.
 *
 * @param selected whether the chip is selected.
 * @param onClick called when the chip is clicked, usually to toggle [selected].
 * @param label the chip label, styled with `labelLarge`.
 * @param modifier the [Modifier] for this chip.
 * @param enabled whether the chip responds to input; disabled chips are gray.
 * @param leadingIcon an icon before the label, such as a check mark when [selected].
 * @param trailingIcon an icon after the label.
 * @param shape the chip shape.
 * @param interactionSource an optional source of the chip's interactions, for observing them.
 */
@Composable
public fun FilterChip(
  selected: Boolean,
  onClick: () -> Unit,
  label: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  shape: Shape = FilterChipDefaults.shape,
  interactionSource: MutableInteractionSource? = null,
) {
  val colors = InkTheme.colors
  val container =
    when {
      selected && enabled -> colors.primary
      selected -> colors.surfaceVariant
      else -> colors.surface
    }
  val content =
    when {
      !enabled -> colors.disabled
      selected -> colors.onPrimary
      else -> colors.onSurface
    }
  val border =
    when {
      selected && enabled -> null
      else -> BorderStroke(1.dp, if (enabled) colors.outline else colors.disabled)
    }
  CompositionLocalProvider(LocalContentColor provides content) {
    Row(
      modifier
        .minimumTouchTargetSize()
        .surface(shape, container, border)
        // A filter is a toggle: accessibility services announce it as checked or not checked.
        .toggleable(
          value = selected,
          onValueChange = { onClick() },
          enabled = enabled,
          role = Role.Checkbox,
          interactionSource = interactionSource,
          indication = LocalIndication.current,
        )
        .defaultMinSize(minHeight = FilterChipDefaults.Height)
        .padding(
          start = if (leadingIcon != null) 8.dp else 16.dp,
          end = if (trailingIcon != null) 8.dp else 16.dp,
        ),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (leadingIcon != null) ChipIcon(leadingIcon)
      ProvideTextStyle(InkTheme.typography.labelLarge, label)
      if (trailingIcon != null) ChipIcon(trailingIcon)
    }
  }
}

@Composable
private fun ChipIcon(icon: @Composable () -> Unit) {
  Box(Modifier.size(FilterChipDefaults.IconSize), contentAlignment = Alignment.Center) {
    icon()
  }
}

@Preview
@Composable
private fun FilterChipPreview() {
  InkTheme {
    Surface {
      Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
          selected = true,
          onClick = {},
          label = { Text("Recent") },
          leadingIcon = { Icon(InkGlyphs.Check, contentDescription = null) },
        )
        FilterChip(selected = false, onClick = {}, label = { Text("Saved") })
        FilterChip(selected = false, onClick = {}, label = { Text("Off") }, enabled = false)
      }
    }
  }
}
