package dev.sargunv.ink

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Makes a control's touch target at least [size] in both directions without drawing anything, as
 * Paper's controls have: a glyph in a bar, a word at a dialog's foot, a chevron at a row's start.
 *
 * Put it before the control's `clickable`: the modifiers after it (the clickable, its press
 * feedback, the content) are measured at least [size] wide and tall, so the whole target takes
 * touches and inverts while pressed. Center the visible content inside, for example with a `Box`
 * whose `contentAlignment` is `Center`. Content that refuses to grow is centered in the target.
 *
 * The target never exceeds the space its parent offers.
 */
public fun Modifier.touchTarget(size: Dp = 48.dp): Modifier = this then TouchTargetElement(size)

private data class TouchTargetElement(val size: Dp) : ModifierNodeElement<TouchTargetNode>() {
  override fun create() = TouchTargetNode(size)

  override fun update(node: TouchTargetNode) {
    node.size = size
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "touchTarget"
    properties["size"] = size
  }
}

private class TouchTargetNode(var size: Dp) : Modifier.Node(), LayoutModifierNode {
  override fun MeasureScope.measure(
    measurable: Measurable,
    constraints: Constraints,
  ): MeasureResult {
    val target = size.roundToPx()
    val minWidth = maxOf(constraints.minWidth, target).coerceAtMost(constraints.maxWidth)
    val minHeight = maxOf(constraints.minHeight, target).coerceAtMost(constraints.maxHeight)
    val placeable = measurable.measure(constraints.copy(minWidth = minWidth, minHeight = minHeight))
    val width = maxOf(placeable.width, minWidth)
    val height = maxOf(placeable.height, minHeight)
    return layout(width, height) {
      placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
    }
  }
}
