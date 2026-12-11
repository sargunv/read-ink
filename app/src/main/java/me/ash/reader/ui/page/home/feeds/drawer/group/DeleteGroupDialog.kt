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
            title = stringResource(R.string.delete_group),
            text = stringResource(R.string.delete_group_tips, groupName),
            dismissLabel = stringResource(R.string.cancel),
            confirmLabel = stringResource(R.string.delete_group),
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
