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
import androidx.compose.ui.unit.isSpecified
import kotlin.math.ceil

/**
 * Gives a stacked row a height of at least [minHeight], rounded **up** to a whole number of device
 * pixels.
 *
 * Paper's row heights are in dp, and on a screen whose density is not a whole number (1.875 on a
 * BOOX Palma) most of them fall between pixels: 46 dp is 86.25 px. Compose rounds such a minimum to
 * the nearest pixel (86), which makes the row shorter than its spec; `pixelSnap` rounds up (87), as
 * Paper's mockups do. Compose already places every row on a whole pixel, so the hairline after a
 * snapped row lands on a pixel row of its own instead of straddling two, which a panel shows as a
 * blurred gray line.
 *
 * Rows that grow with their content (large font scales, long titles) still grow; their heights are
 * whole pixels too.
 */
public fun Modifier.pixelSnap(minHeight: Dp): Modifier = this then PixelSnapElement(minHeight)

private data class PixelSnapElement(val minHeight: Dp) : ModifierNodeElement<PixelSnapNode>() {
  override fun create() = PixelSnapNode(minHeight)

  override fun update(node: PixelSnapNode) {
    node.minHeight = minHeight
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "pixelSnap"
    properties["minHeight"] = minHeight
  }
}

private class PixelSnapNode(var minHeight: Dp) : Modifier.Node(), LayoutModifierNode {
  override fun MeasureScope.measure(
    measurable: Measurable,
    constraints: Constraints,
  ): MeasureResult {
    val snapped = if (minHeight.isSpecified) snapUpToPx(minHeight.toPx()) else 0
    val minHeightPx =
      if (constraints.hasBoundedHeight) snapped.coerceAtMost(constraints.maxHeight) else snapped
    val placeable =
      measurable.measure(
        constraints.copy(minHeight = maxOf(constraints.minHeight, minHeightPx)),
      )
    return layout(placeable.width, placeable.height) { placeable.place(0, 0) }
  }
}

/** Rounds [px] up to a whole pixel, ignoring float error below a hundredth of a pixel. */
internal fun snapUpToPx(px: Float): Int = ceil(px - 0.01f).toInt().coerceAtLeast(0)
