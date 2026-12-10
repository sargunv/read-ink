package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Page
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.TopBarTitle
import dev.sargunv.ink.legacy.FabPosition

/**
 * A Read Ink screen: Paper's [Page] with a [TopBar] (a back arrow, the page's [title] in Literata
 * 22/400, up to three action glyphs), optional [tabs] under it, and the content.
 *
 * - The top bar is drawn when any of [title], [navigationIcon] or [actions] is given, or replaced
 *   whole by [topBar] (for the home masthead, `TopBar(title = { TopBarMasthead(...) }, ...)`).
 *   Pass the title here instead of a large `DisplayText` heading in the content.
 * - [navigationIcon] is usually [BackIconButton]; [actions] are [FeedbackIconButton]s (or ink's
 *   `IconButton`s) with `InkIcons` glyphs, or a `TextAction` such as search's "Done".
 * - [tabs] is a slot under the bar, usually [me.ash.reader.ui.component.FilterBar] (Unread /
 *   Starred / All), or a `SearchField` in its place while searching. With tabs, the bar draws no
 *   rule of its own; the tabs carry it. An overflow menu hangs from the tabs: call `Menu(anchor =
 *   MenuAnchor.BelowTabsAtEnd)` from inside this slot (or from [topBar] when there are no tabs).
 * - [bottomBar] is a Paper `Toolbar` or `BottomBar`.
 * - [content] is laid out between the bars, already below the status bar and clear of the side
 *   insets; it is not padded at the bottom, so a list scrolls under the navigation bar and should
 *   end with `Modifier.navigationBarsPadding()` space.
 *
 * E-ink has no tonal surfaces, so [topBarTonalElevation] and [containerTonalElevation] are ignored,
 * and the page is always paper ([containerColor] is ignored too).
 *
 * Paper has no floating action button: put the page's main action in the top bar or at the end of
 * its content. [floatingActionButton] is still drawn, at the bottom end, only until the last
 * screens that pass one are ported; do not pass it in new code.
 */
@Composable
fun RYScaffold(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") containerColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") topBarTonalElevation: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") containerTonalElevation: Dp = 0.dp,
    floatingActionButtonPosition: FabPosition = FabPosition.End,
    title: String? = null,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    topBar: (@Composable () -> Unit)? = null,
    tabs: (@Composable () -> Unit)? = null,
    bottomBar: (@Composable () -> Unit)? = null,
    floatingActionButton: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    Box(modifier) {
        Page(
            topBar = {
                if (topBar != null) {
                    topBar()
                } else if (title != null || navigationIcon != null || actions != null) {
                    TopBar(
                        title = { if (title != null) TopBarTitle(title) },
                        navigationIcon = navigationIcon,
                        actions = { actions?.invoke(this) },
                    )
                }
            },
            tabs = tabs,
            bottomBar = { bottomBar?.invoke() },
        ) { padding ->
            val layoutDirection = LocalLayoutDirection.current
            Column(
                modifier =
                    Modifier.padding(
                        start = padding.calculateStartPadding(layoutDirection),
                        end = padding.calculateEndPadding(layoutDirection),
                    )
            ) {
                Spacer(modifier = Modifier.height(padding.calculateTopPadding()))
                content()
            }
        }
        if (floatingActionButton != null) {
            Box(
                modifier =
                    Modifier.align(
                            if (floatingActionButtonPosition == FabPosition.Center) {
                                Alignment.BottomCenter
                            } else {
                                Alignment.BottomEnd
                            }
                        )
                        .navigationBarsPadding()
                        .padding(16.dp)
            ) {
                floatingActionButton()
            }
        }
    }
}
