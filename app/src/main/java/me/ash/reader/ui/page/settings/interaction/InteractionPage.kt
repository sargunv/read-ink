package me.ash.reader.ui.page.settings.interaction

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.InitialFilterPreference
import me.ash.reader.infrastructure.preference.InitialPagePreference
import me.ash.reader.infrastructure.preference.LocalHideEmptyGroups
import me.ash.reader.infrastructure.preference.LocalInitialFilter
import me.ash.reader.infrastructure.preference.LocalInitialPage
import me.ash.reader.infrastructure.preference.LocalMarkAsReadOnScroll
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.infrastructure.preference.SharedContentPreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.getBrowserAppList

/**
 * Behavior: where the app opens, the feeds list's empty groups, marking read while scrolling, and
 * how links open and articles are shared.
 *
 * Paper has no swipe gestures, pull to load or pull to switch, so their settings have no controls
 * (their preferences stay stored), and the unread order lives on the Article list page.
 */
@Composable
fun InteractionPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val initialPage = LocalInitialPage.current
    val initialFilter = LocalInitialFilter.current
    val markAsReadOnScroll = LocalMarkAsReadOnScroll.current
    val hideEmptyGroups = LocalHideEmptyGroups.current
    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current
    val sharedContent = LocalSharedContent.current

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)
    val isOpenLinkSpecificBrowserItemEnabled = remember(openLink) {
        openLink == OpenLinkPreference.SpecificBrowser
    }
    val browserList = remember(context) {
        context.getBrowserAppList()
    }

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.interaction),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState)
                .paged(pagedState),
            state = listState,
        ) {
            item {
                SectionHeading(
                    text = stringResource(R.string.on_start),
                    contentPadding = SectionHeadingDefaults.FirstContentPadding,
                )
                ChoiceMenuRow(
                    title = stringResource(R.string.initial_page),
                    options = InitialPagePreference.values.map {
                        RadioDialogOption(
                            text = it.toDesc(context),
                            selected = it == initialPage,
                        ) {
                            it.put(context, scope)
                        }
                    },
                )
                ChoiceMenuRow(
                    title = stringResource(R.string.initial_filter),
                    options = InitialFilterPreference.values.map {
                        RadioDialogOption(
                            text = it.toDesc(context),
                            selected = it == initialFilter,
                        ) {
                            it.put(context, scope)
                        }
                    },
                    showHairline = false,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.feeds_page))
                SettingsRow(
                    title = stringResource(R.string.hide_empty_groups),
                    onClick = { hideEmptyGroups.toggle(context, scope) },
                    end = SettingsRowEnd.Switch(hideEmptyGroups.value),
                    showHairline = false,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.article_list))
                SettingsRow(
                    title = stringResource(R.string.mark_as_read_on_scroll),
                    onClick = { markAsReadOnScroll.toggle(context, scope) },
                    end = SettingsRowEnd.Switch(markAsReadOnScroll.value),
                    showHairline = false,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.external_links))
                // The choices are long, so the current one is the row's description.
                ChoiceMenuRow(
                    title = stringResource(R.string.initial_open_app),
                    options = OpenLinkPreference.values.map {
                        RadioDialogOption(
                            text = it.toDesc(context),
                            selected = it == openLink,
                        ) {
                            it.put(context, scope)
                        }
                    },
                    value = "",
                    description = openLink.toDesc(context),
                )
                ChoiceMenuRow(
                    title = stringResource(R.string.open_link_specific_browser),
                    options = browserList.map {
                        RadioDialogOption(
                            text = it.loadLabel(context.packageManager).toString(),
                            selected = it.activityInfo.packageName == openLinkSpecificBrowser.packageName,
                        ) {
                            openLinkSpecificBrowser.copy(packageName = it.activityInfo.packageName)
                                .put(context, scope)
                        }
                    },
                    value = "",
                    description = openLinkSpecificBrowser.toDesc(context),
                    enabled = isOpenLinkSpecificBrowserItemEnabled,
                    disabledReason = stringResource(R.string.read_ink_settings_specific_browser_disabled),
                    showHairline = false,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.share))
                ChoiceMenuRow(
                    title = stringResource(R.string.shared_content),
                    options = SharedContentPreference.values.map {
                        RadioDialogOption(
                            text = it.toDesc(context),
                            selected = it == sharedContent,
                        ) {
                            it.put(context, scope)
                        }
                    },
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
