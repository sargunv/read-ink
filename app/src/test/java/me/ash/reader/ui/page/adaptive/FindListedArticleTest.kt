package me.ash.reader.ui.page.adaptive

import java.util.Date
import me.ash.reader.domain.model.article.Article
import me.ash.reader.domain.model.article.ArticleFlowItem
import me.ash.reader.domain.model.article.ArticleWithFeed
import me.ash.reader.domain.model.feed.Feed
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Opening an article from the list finds it by its id; the list index is only a hint. */
class FindListedArticleTest {
    private val feed =
        Feed(id = "f", name = "Feed", url = "https://example.com/f", groupId = "g", accountId = 1)

    private fun article(id: String) =
        ArticleFlowItem.Article(
            ArticleWithFeed(
                Article(
                    id = id,
                    date = Date(0),
                    title = id,
                    rawDescription = "",
                    shortDescription = "",
                    link = "https://example.com/$id",
                    feedId = feed.id,
                    accountId = 1,
                ),
                feed,
            )
        )

    private val list: List<ArticleFlowItem?> =
        listOf(ArticleFlowItem.Date("Today", showSpacer = false), article("a"), article("b"), null)

    @Test
    fun theItemAtTheIndexIsUsedWhenItIsTheOneAskedFor() {
        assertEquals("b", findListedArticle(list, "b", 2)?.article?.id)
    }

    @Test
    fun anotherArticleAtTheIndexIsNotOpened() {
        // "a" was read and dropped out of Unread: "b" moved up to its index, and "Next in…" asks
        // for "b" at its old index, 2, which is now past it.
        val unread = listOf(ArticleFlowItem.Date("Today", showSpacer = false), article("b"), article("c"))
        assertEquals("b", findListedArticle(unread, "b", 2)?.article?.id)
        assertEquals("c", findListedArticle(unread, "c", 1)?.article?.id)
    }

    @Test
    fun withoutAnIndexTheArticleIsFoundById() {
        assertEquals("a", findListedArticle(list, "a", null)?.article?.id)
    }

    @Test
    fun anArticleNotInTheListIsNotFound() {
        assertNull(findListedArticle(list, "z", 1))
        assertNull(findListedArticle(list, "z", 99))
    }
}
