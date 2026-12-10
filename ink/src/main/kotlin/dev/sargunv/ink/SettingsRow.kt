package dev.sargunv.ink

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.collectIsHeldPressedAsState
import kotlin.math.roundToInt

/**
 * What the end of a [SettingsRow] shows, which says what tapping the row does. Paper's settings
 * rows have no leading icons; the end is the row's only control-like mark.
 *
 * The end is drawn only. The whole row is the touch target, and the end's state (a switch's on or
 * off, a choice's selection) is reported in the row's semantics, so accessibility services read the
 * row as one control.
 */
@Immutable
public sealed interface SettingsRowEnd {
  /** Nothing at the end: a row that only shows a value, or acts with no further page. */
  public data object None : SettingsRowEnd

  /** A chevron pointing forward (`InkIcons.Forward`): tapping opens another page. */
  public data object Chevron : SettingsRowEnd

  /**
   * The current [value] (interface 16/400) and a chevron pointing down: tapping opens a menu of
   * values, anchored to the row (see the `onBlockPlaced` parameter of [SettingsRow]).
   */
  public data class Value(val value: String) : SettingsRowEnd

  /**
   * A [dev.sargunv.ink.Switch] showing [checked]: tapping changes the setting in place. Use it for
   * every two-valued setting rather than a menu of two values.
   */
  public data class Switch(val checked: Boolean) : SettingsRowEnd

  /**
   * A check mark when [checked]: the current choice in a list of options on a page (a typeface).
   * The options of one choice have no hairlines between them; pass `showHairline = false`.
   */
  public data class Check(val checked: Boolean) : SettingsRowEnd

  /**
   * A [Radio] showing [selected]: the current choice on a sub-page of options that each need a line
   * of explanation (give each row a description). Never in a dialog.
   */
  public data class Radio(val selected: Boolean) : SettingsRowEnd
}

