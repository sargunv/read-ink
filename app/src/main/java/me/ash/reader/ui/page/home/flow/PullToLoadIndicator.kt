package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.Hairline
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import me.ash.reader.R

/**
 * The end of the article list, which replaces upstream's pull-to-load gestures (a pull is motion,
 * and its indicator another redraw on e-ink): a "Mark all 61 as read" button while the list has
 * unread articles, then a "Next: Long reads" row with a chevron that opens the next group or feed.
 *
 * Draws nothing when there is neither; see [hasArticleListEnd].
 *
 * @param unreadCount the unread articles in the list, which the button marks as read; 0 for no
 *   button.
 * @param nextName the next group or feed's name, or null for no row.
 */
@Composable
fun ArticleListEnd(
    unreadCount: Int,
    nextName: String?,
    onMarkAllAsRead: () -> Unit,
    onLoadNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!hasArticleListEnd(unreadCount, nextName)) return
    Column(modifier.fillMaxWidth()) {
        if (unreadCount > 0) {
            Button(
                onClick = onMarkAllAsRead,
                modifier = Modifier.padding(ArticleListEndDefaults.ButtonPadding),
                kind = ButtonKind.Secondary,
            ) {
                Text(
                    pluralStringResource(
                        R.plurals.read_ink_flow_mark_all_as_read,
                        unreadCount,
                        unreadCount,
                    )
                )
            }
        }
        if (nextName != null) {
            if (unreadCount > 0) Hairline()
            SettingsRow(
                title = stringResource(R.string.read_ink_flow_next, nextName),
                onClick = onLoadNext,
                end = SettingsRowEnd.Chevron,
                showHairline = false,
            )
        }
    }
}

/** Whether [ArticleListEnd] shows anything for these arguments. */
fun hasArticleListEnd(unreadCount: Int, nextName: String?): Boolean =
    unreadCount > 0 || nextName != null

private object ArticleListEndDefaults {
    /** On the gutter, with 24 dp above (under the last row's hairline) and below. */
    val ButtonPadding = PaddingValues(horizontal = 24.dp, vertical = 24.dp)
}

@Preview(widthDp = 440)
@Composable
private fun ArticleListEndPreview() {
    InkTheme {
        ArticleListEnd(unreadCount = 61, nextName = "Long reads", onMarkAllAsRead = {}, onLoadNext = {})
    }
}
