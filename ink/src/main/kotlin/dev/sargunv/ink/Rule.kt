package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.BarRule
import dev.sargunv.ink.internal.drawRule
import dev.sargunv.ink.internal.rowHairline

// Paper's lines for a page's own layout. Rows, bars and popups draw theirs themselves.

/**
 * A hairline across the page: [InkStroke.hairlinePx] (one device pixel) of [InkColors.line], from
 * [startInset] to [endInset] in from the sides (mirrored in right-to-left layouts). By default it
 * spans the rule extent, 12 dp past the text gutter on both sides, like the hairlines under rows.
 *
 * Use it where a page separates blocks that are not rows: before the "Next in…" block at the end of
 * an article, under a specimen, above a button at a page's foot. It is exactly one hairline tall
 * and never straddles pixels.
 *
 * The line's gray (`#888`) dithers or drops out in Boox's fast Speed (A2) mode, so never rely on a
 * hairline alone to tell two things apart.
 *
 * @param modifier the [Modifier] for the line's full-width box.
 * @param startInset how far in from the start edge the line begins.
 * @param endInset how far in from the end edge the line ends.
 */
@Composable
public fun Hairline(
  modifier: Modifier = Modifier,
  startInset: Dp = InkTheme.space.ruleInset,
  endInset: Dp = InkTheme.space.ruleInset,
) {
  val px = InkTheme.stroke.hairlinePx
  Box(
    modifier
      .fillMaxWidth()
      .exactHeightPx(px)
      .rowHairline(visible = true, start = startInset, end = endInset),
  )
}

/**
 * A rule across the full width: [InkStroke.rulePx] (2 device pixels on a BOOX Palma) of
 * [InkColors.rule], the line under a top bar and above a toolbar. Use it for a bar of your own;
 * ink's bars draw theirs.
 *
 * @param modifier the [Modifier] for the rule.
 */
@Composable
public fun Rule(modifier: Modifier = Modifier) {
  val stroke = InkTheme.stroke
  val color = InkTheme.colors.rule
  Box(
    modifier
      .fillMaxWidth()
      .exactHeightPx(stroke.rulePx)
      .drawRule(BarRule.Top, stroke.rulePx, color),
  )
}

/**
 * A vertical rule as tall as its parent: [InkStroke.rulePx] of [InkColors.rule], between the panes
 * of a two-pane layout (a list beside the article it opened).
 *
 * @param modifier the [Modifier] for the rule.
 */
@Composable
public fun VerticalRule(modifier: Modifier = Modifier) {
  val stroke = InkTheme.stroke
  Box(
    modifier
      .fillMaxHeight()
      .layout { measurable, constraints ->
        val width = stroke.rulePx.coerceIn(constraints.minWidth, constraints.maxWidth)
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(width, placeable.height) { placeable.place(0, 0) }
      }
      .background(InkTheme.colors.rule),
  )
}

/** Makes the element exactly [px] device pixels tall, whatever its parent offers. */
private fun Modifier.exactHeightPx(px: Int): Modifier = layout { measurable, constraints ->
  val placeable = measurable.measure(constraints.copy(minHeight = px, maxHeight = px))
  layout(placeable.width, px) { placeable.place(0, 0) }
}

@Preview(widthDp = 440, heightDp = 120)
@Composable
private fun RulePreview() {
  InkTheme {
    Row(Modifier.background(InkTheme.colors.paper)) {
      Column(Modifier.width(200.dp)) {
        Rule()
        Text("Next in Technology", Modifier.padding(24.dp))
        Hairline()
      }
      VerticalRule()
      Box(Modifier.height(120.dp))
    }
  }
}
