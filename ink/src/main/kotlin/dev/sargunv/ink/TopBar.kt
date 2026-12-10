package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.icons.InkIcons

/** Defaults for [TopBar], [IconButton] and the top bar's title kinds. */
public object TopBarDefaults {
  /** The insets a top bar pads for: the status bar and horizontal cutouts. */
  public val windowInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)

  /**
   * Whether a top bar draws its 2 px rule: true, except for the top bar of a [Page] with tabs,
   * where the tabs carry the rule so the chrome has one line.
   */
  public val rule: Boolean
    @Composable @ReadOnlyComposable get() = !LocalPageHasTabs.current

  /** 4 dp between the navigation icon's target and a page title ([TopBarTitle]). */
  public val TitleGap: Dp = 4.dp

  /** 2 dp between the navigation icon's target and a reader's label ([TopBarLabel]). */
  public val LabelGap: Dp = 2.dp

  /** 2 dp between a masthead and its chevron (plus the glyph's own margin, about 6 dp in all). */
  public val MastheadChevronGap: Dp = 2.dp
}

/**
 * Paper's top bar: 56 dp of paper with an optional [navigationIcon] at the start, a [title], up to
 * three [actions] at the end, and a 2 px rule ([InkStroke.rulePx] in [InkColors.rule]) along the
 * bottom. It never collapses, and nothing in it animates.
 *
 * The [title] takes one of three forms:
 * - a page title, [TopBarTitle] (Literata 22/400; or use the `String` overload of `TopBar`), after
 *   a back arrow;
 * - a reader's label, [TopBarLabel] ("← Technology", Sans 17/400), naming where back goes;
 * - a masthead, [TopBarMasthead] ("Read Ink ⌄" over a status line), with no navigation icon.
 *
 * Icons are plain glyphs on 48 dp targets ([IconButton]); nothing is drawn around them, and the
 * first and last targets sit [InkSize.barEdge] (8 device px) from the screen edges so their glyphs
 * land on whole pixels. Without a navigation icon the title starts on the 24 dp gutter.
 *
 * On e-ink, a change to the title or status redraws only that text; keep the actions the same
 * between states (a sync icon that does not spin, for example) so nothing else blinks.
 *
 * @param title the title, usually a [TopBarTitle], [TopBarLabel] or [TopBarMasthead]. It is laid
 *   out in the space between the navigation icon and the actions, in [InkType.title] by default.
 * @param modifier the [Modifier] for this bar.
 * @param navigationIcon the back (or close) [IconButton] at the start, or null for none.
 * @param actions the [IconButton]s at the end, at most three.
 * @param rule whether to draw the rule along the bottom. By default, true unless the bar is the
 *   [Page]'s top bar above tabs, which carry the rule instead.
 * @param windowInsets the insets the bar pads for; the paper extends under them.
 */
@Composable
public fun TopBar(
  title: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  navigationIcon: (@Composable () -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {},
  rule: Boolean = TopBarDefaults.rule,
  windowInsets: WindowInsets = TopBarDefaults.windowInsets,
) {
  BarLayout(
    modifier = modifier,
    height = InkTheme.size.topBar,
    rule = if (rule) BarRule.Bottom else BarRule.None,
    windowInsets = windowInsets,
  ) {
    if (navigationIcon != null) navigationIcon()
    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
      CompositionLocalProvider(LocalTopBarHasNavigation provides (navigationIcon != null)) {
        ProvideTextStyle(InkTheme.type.title, title)
      }
    }
    actions()
  }
}

/**
 * Paper's top bar for a drilled page: an optional back arrow, the page [title] in Literata 22/400
 * on one line, and up to three [actions]. See the slot overload for the details.
 *
 * @param title the page's title, ellipsized when it does not fit.
 * @param modifier the [Modifier] for this bar.
 * @param navigationIcon the back [IconButton] at the start, or null for none.
 * @param actions the [IconButton]s at the end, at most three.
 * @param rule whether to draw the rule along the bottom; see [TopBarDefaults.rule].
 * @param windowInsets the insets the bar pads for.
 */
@Composable
public fun TopBar(
  title: String,
  modifier: Modifier = Modifier,
  navigationIcon: (@Composable () -> Unit)? = null,
  actions: @Composable RowScope.() -> Unit = {},
  rule: Boolean = TopBarDefaults.rule,
  windowInsets: WindowInsets = TopBarDefaults.windowInsets,
) {
  TopBar(
    title = { TopBarTitle(title) },
    modifier = modifier,
    navigationIcon = navigationIcon,
    actions = actions,
    rule = rule,
    windowInsets = windowInsets,
  )
}

