package me.ash.reader.ui.page.home.feeds.drawer.group

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.ConfirmDialog
import me.ash.reader.R
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast

@Composable
fun AllMoveToGroupDialog(
    groupName: String,
    groupOptionViewModel: GroupOptionViewModel = hiltViewModel(),
    onConfirm: () -> Unit,
) {
    val context = LocalContext.current
    val groupOptionUiState = groupOptionViewModel.groupOptionUiState.collectAsStateValue()
    val targetGroupName = groupOptionUiState.targetGroup?.name ?: ""
    val toastString = stringResource(R.string.all_move_to_group_toast, targetGroupName)

    if (groupOptionUiState.allMoveToGroupDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { groupOptionViewModel.hideAllMoveToGroupDialog() },
            title = stringResource(R.string.read_ink_feeds_move_feeds_title, targetGroupName),
            text = stringResource(R.string.read_ink_feeds_move_feeds_text, groupName, targetGroupName),
            dismissLabel = stringResource(R.string.cancel),
            confirmLabel = stringResource(R.string.read_ink_feeds_move_feeds),
            onConfirm = {
                groupOptionViewModel.allMoveToGroup {
                    groupOptionViewModel.hideAllMoveToGroupDialog()
                    onConfirm()
                    context.showToast(toastString)
                }
            },
        )
    }
}
