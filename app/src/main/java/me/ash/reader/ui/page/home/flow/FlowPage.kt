package me.ash.reader.ui.page.home.flow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.EmptyState
import dev.sargunv.ink.ErrorState
import dev.sargunv.ink.LoadingLine
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.TopBarTitle
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.data.Diff
import me.ash.reader.domain.data.FilterState
import me.ash.reader.domain.data.PagerData
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.general.MarkAsReadConditions
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDateStickyHeader
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTonalElevation
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarPadding
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarStyle
import me.ash.reader.infrastructure.preference.LocalFlowFilterBarTonalElevation
import me.ash.reader.infrastructure.preference.LocalMarkAsReadOnScroll
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalSettings
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.ui.component.FilterBar
import me.ash.reader.ui.component.base.AppToasts
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel

/**
 * Items the [LazyColumn] shows before the first article. There are none: the group or feed's name
 * is the top bar's title (Paper's page bar) rather than a large first item. Convert every paging
 * index through [toListIndex] (and [toPagingIndex] the other way), so a header added later only
 * needs this count to change.
 */
internal const val HEADER_ITEM_COUNT = 0
private const val END_ITEM_KEY = "me.ash.reader.flow.end"
private const val CONTENT_TYPE_END = 3

/**
 * How long a list may take to load before "Loading…" is drawn, so that a quick load never
 * flashes it.
 */
private const val LOADING_LINE_DELAY_MILLIS = 300L

/** The [LazyColumn] index of the paging item at this index. */
internal fun Int.toListIndex(): Int = this + HEADER_ITEM_COUNT

/** The paging item index of this [LazyColumn] index; negative for a header item. */
@Suppress("unused")
private fun Int.toPagingIndex(): Int = this - HEADER_ITEM_COUNT