/**
 * A page title in a [TopBar]: Literata 22/400 ([InkType.title]) on one line, ellipsized, as Kobo's
 * "Reading settings". It starts [TopBarDefaults.TitleGap] after the navigation icon, or on the
 * gutter when the bar has none.
 *
 * @param text the title.
 * @param modifier the [Modifier] for this title.
 */
@Composable
public fun TopBarTitle(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier =
      modifier.padding(start = titleStart(TopBarDefaults.TitleGap)).semantics { heading() },
    style = InkTheme.type.title,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

/**
 * A reader's label in a [TopBar]: the name of where the back arrow goes ("← Technology", as
 * Kindle's "← Library"), in Sans 17/400 ([InkType.item]) on one line. It starts
 * [TopBarDefaults.LabelGap] after the navigation icon.
 *
 * @param text the name of the back arrow's destination.
 * @param modifier the [Modifier] for this label.
 */
@Composable
public fun TopBarLabel(text: String, modifier: Modifier = Modifier) {
  Text(
    text = text,
    modifier = modifier.padding(start = titleStart(TopBarDefaults.LabelGap)),
    style = InkTheme.type.item,
    maxLines = 1,
    overflow = TextOverflow.Ellipsis,
  )
}

/**
 * A home screen's masthead in a [TopBar]: the app's name in Literata 22/500 with a plain
 * `chevron-down` after it, drawn at the title's stroke weight, and an optional [status] line 4 dp
 * under it in Sans 14 [InkColors.ink2] ("Synced 10:40", "Syncing 4 of 12 feeds").
 *
 * The whole masthead is one target that opens a menu (an account menu, say), and inverts while
 * pressed. Use it in a bar without a navigation icon: it starts on the gutter.
 *
 * The status line is laid out as given. Change it at most once a second (count progress in words,
 * and keep the sync icon still), so the panel redraws that one line rather than blinking.
 *
 * @param text the masthead, usually the app's name.
 * @param onClick called when the masthead is tapped, usually to open its menu.
 * @param modifier the [Modifier] for this masthead; anchor the menu to it.
 * @param status the status line, or null for none.
 * @param onClickLabel what tapping does, for accessibility services ("Accounts").
 */
@Composable
public fun TopBarMasthead(
  text: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  status: String? = null,
  onClickLabel: String? = null,
) {
  val type = InkTheme.type
  Column(
    modifier
      .fillMaxHeight()
      .clickable(onClickLabel = onClickLabel, role = Role.Button, onClick = onClick)
      .padding(start = titleStart(TopBarDefaults.TitleGap), end = MastheadEndPadding),
    verticalArrangement = Arrangement.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = text,
        modifier =
          Modifier.weight(1f, fill = false).lineBox(MastheadLineHeight).semantics { heading() },
        style = type.title.copy(fontWeight = FontWeight.Medium, lineHeight = MastheadLineHeight),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(Modifier.width(TopBarDefaults.MastheadChevronGap))
      Icon(
        imageVector = InkIcons.ChevronDown,
        contentDescription = null,
        modifier = Modifier.padding(top = MastheadChevronDrop),
      )
    }
    if (status != null) {
      Text(
        text = status,
        modifier = Modifier.padding(top = InkTheme.space.sectionBelow).lineBox(StatusLineHeight),
        color = InkTheme.colors.ink2,
        style =
          type.source.copy(
            lineHeight = StatusLineHeight,
            fontFeatureSettings = InkType.TabularFigures,
          ),
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

/**
 * An icon button: a glyph on a 48 dp target ([InkSize.target]) with nothing drawn around it, as in
 * every e-ink product's top bar. Pressed, the whole target inverts, instantly and for at least 80
 * ms. Disabled, the glyph is drawn in [InkColors.ink2].
 *
 * @param onClick called when the button is tapped.
 * @param icon the glyph, from [InkIcons], drawn at [InkSize.icon].
 * @param contentDescription what the button does, for accessibility services ("Back", "Search").
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to taps.
 * @param interactionSource the source of its press interactions, or null for its own.
 */
@Composable
public fun IconButton(
  onClick: () -> Unit,
  icon: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  IconButton(
    onClick = onClick,
    modifier = modifier,
    enabled = enabled,
    interactionSource = interactionSource,
  ) {
    Icon(imageVector = icon, contentDescription = contentDescription)
  }
}

/**
 * An icon button with custom [content] on its 48 dp target, centered, such as "Aa" set as type in a
 * reader's bar: `IconButton(onClick) { Text("Aa", style = InkTheme.type.aa) }`. See the glyph
 * overload for the behavior.
 *
 * @param onClick called when the button is tapped.
 * @param modifier the [Modifier] for this button.
 * @param enabled whether the button responds to taps; disabled content is drawn in
 *   [InkColors.ink2].
 * @param interactionSource the source of its press interactions, or null for its own.
 * @param content the button's content, drawn in [LocalContentColor].
 */
@Composable
public fun IconButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable () -> Unit,
) {
  Box(
    modifier
      .size(InkTheme.size.target)
      .clickable(
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
      ),
    contentAlignment = Alignment.Center,
  ) {
    if (enabled) {
      content()
    } else {
      CompositionLocalProvider(LocalContentColor provides InkTheme.colors.ink2, content = content)
    }
  }
}

/** Where a bar draws its 2 px rule. */
internal enum class BarRule {
  None,
  Top,
  Bottom,
}

/**
 * The layout every Paper bar shares: paper, at least [height] tall (rounded up to whole pixels,
 * rule included), padded [InkSize.barEdge] from both sides, children centered vertically in the
 * space beside the rule. Children may use `fillMaxHeight` to fill that space.
 */
@Composable
internal fun BarLayout(
  modifier: Modifier,
  height: Dp,
  rule: BarRule,
  windowInsets: WindowInsets,
  content: @Composable RowScope.() -> Unit,
) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  val ruleWidth = stroke.rule
  Row(
    modifier
      .fillMaxWidth()
      .background(colors.paper)
      .windowInsetsPadding(windowInsets)
      .pixelSnap(height)
      .drawRule(rule, stroke.rulePx, colors.rule)
      .padding(
        top = if (rule == BarRule.Top) ruleWidth else 0.dp,
        bottom = if (rule == BarRule.Bottom) ruleWidth else 0.dp,
      )
      .height(IntrinsicSize.Min)
      .padding(horizontal = InkTheme.size.barEdge),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
  )
}

/** Draws a [BarRule] of [widthPx] device pixels in [color] across the full width. */
internal fun Modifier.drawRule(rule: BarRule, widthPx: Int, color: Color): Modifier =
  if (rule == BarRule.None) {
    this
  } else {
    drawBehind {
      val top = if (rule == BarRule.Top) 0f else size.height - widthPx
      drawRect(color, topLeft = Offset(0f, top), size = Size(size.width, widthPx.toFloat()))
    }
  }

/**
 * The start padding of a title kind: [gap] after a navigation icon, or the gutter less the bar's
 * edge inset when the bar has none, so the title starts on the gutter.
 */
@Composable
@ReadOnlyComposable
private fun titleStart(gap: Dp): Dp =
  if (LocalTopBarHasNavigation.current) gap else InkTheme.space.gutter - InkTheme.size.barEdge

/**
 * Makes a single line of text exactly [lineHeight] tall, centered, as CSS lays out a line box.
 *
 * Text whose face is taller than its role's line height (Literata at 22/26, Source Sans at 14/17)
 * measures taller than the line height, which would make a bar's stacked lines taller than Paper's
 * spec; the glyphs still draw where the line box puts them.
 */
internal fun Modifier.lineBox(lineHeight: TextUnit): Modifier = layout { measurable, constraints ->
  val placeable =
    measurable.measure(constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity))
  val height = lineHeight.roundToPx()
  layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
}

/** Whether the enclosing [TopBar] has a navigation icon before its title. */
private val LocalTopBarHasNavigation = compositionLocalOf { false }

/** Whether the enclosing [Page] has tabs, which carry the rule its top bar would draw. */
internal val LocalPageHasTabs = compositionLocalOf { false }

private val MastheadLineHeight = 26.sp
private val MastheadChevronDrop = 6.dp
private val MastheadEndPadding = 8.dp
private val StatusLineHeight = 17.sp

@Preview(widthDp = 440)
@Composable
private fun TopBarPreview() {
  InkTheme {
    Column(Modifier.background(InkTheme.colors.paper)) {
      TopBar(
        title = {
          TopBarMasthead(text = "Masthead", onClick = {}, status = "Updated 10:40")
        },
        actions = {
          IconButton(onClick = {}, icon = InkIcons.Sync, contentDescription = "Sync")
          IconButton(onClick = {}, icon = InkIcons.Add, contentDescription = "Add")
          IconButton(onClick = {}, icon = InkIcons.Settings, contentDescription = "Settings")
        },
      )
      Spacer(Modifier.height(12.dp))
      TopBar(
        title = "Page title",
        navigationIcon = {
          IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
        },
        actions = {
          IconButton(onClick = {}, icon = InkIcons.Search, contentDescription = "Search")
          IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
        },
      )
      Spacer(Modifier.height(12.dp))
      TopBar(
        title = { TopBarLabel("Previous page") },
        navigationIcon = {
          IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
        },
        actions = {
          IconButton(onClick = {}) { Text("Aa", style = InkTheme.type.aa) }
          IconButton(onClick = {}, icon = InkIcons.Share, contentDescription = "Share")
          IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
        },
      )
    }
  }
}