/**
 * A row of a settings page: a [title] in interface 17/600, an optional [description] under it in
 * [InkColors.ink2], and an [end] that says what a tap does. The whole row is the target.
 *
 * Text runs on the 24 dp gutter. A hairline closes the row, running 12 dp past the gutter on both
 * sides (12 to 428 dp on a 440 dp screen); leave it off ([showHairline] `false`) on the last row
 * before a section heading or the end of the page, and between the options of one choice. While
 * pressed, or while [inverted], the row inverts within that same extent, instantly and for at least
 * 80 ms, and neither its own hairline nor the one above touches the block. A pure black and white
 * change is the update an e-ink panel draws fastest, and there is no ripple or other motion.
 *
 * The row's height is at least [minHeight], rounded up to whole device pixels so the hairline after
 * it lands on a pixel; at large font scales the row grows with its text.
 *
 * A disabled row draws its title and end in [InkColors.ink2] and shows [disabledReason] in place of
 * the description: on a panel in a 1-bit fast mode gray turns black, so the reason in words is what
 * tells a disabled row from an enabled one.
 *
 * @param title the setting's name, in sentence case.
 * @param onClick called when the row is tapped; for a [SettingsRowEnd.Switch] end, toggle the
 *   setting here. Null for a row that cannot be tapped.
 * @param modifier the [Modifier] for the row.
 * @param description one or two short lines under the title, such as the current state.
 * @param end what the row's end shows; see [SettingsRowEnd].
 * @param enabled whether the row can be tapped.
 * @param disabledReason why the row is disabled ("Unavailable while Boox dark mode is off"), shown
 *   in place of [description] while [enabled] is false.
 * @param titleStyle the title's style; a typeface choice sets its name in its own face.
 * @param minHeight the row's minimum height; by default from [SettingsRowDefaults.minHeight].
 * @param showHairline whether a hairline closes the row.
 * @param inverted keeps the row inverted while not pressed: while its long-press menu is open, or
 *   while the page it opened shows beside the list.
 * @param onLongClick called when the row is long-pressed, to open a menu of actions for it.
 * @param onBlockPlaced called with the inverted block's bounds, in window pixels, whenever the row
 *   is placed: from the rule's start to its end (12 to 428 dp) and the row's full height. Anchor a
 *   value menu to its end and bottom.
 * @param interactionSource the row's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun SettingsRow(
  title: String,
  onClick: (() -> Unit)?,
  modifier: Modifier = Modifier,
  description: String? = null,
  end: SettingsRowEnd = SettingsRowEnd.None,
  enabled: Boolean = true,
  disabledReason: String? = null,
  titleStyle: TextStyle = InkTheme.type.rowTitle,
  minHeight: Dp =
    SettingsRowDefaults.minHeight(
      hasDescription = (if (enabled) description else disabledReason ?: description) != null,
      end = end,
    ),
  showHairline: Boolean = true,
  inverted: Boolean = false,
  onLongClick: (() -> Unit)? = null,
  onBlockPlaced: ((IntRect) -> Unit)? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  val space = InkTheme.space
  val shownDescription = if (enabled) description else disabledReason ?: description
  val endIsGlyph =
    end is SettingsRowEnd.Chevron || end is SettingsRowEnd.Value || end is SettingsRowEnd.Check
  RowFrame(
    modifier =
      modifier.semantics {
        when (end) {
          is SettingsRowEnd.Switch -> toggleableState = ToggleableState(end.checked)
          is SettingsRowEnd.Check -> selected = end.checked
          is SettingsRowEnd.Radio -> selected = end.selected
          else -> Unit
        }
      },
    minHeight = minHeight,
    onClick = onClick,
    onLongClick = onLongClick,
    enabled = enabled,
    inverted = inverted,
    role =
      when (end) {
        SettingsRowEnd.None,
        SettingsRowEnd.Chevron -> Role.Button
        is SettingsRowEnd.Value -> Role.DropdownList
        is SettingsRowEnd.Switch -> Role.Switch
        is SettingsRowEnd.Check,
        is SettingsRowEnd.Radio -> Role.RadioButton
      },
    blockStart = space.ruleInset,
    hairline = showHairline,
    hairlineStart = space.ruleInset,
    onBlockPlaced = onBlockPlaced,
    interactionSource = interactionSource,
  ) {
    val colors = InkTheme.colors
    Row(
      Modifier.padding(
          start = space.gutter,
          // A glyph's box runs 6 dp past the gutter so its drawn edge, inset in the glyph's grid,
          // lines up with the text column.
          end =
            if (endIsGlyph) space.gutter - SettingsRowDefaults.GlyphEndOverhang else space.gutter,
        )
        .padding(vertical = SettingsRowDefaults.VerticalPadding),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(
          title,
          style = titleStyle,
          color = if (enabled) Color.Unspecified else colors.ink2,
        )
        if (shownDescription != null) {
          Text(
            shownDescription,
            modifier = Modifier.padding(top = SettingsRowDefaults.DescriptionGap),
            style = InkTheme.type.meta,
            color = colors.ink2,
          )
        }
      }
      if (end != SettingsRowEnd.None) {
        Spacer(Modifier.width(space.rowGap))
        val contentColor = if (enabled) LocalContentColor.current else colors.ink2
        CompositionLocalProvider(LocalContentColor provides contentColor) {
          SettingsRowEndContent(end, enabled)
        }
      }
    }
  }
}

@Composable
private fun SettingsRowEndContent(end: SettingsRowEnd, enabled: Boolean) {
  when (end) {
    SettingsRowEnd.None -> Unit
    SettingsRowEnd.Chevron -> Icon(InkIcons.Forward, contentDescription = null)
    is SettingsRowEnd.Value ->
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(end.value, style = InkTheme.type.label, maxLines = 1)
        Spacer(Modifier.width(InkTheme.space.rowGap))
        Icon(InkIcons.ChevronDown, contentDescription = null)
      }
    is SettingsRowEnd.Switch ->
      Switch(checked = end.checked, onCheckedChange = null, enabled = enabled)
    is SettingsRowEnd.Check ->
      if (end.checked) CheckMark(enabled = enabled) else Spacer(Modifier.width(InkTheme.size.icon))
    is SettingsRowEnd.Radio -> Radio(selected = end.selected, onClick = null, enabled = enabled)
  }
}

/** Default values for [SettingsRow]. */
public object SettingsRowDefaults {
  /** 2 dp between a row's title and its description. */
  public val DescriptionGap: Dp = 2.dp

  /**
   * 8 dp kept above and below a row's text, so a row that grows at a large font scale still has
   * space before its hairline. At the default scale the row's minimum height governs.
   */
  public val VerticalPadding: Dp = 8.dp

  /** 6 dp: how far an end glyph's 48 px box runs past the gutter. */
  public val GlyphEndOverhang: Dp = 6.dp

  /**
   * A row's minimum height in Paper: 74 dp with a description ([InkSize.settingsRowTwoLine]); for
   * one line, 52 dp for a value or switch ([InkSize.valueRow]), 48 dp for a choice among options
   * ([InkSize.choiceRow]), and 56 dp otherwise ([InkSize.settingsRow]).
   */
  @Composable
  public fun minHeight(hasDescription: Boolean, end: SettingsRowEnd): Dp {
    val size = InkTheme.size
    return when {
      hasDescription -> size.settingsRowTwoLine
      end is SettingsRowEnd.Value || end is SettingsRowEnd.Switch -> size.valueRow
      end is SettingsRowEnd.Check || end is SettingsRowEnd.Radio -> size.choiceRow
      else -> size.settingsRow
    }
  }
}

// ---------------------------------------------------------------------------------------------
// The frame every Paper row shares: pixel-snapped height, a registered row boundary, the hairline
// at its bottom, the inverted block within the rule extent, and the press handling that drives it.

/**
 * Lays out [content] as one of Paper's full-width rows. [content] gets the row's minimum height
 * (center it vertically) and is drawn in an [InvertedScope] while the row is pressed or [inverted].
 */
