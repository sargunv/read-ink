package me.ash.reader.ui.page.settings.color.flow

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import dev.sargunv.ink.ArticleRow
import me.ash.reader.R
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.infrastructure.preference.FlowArticleListTonalElevationPreference
import me.ash.reader.infrastructure.preference.FlowTopBarTonalElevationPreference
import me.ash.reader.ui.component.FilterBar
import me.ash.reader.ui.ext.formatAsString
import java.util.Date

/**
 * A sample of the article list: the tabs, then one article row. Paper's Article list page shows no
 * preview (its rows' settings are named plainly), so nothing calls this; it is kept, drawn with
 * Paper's rows, for upstream's call sites. The bar, filter bar style and tonal elevations are
 * ignored.
 */
@Composable
fun FlowPagePreview(
    @Suppress("UNUSED_PARAMETER") topBarTonalElevation: FlowTopBarTonalElevationPreference,
    @Suppress("UNUSED_PARAMETER") articleListTonalElevation: FlowArticleListTonalElevationPreference,
    @Suppress("UNUSED_PARAMETER") filterBarStyle: Int,
    @Suppress("UNUSED_PARAMETER") filterBarFilled: Boolean,
    @Suppress("UNUSED_PARAMETER") filterBarPadding: Dp,
    @Suppress("UNUSED_PARAMETER") filterBarTonalElevation: Dp,
) {
    var filter by remember { mutableStateOf(Filter.Unread) }
    val preview = generateArticleWithFeedPreview()

    Column {
        FilterBar(filter = filter) { filter = it }
        ArticleRow(
            headline = preview.article.title,
            onClick = {},
            source = "${preview.feed.name} · ${preview.article.dateString}",
            summary = preview.article.shortDescription,
            unread = preview.article.isUnread,
            starred = preview.article.isStarred,
            showHairline = false,
        )
    }
}

@Stable
@Composable
fun generateArticleWithFeedPreview(): ArticleWithFeed =
    ArticleWithFeed(
        Article(
            id = "",
            title = stringResource(R.string.preview_article_title),
            shortDescription = stringResource(R.string.preview_article_desc),
            rawDescription = stringResource(R.string.preview_article_desc),
            link = "",
            feedId = "",
            accountId = 0,
            date = Date(1654053729L),
            isStarred = true,
            img = null,
        ).apply {
            dateString = date.formatAsString(
                context = LocalContext.current,
                onlyHourMinute = true
            )
        },
        feed = Feed(
            id = "",
            name = stringResource(R.string.preview_feed_name),
            icon = "",
            accountId = 0,
            groupId = "",
            url = "",
        ),
    )
