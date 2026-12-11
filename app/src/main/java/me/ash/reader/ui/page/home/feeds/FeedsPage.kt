package me.ash.reader.ui.page.home.feeds

import android.content.Context
import android.text.format.DateFormat
import android.text.format.DateUtils
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.eventFlow
import androidx.work.WorkInfo
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.TopBarMasthead
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import java.util.Date
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.infrastructure.preference.LocalFeedsFilterBarPadding
import me.ash.reader.infrastructure.preference.LocalFeedsFilterBarStyle
import me.ash.reader.infrastructure.preference.LocalFeedsFilterBarTonalElevation
import me.ash.reader.infrastructure.preference.LocalFeedsGroupListExpand
import me.ash.reader.infrastructure.preference.LocalFeedsTopBarTonalElevation
import me.ash.reader.ui.component.FilterBar
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.findActivity
import me.ash.reader.ui.page.home.feeds.accounts.AccountsTab
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionDialogs
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionMenu
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionViewModel
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionDialogs
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionMenu
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionViewModel
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeDialog
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

/**
 * The feeds home (Paper's `06-feeds`): a table of contents under the masthead and the Unread /
 * Starred / All tabs. The tab's row ("Unread") opens every article; then each group, with a
 * chevron that folds it, its name that opens it, and its feeds indented beneath. A long-press on a
 * feed or a group opens its action menu, which also expands or collapses every group. The masthead
 * opens the account menu, the bar holds sync, subscribe and settings, and a tap elsewhere on the
 * bar jumps to the top of the contents.
 */
