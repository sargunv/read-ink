package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import coil.size.Precision
import coil.size.Scale
import dev.sargunv.ink.ArticleRow
import dev.sargunv.ink.ArticleRowDefaults
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import me.ash.reader.R
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.infrastructure.preference.FlowArticleListDescPreference
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedName
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTime
import me.ash.reader.ui.component.FeedIcon
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.component.base.SIZE_1000
import me.ash.reader.ui.component.menu.LongPressMenuBox
import me.ash.reader.ui.page.settings.color.flow.generateArticleWithFeedPreview

/**
 * An article in the list, as Paper's article row (Instapaper's list): the source line ("The Verge ·
 * 10:40", with a small filled star when starred), the headline, a two-line summary in gray and a
 * 72 dp grayscale thumbnail at the end.
 *
 * The headline's weight is the only unread mark: no dot, and read articles are not grayed out. The
 * row inverts while pressed and while [inverted] (its long-press menu is open, or it is the
 * article open beside the list).
 */
@Composable
fun ArticleItem(
    modifier: Modifier = Modifier,
    articleWithFeed: ArticleWithFeed,
    isUnread: Boolean = articleWithFeed.article.isUnread,
    showHairline: Boolean = true,
    inverted: Boolean = false,
    onClick: (ArticleWithFeed) -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val feed = articleWithFeed.feed
    val article = articleWithFeed.article

    ArticleItem(
        modifier = modifier,
        feedName = feed.name,
        feedIconUrl = feed.icon,
        title = article.title,
        shortDescription = article.shortDescription,
        timeString = article.dateString,
        imgData = article.img,
        isStarred = article.isStarred,
        isUnread = isUnread,
        showHairline = showHairline,
        inverted = inverted,
        onClick = { onClick(articleWithFeed) },
        onLongClick = onLongClick,
    )
}

/**
 * The stateless [ArticleItem]. The article list's preferences choose what the row shows: the feed's
 * icon ([feedIconUrl], off by default) and name and the time in the source line, the summary, and
 * the thumbnail. A summary is two lines at most whichever length is chosen.
 */
@Composable
fun ArticleItem(
    modifier: Modifier = Modifier,
    feedName: String = "",
    feedIconUrl: String? = null,
    title: String = "",
    shortDescription: String = "",
    timeString: String? = null,
    imgData: Any? = null,
    isStarred: Boolean = false,
    isUnread: Boolean = false,
    showHairline: Boolean = true,
    inverted: Boolean = false,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val articleListFeedIcon = LocalFlowArticleListFeedIcon.current
    val articleListFeedName = LocalFlowArticleListFeedName.current
    val articleListImage = LocalFlowArticleListImage.current
    val articleListDesc = LocalFlowArticleListDesc.current
    val articleListDate = LocalFlowArticleListTime.current

    val name = feedName.takeIf { articleListFeedName.value && it.isNotBlank() }
    val time = timeString.takeIf { articleListDate.value && !it.isNullOrBlank() }
    val source =
        when {
            name != null && time != null -> stringResource(R.string.read_ink_flow_source, name, time)
            else -> name ?: time
        }

    val colors = InkTheme.colors
    ArticleRow(
        headline = title,
        onClick = onClick,
        modifier = modifier,
        source = source,
        sourceIcon =
            if (articleListFeedIcon.value) {
                {
                    FeedIcon(
                        feedName = feedName,
                        iconUrl = feedIconUrl,
                        size = ArticleRowDefaults.SourceIconSize,
                    )
                }
            } else {
                null
            },
        summary =
            shortDescription.takeIf {
                articleListDesc != FlowArticleListDescPreference.NONE && it.isNotBlank()
            },
        unread = isUnread,
        starred = isStarred,
        thumbnail =
            if (imgData != null && articleListImage.value) {
                {
                    RYAsyncImage(
                        modifier = Modifier.fillMaxSize(),
                        data = imgData,
                        scale = Scale.FILL,
                        precision = Precision.INEXACT,
                        size = SIZE_1000,
                        contentScale = ContentScale.Crop,
                        colorFilter = ArticleRowDefaults.thumbnailColorFilter(colors),
                    )
                }
            } else {
                null
            },
        showHairline = showHairline,
        inverted = inverted,
        onLongClick = onLongClick,
    )
}