@Composable
fun FlowPage(
    isTwoPane: Boolean,
    viewModel: ArticleListReaderViewModel,
    onNavigateUp: () -> Unit,
    navigateToArticle: (String, Int) -> Unit,
    navigateToFeedSettings: (feedId: String) -> Unit = {},
    navigateToGroupSettings: (groupId: String) -> Unit = {},
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val articleListTonalElevation = LocalFlowArticleListTonalElevation.current
    val articleListFeedIcon = LocalFlowArticleListFeedIcon.current
    val articleListDateStickyHeader = LocalFlowArticleListDateStickyHeader.current
    val filterBarStyle = LocalFlowFilterBarStyle.current
    val filterBarPadding = LocalFlowFilterBarPadding.current
    val filterBarTonalElevation = LocalFlowFilterBarTonalElevation.current
    val sharedContent = LocalSharedContent.current
    val markAsReadOnScroll = LocalMarkAsReadOnScroll.current.value
    val sortUnreadArticles = LocalSortUnreadArticles.current
    val context = LocalContext.current
    val resources = LocalResources.current

    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current

    val settings = LocalSettings.current

    val flowUiState = viewModel.flowUiState.collectAsStateValue()
    if (flowUiState == null) return

    val pagerData: PagerData = flowUiState.pagerData

    val filterUiState = pagerData.filterState

    val listState = rememberSaveable(pagerData, saver = LazyListState.Saver) { LazyListState(0, 0) }

    val sourceName = filterUiState.group?.name ?: filterUiState.feed?.name
    // The title names what is listed, so switching tabs leaves it as it is.
    val titleText = sourceName ?: stringResource(R.string.all)

    val scope = rememberCoroutineScope()
    var onSearch by rememberSaveable { mutableStateOf(false) }
    var isMenuExpanded by rememberSaveable { mutableStateOf(false) }

    val scrollToTop: () -> Unit = {
        scope.launch {
            if (listState.firstVisibleItemIndex != 0 || listState.firstVisibleItemScrollOffset != 0) {
                listState.scrollToItem(0)
            }
        }
    }

    val diffMap = viewModel.diffMapHolder.diffMap

    val onToggleStarred: (ArticleWithFeed) -> Unit = remember {
        { article ->
            viewModel.updateStarredStatus(
                articleId = article.article.id,
                isStarred = !article.article.isStarred,
            )
        }
    }

    val onToggleRead: (ArticleWithFeed) -> Unit = remember {
        { articleWithFeed -> viewModel.diffMapHolder.updateDiff(articleWithFeed) }
    }

    val sortByEarliest =
        filterUiState.filter.isUnread() &&
            sortUnreadArticles == SortUnreadArticlesPreference.Earliest

    val onMarkAboveAsRead: ((ArticleWithFeed) -> Unit)? =
        remember(sortByEarliest) {
            {
                viewModel.markAsReadFromListByDate(
                    date = it.article.date,
                    isBefore = sortByEarliest,
                )
            }
        }

    val onMarkBelowAsRead: ((ArticleWithFeed) -> Unit)? =
        remember(sortByEarliest) {
            {
                viewModel.markAsReadFromListByDate(
                    date = it.article.date,
                    isBefore = !sortByEarliest,
                )
            }
        }

    val onShare: ((ArticleWithFeed) -> Unit)? = remember {
        { articleWithFeed ->
            with(articleWithFeed.article) { sharedContent.share(context, title, link) }
        }
    }

    val onOpenInBrowser: (ArticleWithFeed) -> Unit = { articleWithFeed ->
        viewModel.diffMapHolder.updateDiff(articleWithFeed, isUnread = false)
        context.openURL(articleWithFeed.article.link, openLink, openLinkSpecificBrowser)
    }

    // Marks several articles as read at once, with a toast to take it back.
    val onMarkAsRead: (List<ArticleWithFeed>) -> Unit = { articles ->
        if (articles.isNotEmpty()) {
            val diffMapHolder = viewModel.diffMapHolder
            diffMapHolder.updateDiff(*articles.toTypedArray(), isUnread = false)
            AppToasts.show(
                message =
                    resources.getQuantityString(
                        R.plurals.read_ink_flow_marked_as_read,
                        articles.size,
                        articles.size,
                    ),
                actionLabel = resources.getString(R.string.read_ink_flow_undo),
                onAction = { diffMapHolder.updateDiff(*articles.toTypedArray(), isUnread = true) },
            )
        }
    }

    LaunchedEffect(onSearch) {
        if (!onSearch) {
            keyboardController?.hide()
            viewModel.inputSearchContent(null)
        }
    }

    val readerState = viewModel.readerStateStateFlow.collectAsStateValue()

    var currentPagingItems: LazyPagingItems<ArticleFlowItem>? by remember { mutableStateOf(null) }

    // Read Ink: pages (Paper 4.18). The list measures every page for its count only once its
    // last article has loaded; until then measuring it all would load it all.
    val pagedState =
        rememberPagedState(
            listState,
            countAllPages =
                currentPagingItems?.loadState?.append?.endOfPaginationReached == true,
        )

    if (isTwoPane) {
        LaunchedEffect(readerState) {
            if (readerState.articleId != null) {
                val articleId = readerState.articleId

                val itemList = currentPagingItems?.itemSnapshotList

                val index =
                    itemList?.indexOfFirst {
                        it is ArticleFlowItem.Article && it.articleWithFeed.article.id == articleId
                    } ?: -1

                if (index != -1) {
                    if (pagedState.isPaged) {
                        pagedState.showItem(index.toListIndex())
                    } else {
                        listState.scrollToItem(index.toListIndex(), scrollOffset = -200)
                    }
                }
            }
        }
    } else {
        LaunchedEffect(Unit) {
            if (readerState.articleId != null) {
                val articleId = readerState.articleId

                val itemList = currentPagingItems?.itemSnapshotList

                val index =
                    itemList?.indexOfFirst {
                        it is ArticleFlowItem.Article && it.articleWithFeed.article.id == articleId
                    } ?: -1

                if (index != -1) {
                    if (pagedState.isPaged) {
                        pagedState.showItem(index.toListIndex())
                    } else {
                        listState.requestScrollToItem(index.toListIndex(), scrollOffset = -400)
                    }
                }
            }
        }
    }

    val isSyncing = viewModel.isSyncingFlow.collectAsStateValue()

    BackHandler(onSearch) { onSearch = false }

    RYScaffold(
        containerTonalElevation = articleListTonalElevation.value.dp,
        pagedState = pagedState,
        topBar = {
            TopBar(
                // Tapping the bar jumps to the top of the list, as upstream's bar does.
                modifier =
                    Modifier.clickable(
                        onClick = scrollToTop,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ),
                title = { TopBarTitle(titleText) },
                navigationIcon = {
                    BackIconButton(
                        onClick = {
                            onSearch = false
                            onNavigateUp()
                        }
                    )
                },
                actions = {
                    if (onSearch) {
                        TextAction(onClick = { onSearch = false }) {
                            Text(stringResource(R.string.done))
                        }
                    } else {
                        FeedbackIconButton(
                            imageVector = InkIcons.Search,
                            contentDescription = stringResource(R.string.search),
                        ) {
                            scrollToTop()
                            isMenuExpanded = false
                            onSearch = true
                        }
                        FeedbackIconButton(
                            imageVector = InkIcons.More,
                            contentDescription = stringResource(R.string.more),
                        ) {
                            isMenuExpanded = true
                        }
                    }
                },
            )
        },
        tabs = {
            if (onSearch) {
                SearchBar(
                    value = filterUiState.searchContent ?: "",
                    placeholder =
                        if (sourceName != null) {
                            stringResource(
                                R.string.search_for_in,
                                filterUiState.filter.toName(),
                                sourceName,
                            )
                        } else {
                            stringResource(R.string.search_for, filterUiState.filter.toName())
                        },
                    onValueChange = { viewModel.inputSearchContent(it) },
                )
            } else {
                Box {
                    FilterBar(
                        filter = filterUiState.filter,
                        filterBarStyle = filterBarStyle.value,
                        filterBarFilled = true,
                        filterBarPadding = filterBarPadding.dp,
                        filterBarTonalElevation = filterBarTonalElevation.value.dp,
                    ) {
                        if (filterUiState.filter != it) {
                            viewModel.changeFilter(filterUiState.copy(filter = it))
                        } else {
                            scrollToTop()
                        }
                    }
                    FlowOverflowMenu(
                        expanded = isMenuExpanded,
                        onDismissRequest = { isMenuExpanded = false },
                        filterState = filterUiState,
                        onMarkAsRead = { conditions ->
                            viewModel.updateReadStatus(
                                groupId = filterUiState.group?.id,
                                feedId = filterUiState.feed?.id,
                                articleId = null,
                                conditions = conditions,
                                isUnread = false,
                            )
                        },
                        navigateToFeedSettings = navigateToFeedSettings,
                        navigateToGroupSettings = navigateToGroupSettings,
                    )
                }
            }
        },
        content = {
            key(flowUiState.pagerData.filterState.copy(searchContent = null)) {
                val pager = flowUiState.pagerData.pager
                val filterState = flowUiState.pagerData.filterState
                val pagingItems =
                    pager.collectAsLazyPagingItems().also { currentPagingItems = it }

                if (markAsReadOnScroll && filterState.filter.isUnread()) {
                    // Read Ink: a page turn jumps without a frame of scrolling in progress, so the
                    // page it lands on runs this too.
                    LaunchedEffect(listState.isScrollInProgress, pagedState.currentPage) {
                        if (!listState.isScrollInProgress) {
                            val firstItemKey =
                                listState.layoutInfo.visibleItemsInfo
                                    .firstOrNull { it.contentType == CONTENT_TYPE_ARTICLE }
                                    ?.key
                            val items = mutableListOf<ArticleWithFeed>()
                            var found = false
                            val itemCount = pagingItems.itemCount
                            for (index in 0 until itemCount) {
                                pagingItems.peek(index).let {
                                    if (it is ArticleFlowItem.Article) {
                                        if (it.articleWithFeed.article.id == firstItemKey) {
                                            found = true
                                            break
                                        }
                                        items.add(it.articleWithFeed)
                                    }
                                }
                            }
                            if (items.isNotEmpty() && found) {
                                viewModel.diffMapHolder.updateDiff(
                                    articleWithFeed = items.toTypedArray(),
                                    isUnread = false,
                                )
                            }
                        }
                    }
                }

                val isSyncing by rememberUpdatedState(isSyncing)

                LaunchedEffect(pagingItems) {
                    snapshotFlow { pagingItems.loadState.isIdle }
                        .collect {
                            if (isSyncing) {
                                listState.scrollToItem(0)
                            }
                        }
                }

                // The pager reads the sort order when it loads: reload once it changes, so the
                // overflow menu's choice applies at once.
                var loadedSort by remember(pager) { mutableStateOf(sortUnreadArticles) }
                LaunchedEffect(sortUnreadArticles) {
                    if (loadedSort != sortUnreadArticles) {
                        loadedSort = sortUnreadArticles
                        if (filterState.filter.isUnread()) pagingItems.refresh()
                    }
                }

                val unreadInList by
                    remember(pagingItems) {
                        derivedStateOf { pagingItems.unreadArticles(diffMap) }
                    }
                val markAllCount =
                    if (filterState.filter.isStarred()) 0 else unreadInList.size
                val nextName =
                    flowUiState.nextFilterState?.let { it.group?.name ?: it.feed?.name }
                val isEndReached = pagingItems.loadState.append.endOfPaginationReached

                LazyColumn(
                    modifier =
                        // Paper draws no scroll indicator: hiding one would be one more panel
                        // update after the system's (or the clean-up's) refresh.
                        Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
                    state = listState,
                ) {
                    ArticleList(
                        pagingItems = pagingItems,
                        diffMap = diffMap,
                        isShowFeedIcon = articleListFeedIcon.value,
                        // A pinned divider would cover the first row of every page.
                        isShowStickyHeader =
                            articleListDateStickyHeader.value && !pagedState.isPaged,
                        articleListTonalElevation = articleListTonalElevation.value,
                        selectedArticleId = if (isTwoPane) readerState.articleId else null,
                        listState = listState,
                        isLastHairlineShown =
                            !isEndReached || hasArticleListEnd(markAllCount, nextName),
                        onClick = { articleWithFeed, index ->
                            if (articleWithFeed.feed.isBrowser) {
                                viewModel.diffMapHolder.updateDiff(
                                    articleWithFeed,
                                    isUnread = false,
                                )
                                context.openURL(
                                    articleWithFeed.article.link,
                                    openLink,
                                    openLinkSpecificBrowser,
                                )
                            } else {
                                navigateToArticle(articleWithFeed.article.id, index)
                            }
                        },
                        onToggleStarred = onToggleStarred,
                        onToggleRead = onToggleRead,
                        onMarkAboveAsRead = onMarkAboveAsRead,
                        onMarkBelowAsRead = onMarkBelowAsRead,
                        onShare = onShare,
                        onOpenInBrowser = onOpenInBrowser,
                    )
                    // Unkeyed while the list is empty: LazyColumn keeps its first visible keyed
                    // item in place, so a keyed end item would hold the list at the end when the
                    // first page of articles is inserted before it. Upstream's title item was a
                    // stable item 0 that prevented this.
                    item(
                        key = if (pagingItems.itemCount > 0) END_ITEM_KEY else null,
                        contentType = CONTENT_TYPE_END,
                    ) {
                        val refresh = pagingItems.loadState.refresh
                        when {
                            pagingItems.itemCount > 0 && isEndReached ->
                                ArticleListEnd(
                                    unreadCount = markAllCount,
                                    nextName = nextName,
                                    onMarkAllAsRead = { onMarkAsRead(unreadInList) },
                                    onLoadNext = viewModel::loadNextFeedOrGroup,
                                )

                            pagingItems.itemCount > 0 || refresh is LoadState.Loading ->
                                DelayedLoadingLine()

                            refresh is LoadState.Error ->
                                ErrorState(
                                    summary = stringResource(R.string.read_ink_flow_load_failed),
                                    actionLabel = stringResource(R.string.read_ink_try_again),
                                    onAction = pagingItems::retry,
                                )

                            else ->
                                FlowEmptyState(
                                    filterState = filterState,
                                    onShowAll = {
                                        viewModel.changeFilter(
                                            filterUiState.copy(filter = Filter.All)
                                        )
                                    },
                                )
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(24.dp))
                        Spacer(
                            modifier =
                                Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)
                        )
                    }
                }
            }
        },
    )
}

