package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.lazy.LazyListScope
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import me.ash.reader.domain.data.Diff
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed

/**
 * The articles and the date dividers between them. A hairline separates two articles; none is
 * drawn above a date divider, and the last article gets one only when [isLastHairlineShown]
 * (something follows the list).
 *
 * Date dividers scroll with the list (Paper has no sticky header), so [isShowStickyHeader] is
 * ignored; [articleListTonalElevation] too, as e-ink has no tonal surfaces. Each row reads the
 * feed icon preference itself, so dividers ignore [isShowFeedIcon].
 *
 * @param selectedArticleId the article open beside the list in a two-pane layout, whose row stays
 *   inverted; null for none.
 */
@Suppress("FunctionName")
fun LazyListScope.ArticleList(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    diffMap: Map<String, Diff>,
    isShowFeedIcon: Boolean,
    @Suppress("UNUSED_PARAMETER") isShowStickyHeader: Boolean,
    articleListTonalElevation: Int,
    selectedArticleId: String? = null,
    isLastHairlineShown: Boolean = false,
    isMenuEnabled: Boolean = true,
    onClick: (ArticleWithFeed, Int) -> Unit = { _, _ -> },
    onToggleStarred: (ArticleWithFeed) -> Unit = {},
    onToggleRead: (ArticleWithFeed) -> Unit = {},
    onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? = null,
    onShare: ((ArticleWithFeed) -> Unit)? = null,
    onOpenInBrowser: ((ArticleWithFeed) -> Unit)? = null,
) {
    items(
        count = pagingItems.itemCount,
        key = pagingItems.itemKey(::key),
        contentType = pagingItems.itemContentType(::contentType),
    ) { index ->
        when (val item = pagingItems[index]) {
            is ArticleFlowItem.Article -> {
                val article = item.articleWithFeed.article
                val isLast = index == pagingItems.itemCount - 1
                LongPressArticleItem(
                    articleWithFeed = item.articleWithFeed,
                    isUnread = diffMap[article.id]?.isUnread ?: article.isUnread,
                    isSelected = article.id == selectedArticleId,
                    showHairline =
                        if (isLast) isLastHairlineShown
                        else pagingItems.peek(index + 1) is ArticleFlowItem.Article,
                    onClick = { onClick(it, index) },
                    isMenuEnabled = isMenuEnabled,
                    onToggleStarred = onToggleStarred,
                    onToggleRead = onToggleRead,
                    onMarkAboveAsRead =
                        if (index == 1) null
                        else onMarkAboveAsRead, // index == 0 -> ArticleFlowItem.Date
                    onMarkBelowAsRead = if (isLast) null else onMarkBelowAsRead,
                    onShare = onShare,
                    onOpenInBrowser = onOpenInBrowser,
                )
            }

            is ArticleFlowItem.Date -> {
                StickyHeader(
                    dateString = item.date,
                    isShowFeedIcon = isShowFeedIcon,
                    articleListTonalElevation = articleListTonalElevation,
                    isFirst = !item.showSpacer,
                )
            }

            else -> {}
        }
    }
}

private fun key(item: ArticleFlowItem): String {
    return when (item) {
        is ArticleFlowItem.Article -> item.articleWithFeed.article.id
        is ArticleFlowItem.Date -> item.date
    }
}

private fun contentType(item: ArticleFlowItem): Int {
    return when (item) {
        is ArticleFlowItem.Article -> CONTENT_TYPE_ARTICLE
        is ArticleFlowItem.Date -> CONTENT_TYPE_DATE_HEADER
    }
}

const val CONTENT_TYPE_ARTICLE = 1
const val CONTENT_TYPE_DATE_HEADER = 2