@Composable
fun FeedsPage(
    //    navController: NavHostController,
    accountViewModel: AccountViewModel = hiltViewModel(),
    feedsViewModel: FeedsViewModel = hiltViewModel(),
    subscribeViewModel: SubscribeViewModel = hiltViewModel(),
    feedOptionViewModel: FeedOptionViewModel = hiltViewModel(),
    groupOptionViewModel: GroupOptionViewModel = hiltViewModel(),
    navigateToSettings: () -> Unit,
    navigationToFlow: () -> Unit,
    navigateToAccountList: () -> Unit,
    navigateToAccountDetail: (Int) -> Unit,
    navigateToFeedSettings: (feedId: String) -> Unit = {},
    navigateToGroupSettings: (groupId: String) -> Unit = {},
) {
    var accountTabVisible by rememberSaveable { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val topBarTonalElevation = LocalFeedsTopBarTonalElevation.current
    val groupListExpand = LocalFeedsGroupListExpand.current
    val filterBarStyle = LocalFeedsFilterBarStyle.current
    val filterBarPadding = LocalFeedsFilterBarPadding.current
    val filterBarTonalElevation = LocalFeedsFilterBarTonalElevation.current

    val accounts = accountViewModel.accounts.collectAsStateValue(initial = emptyList())

    val feedsUiState = feedsViewModel.feedsUiState.collectAsStateValue()
    val filterState = feedsViewModel.filterStateFlow.collectAsStateValue()
    val groupWithFeedList = feedsViewModel.groupWithFeedsListFlow.collectAsStateValue()
    val groupsVisible: SnapshotStateMap<String, Boolean> = feedsUiState.groupsVisible

    val listState =
        if (groupWithFeedList.isNotEmpty()) feedsUiState.listState else rememberLazyListState()
    val isExpanded: (Group) -> Boolean = { groupsVisible[it.id] ?: groupListExpand.value }

    val owner = LocalLifecycleOwner.current

    var isSyncing by remember { mutableStateOf(false) }
    val syncingScope = rememberCoroutineScope()
    val doSync: () -> Unit = {
        isSyncing = true
        syncingScope.launch { feedsViewModel.sync() }
    }

    DisposableEffect(owner) {
        scope.launch {
            owner.lifecycle.eventFlow.collect {
                when (it) {
                    Lifecycle.Event.ON_RESUME,
                    Lifecycle.Event.ON_PAUSE -> {
                        feedsViewModel.commitDiffs()
                    }

                    else -> {
                        /* no-op */
                    }
                }
            }
        }
        feedsViewModel.syncWorkLiveData.observe(owner) { workInfoList ->
            workInfoList.let {
                isSyncing = it.any { workInfo -> workInfo.state == WorkInfo.State.RUNNING }
                feedsViewModel.onSyncingChanged(isSyncing)
            }
        }
        onDispose { feedsViewModel.syncWorkLiveData.removeObservers(owner) }
    }

    BackHandler(true) { context.findActivity()?.moveTaskToBack(false) }

    val currentAccountId = feedsUiState.account?.id

    FeedsPageContent(
        masthead = feedsUiState.account?.name ?: stringResource(R.string.read_you),
        status = syncStatus(
            isSyncing = isSyncing,
            syncedAt = feedsUiState.syncedAt ?: feedsUiState.account?.updateAt?.time,
        ),
        filter = filterState.filter,
        importantCount = feedsUiState.importantCount,
        groupWithFeedList = groupWithFeedList,
        isExpanded = isExpanded,
        listState = listState,
        showSubscribe = subscribeViewModel.rssService.get().addSubscription,
        topBarTonalElevation = topBarTonalElevation.value.dp,
        filterBarStyle = filterBarStyle.value,
        filterBarPadding = filterBarPadding.dp,
        filterBarTonalElevation = filterBarTonalElevation.value.dp,
        isAccountMenuOpen = accountTabVisible,
        onMastheadClick = { accountTabVisible = true },
        onTopBarClick = {
            scope.launch {
                if (listState.firstVisibleItemIndex != 0) listState.scrollToItem(0)
            }
        },
        // The sync glyph stays the same while a sync runs, so nothing blinks; the status line says
        // it is running, and another tap does nothing.
        onSync = { if (!isSyncing) doSync() },
        onSubscribe = { subscribeViewModel.showDrawer() },
        onSettings = navigateToSettings,
        onFilterChange = { feedsViewModel.changeFilter(filterState.copy(filter = it)) },
        onAllClick = {
            feedsViewModel.changeFilter(filterState.copy(group = null, feed = null))
            navigationToFlow()
        },
        onGroupClick = { group ->
            feedsViewModel.changeFilter(filterState.copy(group = group, feed = null))
            navigationToFlow()
        },
        onGroupExpandedChange = { group, expanded -> groupsVisible[group.id] = expanded },
        onGroupLongClick = { groupOptionViewModel.selectGroup(it) },
        onFeedClick = { feed ->
            feedsViewModel.changeFilter(filterState.copy(feed = feed, group = null))
            navigationToFlow()
        },
        onFeedLongClick = { feedOptionViewModel.selectFeed(it) },
        accountMenu = {
            AccountsTab(
                visible = accountTabVisible,
                accounts = accounts,
                currentAccountId = currentAccountId,
                onAccountSwitch = {
                    accountViewModel.switchAccount(it) { accountTabVisible = false }
                },
                onClickSettings = {
                    accountTabVisible = false
                    currentAccountId?.let(navigateToAccountDetail)
                },
                onClickManage = {
                    accountTabVisible = false
                    navigateToAccountList()
                },
                onDismissRequest = { accountTabVisible = false },
            )
        },
        groupMenu = { group, dismiss ->
            GroupOptionMenu(
                group = group,
                groupOptionViewModel = groupOptionViewModel,
                dismiss = dismiss,
                onOpenSettings = { navigateToGroupSettings(group.id) },
                anyGroupExpanded = groupWithFeedList.any { isExpanded(it.group) },
                onSetAllExpanded = { expanded ->
                    groupWithFeedList.forEach { groupsVisible[it.group.id] = expanded }
                },
            )
        },
        feedMenu = { feed, dismiss ->
            FeedOptionMenu(
                feed = feed,
                feedOptionViewModel = feedOptionViewModel,
                dismiss = dismiss,
                onOpenSettings = { navigateToFeedSettings(feed.id) },
            )
        },
    )

    SubscribeDialog(subscribeViewModel = subscribeViewModel)
    FeedOptionDialogs(feedOptionViewModel = feedOptionViewModel)
    GroupOptionDialogs(groupOptionViewModel = groupOptionViewModel)
}

/**
 * The feeds home drawn from its state: the masthead bar, the tabs (with [accountMenu] hanging from
 * them; the masthead stays inverted while [isAccountMenuOpen]), and the contents. [isExpanded] says whether a group shows its feeds; [groupMenu] and
 * [feedMenu] fill a row's long-press menu, or leave the rows without one when null.
 */
@Composable
fun FeedsPageContent(
    masthead: String,
    status: String?,
    filter: Filter,
    importantCount: Int?,
    groupWithFeedList: List<GroupWithFeed>,
    isExpanded: (Group) -> Boolean,
    listState: LazyListState,
    showSubscribe: Boolean,
    modifier: Modifier = Modifier,
    topBarTonalElevation: Dp = 0.dp,
    filterBarStyle: Int = 0,
    filterBarPadding: Dp = 0.dp,
    filterBarTonalElevation: Dp = 0.dp,
    isAccountMenuOpen: Boolean = false,
    onMastheadClick: () -> Unit = {},
    onTopBarClick: () -> Unit = {},
    onSync: () -> Unit = {},
    onSubscribe: () -> Unit = {},
    onSettings: () -> Unit = {},
    onFilterChange: (Filter) -> Unit = {},
    onAllClick: () -> Unit = {},
    onGroupClick: (Group) -> Unit = {},
    onGroupExpandedChange: (Group, Boolean) -> Unit = { _, _ -> },
    onGroupLongClick: (Group) -> Unit = {},
    onFeedClick: (Feed) -> Unit = {},
    onFeedLongClick: (Feed) -> Unit = {},
    accountMenu: @Composable () -> Unit = {},
    groupMenu: (@Composable ColumnScope.(Group, dismiss: () -> Unit) -> Unit)? = null,
    feedMenu: (@Composable ColumnScope.(Feed, dismiss: () -> Unit) -> Unit)? = null,
) {
    val pagedState = rememberPagedState(listState)
    RYScaffold(
        modifier = modifier,
        pagedState = pagedState,
        topBarTonalElevation = topBarTonalElevation,
        topBar = {
            TopBar(
                // Tapping the bar jumps to the top of the contents, as upstream's bar does.
                modifier =
                    Modifier.clickable(
                        onClick = onTopBarClick,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                    ),
                title = {
                    TopBarMasthead(
                        text = masthead,
                        onClick = onMastheadClick,
                        status = status,
                        onClickLabel = stringResource(R.string.accounts),
                        inverted = isAccountMenuOpen,
                    )
                },
                actions = {
                    FeedbackIconButton(
                        imageVector = InkIcons.Sync,
                        contentDescription = stringResource(R.string.refresh),
                        onClick = onSync,
                    )
                    if (showSubscribe) {
                        FeedbackIconButton(
                            imageVector = InkIcons.Add,
                            contentDescription = stringResource(R.string.subscribe),
                            onClick = onSubscribe,
                        )
                    }
                    FeedbackIconButton(
                        imageVector = InkIcons.Settings,
                        contentDescription = stringResource(R.string.settings),
                        onClick = onSettings,
                    )
                },
            )
        },
        tabs = {
            Box {
                FilterBar(
                    filter = filter,
                    filterBarStyle = filterBarStyle,
                    filterBarFilled = true,
                    filterBarPadding = filterBarPadding,
                    filterBarTonalElevation = filterBarTonalElevation,
                    filterOnClick = onFilterChange,
                )
                accountMenu()
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
            state = listState,
        ) {
            item(key = "all", contentType = "all") {
                FeedsBanner(filter = filter, count = importantCount, onClick = onAllClick)
            }
            groupWithFeedList.forEachIndexed { groupIndex, (group, feeds) ->
                val expanded = isExpanded(group)
                // The last group's closing hairline is left out: the list ends there.
                val lastGroup = groupIndex == groupWithFeedList.lastIndex
                item(key = "group:${group.id}", contentType = "group") {
                    val menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? =
                        if (groupMenu == null) null else { dismiss -> groupMenu(group, dismiss) }
                    GroupItem(
                        group = group,
                        isExpanded = expanded,
                        count = feeds.sumOf { it.important },
                        hasFeeds = feeds.isNotEmpty(),
                        showHairline = !lastGroup && (!expanded || feeds.isEmpty()),
                        onExpanded = { onGroupExpandedChange(group, !expanded) },
                        onLongClick = { onGroupLongClick(group) },
                        groupOnClick = { onGroupClick(group) },
                        menu = menu,
                    )
                }
                if (expanded) {
                    itemsIndexed(
                        items = feeds,
                        key = { _, feed -> "feed:${feed.id}" },
                        contentType = { _, _ -> "feed" },
                    ) { index, feed ->
                        val menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? =
                            if (feedMenu == null) null else { dismiss -> feedMenu(feed, dismiss) }
                        FeedItem(
                            feed = feed,
                            isLastItem = index == feeds.lastIndex,
                            showHairline = index == feeds.lastIndex && !lastGroup,
                            onClick = { onFeedClick(feed) },
                            onLongClick = { onFeedLongClick(feed) },
                            menu = menu,
                        )
                    }
                }
            }
            item(key = "end", contentType = "end") {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

/**
 * The masthead's status line: "Syncing…" while a sync runs, then "Synced 10:40" (or the date, for
 * an earlier day), from the account's last sync so it is there from the first frame. It changes
 * only when a sync starts or ends, well under once a second. Before the first sync ever it is
 * blank but keeps its height, so the masthead never moves.
 */
@Composable
private fun syncStatus(isSyncing: Boolean, syncedAt: Long?): String {
    val context = LocalContext.current
    return when {
        isSyncing -> stringResource(R.string.syncing)
        syncedAt != null -> stringResource(R.string.read_ink_synced, formatSyncTime(context, syncedAt))
        else -> ""
    }
}

private fun formatSyncTime(context: Context, time: Long): String =
    if (DateUtils.isToday(time)) {
        DateFormat.getTimeFormat(context).format(Date(time))
    } else {
        DateUtils.formatDateTime(
            context,
            time,
            DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_ABBREV_MONTH,
        )
    }
