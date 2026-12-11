package me.ash.reader.ui.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import dev.sargunv.ink.InkTheme
import java.util.Date
import kotlinx.coroutines.flow.flowOf
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.ui.page.home.flow.ArticleList
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The article list rendered at the Palma's size with fake articles. With the "Sticky publication
 * date header" setting on and the list scrolled past the first divider, the pinned divider is on
 * paper and a band of paper below it, ending in a hairline, cuts the row scrolling under it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS, application = Application::class)
class ArticleListScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun stickyHeaderScrolled() =
        rule.capturePalmaScreen("app-article-list-sticky") {
            ArticleListOf(sticky = true, state = remember { LazyListState(1, 120) })
        }

    /**
     * The next day's divider halfway into the pinned one, pushing it off: the pinned divider draws
     * no band, so no hairline crosses the next divider's top padding.
     */
    @Test
    fun stickyHeaderPushedOff() {
        val state = LazyListState()
        rule.capturePalmaScreen(
            "app-article-list-sticky-push",
            beforeCapture = {
                waitForIdle()
                runOnIdle {
                    val visible = state.layoutInfo.visibleItemsInfo
                    val first = visible.first { it.index == 0 }
                    val next = visible.first { it.index == 5 }
                    state.dispatchRawDelta((next.offset - first.size / 2).toFloat())
                }
            },
        ) {
            // Room below the list, so it can scroll the second divider up to the first.
            ArticleListOf(sticky = true, state = state, endSpace = Palma.HEIGHT_PX.dp)
        }
    }

    @Test
    fun stickyHeaderAtTop() =
        rule.capturePalmaScreen("app-article-list-sticky-top") {
            ArticleListOf(sticky = true, state = remember { LazyListState() })
        }
}

@Composable
private fun ArticleListOf(sticky: Boolean, state: LazyListState, endSpace: Dp = 0.dp) {
    val pagingItems = remember { flowOf(PagingData.from(Items)) }.collectAsLazyPagingItems()
    LazyColumn(Modifier.fillMaxSize().background(InkTheme.colors.paper), state = state) {
        ArticleList(
            pagingItems = pagingItems,
            diffMap = emptyMap(),
            isShowFeedIcon = false,
            isShowStickyHeader = sticky,
            articleListTonalElevation = 0,
            listState = state,
        )
        if (endSpace > 0.dp) item { Spacer(Modifier.height(endSpace)) }
    }
}

private val Feed =
    Feed(id = "ars", name = "Ars Technica", url = "https://example.com/ars", groupId = "tech", accountId = 1)

private fun article(id: String, title: String, summary: String) =
    ArticleFlowItem.Article(
        ArticleWithFeed(
            Article(
                id = id,
                date = Date(0),
                title = title,
                rawDescription = summary,
                shortDescription = summary,
                link = "https://example.com/$id",
                feedId = Feed.id,
                accountId = 1,
            ),
            Feed,
        )
    )

private val Items: List<ArticleFlowItem> =
    listOf(
        ArticleFlowItem.Date("Yesterday", showSpacer = false),
        article(
            "1",
            "Microsoft finally addresses years of complaints about Windows Search",
            "Windows 11's taskbar Search mercifully ditches its WebView2 shell and preview pane.",
        ),
        article(
            "2",
            "US babies may need extra measles shot as virus runs wild, pediatricians say",
            "A \"dose zero\" is recommended for babies 6–11 months old in certain circumstances.",
        ),
        article(
            "3",
            "Spaceballs: The New One teaser sends up Star Wars, Dune, Avatar",
            "Also: New teaser for Apple TV's Neuromancer, an adaptation of William Gibson's novel.",
        ),
        article(
            "4",
            "Google will spin up quantum computer at MIT in 2028",
            "Google is being paid an undisclosed sum to build and operate the computer for MIT.",
        ),
        ArticleFlowItem.Date("2 December", showSpacer = true),
        article(
            "5",
            "Supreme Court's 9-0 ruling against Paramount helps users fight privacy suits",
            "The ruling narrows when a company can force a privacy claim into arbitration.",
        ),
        article(
            "6",
            "Unsealed texts show Alice Huang's alleged role in smuggling Nvidia chips",
            "First US charges of Nvidia chip smugglers tiptoe around Jensen Huang's missteps.",
        ),
    )
