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
fun ClearFeedDialog(
    feedName: String,
    feedOptionViewModel: FeedOptionViewModel = hiltViewModel(),
    onConfirm: () -> Unit = {}
) {
    val context = LocalContext.current
    val feedOptionUiState = feedOptionViewModel.feedOptionUiState.collectAsStateValue()
    val toastString = stringResource(R.string.clear_articles_in_feed_toast, feedName)

    if (feedOptionUiState.clearDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { feedOptionViewModel.hideClearDialog() },
            title = stringResource(R.string.read_ink_feeds_clear_title, feedName),
            text = stringResource(R.string.read_ink_feeds_clear_text),
            dismissLabel = stringResource(R.string.read_ink_feeds_keep),
            confirmLabel = stringResource(R.string.clear_articles),
            onConfirm = {
                feedOptionViewModel.clearFeed {
                    feedOptionViewModel.hideClearDialog()
                    onConfirm()
                    context.showToast(toastString)
                }
            },
        )
    }
}
