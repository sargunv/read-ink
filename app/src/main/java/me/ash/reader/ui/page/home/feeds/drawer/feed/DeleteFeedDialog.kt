package me.ash.reader.ui.page.home.feeds.drawer.feed

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.ConfirmDialog
import me.ash.reader.R
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast

@Composable
fun DeleteFeedDialog(
    feedName: String,
    feedOptionViewModel: FeedOptionViewModel = hiltViewModel(),
    onConfirm: () -> Unit,
) {
    val context = LocalContext.current
    val feedOptionUiState = feedOptionViewModel.feedOptionUiState.collectAsStateValue()
    val toastString = stringResource(R.string.delete_toast, feedName)

    if (feedOptionUiState.deleteDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { feedOptionViewModel.hideDeleteDialog() },
            title = stringResource(R.string.read_ink_feeds_unsubscribe_title, feedName),
            text = stringResource(R.string.read_ink_feeds_unsubscribe_text),
            dismissLabel = stringResource(R.string.read_ink_feeds_keep),
            confirmLabel = stringResource(R.string.unsubscribe),
            onConfirm = {
                feedOptionViewModel.delete {
                    feedOptionViewModel.hideDeleteDialog()
                    onConfirm()
                    context.showToast(toastString)
                }
            },
        )
    }
}
