package me.ash.reader.ui.page.settings

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.DarkThemePreference
import me.ash.reader.infrastructure.preference.FlowArticleListDescPreference
import me.ash.reader.infrastructure.preference.LanguagesPreference
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalInitialFilter
import me.ash.reader.infrastructure.preference.LocalLanguages
import me.ash.reader.infrastructure.preference.LocalMarkAsReadOnScroll
import me.ash.reader.infrastructure.preference.LocalNewVersionNumber
import me.ash.reader.infrastructure.preference.LocalReadingFonts
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalSkipVersionNumber
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.LocalSyncInterval
import me.ash.reader.infrastructure.preference.ReadingTextAlignPreference
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkDisplaySummary
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.page.settings.tips.UpdateDialog
import me.ash.reader.ui.page.settings.tips.UpdateViewModel
import java.util.Locale

/**
 * The settings home (Paper `12-settings`, Kindle's Device options): the bar says "Settings", and
 * section headings group rows that each open a page, with a live description of what that page
 * holds ("Literata, 18 pt, left aligned"). An available update is the first row.
 *
 * [navigateToReadingPageStyle] and [navigateToFlowPageStyle] open the Reading view and Article list
 * pages. Languages are chosen from the Appearance page, so [navigateToLanguages] is not used here.
 */
@Composable
fun SettingsPage(
    updateViewModel: UpdateViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToAccounts: () -> Unit,
    navigateToColorAndStyle: () -> Unit,
    navigateToInteraction: () -> Unit,
    @Suppress("UNUSED_PARAMETER") navigateToLanguages: () -> Unit,
    navigateToTroubleshooting: () -> Unit,
    navigateToTipsAndSupport: () -> Unit,
    navigateToEinkDisplay: () -> Unit = {},
    navigateToReadingPageStyle: () -> Unit,
    navigateToFlowPageStyle: () -> Unit,
) {
    val context = LocalContext.current
    val newVersion = LocalNewVersionNumber.current
    val skipVersion = LocalSkipVersionNumber.current
    val currentVersion by remember { mutableStateOf(context.getCurrentVersion()) }
    val needUpdate = newVersion.whetherNeedUpdate(currentVersion, skipVersion)
    val listState = rememberLazyListState()

    RYScaffold(
        title = stringResource(R.string.settings),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState),
            state = listState,
        ) {
            if (needUpdate) {
                item {
                    SettingsRow(
                        title = stringResource(R.string.read_ink_settings_update_available),
                        onClick = { updateViewModel.showDialog() },
                        description = stringResource(
                            R.string.read_ink_settings_update_available_desc,
                            newVersion.toString(),
                        ),
                        showHairline = false,
                    )
                }
            }

            item {
                SectionHeading(
                    text = stringResource(R.string.read_ink_settings_reading),
                    contentPadding = if (needUpdate) {
                        SectionHeadingDefaults.ContentPadding
                    } else {
                        SectionHeadingDefaults.FirstContentPadding
                    },
                )
                SelectableSettingGroupItem(
                    title = stringResource(R.string.read_ink_settings_reading_view),
                    desc = readingViewSummary(),
                    onClick = navigateToReadingPageStyle,
                )
                SelectableSettingGroupItem(
                    title = stringResource(R.string.read_ink_settings_article_list),
                    desc = articleListSummary(),
                    onClick = navigateToFlowPageStyle,
                )
                SelectableSettingGroupItem(
                    title = stringResource(R.string.read_ink_settings_appearance),
                    desc = appearanceSummary(),
                    showHairline = false,
                    onClick = navigateToColorAndStyle,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.read_ink_settings_feeds))
                SelectableSettingGroupItem(
                    title = stringResource(R.string.accounts),
                    desc = stringResource(
                        R.string.read_ink_settings_accounts_summary,
                        LocalSyncInterval.current.toDesc(context),
                    ),
                    onClick = navigateToAccounts,
                )
                SelectableSettingGroupItem(
                    title = stringResource(R.string.read_ink_settings_behavior),
                    desc = behaviorSummary(),
                    showHairline = false,
                    onClick = navigateToInteraction,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.read_ink_settings_device))
                SelectableSettingGroupItem(
                    title = stringResource(R.string.read_ink_eink_display),
                    desc = einkDisplaySummary(),
                    showHairline = false,
                    onClick = navigateToEinkDisplay,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.read_ink_settings_about))
                SelectableSettingGroupItem(
                    title = stringResource(R.string.troubleshooting),
                    desc = stringResource(R.string.troubleshooting_desc),
                    onClick = navigateToTroubleshooting,
                )
                SelectableSettingGroupItem(
                    title = stringResource(R.string.read_ink_settings_about_app),
                    desc = stringResource(
                        R.string.read_ink_settings_about_app_desc,
                        currentVersion.toString(),
                    ),
                    showHairline = false,
                    onClick = navigateToTipsAndSupport,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    UpdateDialog()
}

