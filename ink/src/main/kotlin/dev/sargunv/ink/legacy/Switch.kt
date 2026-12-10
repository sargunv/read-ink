package dev.sargunv.ink.legacy

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs
import dev.sargunv.ink.legacy.internal.minimumTouchTargetSize

private val TrackWidth = 52.dp
private val TrackHeight = 32.dp
private val TrackBorder = 2.dp
private val CheckedThumbSize = 24.dp
private val UncheckedThumbSize = 16.dp

/**
 * A two-state toggle.
 *
 * On, the track is solid [InkColors.primary] with a light thumb carrying a check mark at the end;
 * off, the track is outlined with a small dark thumb at the start. The thumb jumps between the two
 * positions without sliding, and the switch inverts while pressed.
 *
 * @param checked whether the switch is on.
 * @param onCheckedChange called with the new state when the user toggles the switch, or null to
 *   make the switch display-only (for example when a parent row handles clicks). A display-only
 *   switch still exposes its on/off state to accessibility services, merged into a clickable
 *   parent.
 * @param modifier the [Modifier] for this switch.
 * @param enabled whether the switch responds to input; disabled switches are gray.
 * @param interactionSource an optional source of the switch's interactions, for observing them.
 *   Inside a pressable row, pass a null [onCheckedChange] instead of sharing the row's source: the
 *   row and the switch would both invert while pressed, and inverting twice cancels out.
 */
@Composable
public fun Switch(
  checked: Boolean,
  onCheckedChange: ((Boolean) -> Unit)?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val colors = InkTheme.colors
  val strong = if (enabled) colors.primary else colors.disabled
  val toggle =
    if (onCheckedChange != null) {
      Modifier.minimumTouchTargetSize()
        .clip(CircleShape)
        .toggleable(
          value = checked,
          onValueChange = onCheckedChange,
          enabled = enabled,
          role = Role.Switch,
          interactionSource = interactionSource,
          indication = LocalIndication.current,
        )
    } else {
      // Display-only, but still say what it shows: a clickable parent row merges these semantics
      // and announces the state.
      Modifier.semantics {
        role = Role.Switch
        toggleableState = ToggleableState(checked)
      }
    }
  Box(
    modifier
      .then(toggle)
      .size(TrackWidth, TrackHeight)
      .clip(CircleShape)
      .then(
        if (checked) Modifier.background(strong)
        else Modifier.background(colors.surface).border(TrackBorder, strong, CircleShape),
      )
      .padding(horizontal = 4.dp),
    contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
  ) {
    if (checked) {
      Box(
        Modifier.size(CheckedThumbSize).clip(CircleShape).background(colors.onPrimary),
        contentAlignment = Alignment.Center,
      ) {
        Icon(InkGlyphs.Check, contentDescription = null, Modifier.size(16.dp), tint = strong)
      }
    } else {
      Box(
        Modifier.padding(start = 4.dp)
          .size(UncheckedThumbSize)
          .clip(CircleShape)
          .background(strong),
      )
    }
  }
}

@Preview
@Composable
private fun SwitchPreview() {
  InkTheme {
    Surface {
      Row(Modifier.padding(8.dp)) {
        Switch(checked = true, onCheckedChange = {})
        Switch(checked = false, onCheckedChange = {})
        Switch(checked = true, onCheckedChange = {}, enabled = false)
        Switch(checked = false, onCheckedChange = {}, enabled = false)
      }
    }
  }
}
