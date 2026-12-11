package me.ash.reader.ui.page.home.feeds.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.ValueMenuRow
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.FeedOptionView
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionDialogs
import me.ash.reader.ui.page.home.feeds.drawer.feed.FeedOptionViewModel
import me.ash.reader.ui.page.home.feeds.drawer.feed.GroupChoiceMenuItems

/**
 * A feed's settings page (Paper's `18-feed-settings`), opened from the feed's long-press menu and
 * the article list's "Feed options…" through `Route.FeedSettings(feedId)`: its address (which opens
 * the edit address dialog), its group (a value row with a menu), the reading switches, clearing
 * its articles, and unsubscribing at the foot. Unsubscribing goes back.
 */
@Composable
fun FeedSettingsPage(
    feedId: String,
    onBack: () -> Unit,
    onDeleted: () -> Unit = onBack,
    feedOptionViewModel: FeedOptionViewModel = hiltViewModel(),
) {
    LaunchedEffect(feedId) { feedOptionViewModel.fetchFeed(feedId) }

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
    onSelectGroup: (groupId: String) -> Unit = {},
    onNewGroup: () -> Unit = {},
    onToggleFullContent: () -> Unit = {},
    onToggleBrowser: () -> Unit = {},
    onToggleNotification: () -> Unit = {},
    onClearArticles: () -> Unit = {},
    onUnsubscribe: () -> Unit = {},
) {
    val scrollState = rememberScrollState()

    RYScaffold(
        title = feed?.name ?: stringResource(R.string.read_ink_feed_settings),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        if (feed == null) return@RYScaffold
        Column(modifier = Modifier.fillMaxSize().einkScrollCleanup(scrollState).verticalScroll(scrollState)) {
            SettingsRow(
                title = stringResource(R.string.read_ink_feeds_address),
                description = feed.url,
                end = if (canEditAddress) SettingsRowEnd.Chevron else SettingsRowEnd.None,
                onClick = if (canEditAddress) onEditAddress else null,
            )
            ValueMenuRow(
                title = stringResource(R.string.read_ink_feeds_group),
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
            SectionHeading(text = stringResource(R.string.read_ink_feeds_articles))
            SettingsRow(
                title = stringResource(R.string.clear_articles),
                description = stringResource(R.string.read_ink_feeds_clear_articles_desc),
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
