package me.ash.reader.ui.page.settings.color.feeds

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRow
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.preference.FeedsGroupListExpandPreference
import me.ash.reader.infrastructure.preference.FeedsTopBarTonalElevationPreference
import me.ash.reader.ui.component.FilterBar

/**
 * A sample of the feeds list: the tabs, then one group with one feed, open when [groupListExpand]
 * is on. Paper's style pages show no previews (a contents list has nothing to preview), so nothing
 * calls this; it is kept, drawn with Paper's rows, for upstream's call sites. The bar, filter bar
 * style and tonal elevations are ignored.
 */
@Composable
fun FeedsPagePreview(
    @Suppress("UNUSED_PARAMETER") topBarTonalElevation: FeedsTopBarTonalElevationPreference,
    groupListExpand: FeedsGroupListExpandPreference,
    @Suppress("UNUSED_PARAMETER") filterBarStyle: Int,
    @Suppress("UNUSED_PARAMETER") filterBarFilled: Boolean,
    @Suppress("UNUSED_PARAMETER") filterBarPadding: Dp,
    @Suppress("UNUSED_PARAMETER") filterBarTonalElevation: Dp,
) {
    var filter by remember { mutableStateOf(Filter.Unread) }
    var expanded by remember(groupListExpand) { mutableStateOf(groupListExpand.value) }
    val group = generateGroupPreview()

    Column {
        FilterBar(filter = filter) { filter = it }
        ContentsGroup(
            name = group.name,
            expanded = expanded,
            onExpandedChange = { expanded = it },
            onClick = {},
        )
        if (expanded) FeedItemExpandSwitcher(isExpanded = true)
    }
}

@Stable
@Composable
fun FeedItemExpandSwitcher(isExpanded: Boolean) {
    FeedPreview(
        isExpanded = isExpanded
    )
}

@Stable
@Composable
fun FeedPreview(isExpanded: Boolean) {
    if (!isExpanded) return
    val feed = generateFeedPreview()
    ContentsRow(
        name = feed.name,
        onClick = {},
        count = feed.important,
        nested = true,
        last = true,
    )
}

@Stable
@Composable
fun generateFeedPreview(): Feed =
    Feed(
        id = "",
        name = stringResource(R.string.preview_feed_name),
        icon = "",
        accountId = 0,
        groupId = "",
        url = "",
        important = 100
    )

@Stable
@Composable
fun generateGroupPreview(): Group =
    Group(
        id = "",
        name = stringResource(R.string.defaults),
        accountId = 0,
    )
