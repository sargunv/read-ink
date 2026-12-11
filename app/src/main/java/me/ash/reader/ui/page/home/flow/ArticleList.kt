package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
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
 * With [isShowStickyHeader] (upstream's "Sticky publication date header", off by default), each
 * date divider stays at the top of the list, on paper, until the next day's pushes it off (see
 * [StickyHeader]). As upstream warns, that needs every loaded item peeked to place the headers.
 * Otherwise dividers scroll with the list. [articleListTonalElevation] is ignored, as e-ink has no tonal surfaces,
 * and each row reads the feed icon preference itself, so dividers ignore [isShowFeedIcon].
 *
 * Either way there is one list item per paging item, so list and paging indices stay equal.
 *
 * @param selectedArticleId the article open beside the list in a two-pane layout, whose row stays
 *   inverted; null for none.
 * @param listState the list's state, which tells a pinned date divider when rows scroll under it
 *   (it then closes with a hairline); null for none.
 */
@Suppress("FunctionName")
fun LazyListScope.ArticleList(
    pagingItems: LazyPagingItems<ArticleFlowItem>,
    diffMap: Map<String, Diff>,
    isShowFeedIcon: Boolean,
    isShowStickyHeader: Boolean,
    articleListTonalElevation: Int,
    selectedArticleId: String? = null,
    listState: LazyListState? = null,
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
    val itemContent: @Composable (index: Int, item: ArticleFlowItem?) -> Unit = { index, item ->
        val bandPx = with(LocalDensity.current) { PinnedBand.roundToPx() }
        when (item) {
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
                    isSticky = isShowStickyHeader,
                    isPinned = { listState != null && listState.isPinned(index.toListIndex(), bandPx) },
                )
            }

            else -> {}
        }
    }

    if (!isShowStickyHeader) {
        items(
            count = pagingItems.itemCount,
            key = pagingItems.itemKey(::key),
            contentType = pagingItems.itemContentType(::contentType),
        ) { index ->
            itemContent(index, pagingItems[index])
        }
    } else {
        // https://issuetracker.google.com/issues/193785330: sticky headers with paging-compose
        // have to peek every item to find where the headers go. Getting the item in its content
        // (rather than peeking) still asks the pager to load the next page.
        for (index in 0 until pagingItems.itemCount) {
            when (val item = pagingItems.peek(index)) {
                is ArticleFlowItem.Date ->
                    stickyHeader(key = key(item), contentType = contentType(item)) {
                        itemContent(index, pagingItems[index])
                    }

                is ArticleFlowItem.Article ->
                    item(key = key(item), contentType = contentType(item)) {
                        itemContent(index, pagingItems[index])
                    }

                // Not loaded yet: a placeholder, so indices still match the pager's.
                null -> item(contentType = contentType(null)) { itemContent(index, pagingItems[index]) }
            }
        }
    }
}

/**
 * Whether rows are scrolling under the pinned date divider at [listIndex], so it draws its band of
 * [bandPx] and hairline below it: once the list's first row is past the divider's own place, and
 * not while the next day's divider is within the band, pushing this one off. The band is drawn
 * outside the divider, over whatever is below it, so then it would draw its hairline across the
 * next divider's top padding.
 */
private fun LazyListState.isPinned(listIndex: Int, bandPx: Int): Boolean {
    val scrolledUnder = firstVisibleItemIndex > listIndex ||
        firstVisibleItemIndex == listIndex && firstVisibleItemScrollOffset > 0
    if (!scrolledUnder) return false
    val visible = layoutInfo.visibleItemsInfo
    val divider = visible.firstOrNull { it.index == listIndex } ?: return true
    val next = visible.firstOrNull {
        it.index > listIndex && it.contentType == CONTENT_TYPE_DATE_HEADER
    } ?: return true
    return next.offset >= divider.offset + divider.size + bandPx
}

private fun key(item: ArticleFlowItem): String {
    return when (item) {
        is ArticleFlowItem.Article -> item.articleWithFeed.article.id
        is ArticleFlowItem.Date -> item.date
    }
}

private fun contentType(item: ArticleFlowItem?): Int {
    return when (item) {
        is ArticleFlowItem.Article -> CONTENT_TYPE_ARTICLE
        is ArticleFlowItem.Date -> CONTENT_TYPE_DATE_HEADER
        null -> CONTENT_TYPE_PLACEHOLDER
    }
}

const val CONTENT_TYPE_ARTICLE = 1
const val CONTENT_TYPE_DATE_HEADER = 2
private const val CONTENT_TYPE_PLACEHOLDER = 4
