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
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import dev.sargunv.ink.pagedVerticalScroll
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.ValueMenuRow
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.FeedOptionView
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionDialogs
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionViewModel
import me.ash.reader.ui.page.home.feeds.drawer.group.canDeleteGroup

/**
 * A group's settings page, opened from the group's long-press menu and the article list's
 * "Options" through `Route.GroupSettings(groupId)`: the feed settings' switches, each applied to
 * every feed in the group (on when every feed has it on), moving all of its feeds to another group,
 * clearing its articles, and deleting it at the foot. Deleting goes back.
 *
 * This replaces upstream's group configuration dialogs, which asked "enable or disable" for each
 * option in turn.
 */
@Composable
fun GroupSettingsPage(
    groupId: String,
    onBack: () -> Unit,
    onDeleted: () -> Unit = onBack,
    groupOptionViewModel: GroupOptionViewModel = hiltViewModel(),
) {
    LaunchedEffect(groupId) { groupOptionViewModel.fetchGroup(groupId) }

    val groupOptionUiState = groupOptionViewModel.groupOptionUiState.collectAsStateValue()
    val group = groupOptionUiState.group?.takeIf { it.id == groupId }
    val feeds = remember(groupId) { groupOptionViewModel.pullFeedsOf(groupId) }
        .collectAsStateValue(initial = emptyList())
    val rssService = groupOptionViewModel.rssService.get()

    val fullContent = feeds.isNotEmpty() && feeds.all { it.isFullContent }
    val browser = feeds.isNotEmpty() && feeds.all { it.isBrowser }
    val notification = feeds.isNotEmpty() && feeds.all { it.isNotification }

    GroupSettingsPageContent(
        group = group,
        feeds = feeds,
        groups = groupOptionUiState.groups,
        canMove = rssService.moveSubscription,
        canDelete = canDeleteGroup(groupOptionViewModel, group),
        onBack = onBack,
        // Full article text and Open in browser exclude each other, as on a feed's page.
        onToggleFullContent = {
            groupOptionViewModel.allParseFullContent(!fullContent)
            if (!fullContent) groupOptionViewModel.allOpenInBrowser(false)
        },
        onToggleBrowser = {
            groupOptionViewModel.allOpenInBrowser(!browser)
            if (!browser) groupOptionViewModel.allParseFullContent(false)
        },
        onToggleNotification = { groupOptionViewModel.allAllowNotification(!notification) },
        onMoveFeeds = { groupOptionViewModel.showAllMoveToGroupDialog(it) },
        onClearArticles = { groupOptionViewModel.showClearDialog() },
        onDelete = { groupOptionViewModel.showDeleteDialog() },
    )

    GroupOptionDialogs(groupOptionViewModel = groupOptionViewModel, onDeleted = onDeleted)
}

/**
 * The group settings page drawn from its state. Nothing but the bar shows until [group] has
 * loaded. A switch is on when every one of [feeds] has the option on.
 */
@Composable
fun GroupSettingsPageContent(
    group: Group?,
    feeds: List<Feed>,
    groups: List<Group>,
    canMove: Boolean,
    canDelete: Boolean,
    onBack: () -> Unit = {},
    onToggleFullContent: () -> Unit = {},
    onToggleBrowser: () -> Unit = {},
    onToggleNotification: () -> Unit = {},
    onMoveFeeds: (target: Group) -> Unit = {},
    onClearArticles: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(scrollState)

    RYScaffold(
        pagedState = pagedState,
        title = group?.name ?: stringResource(R.string.options),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        if (group == null) return@RYScaffold
        Column(modifier = Modifier.fillMaxSize().einkScrollCleanup(scrollState).pagedVerticalScroll(pagedState)) {
            FeedOptionView(
                selectedAllowNotificationPreset =
                    feeds.isNotEmpty() && feeds.all { it.isNotification },
                selectedParseFullContentPreset = feeds.isNotEmpty() && feeds.all { it.isFullContent },
                selectedOpenInBrowserPreset = feeds.isNotEmpty() && feeds.all { it.isBrowser },
                forGroup = true,
                showLastHairline = canMove && groups.size > 1,
                allowNotificationPresetOnClick = onToggleNotification,
                parseFullContentPresetOnClick = onToggleFullContent,
                openInBrowserPresetOnClick = onToggleBrowser,
            )
            if (canMove && groups.size > 1) {
                ValueMenuRow(
                    title = stringResource(R.string.move_to_group),
                    value = group.name,
                    showHairline = false,
                ) { dismiss ->
                    groups.forEach { target ->
                        ChoiceMenuItem(
                            text = target.name,
                            selected = target.id == group.id,
                            onClick = {
                                dismiss()
                                if (target.id != group.id) onMoveFeeds(target)
                            },
                        )
                    }
                }
            }
            SectionHeading(text = stringResource(R.string.read_ink_articles))
            SettingsRow(
                title = stringResource(R.string.clear_articles),
                description = stringResource(R.string.clear_articles_group_tips, group.name),
                end = SettingsRowEnd.Chevron,
                onClick = onClearArticles,
                showHairline = false,
            )
            if (canDelete) {
                Button(
                    onClick = onDelete,
                    modifier = Modifier.padding(start = InkTheme.space.gutter, top = 26.dp),
                    kind = ButtonKind.Secondary,
                ) {
                    Text(stringResource(R.string.delete_group))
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