/** "Literata, 18 pt, left aligned": the reading view's typeface, text size and alignment. */
@Composable
private fun readingViewSummary(): String {
    val context = LocalContext.current
    val align = when (LocalReadingTextAlign.current) {
        ReadingTextAlignPreference.Start -> R.string.read_ink_settings_aligned_start
        ReadingTextAlignPreference.End -> R.string.read_ink_settings_aligned_end
        ReadingTextAlignPreference.Center -> R.string.read_ink_settings_aligned_center
        ReadingTextAlignPreference.Justify -> R.string.read_ink_settings_aligned_justify
    }
    return stringResource(
        R.string.read_ink_settings_reading_view_summary,
        LocalReadingFonts.current.toDesc(context),
        LocalReadingTextFontSize.current,
        stringResource(align),
    )
}

/** "Thumbnails and summaries, newest first": what an article row shows, and the unread order. */
@Composable
private fun articleListSummary(): String {
    val images = LocalFlowArticleListImage.current.value
    val summaries = LocalFlowArticleListDesc.current != FlowArticleListDescPreference.NONE
    val shows = when {
        images && summaries -> R.string.read_ink_settings_article_list_thumbnails_summaries
        images -> R.string.read_ink_settings_article_list_thumbnails
        summaries -> R.string.read_ink_settings_article_list_summaries
        else -> R.string.read_ink_settings_article_list_headlines
    }
    val order = when (LocalSortUnreadArticles.current) {
        SortUnreadArticlesPreference.Latest -> R.string.read_ink_settings_newest_first
        SortUnreadArticlesPreference.Earliest -> R.string.read_ink_settings_oldest_first
    }
    return stringResource(
        R.string.read_ink_settings_article_list_summary,
        stringResource(shows),
        stringResource(order),
    )
}

/** "Light, follows the system language": the theme and the app's language. */
@Composable
private fun appearanceSummary(): String {
    val theme = when (LocalDarkTheme.current) {
        DarkThemePreference.OFF -> R.string.read_ink_settings_theme_light
        DarkThemePreference.ON -> R.string.read_ink_settings_theme_dark
        DarkThemePreference.UseDeviceTheme -> R.string.read_ink_settings_theme_system_summary
    }
    val languages = LocalLanguages.current
    val language = when {
        languages == LanguagesPreference.UseDeviceLanguages ||
            languages.toLocale() != Locale.getDefault() ->
            stringResource(R.string.read_ink_settings_follows_system_language)

        else -> languages.toDesc()
    }
    return stringResource(R.string.read_ink_settings_appearance_summary, stringResource(theme), language)
}

/** "Opens on Unread": the tab the article list opens on, and whether scrolling marks read. */
@Composable
private fun behaviorSummary(): String {
    val context = LocalContext.current
    val filter = LocalInitialFilter.current.toDesc(context)
    return if (LocalMarkAsReadOnScroll.current.value) {
        stringResource(R.string.read_ink_settings_behavior_summary_mark_on_scroll, filter)
    } else {
        stringResource(R.string.read_ink_settings_behavior_summary, filter)
    }
}
