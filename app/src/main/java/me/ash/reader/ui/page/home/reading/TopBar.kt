package me.ash.reader.ui.page.home.reading

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.Text
import dev.sargunv.ink.TopBarLabel
import dev.sargunv.ink.icons.InkIcons
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.adaptive.NavigationAction
import dev.sargunv.ink.TopBar as InkTopBar

/**
 * The reader's top bar, as Paper draws it when summoned (4.2): back plus the name of where it goes
 * ("← Technology"), then "Aa" (the reading view settings), share, and more (previous article, open
 * in browser, copy link, and on a Boox panel refresh screen). Paper has no pull to switch
 * articles: the next article follows the body, and the previous one is in this menu.
 *
 * In two panes the navigation icon shows or hides the article list instead of going back
 * ([NavigationAction]).
 *
 * @param destination the name of where back goes: the group or feed, or the filter ("All unread").
 * @param onPreviousArticle opens the article before this one in the list, or null when there is
 *   none.
 */
@Composable
fun TopBar(
    title: String? = "",
    link: String? = "",
    destination: String,
    navigationAction: NavigationAction,
    modifier: Modifier = Modifier,
    onNavButtonClick: (NavigationAction) -> Unit = {},
    onNavigateToStylePage: () -> Unit,
    onPreviousArticle: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val sharedContent = LocalSharedContent.current
    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current
    val display = LocalInkDisplay.current
    var showMenu by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        InkTopBar(
            title = { TopBarLabel(destination) },
            navigationIcon = {
                val imageVector =
                    when (navigationAction) {
                        NavigationAction.Close -> InkIcons.Back
                        NavigationAction.HideList,
                        NavigationAction.ExpandList -> InkIcons.Menu
                    }
                val contentDescription =
                    when (navigationAction) {
                        NavigationAction.Close -> stringResource(R.string.back)
                        NavigationAction.HideList -> stringResource(R.string.read_ink_reader_hide_list)
                        NavigationAction.ExpandList -> stringResource(R.string.read_ink_reader_show_list)
                    }
                FeedbackIconButton(
                    imageVector = imageVector,
                    contentDescription = contentDescription,
                ) {
                    onNavButtonClick(navigationAction)
                }
            },
            actions = {
                val readingView = stringResource(R.string.read_ink_reader_reading_view)
                IconButton(
                    onClick = onNavigateToStylePage,
                    modifier = Modifier.semantics { contentDescription = readingView },
                ) {
                    Text(stringResource(R.string.read_ink_reader_aa), style = InkTheme.type.aa)
                }
                FeedbackIconButton(
                    imageVector = InkIcons.Share,
                    contentDescription = stringResource(R.string.share),
                ) {
                    sharedContent.share(context, title, link)
                }
                FeedbackIconButton(
                    imageVector = InkIcons.More,
                    contentDescription = stringResource(R.string.more),
                ) {
                    showMenu = true
                }
            },
        )
        Menu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false },
            anchor = MenuAnchor.BelowTabsAtEnd,
        ) {
            if (onPreviousArticle != null) {
                MenuItem(
                    text = stringResource(R.string.read_ink_reader_previous_article),
                    onClick = {
                        showMenu = false
                        onPreviousArticle()
                    },
                )
            }
            MenuItem(
                text = stringResource(R.string.open_in_browser),
                enabled = !link.isNullOrBlank(),
                onClick = {
                    showMenu = false
                    link?.let { context.openURL(it, openLink, openLinkSpecificBrowser) }
                },
            )
            MenuItem(
                text = stringResource(R.string.read_ink_reader_copy_link),
                enabled = !link.isNullOrBlank(),
                onClick = {
                    showMenu = false
                    link?.let { context.copyLink(title, it) }
                },
            )
            if (display.isEink) {
                MenuItem(
                    text = stringResource(R.string.read_ink_refresh_screen),
                    onClick = {
                        showMenu = false
                        display.requestFullRefresh()
                    },
                )
            }
        }
    }
}

/** Copies [link] to the clipboard, saying so where the system does not (before Android 13). */
private fun Context.copyLink(title: String?, link: String) {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(title ?: link, link))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        showToast(getString(R.string.read_ink_reader_link_copied))
    }
}
