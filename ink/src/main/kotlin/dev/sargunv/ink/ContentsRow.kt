package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.RowFrame
import dev.sargunv.ink.internal.formatCount

/**
 * A row of a table of contents, as on Kobo's collections list: a name and its count, the whole row
 * a target that opens it.
 *
 * Two kinds, chosen by [nested]:
 * - **Top level** (`nested = false`): a summary row such as "All unread", in the reading face at
 *   18/500 ([InkType.group]), 56 dp tall, with a hairline under it.
 * - **Nested** (`nested = true`): an item inside a [ContentsGroup] (a feed), indented to the
 *   group's name (56 dp), in the reading face at 17/400 ([InkType.entry]), 44 dp tall. Items inside
 *   a group have no hairlines between them: the indent and the spacing group them. The [last] item
 *   of a group is 52 dp, keeps 8 dp of space below its text, and draws the hairline that closes the
 *   group.
 *
 * The count is set in interface 15/400 tabular figures in [InkColors.ink2], right-aligned on the
 * name's baseline. Zero shows nothing, and counts above 999 show "999+".
 *
 * While pressed, or while [inverted], the row inverts within the rule extent: from the name's
 * indent less 12 dp to 12 dp from the end edge. No hairline touches the block. The change is
 * instant and lasts at least 80 ms, the fastest update an e-ink panel draws. Keep [inverted] true
 * while the row's long-press menu is open, as reMarkable marks a selected file.
 *
 * Heights are minimums, rounded up to whole device pixels so the hairline after the row lands on a
 * pixel; at large font scales the row grows.
 *
 * A long-press menu is called from a `Box` around the row, which stays [inverted] while it is open:
 * ```
 * Box {
 *   ContentsRow("The Verge", onClick = {}, nested = true, inverted = open, onLongClick = { open = true })
 *   Menu(open, { open = false }, ContentsRowDefaults.menuAnchor(nested = true)) { ... }
 * }
 * ```
 *
 * @param name the name, on one line, ellipsized at the end.
 * @param onClick called when the row is tapped, to open what it names.
 * @param modifier the [Modifier] for the row.
 * @param count the count to show at the end; zero or less shows nothing.
 * @param nested whether this is an item inside a group rather than a top-level row.
 * @param last for a [nested] item, whether it is the last of its group.
 * @param icon an optional [ContentsRowDefaults.IconSize] icon before a [nested] item's name (a
 *   grayscale favicon with no frame). Paper shows none by default.
 * @param showHairline whether a hairline closes the row; by default for top-level rows and the
 *   [last] item of a group.
 * @param inverted keeps the row inverted while not pressed.
 * @param enabled whether the row can be tapped.
 * @param onLongClick called when the row is long-pressed, to open its action menu.
 * @param interactionSource the row's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun ContentsRow(
  name: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  count: Int = 0,
  nested: Boolean = false,
  last: Boolean = false,
  icon: (@Composable () -> Unit)? = null,
  showHairline: Boolean = !nested || last,
  inverted: Boolean = false,
  enabled: Boolean = true,
  onLongClick: (() -> Unit)? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  val space = InkTheme.space
  val size = InkTheme.size
  val type = InkTheme.type
  val indent = if (nested) space.nestedIndent else space.gutter
  val gap = if (nested && last) ContentsRowDefaults.GroupEndSpace else 0.dp
  RowFrame(
    modifier = modifier,
    minHeight =
      when {
        !nested -> size.groupRow
        last -> size.nestedRowLast
        else -> size.nestedRow
      },
    onClick = onClick,
    onLongClick = onLongClick,
    enabled = enabled,
    inverted = inverted,
    role = Role.Button,
    blockStart = indent - space.ruleOverhang,
    blockBottom = gap,
    hairline = showHairline,
    hairlineStart = space.ruleInset,
    interactionSource = interactionSource,
  ) {
    Row(
      Modifier.padding(start = indent, end = space.gutter, bottom = gap),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (icon != null && nested) {
        Box(Modifier.size(ContentsRowDefaults.IconSize), contentAlignment = Alignment.Center) {
          icon()
        }
        Spacer(Modifier.width(space.rowGap))
      }
      NameAndCount(name, if (nested) type.entry else type.group, count)
    }
  }
}

/**
 * A group in a table of contents, with Reeder's foldable groups: a plain chevron at the start (down
 * when [expanded], forward when folded) on its own 48 dp target, which folds and unfolds the group;
 * the [name] in the reading face at 18/500 ([InkType.group]), which opens the group; and its count.
 * 56 dp tall.
 *
 * Follow an expanded group with its items as nested [ContentsRow]s; the last one closes the group
 * with a hairline. A folded group closes itself: it draws a hairline under its row by default.
 *
 * The chevron sits 8 device pixels from the screen edge, like a top bar's first icon, so the glyph
 * lands on whole pixels, and the name starts on the nested items' indent (56 dp). Pressing the
 * chevron inverts its target only; pressing elsewhere inverts the whole row within the rule extent,
 * as [ContentsRow] does. Anchor its long-press menu with [ContentsRowDefaults.menuAnchor].
 *
 * @param name the group's name, on one line, ellipsized at the end.
 * @param expanded whether the group's items are shown.
 * @param onExpandedChange called with the new state when the chevron is tapped.
 * @param onClick called when the rest of the row is tapped, to open the group.
 * @param modifier the [Modifier] for the row.
 * @param count the count to show at the end; zero or less shows nothing.
 * @param showHairline whether a hairline closes the row; by default while folded.
 * @param inverted keeps the row inverted while not pressed, as while its long-press menu is open.
 * @param enabled whether the row and its chevron can be tapped.
 * @param onLongClick called when the row is long-pressed, to open its action menu.
 * @param interactionSource the row's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun ContentsGroup(
  name: String,
  expanded: Boolean,
  onExpandedChange: (Boolean) -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  count: Int = 0,
  showHairline: Boolean = !expanded,
  inverted: Boolean = false,
  enabled: Boolean = true,
  onLongClick: (() -> Unit)? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  val space = InkTheme.space
  val size = InkTheme.size
  val state =
    stringResource(if (expanded) R.string.ink_group_expanded else R.string.ink_group_collapsed)
  RowFrame(
    modifier = modifier.semantics { stateDescription = state },
    minHeight = size.groupRow,
    onClick = onClick,
    onLongClick = onLongClick,
    enabled = enabled,
    inverted = inverted,
    role = Role.Button,
    // The block takes in the chevron, so the whole row reads as one selected shape.
    blockStart = space.ruleInset,
    hairline = showHairline,
    hairlineStart = space.ruleInset,
    interactionSource = interactionSource,
  ) {
    Row(
      Modifier.padding(start = size.barEdge, end = space.gutter),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      val label =
        stringResource(if (expanded) R.string.ink_group_collapse else R.string.ink_group_expand)
      Box(
        Modifier.size(size.target).clickable(
          enabled = enabled,
          role = Role.Button,
          interactionSource = null,
          indication = LocalIndication.current,
        ) {
          onExpandedChange(!expanded)
        },
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          if (expanded) InkIcons.ChevronDown else InkIcons.ChevronRight,
          contentDescription = label,
        )
      }
      Spacer(Modifier.width(space.nestedIndent - size.barEdge - size.target))
      NameAndCount(name, InkTheme.type.group, count)
    }
  }
}

@Composable
private fun RowScope.NameAndCount(name: String, style: TextStyle, count: Int) {
  Row(Modifier.weight(1f)) {
    Text(
      name,
      modifier = Modifier.weight(1f).alignByBaseline(),
      style = style,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    val countText = formatCount(count, ContentsRowDefaults.MaxCount)
    if (countText != null) {
      Spacer(Modifier.width(InkTheme.space.rowGap))
      Text(
        countText,
        modifier = Modifier.alignByBaseline(),
        style = InkTheme.type.meta,
        color = InkTheme.colors.ink2,
        maxLines = 1,
      )
    }
  }
}

/** Default values for [ContentsRow] and [ContentsGroup]. */
public object ContentsRowDefaults {
  /** 999: counts above it show as "999+". */
  public const val MaxCount: Int = 999

