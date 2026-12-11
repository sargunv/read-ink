package me.ash.reader.ui.page.home.feeds.drawer.group

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import me.ash.reader.R
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.RenameDialog
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.currentAccountId
import me.ash.reader.ui.ext.getDefaultGroupId
import me.ash.reader.ui.ext.showToast

/**
 * A group's long-press menu: Rename…, Clear articles…, Delete…; then "Collapse all" (or "Expand
 * all" when every group is folded), upstream's fold toggle above the group list; then Group
 * settings, where the switches for all of its feeds are. Items the account's service does not
 * support are left out, and the default group cannot be deleted. This replaces upstream's group
 * options sheet.
 *
 * [onSetAllExpanded] is null where the groups cannot be folded, which leaves the fold item out.
 *
 * Call it in a [me.ash.reader.ui.component.menu.LongPressMenuBox] whose row selected [group] in
 * [groupOptionViewModel] ([GroupOptionViewModel.selectGroup]); show [GroupOptionDialogs] on the page
 * for the steps that follow.
 */
@Composable
fun ColumnScope.GroupOptionMenu(
    group: Group,
    groupOptionViewModel: GroupOptionViewModel,
    dismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    anyGroupExpanded: Boolean = false,
    onSetAllExpanded: ((expanded: Boolean) -> Unit)? = null,
) {
    val rssService = groupOptionViewModel.rssService.get()
    if (rssService.updateSubscription) {
        MenuItem(
            text = stringResource(R.string.read_ink_feeds_rename_ellipsis),
            onClick = {
                dismiss()
                groupOptionViewModel.showRenameDialog()
            },
        )
    }
    MenuItem(
        text = stringResource(R.string.read_ink_feeds_clear_articles_ellipsis),
        onClick = {
            dismiss()
            groupOptionViewModel.showClearDialog()
        },
    )
    if (canDeleteGroup(groupOptionViewModel, group)) {
        MenuItem(
            text = stringResource(R.string.read_ink_feeds_delete_ellipsis),
            onClick = {
                dismiss()
                groupOptionViewModel.showDeleteDialog()
            },
        )
    }
    if (onSetAllExpanded != null) {
        MenuDivider()
        MenuItem(
            text =
                stringResource(if (anyGroupExpanded) R.string.unfold_less else R.string.unfold_more),
            onClick = {
                dismiss()
                onSetAllExpanded(!anyGroupExpanded)
            },
        )
    }
    MenuDivider()
    MenuItem(
        text = stringResource(R.string.read_ink_group_settings),
        onClick = {
            dismiss()
            onOpenSettings()
        },
    )
}

/** Whether [group] can be deleted: the service allows it and it is not the default group. */
@Composable
fun canDeleteGroup(groupOptionViewModel: GroupOptionViewModel, group: Group?): Boolean =
    group != null &&
        groupOptionViewModel.rssService.get().deleteSubscription &&
        group.id != LocalContext.current.currentAccountId.getDefaultGroupId()

/**
 * The dialogs that follow a group's menu or its settings page, one at a time: rename, clear
 * articles, delete, and move all feeds to another group. [onDeleted] runs once the group is
 * deleted.
 */
@Composable
fun GroupOptionDialogs(
    groupOptionViewModel: GroupOptionViewModel,
    onDeleted: () -> Unit = {},
) {
    val context = LocalContext.current
    val groupOptionUiState = groupOptionViewModel.groupOptionUiState.collectAsStateValue()
    val group = groupOptionUiState.group
    val toastString = stringResource(R.string.rename_toast, groupOptionUiState.newName)

    ClearGroupDialog(
        groupName = group?.name ?: "",
        groupOptionViewModel = groupOptionViewModel,
        onConfirm = {},
    )
    DeleteGroupDialog(
        groupName = group?.name ?: "",
        groupOptionViewModel = groupOptionViewModel,
        onConfirm = onDeleted,
    )
    AllMoveToGroupDialog(
        groupName = group?.name ?: "",
        groupOptionViewModel = groupOptionViewModel,
        onConfirm = {},
    )
    RenameDialog(
        visible = groupOptionUiState.renameDialogVisible,
        value = groupOptionUiState.newName,
        onValueChange = { groupOptionViewModel.inputNewName(it) },
        onDismissRequest = { groupOptionViewModel.hideRenameDialog() },
        onConfirm = {
            groupOptionViewModel.rename()
            context.showToast(toastString)
        },
    )
}
