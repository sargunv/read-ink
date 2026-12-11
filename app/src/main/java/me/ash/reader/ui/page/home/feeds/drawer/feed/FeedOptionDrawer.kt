package me.ash.reader.ui.page.home.feeds.drawer.feed

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import me.ash.reader.R
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.ChangeUrlDialog
import me.ash.reader.ui.component.RenameDialog
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast

/**
 * A feed's long-press menu (Paper's `14-feed-actions`, Kindle's long-press on a book): Rename…,
 * Move to group…, Edit address…, Clear articles…, Unsubscribe…, then Feed settings. Items the
 * account's service does not support are left out. This replaces upstream's feed options sheet.
 *
 * "Move to group…" changes the menu in place to the list of groups, with a check on the feed's
 * group and "New group…" at the end; nothing stacks. Call it in a
 * [me.ash.reader.ui.component.menu.LongPressMenuBox] whose row selected [feed] in
 * [feedOptionViewModel] ([FeedOptionViewModel.selectFeed]); show [FeedOptionDialogs] on the page
 * for the steps that follow.
 */
@Composable
fun ColumnScope.FeedOptionMenu(
    feed: Feed,
    feedOptionViewModel: FeedOptionViewModel,
    dismiss: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var choosingGroup by remember { mutableStateOf(false) }
    val rssService = feedOptionViewModel.rssService.get()
    if (choosingGroup) {
        val groups = feedOptionViewModel.feedOptionUiState.collectAsStateValue().groups
        GroupChoiceMenuItems(
            groups = groups,
            selectedGroupId = feed.groupId,
            onSelect = {
                dismiss()
                if (it != feed.groupId) feedOptionViewModel.selectedGroup(it)
            },
            onNewGroup = {
                dismiss()
                feedOptionViewModel.showNewGroupDialog()
            },
        )
        return
    }
    if (rssService.updateSubscription) {
        MenuItem(
            text = stringResource(R.string.read_ink_feeds_rename_ellipsis),
            onClick = {
                dismiss()
                feedOptionViewModel.showRenameDialog()
            },
        )
    }
    if (rssService.moveSubscription) {
        MenuItem(
            text = stringResource(R.string.read_ink_feeds_move_to_group_ellipsis),
            onClick = { choosingGroup = true },
        )
    }
    if (rssService.updateSubscription) {
        MenuItem(
            text = stringResource(R.string.read_ink_feeds_edit_address_ellipsis),
            onClick = {
                dismiss()
                feedOptionViewModel.showFeedUrlDialog()
            },
        )
    }
    MenuItem(
        text = stringResource(R.string.read_ink_feeds_clear_articles_ellipsis),
        onClick = {
            dismiss()
            feedOptionViewModel.showClearDialog()
        },
    )
    if (rssService.deleteSubscription) {
        MenuItem(
            text = stringResource(R.string.read_ink_feeds_unsubscribe_ellipsis),
            onClick = {
                dismiss()
                feedOptionViewModel.showDeleteDialog()
            },
        )
    }
    MenuDivider()
    MenuItem(
        text = stringResource(R.string.read_ink_feed_settings),
        onClick = {
            dismiss()
            onOpenSettings()
        },
    )
}

/**
 * The groups as a menu of values, with a check on [selectedGroupId], then "New group…": for moving
 * a feed, and for the group value row of the feed settings page and the subscribe dialog.
 */
@Composable
fun ColumnScope.GroupChoiceMenuItems(
    groups: List<Group>,
    selectedGroupId: String,
    onSelect: (groupId: String) -> Unit,
    onNewGroup: () -> Unit,
) {
    groups.forEach { group ->
        ChoiceMenuItem(
            text = group.name,
            selected = group.id == selectedGroupId,
            onClick = { onSelect(group.id) },
        )
    }
    MenuDivider()
    MenuItem(text = stringResource(R.string.read_ink_feeds_new_group_ellipsis), onClick = onNewGroup)
}

/**
 * The dialogs that follow a feed's menu or its settings page, one at a time: rename, edit address,
 * new group, clear articles and unsubscribe. [onDeleted] runs once the feed is unsubscribed.
 */
@Composable
fun FeedOptionDialogs(
    feedOptionViewModel: FeedOptionViewModel,
    onDeleted: () -> Unit = {},
) {
    val context = LocalContext.current
    val feedOptionUiState = feedOptionViewModel.feedOptionUiState.collectAsStateValue()
    val feed = feedOptionUiState.feed
    val toastString = stringResource(R.string.rename_toast, feedOptionUiState.newName)

    DeleteFeedDialog(
        feedName = feed?.name ?: "",
        feedOptionViewModel = feedOptionViewModel,
        onConfirm = onDeleted,
    )

    ClearFeedDialog(
        feedName = feed?.name ?: "",
        feedOptionViewModel = feedOptionViewModel,
    )

    if (feedOptionUiState.newGroupDialogVisible) {
        val newGroupState = rememberTextFieldState()
        TextFieldDialog(
            textFieldState = newGroupState,
            title = stringResource(R.string.read_ink_feeds_new_group),
            placeholder = stringResource(R.string.read_ink_feeds_group_name),
            confirmText = stringResource(R.string.read_ink_feeds_create_group),
            onDismissRequest = { feedOptionViewModel.hideNewGroupDialog() },
            onConfirm = {
                feedOptionViewModel.inputNewGroup(it)
                feedOptionViewModel.addNewGroup()
            },
        )
    }

    RenameDialog(
        visible = feedOptionUiState.renameDialogVisible,
        value = feedOptionUiState.newName,
        onValueChange = { feedOptionViewModel.inputNewName(it) },
        onDismissRequest = { feedOptionViewModel.hideRenameDialog() },
        onConfirm = {
            feedOptionViewModel.renameFeed()
            context.showToast(toastString)
        },
    )

    ChangeUrlDialog(
        visible = feedOptionUiState.changeUrlDialogVisible,
        value = feedOptionUiState.newUrl,
        onValueChange = { feedOptionViewModel.inputNewUrl(it) },
        onDismissRequest = { feedOptionViewModel.hideFeedUrlDialog() },
        onConfirm = { feedOptionViewModel.changeFeedUrl() },
    )
}
