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
fun ClearGroupDialog(
    groupName: String,
    groupOptionViewModel: GroupOptionViewModel = hiltViewModel(),
    onConfirm: () -> Unit,
) {
    val context = LocalContext.current
    val groupOptionUiState = groupOptionViewModel.groupOptionUiState.collectAsStateValue()
    val toastString = stringResource(R.string.clear_articles_in_group_toast, groupName)

    if (groupOptionUiState.clearDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { groupOptionViewModel.hideClearDialog() },
            title = stringResource(R.string.read_ink_feeds_clear_title, groupName),
            text = stringResource(R.string.read_ink_feeds_clear_text),
            dismissLabel = stringResource(R.string.read_ink_feeds_keep),
            confirmLabel = stringResource(R.string.clear_articles),
            onConfirm = {
                groupOptionViewModel.clear {
                    groupOptionViewModel.hideClearDialog()
                    onConfirm()
                    context.showToast(toastString)
                }
            },
        )
    }
}
