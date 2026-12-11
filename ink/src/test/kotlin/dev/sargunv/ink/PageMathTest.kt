package dev.sargunv.ink

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.LayoutDirection
import dev.sargunv.ink.internal.PageMath
import dev.sargunv.ink.internal.PageSpan
import dev.sargunv.ink.internal.swipeDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The snapping rules of paper.md 4.18, on plain spans. */
class PageMathTest {
  /** Rows of the given heights, one after another from 0. */
  private fun rows(vararg heights: Int): List<PageSpan> {
    var top = 0
    return heights.map { h -> PageSpan(top, top + h, atomic = true).also { top += h } }
  }

  @Test
  fun nextPageStartsAtTheFirstRowNotFullyVisible() {
    // Rows of 30 on a page of 100: rows 0..2 fit (0-90), row 3 (90-120) is cut, so it starts p2.
    val math = PageMath(rows(30, 30, 30, 30, 30, 30, 30), start = 0, end = 210)
    assertEquals(90, math.nextStart(0, 100))
    assertEquals(180, math.nextStart(90, 100))
    assertNull(math.nextStart(180, 100))
  }

  @Test
  fun aRowThatEndsExactlyOnThePageEdgeStaysOnThePage() {
    val math = PageMath(rows(50, 50, 50), start = 0, end = 150)
    assertEquals(100, math.nextStart(0, 100))
  }

  @Test
  fun previousPageEndsAtTheRowAboveTheCurrentFirstRow() {
    val math = PageMath(rows(30, 30, 30, 30, 30, 30, 30), start = 0, end = 210)
    // From the page starting at 180, the previous ends at 180 and starts at the first cut >= 80.
    assertEquals(90, math.previousStart(180, 100))
    assertEquals(0, math.previousStart(90, 100))
    assertNull(math.previousStart(0, 100))
  }

  @Test
  fun partitionCountsPagesFromTheTopAndBackAndForthLandsOnThem() {
    val math = PageMath(rows(60, 30, 50, 50, 40, 70, 20), start = 0, end = 320)
    val partition = math.partition(100)
    assertTrue(partition.complete)
    // 60+30 fit (to 90); 50+50 (to 190); 40 (to 230), since 40+70 is more than a page; the rest.
    assertEquals(listOf(0, 90, 190, 230), partition.starts)
    assertEquals(4, partition.starts.size)
    assertEquals(190, partition.after(90))
    assertEquals(90, partition.before(190))
    assertEquals(1, partition.pageIndex(120)) // Between two starts: the earlier page.
  }

  @Test
  fun aRowTallerThanThePageIsShownAPageAtATime() {
    val math = PageMath(rows(20, 250, 20), start = 0, end = 290)
    assertEquals(20, math.nextStart(0, 100)) // The tall row starts the next page.
    assertEquals(120, math.nextStart(20, 100)) // Then a page at a time through it.
    assertEquals(220, math.nextStart(120, 100))
    assertNull(math.nextStart(220, 100)) // The tall row's end and the last row fit.
    // Back: no cut a page above 220, so one page up; then the tall row's top.
    assertEquals(120, math.previousStart(220, 100))
    assertEquals(20, math.previousStart(120, 100))
    assertEquals(listOf(0, 20, 120, 220), math.partition(100).starts)
  }

  @Test
  fun itemsWithRowsInsideMayBeCutBetweenTheirRowsButRowlessItemsMayNot() {
    // An item 0-150 holding rows 0-50, 50-100, 100-150; then a rowless item 150-260.
    val spans =
      listOf(
        PageSpan(0, 150, atomic = false, row = false),
        PageSpan(0, 50, atomic = true),
        PageSpan(50, 100, atomic = true),
        PageSpan(100, 150, atomic = true),
        PageSpan(150, 260, atomic = true, row = false),
      )
    val math = PageMath(spans, start = 0, end = 260)
    assertEquals(100, math.nextStart(0, 120))
    assertTrue(math.isCut(150))
    assertFalse(math.isCut(200))
    assertFalse(math.isCut(75))
  }

  @Test
  fun spaceBetweenRowsIsNotARow() {
    // A heading row 20-40 after 20 px of padding, then rows.
    val spans =
      listOf(
        PageSpan(0, 60, atomic = false, row = false),
        PageSpan(20, 60, atomic = true),
        PageSpan(60, 110, atomic = true),
        PageSpan(110, 160, atomic = true),
      )
    val math = PageMath(spans, start = 0, end = 160)
    assertEquals(110, math.nextStart(0, 120))
    assertTrue(math.isCut(10))
  }

