package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.BarRule
import dev.sargunv.ink.internal.drawRule

/** Defaults for [Tabs] and [Tab]. */
public object TabsDefaults {
  /** 2 dp: how far the chosen tab's underline runs past its label on each side. */
  public val UnderlineOverhang: Dp = 2.dp
}

/**
 * Paper's tabs, Kindle's and Kobo's: words, left-aligned on the 24 dp gutter and 28 dp apart, 48 dp
 * tall, on a 2 px rule ([InkStroke.rulePx] in [InkColors.rule]). Put [Tab]s in [content]. The
 * chosen tab has a 6 px underline ([InkStroke.tabPx] in [InkColors.ink]) sitting on the rule, and
 * its label is set at 600.
 *
 * Tabs filter in place and carry no counts. Under a [TopBar] in a [Page] they carry the bar's rule,
 * so the chrome has one line; the bar draws none of its own.
 *
 * On e-ink, a tab change redraws only the two labels and the underline (plus the content that
 * changes): each tab reserves the width of its chosen (600) label, so no label moves when another
 * is chosen. Swap the content in one frame once its data is ready, rather than drawing an empty or
 * loading state in between.
 *
 * The tabs register as a row boundary ([rowBoundary]), so a dialog's top edge never cuts them.
 *
 * @param modifier the [Modifier] for the tabs.
 * @param content the [Tab]s.
 */
@Composable
public fun Tabs(modifier: Modifier = Modifier, content: @Composable RowScope.() -> Unit) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  val space = InkTheme.space
  Row(
    modifier
      .tabsFrame(colors, stroke, InkTheme.size.tabs, stroke.rule)
      .height(IntrinsicSize.Min)
      .padding(horizontal = space.gutter - space.tabGap / 2)
      .selectableGroup(),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
  )
}

/**
 * Something other than [Tabs] in the tabs' place, such as a [SearchField] while searching: the same
 * box as the tabs (48 dp rounded up to whole device pixels, on the same 2 px rule, registered as a
 * row boundary), with [content] centred vertically on the 24 dp gutter.
 *
 * Swapping the tabs for this slot, or back, moves nothing else on the page: the panel redraws only
 * the slot's rectangle.
 *
 * @param modifier the [Modifier] for the slot.
 * @param content what takes the tabs' place.
 */
@Composable
public fun TabsSlot(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
  Box(
    modifier
      .tabsFrame(InkTheme.colors, InkTheme.stroke, InkTheme.size.tabs, InkTheme.stroke.rule)
      .padding(horizontal = InkTheme.space.gutter),
    contentAlignment = Alignment.CenterStart,
    content = content,
  )
}

/**
 * The tabs' box: paper, a row boundary, pixel-snapped [height], and the rule along the bottom,
 * [ruleWidth] (the rule as [Dp]) kept clear of the content.
 */
private fun Modifier.tabsFrame(
  colors: InkColors,
  stroke: InkStroke,
  height: Dp,
  ruleWidth: Dp,
): Modifier =
  fillMaxWidth()
    .background(colors.paper)
    .rowBoundary(bottomRulePx = stroke.rulePx)
    .pixelSnap(height)
    .drawRule(BarRule.Bottom, stroke.rulePx, colors.rule)
    .padding(bottom = ruleWidth)

/**
 * One word in [Tabs]: [label] in Sans 16 ([InkType.label]), at 600 and underlined when [selected].
 *
 * The tab's target spans the full height above the rule and half the gap on each side, and inverts
 * while pressed. Its width is that of its chosen label, so choosing a tab moves nothing.
 *
 * @param selected whether this tab is the chosen one.
 * @param onClick called when the tab is tapped; choose it here.
 * @param label the tab's word ("Unread", "Starred", "All"); no counts.
 * @param modifier the [Modifier] for this tab.
 * @param enabled whether the tab responds to taps; a disabled label is drawn in [InkColors.ink2].
 * @param interactionSource the source of its press interactions, or null for its own.
 */
@Composable
public fun Tab(
  selected: Boolean,
  onClick: () -> Unit,
  label: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  val style = InkTheme.type.label
  val chosenStyle = remember(style) { style.copy(fontWeight = FontWeight.SemiBold) }
  val measurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val (restPx, chosenPx) =
    remember(label, style, chosenStyle, density, measurer) {
      measurer.measure(label, style).size.width to measurer.measure(label, chosenStyle).size.width
    }
  val labelPx = if (selected) chosenPx else restPx
  val halfGap = InkTheme.space.tabGap / 2
  val overhang = TabsDefaults.UnderlineOverhang
  Box(
    modifier
      .fillMaxHeight()
      .drawWithContent {
        drawContent()
        if (selected) {
          val ltr = layoutDirection == LayoutDirection.Ltr
          val inset = halfGap.toPx() - overhang.toPx()
          val width = labelPx + 2 * overhang.toPx()
          val left = if (ltr) inset else size.width - inset - width
          // The underline sits on the rule below the tab, covering it.
          val bottom = size.height + stroke.rulePx
          drawRect(
            color = colors.ink,
            topLeft = Offset(left, bottom - stroke.tabPx),
            size = Size(width, stroke.tabPx.toFloat()),
          )
        }
      }
      .selectable(
        selected = selected,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        enabled = enabled,
        role = Role.Tab,
        onClick = onClick,
      )
      .padding(horizontal = halfGap),
    contentAlignment = Alignment.CenterStart,
  ) {
    Text(
      text = label,
      modifier = Modifier.width(with(density) { maxOf(restPx, chosenPx).toDp() }),
      color = if (enabled) colors.ink else colors.ink2,
      style = if (selected) chosenStyle else style,
      maxLines = 1,
      softWrap = false,
    )
  }
}

@Preview(widthDp = 440)
@Composable
private fun TabsPreview() {
  InkTheme {
    Column(Modifier.background(InkTheme.colors.paper)) {
      var chosen by remember { mutableIntStateOf(0) }
      Tabs {
        listOf("First", "Second", "Third").forEachIndexed { index, word ->
          Tab(selected = chosen == index, onClick = { chosen = index }, label = word)
        }
      }
    }
  }
}
