package me.ash.reader.ui.page.home.flow

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.sargunv.ink.DateDivider
import dev.sargunv.ink.DateDividerDefaults

/**
 * The day over a run of articles ("Today", "Yesterday"), as Paper's date divider (Sans 15/600).
 *
 * It scrolls with the list unless the "Sticky publication date header" setting pins it (see
 * [ArticleList]), when [modifier] gives it the paper it covers the rows with. A divider sits on the
 * gutter whether or not the rows show feed icons, so [isShowFeedIcon] is ignored, and e-ink has no
 * tonal surfaces, so [articleListTonalElevation] is too.
 *
 * @param isFirst whether this is the first divider of the list, right under the tabs.
 */
@Composable
fun StickyHeader(
    dateString: String,
    @Suppress("UNUSED_PARAMETER") isShowFeedIcon: Boolean,
    @Suppress("UNUSED_PARAMETER") articleListTonalElevation: Int,
    isFirst: Boolean = false,
    modifier: Modifier = Modifier,
) {
    DateDivider(
        text = dateString,
        modifier = modifier,
        contentPadding =
            if (isFirst) DateDividerDefaults.FirstContentPadding
            else DateDividerDefaults.ContentPadding,
    )
}
