package me.ash.reader.ui.page.home.feeds.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import dev.sargunv.ink.pagedVerticalScroll
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.ValueMenuRow
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.component.menu.LongPressMenuBox
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.copyLink
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.page.home.feeds.FeedOptionView
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionDialogs
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionViewModel
import me.ash.reader.ui.page.home.feeds.drawer.feed.GroupChoiceMenuItems

/**
 * A feed's settings page (Paper's `18-feed-settings`), opened from the feed's long-press menu and
 * the article list's "Options" through `Route.FeedSettings(feedId)`: its address (which opens the
 * edit address dialog; a long press opens a menu to open it in the browser, copy it, or reload the
 * feed's icon, which upstream's sheet did on a tap of the address and of the icon), its group (a
 * value row with a menu), the reading switches, clearing its articles, and unsubscribing at the
 * foot. Unsubscribing goes back.
 */
@Composable
fun FeedSettingsPage(
    feedId: String,
    onBack: () -> Unit,
    onDeleted: () -> Unit = onBack,
    feedOptionViewModel: FeedOptionViewModel = hiltViewModel(),
) {
    LaunchedEffect(feedId) { feedOptionViewModel.fetchFeed(feedId) }

    val context = LocalContext.current
    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current
    val feedOptionUiState = feedOptionViewModel.feedOptionUiState.collectAsStateValue()
    val rssService = feedOptionViewModel.rssService.get()

    FeedSettingsPageContent(
        feed = feedOptionUiState.feed?.takeIf { it.id == feedId },
        groups = feedOptionUiState.groups,
        canEditAddress = rssService.updateSubscription,
        canMove = rssService.moveSubscription,
        canUnsubscribe = rssService.deleteSubscription,
        onBack = onBack,
        onEditAddress = { feedOptionViewModel.showFeedUrlDialog() },
        onOpenAddress = { context.openURL(it.url, openLink, openLinkSpecificBrowser) },
        onCopyAddress = { context.copyLink(it.name, it.url) },
        onReloadIcon = { feedOptionViewModel.reloadIcon() },
        onSelectGroup = { feedOptionViewModel.selectedGroup(it) },
        onNewGroup = { feedOptionViewModel.showNewGroupDialog() },
        onToggleFullContent = { feedOptionViewModel.changeParseFullContentPreset() },
        onToggleBrowser = { feedOptionViewModel.changeOpenInBrowserPreset() },
        onToggleNotification = { feedOptionViewModel.changeAllowNotificationPreset() },
        onClearArticles = { feedOptionViewModel.showClearDialog() },
        onUnsubscribe = { feedOptionViewModel.showDeleteDialog() },
    )

    FeedOptionDialogs(feedOptionViewModel = feedOptionViewModel, onDeleted = onDeleted)
}

/**
 * The feed settings page drawn from its state. Nothing but the bar shows until [feed] has loaded,
 * which is one database read.
 */
@Composable
fun FeedSettingsPageContent(
    feed: Feed?,
    groups: List<Group>,
    canEditAddress: Boolean,
    canMove: Boolean,
    canUnsubscribe: Boolean,
    onBack: () -> Unit = {},
    onEditAddress: () -> Unit = {},
    onOpenAddress: (Feed) -> Unit = {},
    onCopyAddress: (Feed) -> Unit = {},
    onReloadIcon: () -> Unit = {},
    onSelectGroup: (groupId: String) -> Unit = {},
    onNewGroup: () -> Unit = {},
    onToggleFullContent: () -> Unit = {},
    onToggleBrowser: () -> Unit = {},
    onToggleNotification: () -> Unit = {},
    onClearArticles: () -> Unit = {},
    onUnsubscribe: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(scrollState)

    RYScaffold(
        pagedState = pagedState,
        title = feed?.name ?: stringResource(R.string.options),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        if (feed == null) return@RYScaffold
        Column(modifier = Modifier.fillMaxSize().einkScrollCleanup(scrollState).pagedVerticalScroll(pagedState)) {
            LongPressMenuBox(
                menu = { dismiss ->
                    MenuItem(
                        text = stringResource(R.string.open_in_browser),
                        onClick = {
                            dismiss()
                            onOpenAddress(feed)
                        },
                    )
                    MenuItem(
                        text = stringResource(R.string.read_ink_reader_copy_link),
                        onClick = {
                            dismiss()
                            onCopyAddress(feed)
                        },
                    )
                    MenuDivider()
                    MenuItem(
                        text = stringResource(R.string.read_ink_feeds_reload_icon),
                        onClick = {
                            dismiss()
                            onReloadIcon()
                        },
                    )
                },
            ) { selected, openMenu ->
                SettingsRow(
                    title = stringResource(R.string.read_ink_feeds_address),
                    description = feed.url,
                    end = if (canEditAddress) SettingsRowEnd.Chevron else SettingsRowEnd.None,
                    // Where the address can't be edited, a tap opens what a long press does.
                    onClick = if (canEditAddress) onEditAddress else openMenu,
                    inverted = selected,
                    onLongClick = openMenu,
                )
            }
            ValueMenuRow(
                title = stringResource(R.string.move_to_group),
                value = groups.firstOrNull { it.id == feed.groupId }?.name.orEmpty(),
                enabled = canMove,
                disabledReason = stringResource(R.string.read_ink_feeds_unavailable_for_account),
            ) { dismiss ->
                GroupChoiceMenuItems(
                    groups = groups,
                    selectedGroupId = feed.groupId,
                    onSelect = {
                        dismiss()
                        if (it != feed.groupId) onSelectGroup(it)
                    },
                    onNewGroup = {
                        dismiss()
                        onNewGroup()
                    },
                )
            }
            FeedOptionView(
                selectedAllowNotificationPreset = feed.isNotification,
                selectedParseFullContentPreset = feed.isFullContent,
                selectedOpenInBrowserPreset = feed.isBrowser,
                allowNotificationPresetOnClick = onToggleNotification,
                parseFullContentPresetOnClick = onToggleFullContent,
                openInBrowserPresetOnClick = onToggleBrowser,
            )
            SectionHeading(text = stringResource(R.string.read_ink_articles))
            SettingsRow(
                title = stringResource(R.string.clear_articles),
                description = stringResource(R.string.clear_articles_feed_tips, feed.name),
                end = SettingsRowEnd.Chevron,
                onClick = onClearArticles,
                showHairline = false,
            )
            if (canUnsubscribe) {
                Button(
                    onClick = onUnsubscribe,
                    modifier = Modifier.padding(start = InkTheme.space.gutter, top = 26.dp),
                    kind = ButtonKind.Secondary,
                ) {
                    Text(stringResource(R.string.unsubscribe))
                }
            }
            Spacer(
                modifier = Modifier
                    .padding(top = 24.dp)
                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
            )
        }
    }
}
