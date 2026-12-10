package dev.sargunv.ink

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.MenuWindow
import dev.sargunv.ink.internal.PopupWindow
import dev.sargunv.ink.internal.borderPx
import dev.sargunv.ink.internal.collectIsHeldPressedAsState
import dev.sargunv.ink.internal.formatCount

/** Default values for [Menu] and its items. */
public object MenuDefaults {
  /** 216 dp, the narrowest a menu gets. */
  public val MinWidth: Dp = 216.dp

  /**
   * The narrowest a menu at [anchor] gets by default, so the menus of an app line up with the page
   * the way Paper draws them: 256 dp for an overflow or masthead menu ([MenuAnchor.BelowTabsAtEnd],
   * [MenuAnchor.BelowTabsAtStart]) and a long-press menu ([MenuAnchor.BelowRowAtBlockStart]), which
   * then reads as one shape with its inverted row; 240 dp for a menu of values
   * ([MenuAnchor.BelowValueRowAtRuleEnd], [MenuAnchor.BelowValueRowAtEnd]). A menu with longer
   * items still grows to [MaxWidth].
   */
  public fun minWidth(anchor: MenuAnchor): Dp =
    when (anchor) {
      MenuAnchor.BelowValueRowAtRuleEnd,
      MenuAnchor.BelowValueRowAtEnd -> 240.dp
      MenuAnchor.BelowTabsAtEnd,
      MenuAnchor.BelowTabsAtStart,
      is MenuAnchor.BelowRowAtBlockStart -> 256.dp
    }

  /** 256 dp, the widest a menu gets; longer items are cut with an ellipsis. */
  public val MaxWidth: Dp = 256.dp

  /** 20 dp from the menu's start border to an item's text. */
  public val ItemStartPadding: Dp = 20.dp

  /** 18 dp from an item's end slot to the menu's end border. */
  public val ItemEndPadding: Dp = 18.dp

  /** 20 dp between an item's text and its end slot. */
  public val ItemEndGap: Dp = 20.dp

  /** 8 dp of space above and below a [MenuDivider]'s hairline. */
  public val DividerSpace: Dp = 8.dp
}

/**
 * A Paper menu (Kobo's dropdown, Kindle's long-press menu): a compact list of [MenuItem]s in its
 * own window, hanging from the layout this is called from at [anchor].
 *
 * The menu is paper with a 2 px [InkColors.ink] border and nothing else: no halo, no shadow, no
 * dim, no animation. Its window is exactly the size of its border box, so opening and closing it
 * redraws only that rectangle of the panel, and the page behind stays as it was (the border may
 * cross page text, as Kobo's dropdown does). It is as wide as its longest item, between [minWidth]
 * (by default [MenuDefaults.minWidth] for the anchor) and [MenuDefaults.MaxWidth], with
 * [InkSpace.menuPadding] of paper inside the border at the top and bottom. REGAL is off while it is
 * open.
 *
 * A menu replaces Android's choice dialog (a value row opens a menu of [ChoiceMenuItem]s, with a
 * check on the current value) and its options sheet (a long-press opens a menu of actions; switches
 * belong on a page). Group items with [MenuDivider], and put a [MenuLabel] over a group when it
 * saves repeating words. An item that opens another step ends its text in "…". The menu does not
 * dismiss itself when an item is chosen: close it in the item's `onClick`.
 *
 * With [LocalPopupPolicy]'s [PopupPolicy.flashOnShow], the menu's rectangle gets one full refresh
 * once it has drawn.
 *
 * @param expanded whether the menu is showing.
 * @param onDismissRequest called when the user taps outside the menu or presses back.
 * @param anchor where the menu hangs from the layout this is called from.
 * @param modifier the [Modifier] for the menu's border box.
 * @param minWidth the narrowest the menu gets.
 * @param scrollState the scroll state of a menu taller than the screen.
 * @param content the menu's items.
 */
@Composable
public fun Menu(
  expanded: Boolean,
  onDismissRequest: () -> Unit,
  anchor: MenuAnchor,
  modifier: Modifier = Modifier,
  minWidth: Dp = MenuDefaults.minWidth(anchor),
  scrollState: ScrollState = rememberScrollState(),
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!expanded) return
  val density = LocalDensity.current
  val stroke = InkTheme.stroke
  val position = remember(anchor, density, stroke) { AnchoredMenuPosition(anchor, density, stroke) }
  PopupWindow(
    positionProvider = position,
    properties = MenuWindow,
    onDismissRequest = onDismissRequest,
    flashOnShow = LocalPopupPolicy.current.flashOnShow,
  ) {
    MenuBox(modifier, minWidth, scrollState, content)
  }
}

/** The border box of a [Menu], drawn in place; the menu's window holds exactly this. */
@Composable
internal fun MenuBox(
  modifier: Modifier = Modifier,
  minWidth: Dp = MenuDefaults.MinWidth,
  scrollState: ScrollState = rememberScrollState(),
  content: @Composable ColumnScope.() -> Unit,
) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  Column(
    modifier
      .widthIn(minWidth, MenuDefaults.MaxWidth)
      .width(IntrinsicSize.Max)
      .borderPx(stroke.rulePx, colors.ink, colors.paper)
      .padding(stroke.rule)
      .verticalScroll(scrollState)
      .padding(vertical = InkTheme.space.menuPadding),
  ) {
    content()
  }
}

/** What a [MenuItem] shows at its end. */
@Immutable
public sealed interface MenuItemEnd {
  /** The [InkIcons.Check] glyph in [InkColors.ink]: the current value of a choice. */
  public data object Check : MenuItemEnd

