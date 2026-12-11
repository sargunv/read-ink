package dev.sargunv.ink

import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Draws a row's inverted (pressed, or selected for options) background: a block of [InkColors.ink]
 * within the row's rule extent, from [start] to [end] in from the row's edges, never edge to edge.
 *
 * No hairline and no strip of paper touches the block. It covers whatever the modifiers before it
 * in the chain draw, so put it after the one that draws the row's own hairline at its bottom; and
 * it reaches one hairline ([InkStroke.hairlinePx]) above the row, over the previous row's hairline.
 *
 * The block only draws the background. Draw the row's content in an [InvertedScope] with the same
 * state, so it knocks out in paper, and give the row's clickable `indication = null` so the theme's
 * press feedback does not invert it a second time.
 *
 * @param inverted whether the block is drawn; the row's pressed or selected state.
 * @param start how far in from the row's start edge the block begins: by default the rule inset
 *   ([InkSpace.ruleInset]); for an item nested under a group, its indent less the rule overhang.
 * @param end how far in from the row's end edge the block ends.
 * @param bottom how far up from the row's bottom edge the block ends, for a row that keeps space
 *   below its content (the last item of a group).
 */
public fun Modifier.invertedBlock(
  inverted: Boolean,
  start: Dp = InkSpaceDefaults.ruleInset,
  end: Dp = InkSpaceDefaults.ruleInset,
  bottom: Dp = 0.dp,
): Modifier = this then InvertedBlockElement(inverted, start, end, bottom)

private data class InvertedBlockElement(
  val inverted: Boolean,
  val start: Dp,
  val end: Dp,
  val bottom: Dp,
) : ModifierNodeElement<InvertedBlockNode>() {
  override fun create() = InvertedBlockNode(inverted, start, end, bottom)

  override fun update(node: InvertedBlockNode) {
    node.inverted = inverted
    node.start = start
    node.end = end
    node.bottom = bottom
    node.invalidateDraw()
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "invertedBlock"
    properties["inverted"] = inverted
    properties["start"] = start
    properties["end"] = end
    properties["bottom"] = bottom
  }
}

private class InvertedBlockNode(
  var inverted: Boolean,
  var start: Dp,
  var end: Dp,
  var bottom: Dp,
) : Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
  override fun ContentDrawScope.draw() {
    if (inverted) {
      val ltr = layoutDirection == LayoutDirection.Ltr
      val left = (if (ltr) start else end).roundToPx().toFloat()
      val right = size.width - (if (ltr) end else start).roundToPx()
      val above = (currentValueOf(LocalInkStroke) ?: InkStroke.forDensity(this)).hairlinePx
      val top = -above.toFloat()
      val blockBottom = size.height - bottom.roundToPx()
      if (right > left && blockBottom > top) {
        drawRect(
          color = currentValueOf(LocalInkColors).ink,
          topLeft = Offset(left, top),
          size = Size(right - left, blockBottom - top),
        )
      }
    }
    drawContent()
  }
}
