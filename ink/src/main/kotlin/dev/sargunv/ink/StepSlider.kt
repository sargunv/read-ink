package dev.sargunv.ink

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.internal.rowHairline
import kotlin.math.roundToInt

/**
 * A slider for a value with many steps (a text size), as Kindle draws it: a thin [InkStroke.rulePx]
 * track in [InkColors.line], the part up to the value twice as thick in [InkColors.ink], and an 18
 * dp round ink knob. No tick marks.
 *
 * The value moves step by step: dragging changes it only when the knob reaches the next step, and
 * tapping the track jumps straight to the nearest step. Nothing slides or animates. The slider is
 * drawn in its own layer and the knob never leaves its bounds, so each change redraws only the
 * slider's rectangle on the panel. [onValueChange] is called once per step crossed, so a value that
 * restyles a page (a text size) updates it at most once per step.
 *
 * Dragging starts once the finger has moved sideways past the touch slop, so a vertical scroll that
 * starts on the slider scrolls the page instead. The slider is 32 dp tall (Compose extends its
 * touch area to the 48 dp minimum) and fills the width it is given, with the knob's radius (9 dp)
 * kept free at each end so the knob stays inside. In a settings list, use [SliderRow], which adds
 * the title, the value and the small and large "A" at the ends.
 *
 * @param value the current value; coerced into [valueRange].
 * @param onValueChange called with the new value when the knob moves to another step.
 * @param valueRange the values the slider can take, such as `12..26` or `12..26 step 2`; it needs
 *   at least two values.
 * @param modifier the [Modifier] for the slider.
 * @param enabled whether the slider can be moved; a disabled slider draws its fill and knob in
 *   [InkColors.ink2].
 */
@Composable
public fun StepSlider(
  value: Int,
  onValueChange: (Int) -> Unit,
  valueRange: IntProgression,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
) {
  val steps = stepCount(valueRange)
  require(steps >= 2) { "valueRange needs at least two values" }
  val index = indexOf(value, valueRange, steps)
  val currentIndex by rememberUpdatedState(index)
  val onChange by rememberUpdatedState(onValueChange)
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  val knob = StepSliderDefaults.KnobSize
  val fill = if (enabled) colors.ink else colors.ink2
  val track = colors.line
  val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
  Spacer(
    modifier
      .fillMaxWidth()
      .height(StepSliderDefaults.Height)
      .semantics {
        progressBarRangeInfo =
          ProgressBarRangeInfo(
            current = valueAt(index, valueRange).toFloat(),
            range = valueRange.first.toFloat()..valueAt(steps - 1, valueRange).toFloat(),
            steps = steps - 2,
          )
        stateDescription = valueAt(index, valueRange).toString()
        if (enabled) {
          setProgress { target ->
            val next = indexOf(target.roundToInt(), valueRange, steps)
            if (next != currentIndex) onChange(valueAt(next, valueRange))
            true
          }
        } else {
          disabled()
        }
      }
      .then(
        if (enabled) {
          Modifier.pointerInput(valueRange, rtl) {
            val inset = knob.toPx() / 2
            fun indexAt(x: Float): Int {
              val travel = (size.width - 2 * inset).coerceAtLeast(1f)
              val fromStart = if (rtl) size.width - inset - x else x - inset
              return ((fromStart / travel) * (steps - 1)).roundToInt().coerceIn(0, steps - 1)
            }
            fun moveTo(x: Float) {
              val next = indexAt(x)
              if (next != currentIndex) onChange(valueAt(next, valueRange))
            }
            awaitEachGesture {
              val down = awaitFirstDown()
              // Wait for a horizontal drag, so a vertical scroll that starts on the slider still
              // scrolls the page; a tap jumps to its step when the finger lifts.
              val drag =
                awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
              if (drag != null) {
                moveTo(drag.position.x)
                horizontalDrag(drag.id) { change ->
                  change.consume()
                  moveTo(change.position.x)
                }
              } else {
                val up = currentEvent.changes.firstOrNull { it.id == down.id }
                if (up != null && !up.pressed && !up.isConsumed) {
                  up.consume()
                  moveTo(down.position.x)
                }
              }
            }
          }
        } else {
          Modifier
        },
      )
      // Its own layer: a step redraws the slider's rectangle and nothing around it.
      .graphicsLayer()
      .drawBehind {
        val inset = knob.toPx() / 2
        val travel = size.width - 2 * inset
        val centerY = (size.height / 2).roundToInt().toFloat()
        val trackPx = stroke.rulePx.toFloat()
        val fillPx = 2f * stroke.rulePx
        val fraction = index.toFloat() / (steps - 1)
        val ltr = layoutDirection == LayoutDirection.Ltr
        val knobX =
          (if (ltr) inset + fraction * travel else size.width - inset - fraction * travel)
            .roundToInt()
            .toFloat()
        drawRect(track, Offset(inset, centerY - trackPx / 2), Size(travel, trackPx))
        val fillStart = if (ltr) inset else knobX
        val fillEnd = if (ltr) knobX else size.width - inset
        if (fillEnd > fillStart) {
          drawRect(fill, Offset(fillStart, centerY - fillPx / 2), Size(fillEnd - fillStart, fillPx))
        }
        drawCircle(fill, radius = inset, center = Offset(knobX, centerY))
      },
  )
}

