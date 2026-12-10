package me.ash.reader.ui.page.home.feeds

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.sargunv.ink.ContentsRow
import dev.sargunv.ink.ContentsRowDefaults
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.infrastructure.preference.LocalFeedsFeedIcon
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.menu.LongPressMenuBox

/**
 * A feed in the feeds home's contents: Paper's nested contents row, indented to its group's name,
 * with its count. Feeds inside a group have no hairlines; the [isLastItem] of a group closes it
 * with one, unless [showHairline] says otherwise (at the end of the list). The favicon shows only
 * when the "feed icon" preference is on.
 *
 * A long-press keeps the row inverted and hangs [menu] from it ([onLongClick] runs first, to select
 * the feed for the menu's actions). Without a [menu] the row has no long-press.
 */
@Composable
fun FeedItem(
    feed: Feed,
    modifier: Modifier = Modifier,
    isLastItem: Boolean = false,
    showHairline: Boolean = isLastItem,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
) {
    val icon: (@Composable () -> Unit)? =
        if (LocalFeedsFeedIcon.current.value) {
            { FeedIcon(feedName = feed.name, iconUrl = feed.icon) }
        } else {
            null
        }
    if (menu == null) {
        ContentsRow(
            name = feed.name,
            onClick = onClick,
            modifier = modifier,
            count = feed.important,
            nested = true,
            last = isLastItem,
            icon = icon,
            showHairline = showHairline,
        )
        return
    }
    LongPressMenuBox(
        modifier = modifier,
        anchor = ContentsRowDefaults.menuAnchor(nested = true, last = isLastItem),
        menu = menu,
    ) { selected, openMenu ->
        ContentsRow(
            name = feed.name,
            onClick = onClick,
            count = feed.important,
            nested = true,
            last = isLastItem,
            icon = icon,
            showHairline = showHairline,
            inverted = selected,
            onLongClick = {
                onLongClick()
                openMenu()
            },
        )
    }
}

/** Upstream's signature, for callers not yet ported: the row while [isExpanded], with no menu. */
@Deprecated("Fold feeds by leaving them out of the list, and pass a menu")
@Composable
fun FeedItem(
    feed: Feed,
    isLastItem: () -> Boolean = { false },
    isExpanded: () -> Boolean,
    onClick: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") onLongClick: () -> Unit = {},
) {
    if (isExpanded()) FeedItem(feed = feed, isLastItem = isLastItem(), onClick = onClick)
}