/**
 * The article list's overflow menu, hanging from the tabs' rule at the end edge: marking the group
 * or feed (or every article) as read by age, the unread sort order, the group or feed's options,
 * and, on a Boox panel, an explicit full refresh.
 *
 * Marking as read acts on every unread article in the database, not only the pages loaded in the
 * list, so the items show no count; the end of the list offers "Mark all as read" for what has
 * been scrolled through.
 */
@Composable
internal fun FlowOverflowMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    filterState: FilterState,
    onMarkAsRead: (MarkAsReadConditions) -> Unit,
    navigateToFeedSettings: (feedId: String) -> Unit,
    navigateToGroupSettings: (groupId: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val display = LocalInkDisplay.current
    val sortUnreadArticles = LocalSortUnreadArticles.current

    Menu(expanded = expanded, onDismissRequest = onDismissRequest, anchor = MenuAnchor.BelowTabsAtEnd) {
        fun choose(action: () -> Unit): () -> Unit = {
            onDismissRequest()
            action()
        }

        if (!filterState.filter.isStarred()) {
            // Upstream's items each say "Mark as read", so the group has no label over them.
            MenuItem(
                text = stringResource(R.string.mark_all_as_read),
                onClick = choose { onMarkAsRead(MarkAsReadConditions.All) },
            )
            MenuItem(
                text = stringResource(R.string.mark_as_read_one_day),
                onClick = choose { onMarkAsRead(MarkAsReadConditions.OneDay) },
            )
            MenuItem(
                text = stringResource(R.string.mark_as_read_three_days),
                onClick = choose { onMarkAsRead(MarkAsReadConditions.ThreeDays) },
            )
            MenuItem(
                text = stringResource(R.string.mark_as_read_seven_days),
                onClick = choose { onMarkAsRead(MarkAsReadConditions.SevenDays) },
            )
            MenuDivider()
        }

        // The sort order applies to unread articles only.
        if (filterState.filter.isUnread()) {
            ChoiceMenuItem(
                text = stringResource(R.string.latest),
                selected = sortUnreadArticles == SortUnreadArticlesPreference.Latest,
                onClick = choose { SortUnreadArticlesPreference.Latest.put(context, scope) },
            )
            ChoiceMenuItem(
                text = stringResource(R.string.earliest),
                selected = sortUnreadArticles == SortUnreadArticlesPreference.Earliest,
                onClick = choose { SortUnreadArticlesPreference.Earliest.put(context, scope) },
            )
            MenuDivider()
        }

        val group = filterState.group
        val feed = filterState.feed
        if (group != null) {
            MenuItem(
                text = stringResource(R.string.options),
                onClick = choose { navigateToGroupSettings(group.id) },
            )
        } else if (feed != null) {
            MenuItem(
                text = stringResource(R.string.options),
                onClick = choose { navigateToFeedSettings(feed.id) },
            )
        }
        // A full refresh does nothing off Boox, so the item is only offered on a Boox panel.
        if (display.isEink) {
            MenuItem(
                text = stringResource(R.string.read_ink_refresh_screen),
                onClick = choose { display.requestFullRefresh() },
            )
        }
    }
}