/**
 * A settings row for a [StepSlider], as on Kindle's Aa panel: the [title] (interface 17/600) with
 * the value right-aligned above the slider, and a small serif "A" at the slider's start and a large
 * one at its end. A hairline closes the row unless [showHairline] is false.
 *
 * The row does not invert; the knob moving is its feedback.
 *
 * @param title the setting's name ("Text size").
 * @param value the current value.
 * @param onValueChange called with the new value when the knob moves to another step.
 * @param valueRange the values the slider can take.
 * @param modifier the [Modifier] for the row.
 * @param valueText the value as shown above the slider's end.
 * @param enabled whether the slider can be moved.
 * @param startLabel the small mark at the slider's start, in the reading face at 14 sp; null for
 *   none.
 * @param endLabel the large mark at the slider's end, in the reading face at 24 sp; null for none.
 * @param showHairline whether a hairline closes the row.
 */
@Composable
public fun SliderRow(
  title: String,
  value: Int,
  onValueChange: (Int) -> Unit,
  valueRange: IntProgression,
  modifier: Modifier = Modifier,
  valueText: (Int) -> String = { it.toString() },
  enabled: Boolean = true,
  startLabel: String? = "A",
  endLabel: String? = "A",
  showHairline: Boolean = true,
) {
  val space = InkTheme.space
  val type = InkTheme.type
  val colors = InkTheme.colors
  val textColor = if (enabled) colors.ink else colors.ink2
  Column(
    modifier
      .fillMaxWidth()
      .pixelSnap(0.dp)
      .rowBoundary()
      .rowHairline(visible = showHairline, start = space.ruleInset, end = space.ruleInset)
      .padding(horizontal = space.gutter)
      .padding(
        top = StepSliderDefaults.RowTopPadding,
        bottom = StepSliderDefaults.RowBottomPadding,
      ),
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(title, Modifier.weight(1f), style = type.rowTitle, color = textColor)
      Text(
        valueText(value),
        style = type.label,
        color = textColor,
      )
    }
    // The line is the slider's height; the large mark's line box may be taller and overhangs it.
    Row(
      Modifier.height(StepSliderDefaults.Height),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // The slider keeps the knob's radius free at each end; the marks sit 14 dp from the track.
      val gap = StepSliderDefaults.LabelGap - StepSliderDefaults.KnobSize / 2
      if (startLabel != null) {
        Text(startLabel, Mark, style = markStyle(type, 14), color = textColor)
        Spacer(Modifier.width(gap))
      }
      StepSlider(value, onValueChange, valueRange, Modifier.weight(1f), enabled = enabled)
      if (endLabel != null) {
        Spacer(Modifier.width(gap))
        Text(endLabel, Mark, style = markStyle(type, 24), color = textColor)
      }
    }
  }
}

private val Mark = Modifier.wrapContentHeight(unbounded = true)

private fun markStyle(type: InkType, sizeSp: Int): TextStyle =
  type.entry.copy(fontSize = sizeSp.sp, lineHeight = sizeSp.sp)

/** Default values for [StepSlider] and [SliderRow]. */
public object StepSliderDefaults {
  /** 32 dp, the slider's height. */
  public val Height: Dp = 32.dp

  /** 18 dp, the knob's diameter. */
  public val KnobSize: Dp = 18.dp

  /** 14 dp between the slider's track ends and the "A" marks of a [SliderRow]. */
  public val LabelGap: Dp = 14.dp

  /** 10 dp above a [SliderRow]'s title. */
  public val RowTopPadding: Dp = 10.dp

  /** 8 dp below a [SliderRow]'s slider. */
  public val RowBottomPadding: Dp = 8.dp
}

private fun stepCount(range: IntProgression): Int {
  if (range.isEmpty()) return 0
  return ((range.last - range.first) / range.step) + 1
}

private fun valueAt(index: Int, range: IntProgression): Int = range.first + index * range.step

private fun indexOf(value: Int, range: IntProgression, steps: Int): Int =
  ((value - range.first).toFloat() / range.step).roundToInt().coerceIn(0, steps - 1)

@Preview(widthDp = 440)
@Composable
private fun StepSliderPreview() {
  InkTheme {
    var size by remember { mutableIntStateOf(18) }
    Column {
      SliderRow("Text size", size, { size = it }, 12..26)
      StepSlider(size, { size = it }, 12..26, Modifier.padding(16.dp), enabled = false)
    }
  }
}
