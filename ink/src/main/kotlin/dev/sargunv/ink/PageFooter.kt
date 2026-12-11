package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imeAnimationTarget
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Defaults for [PageFooter]. */
public object PageFooterDefaults {
  /** 36 dp, the footer's height, as a reader's [ReaderFooter]. */
  public val Height: Dp = 36.dp

  /**
   * The insets the footer pads for: the navigation bar and horizontal cutouts, and the keyboard
   * while it shows, so the footer stays above the keyboard and the list's pages end at its top
   * rather than under it. The footer jumps to where the keyboard will end up, once, rather than
   * following its animation.
   */
  @OptIn(ExperimentalLayoutApi::class)
  public val windowInsets: WindowInsets
    @Composable
    get() =
      WindowInsets.systemBars
        .union(WindowInsets.imeAnimationTarget)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

  /**
   * The footer's text for page [page] of [count] ("2 of 7"), or the page alone ("2") while the
   * count is not known, or nothing when the page is not known or the list fits on one page.
   */
  @Composable
  public fun text(page: Int?, count: Int?): String =
    when {
      page == null || count == 1 -> ""
      count == null -> page.toString()
      else -> stringResource(R.string.ink_page_position, page, count)
    }
}

/**
 * The quiet footer of a paged list (paper.md 4.18): "2 of 7" in Sans 13 ([InkType.tool])
 * [InkColors.ink2], centred on a strip of paper 36 dp tall above the navigation bar, like the folio
 * of Boox's Library and Kindle's "Page 2 of 7". No arrows, no rule.
 *
 * It shows the page alone ("2") until [PagedState.pageCount] is known, so it never guesses a total,
 * and nothing for a list that fits on one page, keeping its strip so nothing moves when the list
 * grows. While [state] scrolls continuously ([PagedState.isPaged] false) it takes no space at all,
 * and the list runs to the bottom of the screen as before.
 *
 * Place it under the list, for example as a [Page]'s `bottomBar`: the list's pages end above it. It
 * changes only when a page is turned, so it adds no panel updates of its own.
 *
 * @param state the list's paged state.
 * @param modifier the [Modifier] for this footer.
 * @param windowInsets the insets the footer pads for; the paper extends under them.
 */
@Composable
public fun PageFooter(
  state: PagedState,
  modifier: Modifier = Modifier,
  windowInsets: WindowInsets = PageFooterDefaults.windowInsets,
) {
  if (!state.isPaged) return
  val page = state.currentPage
  val count = state.pageCount
  val text = PageFooterDefaults.text(page, count)
  val description =
    when {
      page == null || count == 1 -> ""
      count == null -> stringResource(R.string.ink_page_position_unknown_description, page)
      else -> stringResource(R.string.ink_page_position_description, page, count)
    }
  Box(
    modifier
      .fillMaxWidth()
      .background(InkTheme.colors.paper)
      .windowInsetsPadding(windowInsets)
      .pixelSnap(PageFooterDefaults.Height)
      .clearAndSetSemantics { if (description.isNotEmpty()) contentDescription = description },
    contentAlignment = Alignment.Center,
  ) {
    Text(text, style = InkTheme.type.tool, color = InkTheme.colors.ink2, maxLines = 1)
  }
}
