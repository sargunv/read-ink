package dev.sargunv.ink

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * A dialog is centred on the page, then moved up to the nearest row boundary; a dialog that grows
 * keeps its top edge.
 */
class CenteredDialogPositionTest {
  private val window = IntSize(824, 1648)
  private val dialog = IntSize(764, 600)
  private val anchor = IntRect(0, 0, 0, 0)

  private fun rows(vararg tops: Int, bottom: Int): RowBoundaries =
    RowBoundaries().apply {
      val edges = tops.toList() + bottom
      edges.zipWithNext().forEachIndexed { i, (top, end) -> update("row$i", top, end) }
    }

  private fun place(rows: RowBoundaries?, size: IntSize = dialog, window: IntSize = this.window) =
    CenteredDialogPosition(rows).calculatePosition(anchor, window, LayoutDirection.Ltr, size)

  @Test
  fun withoutRowsTheDialogIsCentred() {
    // (1648 - 600) / 2 = 524; (824 - 764) / 2 = 30, the 16 dp margin.
    assertEquals(IntOffset(30, 524), place(null))
    assertEquals(IntOffset(30, 524), place(RowBoundaries()))
  }

  @Test
  fun theTopMovesUpToTheRowItWouldCut() {
    // Rows at 240..345, 345..450, 450..555, ...: the centre (524) cuts the third row.
    val page = rows(240, 345, 450, 555, 660, bottom = 765)
    assertEquals(IntOffset(30, 450), place(page))
  }

  @Test
  fun aTopOnABoundaryStays() {
    val page = rows(240, 524, bottom = 700)
    assertEquals(524, place(page).y)
  }

  @Test
  fun aTopBetweenRowsStays() {
    // Rows that leave a gap at the centre (a section heading's space above it, for instance).
    val page =
      RowBoundaries().apply {
        update("a", 300, 500)
        update("b", 540, 700)
      }
    assertEquals(524, place(page).y)
  }

  @Test
  fun withTheKeyboardUpTheSameRuleAppliesAboveIt() {
    // The keyboard leaves 900 px: centre (900 - 600) / 2 = 150, inside the row 105..210.
    val page = rows(0, 105, 210, 315, bottom = 420)
    assertEquals(IntOffset(30, 105), place(page, window = IntSize(824, 900)))
  }

  @Test
  fun underABarsRuleTheBorderLiesOnTheRule() {
    // Tabs at 140..246 whose last 2 px are the rule, then list rows: the centre (300) falls in
    // the first list row, whose top is right under the rule, so the dialog moves up onto it.
    val page =
      RowBoundaries().apply {
        update("tabs", 140, 246, bottomRulePx = 2)
        update("row0", 246, 351)
        update("row1", 351, 456)
      }
    assertEquals(244, place(page, window = IntSize(824, 1200)).y)
  }

  @Test
  fun aBoundaryWithoutARuleIsNotMoved() {
    val page = rows(140, 246, 351, bottom = 456)
    assertEquals(246, place(page, window = IntSize(824, 1200)).y)
  }

  @Test
  fun aDialogTallerThanTheSpaceStartsAtItsTop() {
    assertEquals(0, place(null, size = IntSize(764, 1700)).y)
  }

  @Test
  fun aTallerStepGrowsDownward() {
    val page = rows(240, 345, 450, 555, 660, bottom = 765)
    val position = CenteredDialogPosition(page)
    assertEquals(450, position.calculatePosition(anchor, window, LayoutDirection.Ltr, dialog).y)
    // Centred afresh, a 900 px box would go up to 345; it keeps its top instead.
    val taller = IntSize(764, 900)
    assertEquals(450, position.calculatePosition(anchor, window, LayoutDirection.Ltr, taller).y)
  }

  @Test
  fun aStepThatWouldRunPastTheBottomMovesUpOnlyAsFarAsItMust() {
    val position = CenteredDialogPosition(null)
    assertEquals(524, position.calculatePosition(anchor, window, LayoutDirection.Ltr, dialog).y)
    val taller = IntSize(764, 1400)
    assertEquals(
      1648 - 1400,
      position.calculatePosition(anchor, window, LayoutDirection.Ltr, taller).y,
    )
  }

  @Test
  fun aNewSpaceIsPlacedAfresh() {
    val position = CenteredDialogPosition(null)
    // With the keyboard up (900 px left), then down again.
    assertEquals(
      150,
      position.calculatePosition(anchor, IntSize(824, 900), LayoutDirection.Ltr, dialog).y,
    )
    assertEquals(524, position.calculatePosition(anchor, window, LayoutDirection.Ltr, dialog).y)
  }
}
