package dev.sargunv.ink.internal

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlin.math.ceil

/**
 * The last [TextLayoutResult] of a text node, for [cssLineBoxes]. Not state: the text node reports
 * its layout while it is measured, and only the measure that follows reads it.
 */
internal class LineBoxLayout {
  var result: TextLayoutResult? = null
}

/**
 * Sizes a text layout to its line boxes, as CSS does: [lineHeight] per line, glyphs that are taller
 * than that overflowing the box instead of growing it.
 *
 * When a style's line height is smaller than its font's ascent plus descent (Literata at 22/28,
 * Source Sans at 14/18), Compose pads the top of the first line and the bottom of the last so the
 * font's full height fits. That padding made every such text block about a fifth of an em taller
 * than Paper specifies, and pushed it down by its top half. This removes it, keeping the baselines
 * where the line boxes put them.
 *
 * The text is measured without a minimum height, and the padding is read from its [layout] (the
 * first line's height less one line box), so a parent that forces extra height gets the text at the
 * top of that height, as a plain text node would place it.
 *
 * Apply it directly to the text node (before any modifier that reads the text layout's
 * coordinates), and have the node store its layout in [layout]. It does nothing when [lineHeight]
 * is unspecified or the font fits its lines.
 *
 * @param fontSize the style's font size, to resolve an `em` [lineHeight].
 * @param minLines the text's minimum number of lines, which it reserves space for.
 */
internal fun Modifier.cssLineBoxes(
  lineHeight: TextUnit,
  fontSize: TextUnit,
  layout: LineBoxLayout,
  minLines: Int = 1,
): Modifier =
  if (!lineHeight.isSpecified) {
    this
  } else {
    layout { measurable, constraints ->
      val placeable = measurable.measure(constraints.copy(minHeight = 0))
      // Compose rounds each line box up to whole pixels.
      val linePx = ceil(lineHeightPx(lineHeight, fontSize)).toInt()
      // The layout this measure produced. An intrinsic measurement (a parent sized with
      // IntrinsicSize) lays nothing out, and minLines pads the node past its layout: then the
      // line count is taken from the height, with the padding split evenly as Compose splits it.
      val result = layout.result?.takeIf { it.size.height == placeable.height }
      val lines =
        when {
          linePx <= 0 -> 0
          result != null -> maxOf(result.lineCount, minLines)
          else -> placeable.height / linePx
        }
      val boxes = lines * linePx
      val extra = placeable.height - boxes
      if (lines < 1 || extra <= 0) {
        val height = placeable.height.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(placeable.width, height) { placeable.place(0, 0) }
      } else {
        // The first line's box is one line box plus the padding above it; a single line carries
        // the padding below it too, which Compose makes the same as above.
        val top =
          if (result != null && result.lineCount > 1) {
            (result.getLineBottom(0) - result.getLineTop(0)).toInt() - linePx
          } else {
            extra / 2
          }
        val height = boxes.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(placeable.width, height) { placeable.place(0, -top.coerceIn(0, extra)) }
      }
    }
  }

/** [lineHeight] in px: sp directly, em relative to [fontSize] (14 sp when unspecified). */
private fun Density.lineHeightPx(lineHeight: TextUnit, fontSize: TextUnit): Float =
  if (lineHeight.isSp) {
    lineHeight.toPx()
  } else {
    val size = if (fontSize.isSp) fontSize else 14.sp
    lineHeight.value * size.toPx()
  }

/**
 * [this] with an sp line height moved to the nearest whole device pixel (halves round down).
 *
 * Compose rounds every line box up to a whole pixel, so a line height such as 23.5 sp (44.06 px on
 * a Palma) became 45 px, and a paragraph drifted down by nearly a pixel a line. Snapping to the
 * nearest pixel first keeps a block of text within half a pixel per line of what Paper specifies,
 * with every line the same height. The value is set a hair under the whole pixel so that Compose's
 * rounding up lands exactly on it.
 */
internal fun TextStyle.withPixelLineHeight(density: Density): TextStyle {
  if (!lineHeight.isSp) return this
  val px = with(density) { lineHeight.toPx() }
  val target = ceil(px - 0.5f).coerceAtLeast(1f)
  if (target == px) return this
  return copy(lineHeight = with(density) { (target - LineHeightSlackPx).toSp() })
}

/** [withPixelLineHeight] for the current density. */
@Composable
@ReadOnlyComposable
internal fun TextStyle.withPixelLineHeight(): TextStyle = withPixelLineHeight(LocalDensity.current)

/** How far under a whole pixel [withPixelLineHeight] sets a line height. */
private const val LineHeightSlackPx = 0.02f