/** Says the list is empty, and offers all articles when a tab hides some. */
@Composable
private fun FlowEmptyState(filterState: FilterState, onShowAll: () -> Unit) {
    val name = filterState.group?.name ?: filterState.feed?.name
    val search = filterState.searchContent
    val filter = filterState.filter
    // The search field covers the tabs, so a search that a tab narrows says which tab.
    val message =
        when {
            !search.isNullOrBlank() && filter.isUnread() ->
                stringResource(R.string.read_ink_flow_empty_search_unread, search)
            !search.isNullOrBlank() && filter.isStarred() ->
                stringResource(R.string.read_ink_flow_empty_search_starred, search)
            !search.isNullOrBlank() -> stringResource(R.string.read_ink_flow_empty_search, search)
            filter.isUnread() && name != null ->
                stringResource(R.string.read_ink_flow_empty_unread_in, name)
            filter.isUnread() -> stringResource(R.string.no_unread_articles)
            filter.isStarred() && name != null ->
                stringResource(R.string.read_ink_flow_empty_starred_in, name)
            filter.isStarred() -> stringResource(R.string.read_ink_flow_empty_starred)
            name != null -> stringResource(R.string.read_ink_flow_empty_all_in, name)
            else -> stringResource(R.string.read_ink_flow_empty_all)
        }
    EmptyState(
        message = message,
        actionLabel = when {
            filter.isAll() -> null
            search.isNullOrBlank() -> stringResource(R.string.read_ink_flow_show_all_articles)
            else -> stringResource(R.string.read_ink_flow_search_all_articles)
        },
        onAction = onShowAll,
    )
}

/**
 * "Loading…", drawn only once loading has taken [LOADING_LINE_DELAY_MILLIS], so that a
 * list that loads at once goes from empty to full in one panel update.
 */
@Composable
private fun DelayedLoadingLine() {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(LOADING_LINE_DELAY_MILLIS)
        visible = true
    }
    if (visible) {
        LoadingLine(stringResource(R.string.loading))
    }
}

/** The unread articles loaded in the list, counting changes not yet saved ([diffMap]). */
private fun LazyPagingItems<ArticleFlowItem>.unreadArticles(
    diffMap: Map<String, Diff>
): List<ArticleWithFeed> =
    itemSnapshotList.items
        .asSequence()
        .filterIsInstance<ArticleFlowItem.Article>()
        .map { it.articleWithFeed }
        .filter { diffMap[it.article.id]?.isUnread ?: it.article.isUnread }
        .distinctBy { it.article.id }
        .toList()