@Composable
internal fun RowFrame(
  modifier: Modifier,
  minHeight: Dp,
  onClick: (() -> Unit)?,
  onLongClick: (() -> Unit)?,
  enabled: Boolean,
  inverted: Boolean,
  role: Role?,
  blockStart: Dp,
  hairline: Boolean,
  hairlineStart: Dp,
  onBlockPlaced: ((IntRect) -> Unit)?,
  interactionSource: MutableInteractionSource?,
  blockBottom: Dp = 0.dp,
  content: @Composable () -> Unit,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val pressed by source.collectIsHeldPressedAsState()
  val shown = inverted || (pressed && enabled && onClick != null)
  val ruleInset = InkTheme.space.ruleInset
  val clickable =
    if (onClick != null) {
      Modifier.combinedClickable(
        interactionSource = source,
        // The row draws its own pressed state; the theme's would invert it a second time.
        indication = null,
        enabled = enabled,
        role = role,
        onLongClick = onLongClick,
        onClick = onClick,
      )
    } else {
      Modifier
    }
  Box(
    modifier
      .fillMaxWidth()
      .pixelSnap(minHeight)
      .rowBoundary()
      .blockPlacement(onBlockPlaced, blockStart, ruleInset, blockBottom)
      .rowHairline(visible = hairline && !shown, start = hairlineStart, end = ruleInset)
      .invertedBlock(shown, start = blockStart, end = ruleInset, bottom = blockBottom)
      .then(clickable),
    propagateMinConstraints = true,
  ) {
    InvertedScope(shown, content)
  }
}

@Composable
private fun Modifier.blockPlacement(
  onBlockPlaced: ((IntRect) -> Unit)?,
  start: Dp,
  end: Dp,
  bottom: Dp,
): Modifier {
  if (onBlockPlaced == null) return this
  val density = LocalDensity.current
  val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
  var last by remember { mutableStateOf<IntRect?>(null) }
  return onGloballyPositioned { coordinates ->
    val origin = coordinates.positionInWindow()
    val startPx = with(density) { start.roundToPx() }
    val endPx = with(density) { end.roundToPx() }
    val left = origin.x.roundToInt() + if (ltr) startPx else endPx
    val right = origin.x.roundToInt() + coordinates.size.width - if (ltr) endPx else startPx
    val top = origin.y.roundToInt()
    val blockBottom = top + coordinates.size.height - with(density) { bottom.roundToPx() }
    val rect = IntRect(left, top, right, blockBottom)
    if (rect != last) {
      last = rect
      onBlockPlaced(rect)
    }
  }
}

/**
 * Draws a row's hairline: [InkStroke.hairlinePx] of [InkColors.line] along the bottom edge, from
 * [start] to [end] in from the row's sides (mirrored in right-to-left layouts), under the content.
 */
internal fun Modifier.rowHairline(visible: Boolean, start: Dp, end: Dp): Modifier =
  this then RowHairlineElement(visible, start, end)

private data class RowHairlineElement(val visible: Boolean, val start: Dp, val end: Dp) :
  ModifierNodeElement<RowHairlineNode>() {
  override fun create() = RowHairlineNode(visible, start, end)

  override fun update(node: RowHairlineNode) {
    node.visible = visible
    node.start = start
    node.end = end
    node.invalidateDraw()
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "rowHairline"
    properties["visible"] = visible
    properties["start"] = start
    properties["end"] = end
  }
}

private class RowHairlineNode(var visible: Boolean, var start: Dp, var end: Dp) :
  Modifier.Node(), DrawModifierNode, CompositionLocalConsumerModifierNode {
  override fun ContentDrawScope.draw() {
    if (visible) {
      val ltr = layoutDirection == LayoutDirection.Ltr
      val left = (if (ltr) start else end).roundToPx().toFloat()
      val right = size.width - (if (ltr) end else start).roundToPx()
      val px = (currentValueOf(LocalInkStroke) ?: InkStroke.forDensity(this)).hairlinePx.toFloat()
      if (right > left) {
        drawRect(
          color = currentValueOf(LocalInkColors).line,
          topLeft = Offset(left, size.height - px),
          size = Size(right - left, px),
        )
      }
    }
    drawContent()
  }
}

@Preview(widthDp = 440)
@Composable
private fun SettingsRowPreview() {
  InkTheme {
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
      SettingsRow(
        "Reading view",
        onClick = {},
        description = "Literata, 18 pt, left aligned",
        end = SettingsRowEnd.Chevron,
      )
      SettingsRow("Line spacing", onClick = {}, end = SettingsRowEnd.Value("Normal"))
      SettingsRow("Hyphenation", onClick = {}, end = SettingsRowEnd.Switch(true), inverted = true)
      SettingsRow(
        "Match Boox dark mode",
        onClick = {},
        end = SettingsRowEnd.Switch(false),
        enabled = false,
        disabledReason = "Unavailable while Boox dark mode is off",
        showHairline = false,
      )
    }
  }
}
