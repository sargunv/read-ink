package dev.sargunv.ink

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons

/**
 * A radio button: a 22 dp ring of [InkStroke.rulePx], with a 12 dp dot when [selected].
 *
 * Paper uses radios only on a sub-page of options that each need a line of explanation (as Kindle
 * does), at the end of each option's row, and never in a dialog. Put them in a list with
 * [SettingsRowEnd.Radio] so the whole row selects and carries the state for accessibility; a short
 * list of values is a menu with a [CheckMark] instead.
 *
 * @param selected whether this option is the chosen one.
 * @param onClick called when the radio is tapped; null makes it display-only, with no touch target
 *   or semantics of its own.
 * @param modifier the [Modifier] for the radio.
 * @param enabled whether the radio can be tapped, and whether it is drawn in [InkColors.ink].
 * @param interactionSource the radio's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun Radio(
  selected: Boolean,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val interactive =
    if (onClick != null) {
      Modifier.touchTarget(InkTheme.size.target)
        .selectable(
          selected = selected,
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          enabled = enabled,
          role = Role.RadioButton,
          onClick = onClick,
        )
    } else {
      Modifier
    }
  val colors = InkTheme.colors
  val color = if (enabled) colors.ink else colors.ink2
  val ringPx = InkTheme.stroke.rulePx.toFloat()
  Box(modifier.then(interactive), contentAlignment = Alignment.Center) {
    Canvas(Modifier.size(RadioDefaults.Size)) {
      drawCircle(color, radius = (size.minDimension - ringPx) / 2, style = Stroke(ringPx))
      if (selected) drawCircle(color, radius = RadioDefaults.DotSize.toPx() / 2)
    }
  }
}

/**
 * The `check` glyph that marks the current choice at the end of a row in a list of options, or of a
 * menu item: in [LocalContentColor] (or [InkColors.ink2] when not [enabled]), with no box. Paper
 * has no checkbox; several independent options are switches.
 *
 * @param modifier the [Modifier] for the glyph.
 * @param enabled whether the choice it marks is enabled.
 * @param tint the glyph's color while [enabled].
 */
@Composable
public fun CheckMark(
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  tint: Color = LocalContentColor.current,
) {
  Icon(
    InkIcons.Check,
    contentDescription = null,
    modifier = modifier,
    tint = if (enabled) tint else InkTheme.colors.ink2,
  )
}

/** Default values for [Radio]. */
public object RadioDefaults {
  /** 22 dp, the ring's outer diameter ([InkSize.radio]). */
  public val Size: Dp = 22.dp

  /** 12 dp, the chosen dot's diameter. */
  public val DotSize: Dp = 12.dp
}

@Preview
@Composable
private fun RadioPreview() {
  InkTheme {
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
      Radio(selected = false, onClick = {})
      Radio(selected = true, onClick = {})
      Radio(selected = true, onClick = {}, enabled = false)
      CheckMark()
    }
  }
}
