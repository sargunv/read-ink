package me.ash.reader.ui.page.home.flow

import androidx.compose.runtime.Composable
import dev.sargunv.ink.DateDivider
import dev.sargunv.ink.DateDividerDefaults

/**
 * The day over a run of articles ("Today", "Yesterday"), as Paper's date divider (Sans 15/600).
 *
 * It scrolls with the list and never sticks: a header pinned over moving content would be redrawn
 * on every frame of a scroll, which ghosts on e-ink. The sticky header preference stays stored but
 * no longer changes anything. A divider sits on the gutter whether or not the rows show feed
 * icons, so [isShowFeedIcon] is ignored too.
 *
 * @param isFirst whether this is the first divider of the list, right under the tabs.
 */
@Composable
fun StickyHeader(
    dateString: String,
    @Suppress("UNUSED_PARAMETER") isShowFeedIcon: Boolean,
    @Suppress("UNUSED_PARAMETER") articleListTonalElevation: Int,
    isFirst: Boolean = false,
) {
    DateDivider(
        text = dateString,
        contentPadding =
            if (isFirst) DateDividerDefaults.FirstContentPadding
            else DateDividerDefaults.ContentPadding,
    )
}
