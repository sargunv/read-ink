package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons

/**
 * What the end of a [DialogRow] shows. A dialog holds only controls that change something in place
 * or pick a value; a row that opens a page ([SettingsRowEnd.Chevron]) never sits in a dialog.
 */
@Immutable
public sealed interface DialogRowEnd {
  /**
   * The current [value] (interface 16/400, cut with an ellipsis past
   * [DialogRowDefaults.MaxValueWidth]) and a chevron pointing down: tapping opens a menu of values.
   * Call the [Menu] from a `Box` around the row, with [MenuAnchor.BelowValueRowAtEnd].
   */
  public data class Value(val value: String) : DialogRowEnd

  /** A [dev.sargunv.ink.Switch] showing [checked]: tapping changes the setting in place. */
  public data class Switch(val checked: Boolean) : DialogRowEnd
}

/** Default values for [DialogRow]. */
public object DialogRowDefaults {
  /** 180 dp, the widest a [DialogRowEnd.Value] is drawn before it is cut with an ellipsis. */
  public val MaxValueWidth: Dp = 180.dp
}

/**
 * A setting inside a [Dialog]: a [title] in interface 17/400 ([InkType.item]) and an [end] that
 * says what a tap does, a switch or a value with a chevron. Use it for the few options a dialog
 * step offers before it commits ("Full article text", "Group: Technology").
 *
 * A [SettingsRow] runs on the page's 24 dp gutter with its hairline 12 dp past it; inside a dialog
 * the dialog's own 24 dp padding is the gutter, so this row spans the dialog's content edge to
 * edge, draws no hairline (the rows of a short surface are set apart by space alone) and is
 * [InkSize.valueRow] tall, rounded up to whole device pixels. The whole row is the target and
 * inverts while pressed, within the content width, with no ripple.
 *
 * @param title the setting's name, in sentence case.
 * @param onClick called when the row is tapped: toggle the switch, or open the menu of values.
 * @param end what the row's end shows; see [DialogRowEnd].
 * @param modifier the [Modifier] for the row.
 * @param enabled whether the row can be tapped; a disabled row is drawn in [InkColors.ink2].
 * @param interactionSource the row's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun DialogRow(
  title: String,
  onClick: () -> Unit,
  end: DialogRowEnd,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val colors = InkTheme.colors
  val target =
    when (end) {
      is DialogRowEnd.Switch ->
        Modifier.toggleable(
          value = end.checked,
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          enabled = enabled,
          role = Role.Switch,
          onValueChange = { onClick() },
        )
      is DialogRowEnd.Value ->
        Modifier.clickable(
          interactionSource = interactionSource,
          indication = LocalIndication.current,
          enabled = enabled,
          role = Role.DropdownList,
          onClick = onClick,
        )
    }
  Row(
    modifier.fillMaxWidth().then(target).pixelSnap(InkTheme.size.valueRow),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    val color = if (enabled) LocalContentColor.current else colors.ink2
    Text(title, modifier = Modifier.weight(1f), style = InkTheme.type.item, color = color)
    Spacer(Modifier.width(InkTheme.space.rowGap))
    when (end) {
      is DialogRowEnd.Switch ->
        Switch(checked = end.checked, onCheckedChange = null, enabled = enabled)
      is DialogRowEnd.Value -> {
        Text(
          end.value,
          modifier = Modifier.widthIn(max = DialogRowDefaults.MaxValueWidth),
          style = InkTheme.type.label,
          color = color,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.width(8.dp))
        Icon(InkIcons.ChevronDown, contentDescription = null, tint = color)
      }
    }
  }
}

@Preview(widthDp = 392)
@Composable
private fun DialogRowPreview() {
  InkTheme {
    Column(Modifier.padding(24.dp)) {
      DialogRow("Group", onClick = {}, end = DialogRowEnd.Value("Technology"))
      DialogRow("Full article text", onClick = {}, end = DialogRowEnd.Switch(true))
      DialogRow("Notifications", onClick = {}, end = DialogRowEnd.Switch(false), enabled = false)
    }
  }
}
