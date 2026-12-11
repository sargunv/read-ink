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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.VerticalRule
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

/** What [ArticleListReaderPage] reports as its screen while it shows only the list. */
private const val ListScreen = "list"

/** Windows at least this wide show the article list and the reader side by side. */
private val TwoPaneMinWidth = 840.dp

/** The width of the article list beside the reader. */
private val ListPaneWidth = 360.dp

/**
 * The article list and the reader. Narrow windows, such as a Boox Palma, show one at a time; wide
 * ones, such as a Boox tablet in landscape, show both side by side, and the reader can hide the
 * list to read full width.
 *
 * Nothing animates: panes switch at once, as ordinary partial updates, like Boox's own apps.
 *
 * @param initialArticleId an article to open right away, for example from a notification.
 * @param onScreenChange called with what the page shows, for the opt-in "Full refresh every N
 *   screens": the list, or an article once it has drawn.
 */
@Composable
fun ArticleListReaderPage(
    modifier: Modifier = Modifier,
    initialArticleId: String? = null,
    viewModel: ArticleListReaderViewModel,
    onBack: () -> Unit,
    onNavigateToStylePage: () -> Unit,
    navigateToFeedSettings: (feedId: String) -> Unit = {},
    navigateToGroupSettings: (groupId: String) -> Unit = {},
    onScreenChange: (screen: Any?) -> Unit = {},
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

        // The article the reader has drawn, once it matches the one asked for; the screen changes
        // only then, so a full refresh never lands before the article.
        var drawnArticleId by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(showReader) { if (!showReader) drawnArticleId = null }
        val screen = if (showReader) drawnArticleId ?: if (isTwoPane) null else ListScreen
            else ListScreen
        LaunchedEffect(screen) { onScreenChange(screen) }

        BackHandler(enabled = isTwoPane && isListHidden) { isListHidden = false }
        BackHandler(enabled = !isTwoPane && article != null) { article = null }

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
                            navigateToFeedSettings = navigateToFeedSettings,
                            navigateToGroupSettings = navigateToGroupSettings,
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
                            onArticleDrawn = { id ->
                                if (id == article?.articleId) drawnArticleId = id
                            },
                        )
                    }
                }
            }
        }

        if (isTwoPane) {
            Row {
                if (showList) {
                    listPane(Modifier.width(ListPaneWidth).fillMaxHeight())
                    VerticalRule()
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
