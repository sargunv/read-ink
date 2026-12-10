package dev.sargunv.ink.legacy

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.minimumTouchTargetSize

private val RadioSize = 20.dp
private val RadioStroke = 2.dp
private val RadioDotSize = 10.dp
private val RadioStateLayerSize = 40.dp

/**
 * A choice among a group of options: a ring that shows a solid dot when selected. The dot appears
 * at full size at once, and the button inverts while pressed.
 *
 * @param selected whether this option is selected.
 * @param onClick called when the user selects this option, or null to make the button display-only
 *   (for example inside a row that is `Modifier.selectable`). A display-only button still exposes
 *   whether it is selected to accessibility services, merged into a clickable parent.
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to input; disabled buttons are gray.
 * @param interactionSource an optional source of the button's interactions, for observing them.
 *   Inside a pressable row, pass a null [onClick] instead of sharing the row's source: both would
 *   invert while pressed, and inverting twice cancels out.
 */
@Composable
public fun RadioButton(
  selected: Boolean,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val color = if (enabled) InkTheme.colors.primary else InkTheme.colors.disabled
  val select =
    if (onClick != null) {
      Modifier.minimumTouchTargetSize()
        .size(RadioStateLayerSize)
        .clip(CircleShape)
        .selectable(
          selected = selected,
          onClick = onClick,
          enabled = enabled,
          role = Role.RadioButton,
          interactionSource = interactionSource,
          indication = LocalIndication.current,
        )
    } else {
      // Display-only, but still say what it shows: a clickable parent row merges these semantics
      // and announces the state.
      Modifier.semantics {
        role = Role.RadioButton
        this.selected = selected
      }
    }
  Box(modifier.then(select), contentAlignment = Alignment.Center) {
    Box(
      Modifier.padding(2.dp).size(RadioSize).drawBehind {
        val stroke = RadioStroke.toPx()
        drawCircle(color, radius = (size.minDimension - stroke) / 2, style = Stroke(stroke))
        if (selected) drawCircle(color, radius = RadioDotSize.toPx() / 2)
      },
    )
  }
}

@Preview
@Composable
private fun RadioButtonPreview() {
  InkTheme {
    Surface {
      Row {
        RadioButton(selected = true, onClick = {})
        RadioButton(selected = false, onClick = {})
        RadioButton(selected = true, onClick = {}, enabled = false)
        RadioButton(selected = false, onClick = null)
      }
    }
  }
}
