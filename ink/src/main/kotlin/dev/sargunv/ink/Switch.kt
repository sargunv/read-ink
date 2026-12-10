package dev.sargunv.ink

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * A switch, as on Kindle: a 46x26 dp pill with a [InkStroke.rulePx] ring. Off is a paper track with
 * a small ink knob at the start; on is an ink track with a larger paper knob at the end. The change
 * is instant, with no sliding knob, so the panel redraws only the switch's rectangle once.
 *
 * In a list, put the switch at the end of a [SettingsRow] with [SettingsRowEnd.Switch] instead: the
 * whole row toggles, and the row carries the switch's state for accessibility. Use this composable
 * directly for a switch outside a row, or pass a null [onCheckedChange] for a switch that only
 * shows a state its parent handles.
 *
 * A disabled switch draws its ring and knob in [InkColors.ink2]; say why it is disabled in words
 * nearby, since a panel in a 1-bit fast mode shows that gray as black.
 *
 * @param checked whether the switch is on.
 * @param onCheckedChange called with the new state when the switch is tapped; null makes the switch
 *   display-only, with no touch target or semantics of its own.
 * @param modifier the [Modifier] for the switch.
 * @param enabled whether the switch can be toggled, and whether it is drawn in [InkColors.ink].
 * @param interactionSource the switch's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun Switch(
  checked: Boolean,
  onCheckedChange: ((Boolean) -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val interactive =
    if (onCheckedChange != null) {
      Modifier.touchTarget(InkTheme.size.target)
        .toggleable(
          value = checked,
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          enabled = enabled,
          role = Role.Switch,
          onValueChange = onCheckedChange,
        )
    } else {
      Modifier
    }
  val colors = InkTheme.colors
  val ringPx = InkTheme.stroke.rulePx.toFloat()
  val mark = if (enabled) colors.ink else colors.ink2
  val paper = colors.paper
  Box(modifier.then(interactive), contentAlignment = Alignment.Center) {
    Canvas(Modifier.size(SwitchDefaults.Width, SwitchDefaults.Height)) {
      val radius = size.height / 2
      drawRoundRect(
        color = if (checked) mark else paper,
        cornerRadius = CornerRadius(radius),
      )
      drawRoundRect(
        color = mark,
        topLeft = Offset(ringPx / 2, ringPx / 2),
        size = Size(size.width - ringPx, size.height - ringPx),
        cornerRadius = CornerRadius(radius - ringPx / 2),
        style = Stroke(ringPx),
      )
      // The knob sits concentric with the pill's end cap: at the start when off, the end when on.
      val atEnd = checked == (layoutDirection == LayoutDirection.Ltr)
      val knob = (if (checked) SwitchDefaults.KnobOn else SwitchDefaults.KnobOff).toPx()
      drawCircle(
        color = if (checked) paper else mark,
        radius = knob / 2,
        center = Offset(if (atEnd) size.width - radius else radius, radius),
      )
    }
  }
}

/** Default values for [Switch]. */
public object SwitchDefaults {
  /** 46 dp, the pill's width ([InkSize.switchWidth]). */
  public val Width: Dp = 46.dp

  /** 26 dp, the pill's height ([InkSize.switchHeight]). */
  public val Height: Dp = 26.dp

  /** 14 dp, the ink knob's diameter when off. */
  public val KnobOff: Dp = 14.dp

  /** 18 dp, the paper knob's diameter when on. */
  public val KnobOn: Dp = 18.dp
}

@Preview
@Composable
private fun SwitchPreview() {
  InkTheme {
    Column(Modifier.padding(16.dp)) {
      Row {
        Switch(checked = false, onCheckedChange = {})
        Switch(checked = true, onCheckedChange = {})
      }
      Row {
        Switch(checked = false, onCheckedChange = {}, enabled = false)
        Switch(checked = true, onCheckedChange = {}, enabled = false)
      }
    }
  }
}