  @Test
  fun trailingPaddingWithNoRowDoesNotMakeAPage() {
    val spans = rows(50, 50) + PageSpan(100, 120, atomic = true, row = false)
    assertNull(PageMath(spans, start = 0, end = 120, slack = 24).nextStart(0, 100))
    // More than the slack does.
    val more = rows(50, 50) + PageSpan(100, 140, atomic = true, row = false)
    assertEquals(100, PageMath(more, start = 0, end = 140, slack = 24).nextStart(0, 100))
    // A row in it does too, however short.
    val row = rows(50, 50, 10)
    assertEquals(100, PageMath(row, start = 0, end = 110, slack = 24).nextStart(0, 100))
  }

  @Test
  fun anUnknownEndAlwaysHasANextPageAndAPartialPartition() {
    val math = PageMath(rows(40, 40, 40, 40, 40), start = 0, end = null)
    assertEquals(80, math.nextStart(0, 100))
    val partition = math.partition(100, known = 200)
    assertFalse(partition.complete)
    // Pages 0-80 and 80-160 are within 200; the page from 160 would end at 260, unmeasured.
    assertEquals(listOf(0, 80, 160), partition.starts)
  }

  @Test
  fun adjacentRowsDoNotMergeIntoOne() {
    val math = PageMath(rows(10, 10, 10), start = 0, end = 30)
    assertTrue(math.isCut(10))
    assertTrue(math.isCut(20))
    assertFalse(math.isCut(5))
  }

  @Test
  fun aHeadingGoesToTheNextPageWithItsFirstRow() {
    // Rows 0-30, 30-60, a heading 60-90, then rows 90-120, 120-150. The page of 100 would end
    // after the heading (at 90); it ends above it instead, so page 2 starts with the heading.
    val spans =
      listOf(
        PageSpan(0, 30, atomic = true),
        PageSpan(30, 60, atomic = true),
        PageSpan(60, 90, atomic = true, keepWithNext = true),
        PageSpan(90, 120, atomic = true),
        PageSpan(120, 150, atomic = true),
      )
    val math = PageMath(spans, start = 0, end = 150)
    assertEquals(60, math.nextStart(0, 100))
    assertEquals(listOf(0, 60), math.partition(100).starts)
    // A heading at the top of a page stays there: the page cannot end above its own start.
    val fromHeading = spans.drop(2).map { it.copy(top = it.top - 60, bottom = it.bottom - 60) }
    assertEquals(30, PageMath(fromHeading, start = 0, end = 90).nextStart(0, 30))
  }

  @Test
  fun aHeadingFollowedByARowlessItemThatFitsStaysWithIt() {
    // A heading 30-60, then a lazy item with no rows inside (one row) 60-90 that fits, then a row
    // the page's edge cuts. The page ends after the item, not above the heading.
    val spans =
      listOf(
        PageSpan(0, 30, atomic = true),
        PageSpan(30, 60, atomic = true, keepWithNext = true),
        PageSpan(60, 90, atomic = true, row = false),
        PageSpan(90, 150, atomic = true),
      )
    assertEquals(90, PageMath(spans, start = 0, end = 150).nextStart(0, 100))
  }

  @Test
  fun aHeadingWithNothingAfterItEndsItsPage() {
    val spans =
      listOf(PageSpan(0, 50, atomic = true), PageSpan(50, 100, atomic = true, keepWithNext = true))
    assertNull(PageMath(spans, start = 0, end = 100).nextStart(0, 100))
    assertEquals(
      100,
      PageMath(spans + PageSpan(100, 300, atomic = false, row = false), 0, 300).nextStart(0, 100),
    )
  }

  @Test
  fun swipesTurnByTheirLongerAxis() {
    val ltr = LayoutDirection.Ltr
    assertEquals(PageDirection.Forward, swipeDirection(Offset(5f, -80f), ltr))
    assertEquals(PageDirection.Backward, swipeDirection(Offset(5f, 80f), ltr))
    assertEquals(PageDirection.Forward, swipeDirection(Offset(-80f, 5f), ltr))
    assertEquals(PageDirection.Backward, swipeDirection(Offset(80f, 5f), ltr))
    assertEquals(PageDirection.Forward, swipeDirection(Offset(80f, 5f), LayoutDirection.Rtl))
    assertNull(swipeDirection(Offset.Zero, ltr))
  }
}