  /**
   * A count in [InkColors.ink2], in tabular figures: how many things the item applies to ("Mark as
   * read: All 61"). Zero shows nothing, and counts over 999 show "999+".
   */
  public data class Count(val count: Int) : MenuItemEnd
}

/**
 * An item in a [Menu]: a line of [InkType.item] text on a 48 dp row, with an optional [end].
 *
 * The item you touch inverts edge to edge inside the menu's border, instantly and for at least 80
 * ms. A disabled item is drawn in [InkColors.ink2] and should say why in its text ("Share
 * (offline)").
 *
 * @param text the item's text, on one line.
 * @param onClick called when the item is chosen. Close the menu here.
 * @param modifier the [Modifier] for the item.
 * @param end a check or a count at the item's end, or nothing.
 * @param enabled whether the item can be chosen.
 * @param interactionSource an optional source of the item's interactions, for observing them.
 */
@Composable
public fun MenuItem(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  end: MenuItemEnd? = null,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  MenuItemLayout(
    text,
    modifier
      .then(if (end == MenuItemEnd.Check) Modifier.semantics { selected = true } else Modifier)
      .clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
      ),
    end,
    enabled,
    source,
  )
}

/**
 * One value in a menu of values (a value row's menu): a [MenuItem] with a [MenuItemEnd.Check] while
 * [selected], announced by accessibility services as one of a set of choices.
 *
 * @param text the value, on one line.
 * @param selected whether this is the current value.
 * @param onClick called when the value is chosen. Close the menu here.
 * @param modifier the [Modifier] for the item.
 * @param enabled whether the value can be chosen.
 * @param interactionSource an optional source of the item's interactions, for observing them.
 */
@Composable
public fun ChoiceMenuItem(
  text: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  MenuItemLayout(
    text,
    modifier.selectable(
      selected = selected,
      interactionSource = source,
      indication = null,
      enabled = enabled,
      role = Role.RadioButton,
      onClick = onClick,
    ),
    if (selected) MenuItemEnd.Check else null,
    enabled,
    source,
  )
}

@Composable
private fun MenuItemLayout(
  text: String,
  modifier: Modifier,
  end: MenuItemEnd?,
  enabled: Boolean,
  source: MutableInteractionSource,
) {
  val pressed by source.collectIsHeldPressedAsState()
  val ink = InkTheme.colors.ink
  Row(
    modifier
      .fillMaxWidth()
      .then(if (pressed) Modifier.background(ink) else Modifier)
      .pixelSnap(InkTheme.size.menuItem)
      .padding(start = MenuDefaults.ItemStartPadding, end = MenuDefaults.ItemEndPadding),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    InvertedScope(pressed) {
      val colors = InkTheme.colors
      Text(
        text,
        Modifier.weight(1f),
        color = if (enabled) colors.ink else colors.ink2,
        style = InkTheme.type.item,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
      )
      when (end) {
        null -> Unit
        MenuItemEnd.Check ->
          Icon(
            InkIcons.Check,
            contentDescription = null,
            modifier = Modifier.padding(start = MenuDefaults.ItemEndGap),
            tint = if (enabled) colors.ink else colors.ink2,
          )
        is MenuItemEnd.Count -> {
          val label = formatCount(end.count)
          if (label != null) {
            Text(
              label,
              Modifier.padding(start = MenuDefaults.ItemEndGap),
              color = colors.ink2,
              style = InkTheme.type.meta,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}

/**
 * A label over a group of [MenuItem]s, in [InkType.source] and [InkColors.ink2], when it saves
 * repeating words ("Mark as read" over "All", "Older than a day", "Older than a week"). Menus have
 * no headings otherwise.
 *
 * @param text the label.
 * @param modifier the [Modifier] for the label.
 */
@Composable
public fun MenuLabel(text: String, modifier: Modifier = Modifier) {
  Text(
    text,
    modifier
      .fillMaxWidth()
      .semantics { heading() }
      .padding(
        start = MenuDefaults.ItemStartPadding,
        end = MenuDefaults.ItemStartPadding,
        top = 6.dp,
        bottom = 2.dp,
      ),
    color = InkTheme.colors.ink2,
    style = InkTheme.type.source,
  )
}

/**
 * Separates groups of [MenuItem]s: a hairline in [InkColors.line] across the menu, with
 * [MenuDefaults.DividerSpace] of space above and below, so it never touches a pressed item.
 *
 * @param modifier the [Modifier] for the divider.
 */
@Composable
public fun MenuDivider(modifier: Modifier = Modifier) {
  val line = InkTheme.colors.line
  val hairlinePx = InkTheme.stroke.hairlinePx
  val spacePx = with(LocalDensity.current) { MenuDefaults.DividerSpace.roundToPx() }
  Layout(
    modifier =
      modifier.fillMaxWidth().drawBehind {
        drawRect(line, Offset(0f, spacePx.toFloat()), Size(size.width, hairlinePx.toFloat()))
      },
  ) { _, constraints ->
    layout(constraints.minWidth, 2 * spacePx + hairlinePx) {}
  }
}

@Preview(widthDp = 300)
@Composable
private fun MenuPreview() {
  // Popup windows do not render in previews, so this shows the menu's box on its own.
  InkTheme {
    Box(Modifier.background(InkTheme.colors.paper).padding(16.dp)) {
      MenuBox {
        MenuLabel("Mark as read")
        MenuItem("All", onClick = {}, end = MenuItemEnd.Count(61))
        MenuItem("Older than a day", onClick = {}, end = MenuItemEnd.Count(48))
        MenuDivider()
        MenuItem("Newest first", onClick = {}, end = MenuItemEnd.Check)
        MenuItem("Oldest first", onClick = {})
        MenuDivider()
        MenuItem("Share (offline)", onClick = {}, enabled = false)
      }
    }
  }
}
