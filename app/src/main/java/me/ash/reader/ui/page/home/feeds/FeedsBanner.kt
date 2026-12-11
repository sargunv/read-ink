package me.ash.reader.ui.page.home.feeds

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.ContentsRow
import me.ash.reader.R
import me.ash.reader.domain.model.general.Filter

/**
 * The first row of the feeds home's contents: "All unread" (or "All starred", "All articles", by
 * the tab) and its [count], which opens every article. Paper's top-level contents row, closed by a
 * hairline. A zero or unknown count shows nothing.
 */
@Composable
fun FeedsBanner(
    modifier: Modifier = Modifier,
    filter: Filter,
    count: Int? = null,
    onClick: () -> Unit = {},
) {
    ContentsRow(
        name = stringResource(
            when (filter) {
                Filter.Unread -> R.string.read_ink_feeds_all_unread
                Filter.Starred -> R.string.read_ink_feeds_all_starred
                else -> R.string.read_ink_feeds_all_articles
            }
        ),
        onClick = onClick,
        modifier = modifier,
        count = count ?: 0,
    )
}
