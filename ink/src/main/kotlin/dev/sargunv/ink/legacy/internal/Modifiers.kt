package dev.sargunv.ink.legacy.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** Smallest touch target for interactive components, per Android accessibility guidance. */
internal val MinTouchTargetSize = 48.dp

/**
 * Reserves at least [MinTouchTargetSize] of layout space around a smaller control and centers it,
 * so neighbors do not crowd its touch area. Compose's hit testing extends the touch area into the
 * reserved space.
 */
internal fun Modifier.minimumTouchTargetSize(): Modifier = this then MinimumTouchTargetElement

private data object MinimumTouchTargetElement : ModifierNodeElement<MinimumTouchTargetNode>() {
  override fun create() = MinimumTouchTargetNode()

  override fun update(node: MinimumTouchTargetNode) = Unit

  override fun InspectorInfo.inspectableProperties() {
    name = "minimumTouchTargetSize"
  }
}

private class MinimumTouchTargetNode : Modifier.Node(), LayoutModifierNode {
  override fun MeasureScope.measure(
    measurable: Measurable,
    constraints: Constraints,
  ): MeasureResult {
    val min = MinTouchTargetSize.roundToPx()
    val placeable = measurable.measure(constraints)
    val width = max(placeable.width, min).coerceAtMost(constraints.maxWidth)
    val height = max(placeable.height, min).coerceAtMost(constraints.maxHeight)
    return layout(width, height) {
      placeable.place((width - placeable.width) / 2, (height - placeable.height) / 2)
    }
  }
}
