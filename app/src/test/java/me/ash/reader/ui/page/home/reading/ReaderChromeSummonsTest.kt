package me.ash.reader.ui.page.home.reading

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** The reader's bars belong to the article they were summoned over. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ReaderChromeSummonsTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun anotherArticleOpensOnThePageAlone() {
        var articleId by mutableStateOf<String?>("a")
        lateinit var summons: ReaderChromeSummons
        rule.setContent { summons = rememberReaderChromeSummons(articleId) }

        rule.runOnIdle { summons.onPageTap(0.5f, articleId, hideToolbars = true) }
        rule.runOnIdle { assertTrue(summons.isSummonedOver("a")) }

        // "Next in…" or the toolbar's next opens another article: no bars.
        articleId = "b"
        rule.runOnIdle { assertFalse(summons.isSummonedOver("b")) }

        // Back on the first one without closing the reader (the Aa page and back): still summoned.
        articleId = "a"
        rule.runOnIdle { assertTrue(summons.isSummonedOver("a")) }

        // The reader closes and the same article opens again from the list: no bars.
        articleId = null
        rule.waitForIdle()
        articleId = "a"
        rule.runOnIdle { assertFalse(summons.isSummonedOver("a")) }
    }

    @Test
    fun aTapOutsideTheMiddleThirdDoesNotSummonButAnyTapDismisses() {
        lateinit var summons: ReaderChromeSummons
        rule.setContent { summons = rememberReaderChromeSummons("a") }
        rule.runOnIdle {
            summons.onPageTap(0.1f, "a", hideToolbars = true)
            assertFalse(summons.isSummonedOver("a"))
            summons.onPageTap(0.5f, "a", hideToolbars = true)
            assertTrue(summons.isSummonedOver("a"))
            summons.onPageTap(0.9f, "a", hideToolbars = true)
            assertFalse(summons.isSummonedOver("a"))
        }
    }

    @Test
    fun pagesPercentReachesAHundredOnlyOnTheLastPage() {
        assertEquals(11, pagesPercent(1, 9))
        assertEquals(88, pagesPercent(8, 9))
        assertEquals(99, pagesPercent(199, 200))
        assertEquals(100, pagesPercent(9, 9))
        assertEquals(100, pagesPercent(1, 1))
    }
}