/**
 * An [ArticleItem] with its long-press menu (Kindle's long-press on a book): the row stays inverted
 * while the menu hangs from it. Swiping is gone, since a row that slides is motion on e-ink; the
 * swipe preferences stay stored.
 *
 * @param isSelected whether this is the article open beside the list, which keeps the row
 *   inverted.
 */
@Composable
fun LongPressArticleItem(
    articleWithFeed: ArticleWithFeed,
    isUnread: Boolean = articleWithFeed.article.isUnread,
    isSelected: Boolean = false,
    showHairline: Boolean = true,
    onClick: (ArticleWithFeed) -> Unit = {},
    isMenuEnabled: Boolean = true,
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
    onOpenInBrowser: ((ArticleWithFeed) -> Unit)? = null,
) {
    if (!isMenuEnabled) {
        ArticleItem(
            articleWithFeed = articleWithFeed,
            isUnread = isUnread,
            showHairline = showHairline,
            inverted = isSelected,
            onClick = onClick,
        )
        return
    }
    LongPressMenuBox(
        menu = { dismiss ->
            ArticleItemMenuContent(
                articleWithFeed = articleWithFeed,
                isStarred = articleWithFeed.article.isStarred,
                isRead = !isUnread,
                onToggleStarred = onToggleStarred,
                onToggleRead = onToggleRead,
                onMarkAboveAsRead = onMarkAboveAsRead,
                onMarkBelowAsRead = onMarkBelowAsRead,
                onShare = onShare,
                onOpenInBrowser = onOpenInBrowser,
                onItemClick = dismiss,
            )
        }
    ) { selected, openMenu ->
        ArticleItem(
            articleWithFeed = articleWithFeed,
            isUnread = isUnread,
            showHairline = showHairline,
            inverted = selected || isSelected,
            onClick = onClick,
            onLongClick = openMenu,
        )
    }
}

/**
 * The items of an article's long-press menu, in groups: star and read state, marking the articles
 * above or below as read, then sharing and opening the link. Paper's menus have no icons. Each item
 * calls [onItemClick] first, to close the menu.
 */
@Composable
fun ArticleItemMenuContent(
    articleWithFeed: ArticleWithFeed,
    isStarred: Boolean = false,
    isRead: Boolean = false,
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
    onOpenInBrowser: ((ArticleWithFeed) -> Unit)? = null,
    onItemClick: (() -> Unit)? = null,
) {
    fun choose(action: (ArticleWithFeed) -> Unit): () -> Unit = {
        onItemClick?.invoke()
        action(articleWithFeed)
    }

    MenuItem(
        text = stringResource(if (isStarred) R.string.read_ink_flow_unstar else R.string.read_ink_flow_star),
        onClick = choose(onToggleStarred),
    )
    MenuItem(
        text = stringResource(if (isRead) R.string.mark_as_unread else R.string.mark_as_read),
        onClick = choose(onToggleRead),
    )

    if (onMarkAboveAsRead != null || onMarkBelowAsRead != null) {
        MenuDivider()
    }
    onMarkAboveAsRead?.let {
        MenuItem(
            text = stringResource(R.string.mark_above_as_read),
            onClick = choose(it),
        )
    }
    onMarkBelowAsRead?.let {
        MenuItem(
            text = stringResource(R.string.mark_below_as_read),
            onClick = choose(it),
        )
    }

    if (onShare != null || onOpenInBrowser != null) {
        MenuDivider()
    }
    onShare?.let {
        MenuItem(text = stringResource(R.string.share), onClick = choose(it))
    }
    onOpenInBrowser?.let {
        MenuItem(text = stringResource(R.string.open_in_browser), onClick = choose(it))
    }
}

@Preview(widthDp = 440)
@Composable
fun ArticleItemPreview() {
    InkTheme {
        Column {
            ArticleItem(articleWithFeed = generateArticleWithFeedPreview(), isUnread = true)
            ArticleItem(
                articleWithFeed = generateArticleWithFeedPreview(),
                isUnread = false,
                showHairline = false,
            )
        }
    }
}
