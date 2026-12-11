package me.ash.reader.ui.page.settings.color.feeds

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalFeedsFeedIcon
import me.ash.reader.infrastructure.preference.LocalFeedsGroupListExpand
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup

/**
 * The feeds list's settings on a page of their own. The settings home shows them on the Article
 * list page instead ([feedsListSettings]).
 *
 * Paper's contents list has no tonal surfaces and its tabs have one style, so upstream's top bar,
 * group list and filter bar style settings have no controls; their preferences stay stored.
 */
@Composable
fun FeedsPageStylePage(
    onBack: () -> Unit,
) {
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.feeds_page),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState)
                .padding(top = 8.dp)
                .paged(pagedState)
        ) {
            feedsListSettings()
            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

/**
 * The feeds list's settings as list items, after an optional [heading]: whether groups start
 * expanded, and whether feeds show their icons. The last row has no hairline.
 */
fun LazyListScope.feedsListSettings(heading: (@Composable () -> Unit)? = null) {
    item {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val groupListExpand = LocalFeedsGroupListExpand.current
        val feedIcon = LocalFeedsFeedIcon.current

        heading?.invoke()
        SettingsRow(
            title = stringResource(R.string.always_expand),
            onClick = { (!groupListExpand).put(context, scope) },
            description = stringResource(R.string.read_ink_settings_expand_groups_desc),
            end = SettingsRowEnd.Switch(groupListExpand.value),
        )
        SettingsRow(
            title = stringResource(R.string.feed_favicons),
            onClick = { (!feedIcon).put(context, scope) },
            description = stringResource(R.string.read_ink_settings_feed_icons_feeds_desc),
            end = SettingsRowEnd.Switch(feedIcon.value),
            showHairline = false,
        )
    }
}
