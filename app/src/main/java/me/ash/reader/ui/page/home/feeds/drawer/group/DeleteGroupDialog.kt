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
fun DeleteGroupDialog(
    groupName: String,
    groupOptionViewModel: GroupOptionViewModel = hiltViewModel(),
    onConfirm: () -> Unit,
) {
    val context = LocalContext.current
    val groupOptionUiState = groupOptionViewModel.groupOptionUiState.collectAsStateValue()
    val toastString = stringResource(R.string.delete_toast, groupName)

    if (groupOptionUiState.deleteDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { groupOptionViewModel.hideDeleteDialog() },
            title = stringResource(R.string.read_ink_feeds_delete_group_title, groupName),
            text = stringResource(R.string.read_ink_feeds_delete_group_text),
            dismissLabel = stringResource(R.string.read_ink_feeds_keep),
            confirmLabel = stringResource(R.string.read_ink_feeds_delete_group),
            onConfirm = {
                groupOptionViewModel.delete {
                    groupOptionViewModel.hideDeleteDialog()
                    onConfirm()
                    context.showToast(toastString)
                }
            },
        )
    }
}
