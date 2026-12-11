package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons
import kotlin.math.floor
import kotlin.math.roundToInt

/** Default values for [LoadingLine] and [ProgressBar]. */
public object LoadingDefaults {
  /** The padding around a [LoadingLine]: the gutter at the sides, 16 dp above and below. */
  public val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 16.dp)

  /** 10, the number of steps a [ProgressBar] moves in. */
  public const val ProgressSteps: Int = 10

  /** A loading line's text: [InkType.meta] in italic. */
  public val lineStyle: TextStyle
    @Composable get() = InkTheme.type.meta.copy(fontStyle = FontStyle.Italic)
}

/**
 * Says that something is loading, where it will appear: one static italic line in [InkColors.ink2]
 * ("Loading articles…"), optionally led by the [InkIcons.Hourglass] glyph.
 *
 * Paper has no spinners and no skeletons: anything that moves makes an e-ink panel redraw over and
 * over, and a skeleton is redrawn twice. The line is drawn once and replaced by the content in one
 * update.
 *
 * @param text what is loading.
 * @param modifier the [Modifier] for the line.
 * @param showGlyph whether to lead the line with the hourglass glyph.
 * @param contentPadding the padding around the line; by default the gutter at the sides.
 */
@Composable
public fun LoadingLine(
  text: String,
  modifier: Modifier = Modifier,
  showGlyph: Boolean = false,
  contentPadding: PaddingValues = LoadingDefaults.ContentPadding,
) {
  val ink2 = InkTheme.colors.ink2
  Row(
    modifier.padding(contentPadding),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    if (showGlyph) {
      Icon(
        InkIcons.Hourglass,
        contentDescription = null,
        tint = ink2,
        size = InkTheme.size.iconInline,
      )
    }
    Text(text, color = ink2, style = LoadingDefaults.lineStyle)
  }
}

/**
 * A bar for a long task that runs in view, drawn like a slider without its knob: a 2 px track in
 * [InkColors.line] ([InkStroke.rulePx]) and the done part 4 px thick in [InkColors.ink].
 *
 * The bar moves in [steps] coarse steps, so the panel redraws it a few times rather than on every
 * change. Where a count in words says the same ("Syncing 4 of 12 feeds"), prefer the words.
 *
 * @param progress how much is done, from 0 to 1.
 * @param modifier the [Modifier] for the bar; it fills the width it is given.
 * @param steps how many steps the bar moves in.
 */
@Composable
public fun ProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
  steps: Int = LoadingDefaults.ProgressSteps,
) {
  require(steps > 0) { "steps must be positive" }
  val shown = floor(progress.coerceIn(0f, 1f) * steps) / steps
  val colors = InkTheme.colors
  val rulePx = InkTheme.stroke.rulePx
  val fillPx = 2 * rulePx
  Layout(
    modifier =
      modifier
        .fillMaxWidth()
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo(shown, 0f..1f, steps - 1) }
        .drawBehind {
          val trackTop = ((fillPx - rulePx) / 2).toFloat()
          drawRect(colors.line, Offset(0f, trackTop), Size(size.width, rulePx.toFloat()))
          val done = (size.width * shown).roundToInt().toFloat()
          if (done > 0f) {
            val start =
              if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr) 0f
              else size.width - done
            drawRect(colors.ink, Offset(start, 0f), Size(done, fillPx.toFloat()))
          }
        },
  ) { _, constraints ->
    layout(constraints.minWidth, fillPx) {}
  }
}

@Preview(widthDp = 440)
@Composable
private fun LoadingPreview() {
  InkTheme {
    Column(Modifier.background(InkTheme.colors.paper)) {
      LoadingLine("Loading articles…", showGlyph = true)
      ProgressBar(0.43f, Modifier.padding(24.dp))
    }
  }
}
