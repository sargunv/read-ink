package me.ash.reader.ui.screenshot

import android.app.Application
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.rememberPagedState
import dev.sargunv.ink.ReaderChrome
import dev.sargunv.ink.ReaderFooter
import java.util.Calendar
import me.ash.reader.infrastructure.android.TextToSpeechManager
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.home.reading.BottomBar
import me.ash.reader.ui.page.home.reading.Content
import me.ash.reader.ui.page.home.reading.EndOfArticle
import me.ash.reader.ui.page.home.reading.ImageData
import me.ash.reader.ui.page.home.reading.ReaderImageViewer
import me.ash.reader.ui.page.home.reading.TopBar
import me.ash.reader.ui.page.home.reading.footerStart
import me.ash.reader.ui.page.home.reading.tts.TtsButton
import org.junit.Test
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The reader rendered at the Palma's size from its stateless parts, with the native renderer and
 * the article of Paper's mockups. Compare with `design/paper2/png/` 08-reader (at rest),
 * 16-reader-dark (summoned, reading aloud) and 17-image-viewer. Images do not load here, so their
 * slots show `wash`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS, application = Application::class)
class ReaderScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test fun readerAtRest() = rule.capturePalmaScreen("app-reader") { Reader(summoned = false) }

    @Test
    fun readerSummonedDark() =
        rule.capturePalmaScreen("app-reader-dark", dark = true) { Reader(summoned = true) }

    @Test
    fun readerEnd() =
        rule.capturePalmaScreen(
            "app-reader-end",
            beforeCapture = { waitForIdle() },
        ) {
            Reader(summoned = false, startAtEnd = true)
        }

    @Test
    fun imageViewer() =
        rule.capturePalmaScreen("app-image-viewer") {
            val images =
                listOf(
                    ImageData("https://example.com/1.jpg", "A desk"),
                    ImageData(
                        "https://example.com/2.jpg",
                        "Seats",
                        caption =
                            "The reading room in Malmö, where the city library posts every new " +
                                "arrival to a public feed.",
                    ),
                    ImageData("https://example.com/3.jpg", "A door"),
                )
            Box(Modifier.fillMaxSize().background(InkTheme.colors.paper))
            ReaderImageViewer(imageData = images[1], images = images, onDownloadImage = {})
        }
}

private const val Article =
    """
<p>Every few years someone writes the obituary. Google Reader shut down in 2013, browsers quietly dropped the orange icon, and social feeds promised to do the job better. And yet the format never went away. It simply stopped asking for attention.</p>
<figure><img src="https://example.com/reading-room.jpg" width="800" height="400" alt="Seats"><figcaption>The reading room in Malmö, where the city library posts every new arrival to a public feed.</figcaption></figure>
<p>Today the same plain files carry <a href="https://example.com/podcasts">most of the world’s podcasts</a>, a growing share of newsletters and the back catalogue of nearly every blog that ever mattered.</p>
<h2>Plain files, long lives</h2>
<p>A feed is a list of what changed, written so a program can read it. That is all it ever promised, and it is <strong>why it outlived</strong> the companies that tried to replace it.</p>
<blockquote><p>Nobody owns a feed, so nobody can switch it off.</p></blockquote>
<p>Code still reads it the same way: <code>curl -s example.com/feed.xml</code> prints what is new.</p>
<iframe src="https://www.youtube.com/embed/cjxnVO9RpaQ"></iframe>
<p>The rest of the story is about the readers.</p>
"""

@Composable
private fun Reader(summoned: Boolean, startAtEnd: Boolean = false) {
    val listState = remember { LazyListState(if (startAtEnd) 12 else 0) }
    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(listState)
    val published = remember {
        Calendar.getInstance().apply { set(Calendar.MONTH, Calendar.DECEMBER); set(Calendar.DAY_OF_MONTH, 10) }.time
    }
    CompositionLocalProvider(
        LocalReadingRenderer provides ReadingRendererPreference.NativeComponent
    ) {
        Box(Modifier.fillMaxSize().background(InkTheme.colors.paper)) {
            ReaderChrome(
                visible = summoned,
                topBar = {
                    TopBar(
                        title = "The long, strange afterlife of RSS",
                        link = "https://example.com/rss",
                        destination = "Technology",
                        navigationAction = NavigationAction.Close,
                        onNavigateToStylePage = {},
                    )
                },
                toolbar = {
                    BottomBar(
                        isUnread = false,
                        isStarred = true,
                        isNextArticleAvailable = true,
                        isFullContent = false,
                        ttsButton = {
                            TtsButton(
                                onClick = {},
                                state = TextToSpeechManager.State.Reading(2, 5),
                            )
                        },
                    )
                },
            ) {
                Box(Modifier.fillMaxSize()) {
                    Content(
                        // The page runs from 24 dp under the Palma's 24 dp status bar (which
                        // Robolectric does not inset) to the footer, as ReadingPage places it.
                        modifier = Modifier.padding(top = 24.dp + 24.dp, bottom = 36.dp),
                        content = Article,
                        feedName = "Ars Technica",
                        title = "The long, strange afterlife of RSS",
                        author = "Mara Lindqvist",
                        link = "https://example.com/rss",
                        publishedDate = published,
                        scrollState = scrollState,
                        listState = listState,
                        listPagedState = pagedState,
                        isLoading = false,
                        // The head starts at the 72 dp top margin.
                        contentPadding = PaddingValues(top = 48.dp),
                        readingMinutes = 9,
                        endOfArticle = {
                            EndOfArticle(
                                destination = "Technology",
                                nextTitle = "Why the humble feed reader is having a moment",
                                onNext = {},
                            )
                        },
                    )
                    ReaderFooter(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        start = footerStart(if (startAtEnd) 100 else 12, 9),
                        end = if (startAtEnd) "100%" else "12%",
                    )
                }
            }
        }
    }
}
