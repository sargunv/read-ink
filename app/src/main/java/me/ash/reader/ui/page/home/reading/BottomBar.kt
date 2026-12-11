package me.ash.reader.ui.page.home.reading

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.Toolbar
import dev.sargunv.ink.ToolbarItem
import dev.sargunv.ink.icons.InkIcons
import me.ash.reader.R

/**
 * The reader's toolbar, as Paper draws it when summoned (4.4): Star or Starred, Mark read or Mark
 * unread, Full text, Listen (or "Stop · 40%" while reading aloud, from [ttsButton]) and Next. Each
 * item is a glyph over a word; an item that is on shows its filled glyph, and its label stays
 * regular.
 */
@Composable
fun BottomBar(
    isUnread: Boolean,
    isStarred: Boolean,
    isNextArticleAvailable: Boolean,
    isFullContent: Boolean,
    ttsButton: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    onUnread: (isUnread: Boolean) -> Unit = {},
    onStarred: (isStarred: Boolean) -> Unit = {},
    onNextArticle: () -> Unit = {},
    onFullContent: (isFullContent: Boolean) -> Unit = {},
) {
    val view = LocalView.current
    val tick = { view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

    Toolbar(modifier = modifier) {
        ToolbarItem(
            on = isStarred,
            onToggle = {
                tick()
                onStarred(it)
            },
            icon = if (isStarred) InkIcons.StarOn else InkIcons.Star,
            label =
                stringResource(if (isStarred) R.string.read_ink_reader_starred else R.string.read_ink_reader_star),
        )
        ToolbarItem(
            onClick = {
                tick()
                onUnread(!isUnread)
            },
            icon = if (isUnread) InkIcons.Read else InkIcons.Unread,
            label =
                stringResource(
                    if (isUnread) R.string.read_ink_reader_mark_read else R.string.read_ink_reader_mark_unread
                ),
        )
        ToolbarItem(
            on = isFullContent,
            onToggle = {
                tick()
                onFullContent(it)
            },
            icon = if (isFullContent) InkIcons.ArticleOn else InkIcons.Article,
            label = stringResource(R.string.read_ink_reader_full_text),
        )
        ttsButton()
        ToolbarItem(
            onClick = {
                tick()
                onNextArticle()
            },
            icon = InkIcons.ArrowRight,
            label = stringResource(R.string.read_ink_reader_next),
            enabled = isNextArticleAvailable,
        )
    }
}