  /** 22 dp, the size of a nested item's optional icon. */
  public val IconSize: Dp = 22.dp

  /** 8 dp of space the last item of a group keeps below its text, before the group's hairline. */
  public val GroupEndSpace: Dp = 8.dp

  /**
   * Where a long-press [Menu] hangs from a row of this kind, so it reads as one shape with the
   * row's inverted block: [MenuAnchor.BelowRowAtBlockStart] at the block's start and bottom. Pass
   * the row's [nested] and [last]; a [ContentsGroup] takes the defaults.
   */
  public fun menuAnchor(nested: Boolean = false, last: Boolean = false): MenuAnchor =
    MenuAnchor.BelowRowAtBlockStart(
      blockStart =
        if (nested) InkSpaceDefaults.nestedIndent - InkSpaceDefaults.ruleOverhang
        else InkSpaceDefaults.ruleInset,
      blockBottom = if (nested && last) GroupEndSpace else 0.dp,
    )
}

@Preview(widthDp = 440)
@Composable
private fun ContentsRowPreview() {
  InkTheme {
    var open by remember { mutableStateOf(true) }
    Column(Modifier.fillMaxWidth()) {
      ContentsRow("All unread", onClick = {}, count = 142)
      ContentsGroup("Technology", open, { open = it }, onClick = {}, count = 61)
      if (open) {
        ContentsRow("The Verge", onClick = {}, count = 24, nested = true)
        ContentsRow("Ars Technica", onClick = {}, count = 18, nested = true, inverted = true)
        ContentsRow("404 Media", onClick = {}, count = 3, nested = true, last = true)
      }
      ContentsGroup("Design", expanded = false, {}, onClick = {}, count = 22)
    }
  }
}
