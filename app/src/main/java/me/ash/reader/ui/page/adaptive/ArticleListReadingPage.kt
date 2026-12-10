package me.ash.reader.ui.page.adaptive

import android.os.Parcelable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.LocalBackgroundTextMeasurementExecutor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.FullRefreshEffect
import dev.sargunv.ink.VerticalDivider
import java.util.concurrent.Executors
import kotlinx.coroutines.delay
import kotlinx.parcelize.Parcelize
import me.ash.reader.ui.component.reader.ExpandedContentWidth
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.MediumContentWidth
import me.ash.reader.ui.page.home.flow.FlowPage
import me.ash.reader.ui.page.home.reading.ReadingPage
import timber.log.Timber

@Parcelize data class ArticleData(val articleId: String, val listIndex: Int? = null) : Parcelable

/** Windows at least this wide show the article list and the reader side by side. */
private val TwoPaneMinWidth = 840.dp

/** The width of the article list beside the reader. */
private val ListPaneWidth = 360.dp

/**
 * The article list and the reader. Narrow windows, such as a Boox Palma, show one at a time; wide
 * ones, such as a Boox tablet in landscape, show both side by side, and the reader can hide the
 * list to read full width.
 *
 * Nothing animates: panes switch at once, and the panel gets a full refresh whenever the open
 * article or the layout changes, to clear the ghost of the previous content.
 *
 * @param initialArticleId an article to open right away, for example from a notification.
 */
@Composable
fun ArticleListReaderPage(
    modifier: Modifier = Modifier,
    initialArticleId: String? = null,
    viewModel: ArticleListReaderViewModel,
    onBack: () -> Unit,
    onNavigateToStylePage: () -> Unit,
) {
    var article by
        rememberSaveable { mutableStateOf(initialArticleId?.let { ArticleData(articleId = it) }) }
    var isListHidden by rememberSaveable { mutableStateOf(false) }
    val paneStateHolder = rememberSaveableStateHolder()

    LaunchedEffect(article) {
        val current = article
        if (current == null) {
            delay(100L)
            viewModel.clearReadingData()
        } else {
            viewModel.initData(articleId = current.articleId, listIndex = current.listIndex)
        }
    }

    val openArticle: (String, Int) -> Unit = { id, index ->
        article = ArticleData(articleId = id, listIndex = index)
    }

    BoxWithConstraints(modifier = modifier) {
        val isTwoPane = maxWidth >= TwoPaneMinWidth
        LaunchedEffect(isTwoPane) {
            Timber.d("isTwoPane: $isTwoPane")
            if (!isTwoPane) isListHidden = false
        }

        val showList = if (isTwoPane) !isListHidden else article == null
        val showReader = isTwoPane || article != null

        val navigationAction =
            when {
                !isTwoPane -> NavigationAction.Close
                isListHidden -> NavigationAction.ExpandList
                else -> NavigationAction.HideList
            }

        BackHandler(enabled = isTwoPane && isListHidden) { isListHidden = false }
        BackHandler(enabled = !isTwoPane && article != null) { article = null }

        // Flash when the panes change, except when a narrow window opens the reader: ReadingPage
        // flashes for a new article once its content is drawn, and a flash here would come first
        // and only show the reader's old or loading state.
        val lastIsTwoPane = remember { booleanArrayOf(isTwoPane) }
        val layoutChanged = isTwoPane != lastIsTwoPane[0]
        SideEffect { lastIsTwoPane[0] = isTwoPane }
        FullRefreshEffect(
            isTwoPane,
            showList,
            showReader,
            enabled = isTwoPane || !showReader || layoutChanged,
        )

        val listPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Box(modifier = paneModifier) {
                paneStateHolder.SaveableStateProvider("list") {
                    CompositionLocalProvider(
                        LocalBackgroundTextMeasurementExecutor provides
                            remember { Executors.newSingleThreadExecutor() }
                    ) {
                        FlowPage(
                            viewModel = viewModel,
                            onNavigateUp = onBack,
                            isTwoPane = isTwoPane,
                            navigateToArticle = openArticle,
                        )
                    }
                }
            }
        }

        val readerPane: @Composable (Modifier) -> Unit = { paneModifier ->
            Box(modifier = paneModifier) {
                paneStateHolder.SaveableStateProvider("reader") {
                    val contentWidth =
                        if (navigationAction == NavigationAction.ExpandList) ExpandedContentWidth
                        else MediumContentWidth
                    CompositionLocalProvider(LocalTextContentWidth provides contentWidth) {
                        ReadingPage(
                            viewModel = viewModel,
                            navigationAction = navigationAction,
                            onLoadArticle = openArticle,
                            onNavAction = {
                                when (it) {
                                    NavigationAction.Close ->
                                        if (!isTwoPane && article != null) article = null
                                        else onBack()
                                    NavigationAction.HideList -> isListHidden = true
                                    NavigationAction.ExpandList -> isListHidden = false
                                }
                            },
                            onNavigateToStylePage = onNavigateToStylePage,
                        )
                    }
                }
            }
        }

        if (isTwoPane) {
            Row {
                if (showList) {
                    listPane(Modifier.width(ListPaneWidth).fillMaxHeight())
                    VerticalDivider()
                }
                readerPane(Modifier.weight(1f).fillMaxHeight())
            }
        } else if (showReader) {
            readerPane(Modifier)
        } else {
            listPane(Modifier)
        }
    }
}
