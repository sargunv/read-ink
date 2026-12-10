package dev.sargunv.ink.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import dev.sargunv.ink.InkStroke
import dev.sargunv.ink.LocalInkColors
import dev.sargunv.ink.LocalInkStroke

// Paper's three strokes, drawn in whole device pixels.

/**
 * Draws a border [widthPx] whole device pixels wide just inside the element's edges, and fills the
 * inside with [fill] if it is specified. Paper's popups and buttons have square corners and an edge
 * that never straddles pixels.
 */
internal fun Modifier.borderPx(widthPx: Int, color: Color, fill: Color = Color.Unspecified) =
  drawBehind {
    if (fill.isSpecified) drawRect(fill)
    val w = widthPx.toFloat()
    val width = size.width
    val height = size.height
    drawRect(color, Offset.Zero, Size(width, w))
    drawRect(color, Offset(0f, height - w), Size(width, w))
    drawRect(color, Offset(0f, w), Size(w, height - 2 * w))
    drawRect(color, Offset(width - w, w), Size(w, height - 2 * w))
  }

/** Where a bar draws its 2 px rule. */
internal enum class BarRule {
  None,
  Top,
  Bottom,
}

/** Draws a [BarRule] of [widthPx] device pixels in [color] across the full width. */
internal fun Modifier.drawRule(rule: BarRule, widthPx: Int, color: Color): Modifier =
  if (rule == BarRule.None) {
    this
  } else {
    drawBehind {
      val top = if (rule == BarRule.Top) 0f else size.height - widthPx
      drawRect(color, topLeft = Offset(0f, top), size = Size(size.width, widthPx.toFloat()))
    }
  }

/**
 * Draws a row's hairline: [InkStroke.hairlinePx] of [InkColors.line] along the bottom edge, from
 * [start] to [end] in from the row's sides (mirrored in right-to-left layouts), under the content.
 */
internal fun Modifier.rowHairline(visible: Boolean, start: Dp, end: Dp): Modifier =
  this then RowHairlineElement(visible, start, end)

private data class RowHairlineElement(val visible: Boolean, val start: Dp, val end: Dp) :
  ModifierNodeElement<RowHairlineNode>() {
  override fun create() = RowHairlineNode(visible, start, end)

  override fun update(node: RowHairlineNode) {
    node.visible = visible
    node.start = start
    node.end = end
    node.invalidateDraw()
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "rowHairline"
    properties["visible"] = visible
    properties["start"] = start
    properties["end"] = end
  }
}

private class RowHairlineNode(var visible: Boolean, var start: Dp, var end: Dp) :
  Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
  override fun ContentDrawScope.draw() {
    if (visible) {
      val ltr = layoutDirection == LayoutDirection.Ltr
      val left = (if (ltr) start else end).roundToPx().toFloat()
      val right = size.width - (if (ltr) end else start).roundToPx()
      val px = (currentValueOf(LocalInkStroke) ?: InkStroke.forDensity(this)).hairlinePx.toFloat()
      if (right > left) {
        drawRect(
          color = currentValueOf(LocalInkColors).line,
          topLeft = Offset(left, size.height - px),
          size = Size(right - left, px),
        )
      }
    }
    drawContent()
  }
}
