package dev.sargunv.ink.internal

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import kotlin.math.ceil

/**
 * Sizes a text layout to its line boxes, as CSS does: [lineHeight] per line, glyphs that are taller
 * than that overflowing the box instead of growing it.
 *
 * When a style's line height is smaller than its font's ascent plus descent (Literata at 22/28,
 * Source Sans at 14/18), Compose pads the top of the first line and the bottom of the last so the
 * font's full height fits. That padding made every such text block about a fifth of an em taller
 * than Paper specifies, and pushed it down by half that. This removes it, keeping the baselines
 * where the line boxes put them.
 *
 * Apply it directly to the text node (before any modifier that reads the text layout's
 * coordinates). It does nothing when [lineHeight] is unspecified or the font fits its lines.
 */
internal fun Modifier.cssLineBoxes(lineHeight: TextUnit): Modifier =
  if (!lineHeight.isSpecified) {
    this
  } else {
    layout { measurable, constraints ->
      val placeable = measurable.measure(constraints)
      // Compose rounds each line up to whole pixels.
      val linePx = ceil(lineHeight.toPx()).toInt()
      val lines = if (linePx > 0) placeable.height / linePx else 0
      val extra = placeable.height - lines * linePx
      if (lines < 1 || extra <= 0) {
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
      } else {
        val height = (lines * linePx).coerceIn(constraints.minHeight, constraints.maxHeight)
        // The padding is split evenly, any odd pixel at the bottom.
        layout(placeable.width, height) { placeable.place(0, -(extra / 2)) }
      }
    }
  }
