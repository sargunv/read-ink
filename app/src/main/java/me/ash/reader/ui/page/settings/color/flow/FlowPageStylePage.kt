package me.ash.reader.ui.page.settings.color.flow

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.FlowArticleListDescPreference
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDateStickyHeader
import me.ash.reader.infrastructure.preference.LocalFlowArticleListDesc
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon
import me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedName
import me.ash.reader.infrastructure.preference.LocalFlowArticleListImage
import me.ash.reader.infrastructure.preference.LocalFlowArticleListTime
import me.ash.reader.infrastructure.preference.LocalSortUnreadArticles
import me.ash.reader.infrastructure.preference.SortUnreadArticlesPreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.page.settings.color.feeds.feedsListSettings

/**
 * Article list: what each article row shows and the order of unread articles, then the feeds
 * list's settings (folded in from the feeds page style, which Paper reduces to two switches).
 *
 * Paper has no tonal surfaces, filter bar styles, pull to load or greyed-out read articles (weight
 * alone marks unread, Paper 4.1), so those settings have no controls; their preferences stay
 * stored. Summaries are two lines at most, so the summary length is a switch: a stored "long"
 * counts as on.
 */
@Composable
fun FlowPageStylePage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val articleListFeedIcon = LocalFlowArticleListFeedIcon.current
    val articleListFeedName = LocalFlowArticleListFeedName.current
    val articleListImage = LocalFlowArticleListImage.current
    val articleListDesc = LocalFlowArticleListDesc.current
    val articleListTime = LocalFlowArticleListTime.current
    val articleListDateStickyHeader = LocalFlowArticleListDateStickyHeader.current
    val sortUnreadArticles = LocalSortUnreadArticles.current

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    RYScaffold(
        title = stringResource(R.string.read_ink_settings_article_list),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState),
            state = listState,
        ) {
            item {
                SectionHeading(
                    text = stringResource(R.string.read_ink_settings_articles),
                    contentPadding = SectionHeadingDefaults.FirstContentPadding,
                )
                SettingsRow(
                    title = stringResource(R.string.read_ink_settings_thumbnails),
                    onClick = { (!articleListImage).put(context, scope) },
                    end = SettingsRowEnd.Switch(articleListImage.value),
                )
                SettingsRow(
                    title = stringResource(R.string.read_ink_settings_summaries),
                    onClick = {
                        if (articleListDesc == FlowArticleListDescPreference.NONE) {
                            FlowArticleListDescPreference.SHORT.put(context, scope)
                        } else {
                            FlowArticleListDescPreference.NONE.put(context, scope)
                        }
                    },
                    end = SettingsRowEnd.Switch(articleListDesc != FlowArticleListDescPreference.NONE),
                )
                SettingsRow(
                    title = stringResource(R.string.feed_names),
                    onClick = { (!articleListFeedName).put(context, scope) },
                    end = SettingsRowEnd.Switch(articleListFeedName.value),
                )
                SettingsRow(
                    title = stringResource(R.string.read_ink_settings_feed_icons),
                    onClick = { (!articleListFeedIcon).put(context, scope) },
                    description = stringResource(R.string.read_ink_settings_feed_icons_articles_desc),
                    end = SettingsRowEnd.Switch(articleListFeedIcon.value),
                )
                SettingsRow(
                    title = stringResource(R.string.read_ink_settings_dates),
                    onClick = { (!articleListTime).put(context, scope) },
                    end = SettingsRowEnd.Switch(articleListTime.value),
                )
                SettingsRow(
                    title = stringResource(R.string.article_date_sticky_header),
                    onClick = { (!articleListDateStickyHeader).put(context, scope) },
                    end = SettingsRowEnd.Switch(articleListDateStickyHeader.value),
                )
                ChoiceMenuRow(
                    title = stringResource(R.string.read_ink_settings_unread_order),
                    options = SortUnreadArticlesPreference.values.map {
                        RadioDialogOption(
                            text = stringResource(
                                when (it) {
                                    SortUnreadArticlesPreference.Latest ->
                                        R.string.read_ink_settings_newest_first_value

                                    SortUnreadArticlesPreference.Earliest ->
                                        R.string.read_ink_settings_oldest_first_value
                                }
                            ),
                            selected = it == sortUnreadArticles,
                        ) {
                            it.put(context, scope)
                        }
                    },
                    showHairline = false,
                )
            }

            feedsListSettings(
                heading = { SectionHeading(text = stringResource(R.string.read_ink_settings_contents)) },
            )

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
