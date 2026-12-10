package me.ash.reader.ui.page.home.reading

import android.app.Application
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.percentOffset
import androidx.compose.ui.test.performTouchInput
import java.util.Date
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.ui.theme.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The reader's tap to summon its chrome: a tap on the article's text reaches the page (the text is
 * selectable, which must not swallow taps), and a tap on a link opens the link instead.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class)
class ReaderTapTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun tapOnTextReachesThePageAndTapOnLinkDoesNot() {
        var pageTaps = 0
        val opened = mutableListOf<String>()
        rule.setContent {
            AppTheme(useDarkTheme = false) {
                CompositionLocalProvider(
                    LocalReadingRenderer provides ReadingRendererPreference.NativeComponent,
                    LocalUriHandler provides
                        object : UriHandler {
                            override fun openUri(uri: String) {
                                opened += uri
                            }
                        },
                ) {
                    Box(
                        Modifier.fillMaxSize().pointerInput(Unit) {
                            detectTapGestures { pageTaps++ }
                        }
                    ) {
                        Content(
                            content =
                                "<p>Plain words to tap on.</p>" +
                                    "<p><a href=\"https://example.com/\">A link</a></p>",
                            feedName = "Feed",
                            title = "Title",
                            publishedDate = Date(0L),
                            scrollState = rememberScrollState(),
                            listState = remember { LazyListState() },
                            isLoading = false,
                            contentPadding = PaddingValues(),
                        )
                    }
                }
            }
        }

        rule.onNodeWithText("Plain words to tap on.").performTouchInput { click() }
        rule.waitForIdle()
        assertEquals(1, pageTaps)

        rule.onNodeWithText("A link").performTouchInput { click(percentOffset(0.12f, 0.5f)) }
        rule.waitForIdle()
        assertEquals(listOf("https://example.com/"), opened)
        assertEquals(1, pageTaps)
    }
}
