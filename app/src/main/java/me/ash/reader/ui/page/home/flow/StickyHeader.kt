package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.DateDivider
import dev.sargunv.ink.DateDividerDefaults
import dev.sargunv.ink.InkTheme

/**
 * The day over a run of articles ("Today", "Yesterday"), as Paper's date divider (Sans 15/600).
 *
 * It scrolls with the list unless the "Sticky publication date header" setting pins it (see
 * [ArticleList]). Pinned, it is on paper, and while [isPinned] says rows are scrolling under it, a
 * band of paper [PinnedBand] tall continues below it and ends in a row hairline, so the row under it
 * is cut off cleanly instead of running into the divider's text. The band is drawn outside the
 * divider's bounds, so pinning never changes the list's layout. A divider sits on the gutter
 * whether or not the rows show feed icons, so [isShowFeedIcon] is ignored, and e-ink has no tonal
 * surfaces, so [articleListTonalElevation] is too.
 *
 * @param isFirst whether this is the first divider of the list, right under the tabs.
 * @param isSticky whether the divider is pinned to the top of the list while its day scrolls.
 * @param isPinned whether rows are scrolling under the pinned divider; read while drawing.
 */
@Composable
fun StickyHeader(
    dateString: String,
    @Suppress("UNUSED_PARAMETER") isShowFeedIcon: Boolean,
    @Suppress("UNUSED_PARAMETER") articleListTonalElevation: Int,
    isFirst: Boolean = false,
    isSticky: Boolean = false,
    isPinned: () -> Boolean = { false },
    modifier: Modifier = Modifier,
) {
    val colors = InkTheme.colors
    val hairlinePx = InkTheme.stroke.hairlinePx
    val inset = InkTheme.space.ruleInset
    DateDivider(
        text = dateString,
        modifier =
            if (!isSticky) modifier
            else
                modifier
                    .drawWithContent {
                        drawContent()
                        if (isPinned()) {
                            // Whole pixels: the divider is placed on a pixel and so is its band.
                            val band = PinnedBand.roundToPx().toFloat()
                            drawRect(colors.paper, Offset(0f, size.height), Size(size.width, band))
                            // A row hairline, on the rule extent (symmetric, so either direction).
                            val left = inset.roundToPx().toFloat()
                            drawRect(
                                colors.line,
                                Offset(left, size.height + band - hairlinePx),
                                Size(size.width - 2 * left, hairlinePx.toFloat()),
                            )
                        }
                    }
                    .background(colors.paper),
        contentPadding =
            if (isFirst) DateDividerDefaults.FirstContentPadding
            else DateDividerDefaults.ContentPadding,
    )
}

/** The paper below a pinned date divider, down to its hairline. */
internal val PinnedBand = 12.dp
