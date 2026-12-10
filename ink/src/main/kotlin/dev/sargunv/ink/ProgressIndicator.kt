package dev.sargunv.ink

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.InkGlyphs
import kotlin.math.floor

/** Defaults for the progress indicators. */
public object ProgressIndicatorDefaults {
  /**
   * How many steps a determinate indicator shows between empty and full. The indicator redraws only
   * when progress crosses a step, so the panel refreshes ten times over a task instead of on every
   * update.
   */
  public const val Steps: Int = 10

  /** The default size of a [CircularProgressIndicator] and a [LoadingIndicator]. */
  public val CircularSize: Dp = 40.dp

  /** The stroke width of a [CircularProgressIndicator]. */
  public val CircularStrokeWidth: Dp = 4.dp

  /** The height of a [LinearProgressIndicator]. */
  public val LinearHeight: Dp = 8.dp
}

/**
 * A bar showing how far a task has progressed.
 *
 * Progress is rounded down to [steps] even steps and the bar redraws only when it crosses one, with
 * no animation in between: every redraw costs a panel refresh.
 *
 * @param progress the progress from 0 to 1, read as state so updates skip recomposition.
 * @param modifier the [Modifier] for this indicator; it fills the available width by default.
 * @param color the filled portion.
 * @param trackColor the outline of the track.
 * @param steps how many steps to show between empty and full.
 */
@Composable
public fun LinearProgressIndicator(
  progress: () -> Float,
  modifier: Modifier = Modifier,
  color: Color = InkTheme.colors.primary,
  trackColor: Color = InkTheme.colors.outline,
  steps: Int = ProgressIndicatorDefaults.Steps,
) {
  val stepped by rememberSteppedProgress(progress, steps)
  Canvas(
    modifier
      .progressSemantics(stepped)
      .fillMaxWidth()
      .height(ProgressIndicatorDefaults.LinearHeight),
  ) {
    val stroke = 1.dp.toPx()
    val radius = CornerRadius(size.height / 2)
    drawRoundRect(
      trackColor,
      topLeft = Offset(stroke / 2, stroke / 2),
      size = Size(size.width - stroke, size.height - stroke),
      cornerRadius = radius,
      style = Stroke(stroke),
    )
    if (stepped > 0f) {
      drawRoundRect(color, size = Size(size.width * stepped, size.height), cornerRadius = radius)
    }
  }
}

/**
 * A ring showing how far a task has progressed. Like [LinearProgressIndicator] it moves in [steps]
 * even steps and never animates.
 *
 * @param progress the progress from 0 to 1, read as state so updates skip recomposition.
 * @param modifier the [Modifier] for this indicator.
 * @param color the filled arc.
 * @param trackColor the ring behind the arc.
 * @param strokeWidth the ring thickness.
 * @param steps how many steps to show between empty and full.
 */
@Composable
public fun CircularProgressIndicator(
  progress: () -> Float,
  modifier: Modifier = Modifier,
  color: Color = InkTheme.colors.primary,
  trackColor: Color = InkTheme.colors.outlineVariant,
  strokeWidth: Dp = ProgressIndicatorDefaults.CircularStrokeWidth,
  steps: Int = ProgressIndicatorDefaults.Steps,
) {
  val stepped by rememberSteppedProgress(progress, steps)
  Canvas(modifier.progressSemantics(stepped).size(ProgressIndicatorDefaults.CircularSize)) {
    val stroke = strokeWidth.toPx()
    val inset = stroke / 2
    val arcSize = Size(size.minDimension - stroke, size.minDimension - stroke)
    drawArc(
      trackColor,
      startAngle = 0f,
      sweepAngle = 360f,
      useCenter = false,
      topLeft = Offset(inset, inset),
      size = arcSize,
      style = Stroke(stroke),
    )
    if (stepped > 0f) {
      drawArc(
        color,
        startAngle = -90f,
        sweepAngle = 360f * stepped,
        useCenter = false,
        topLeft = Offset(inset, inset),
        size = arcSize,
        style = Stroke(stroke, cap = StrokeCap.Butt),
      )
    }
  }
}

/**
 * A static "busy" glyph (an hourglass) for work of unknown length, where other design systems show
 * a spinner. A spinning or morphing indicator would refresh the panel continuously; this draws
 * once. Pair it with text such as "Loading…" where space allows.
 *
 * @param modifier the [Modifier] for this indicator.
 * @param color the glyph color.
 */
@Composable
public fun LoadingIndicator(
  modifier: Modifier = Modifier,
  color: Color = LocalContentColor.current,
) {
  Icon(
    InkGlyphs.Hourglass,
    contentDescription = null,
    modifier =
      modifier
        .semantics { progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
        .size(ProgressIndicatorDefaults.CircularSize)
        .padding(4.dp),
    tint = color,
  )
}

@Composable
private fun rememberSteppedProgress(progress: () -> Float, steps: Int) =
  rememberUpdatedState(progress).let { current ->
    remember(steps) {
      derivedStateOf {
        val value = current.value().coerceIn(0f, 1f)
        if (steps <= 0) value else floor(value * steps) / steps
      }
    }
  }

private fun Modifier.progressSemantics(value: Float): Modifier = semantics {
  progressBarRangeInfo = ProgressBarRangeInfo(value, 0f..1f)
}

@Preview
@Composable
private fun ProgressIndicatorPreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LinearProgressIndicator(progress = { 0.46f })
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
          CircularProgressIndicator(progress = { 0.7f })
          LoadingIndicator()
        }
      }
    }
  }
}
