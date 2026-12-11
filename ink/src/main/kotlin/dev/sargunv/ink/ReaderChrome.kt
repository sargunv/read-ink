package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons

/**
 * A reader's chrome, summoned by a tap: draws [topBar] at the top and [toolbar] at the bottom over
 * [content] while [visible], as Kindle and Instapaper do.
 *
 * The bars overlay the page without reflowing it: [content] is laid out at the full size whether or
 * not they show, so summoning and dismissing them changes only the bars' rectangles on the panel.
 * Show and hide take one frame each, with no animation, so each is a single panel update. Give the
 * page a top margin (about 72 dp below the status bar) where the top bar lands, so nothing
 * important hides under it.
 *
 * The chrome does not decide when to show: toggle [visible] from a tap in the middle of the page
 * ([ReaderChromeDefaults.isSummonTap]), and keep it on when the reader's "hide toolbars" setting is
 * off. While the bars show they take every touch on their own area, so a tap between two icons does
 * not reach the page below.
 *
 * At rest, show a [ReaderFooter] in [content] instead; the toolbar covers it when summoned.
 *
 * @param visible whether the bars show.
 * @param topBar the reader's [TopBar] ("← Technology", "Aa", share, more).
 * @param toolbar the reader's [Toolbar] (star, mark unread, full text, listen, next).
 * @param modifier the [Modifier] for the chrome and page.
 * @param content the page.
 */
@Composable
public fun ReaderChrome(
  visible: Boolean,
  topBar: @Composable () -> Unit,
  toolbar: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  Box(modifier) {
    Box(Modifier.fillMaxSize()) { content() }
    if (visible) {
      Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().blockTouches()) { topBar() }
      Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().blockTouches()) { toolbar() }
    }
  }
}

/** Defaults for [ReaderChrome]. */
public object ReaderChromeDefaults {
  /**
   * Where across the page a tap summons the chrome, as fractions of the page's width: the middle
   * third, as on Kindle. The outer thirds are left for the page itself (a page turn, a selection),
   * and taps on links and images go to them, not to the chrome.
   */
  public val SummonZone: ClosedFloatingPointRange<Float> = (1f / 3f)..(2f / 3f)

  /**
   * Whether a tap [xFraction] of the way across the page (0 at the left edge, 1 at the right)
   * summons the chrome; see [SummonZone]. The zone is symmetric, so it reads the same in
   * right-to-left layouts.
   */
  public fun isSummonTap(xFraction: Float): Boolean = xFraction in SummonZone

  /**
   * The page a tap [xFraction] of the way across the page (0 at the left edge, 1 at the right)
   * turns to while the reader turns pages (paper.md 4.18), Kindle's zones: the start third turns
   * back and the end third forward (left and right in left-to-right layouts, mirrored in
   * right-to-left ones). Null for the middle third, which summons the chrome ([isSummonTap]).
   */
  public fun pageTurnOf(xFraction: Float, layoutDirection: LayoutDirection): PageDirection? {
    val towardEnd =
      when {
        xFraction < SummonZone.start -> false
        xFraction > SummonZone.endInclusive -> true
        else -> return null
      }
    val forward = if (layoutDirection == LayoutDirection.Ltr) towardEnd else !towardEnd
    return if (forward) PageDirection.Forward else PageDirection.Backward
  }
}

/** Defaults for [ReaderFooter]. */
public object ReaderFooterDefaults {
  /** 36 dp, the footer's height. */
  public val Height: Dp = 36.dp

  /** The insets the footer pads for: the navigation bar and horizontal cutouts. */
  public val windowInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
}

/**
 * The quiet footer of a reader at rest, as Kindle's: a [start] and an [end] note ("7 min left in
 * article", "12%") in Sans 13 ([InkType.tool]) [InkColors.ink2], on a strip of paper 36 dp tall
 * with the text on the 24 dp gutter. Place it at the bottom of the page, and end the page's text on
 * a whole line above it.
 *
 * Update its notes at most once per page or paragraph, not as the page scrolls, so the panel does
 * not redraw it on every frame.
 *
 * @param modifier the [Modifier] for this footer.
 * @param start the note at the start, usually a [Text].
 * @param end the note at the end, usually a [Text]; figures are tabular.
 * @param windowInsets the insets the footer pads for; the paper extends under them.
 */
@Composable
public fun ReaderFooter(
  modifier: Modifier = Modifier,
  start: @Composable () -> Unit = {},
  end: @Composable () -> Unit = {},
  windowInsets: WindowInsets = ReaderFooterDefaults.windowInsets,
) {
  val space = InkTheme.space
  Row(
    modifier
      .fillMaxWidth()
      .background(InkTheme.colors.paper)
      .windowInsetsPadding(windowInsets)
      .pixelSnap(ReaderFooterDefaults.Height)
      .padding(horizontal = space.gutter),
    horizontalArrangement = Arrangement.spacedBy(space.rowGap),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CompositionLocalProvider(LocalContentColor provides InkTheme.colors.ink2) {
      ProvideTextStyle(InkTheme.type.tool) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) { start() }
        end()
      }
    }
  }
}

/**
 * The quiet footer of a reader at rest, with text notes. See the slot overload.
 *
 * @param start the note at the start ("7 min left in article").
 * @param end the note at the end ("12%").
 * @param modifier the [Modifier] for this footer.
 * @param windowInsets the insets the footer pads for.
 */
@Composable
public fun ReaderFooter(
  start: String,
  end: String,
  modifier: Modifier = Modifier,
  windowInsets: WindowInsets = ReaderFooterDefaults.windowInsets,
) {
  ReaderFooter(
    modifier = modifier,
    start = { Text(start, maxLines = 1, overflow = TextOverflow.Ellipsis) },
    end = { Text(end, maxLines = 1) },
    windowInsets = windowInsets,
  )
}

/** Takes every touch on this element's area, so none reaches what is drawn under it. */
private fun Modifier.blockTouches(): Modifier = pointerInput(Unit) {}

@Preview(widthDp = 440, heightDp = 400)
@Composable
private fun ReaderChromePreview() {
  InkTheme {
    ReaderChrome(
      visible = true,
      topBar = {
        TopBar(
          title = { TopBarLabel("Previous page") },
          navigationIcon = {
            IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
          },
          actions = {
            IconButton(onClick = {}) { Text("Aa", style = InkTheme.type.aa) }
            IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
          },
        )
      },
      toolbar = {
        Toolbar {
          ToolbarItem(onClick = {}, icon = InkIcons.Star, label = "Star")
          ToolbarItem(onClick = {}, icon = InkIcons.ArrowRight, label = "Next")
        }
      },
      modifier = Modifier.background(InkTheme.colors.paper),
    ) {
      Column(Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 72.dp)) {
        Text("The page, which the bars cover without reflowing.", style = InkTheme.type.body)
      }
    }
  }
}

@Preview(widthDp = 440)
@Composable
private fun ReaderFooterPreview() {
  InkTheme { ReaderFooter(start = "7 min left in article", end = "12%") }
}
