package me.ash.reader.ui.page.home.feeds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.sargunv.ink.ContentsRow
import me.ash.reader.domain.model.general.Filter

/**
 * The first row of the feeds home's contents: the tab's name ("Unread", "Starred" or "All", as
 * upstream's banner names it) and its [count], which opens every article. Paper's top-level
 * contents row, closed by a hairline. A zero or unknown count shows nothing.
 */
@Composable
fun FeedsBanner(
    modifier: Modifier = Modifier,
    filter: Filter,
    count: Int? = null,
    onClick: () -> Unit = {},
) {
    ContentsRow(
        name = filter.toName(),
        onClick = onClick,
        modifier = modifier,
        count = count ?: 0,
    )
}
