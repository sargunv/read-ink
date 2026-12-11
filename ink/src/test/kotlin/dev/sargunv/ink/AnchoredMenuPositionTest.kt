package dev.sargunv.ink

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

/** Paper's menu anchors, at the BOOX Palma's density (1.875: 2 px per glyph unit). */
class AnchoredMenuPositionTest {
  private val density = Density(1.875f)
  private val window = IntSize(824, 1648)
  private val menu = IntSize(480, 600)

  private fun place(
    anchor: MenuAnchor,
    bounds: IntRect,
    direction: LayoutDirection = LayoutDirection.Ltr,
    size: IntSize = menu,
  ): IntOffset =
    AnchoredMenuPosition(anchor, density).calculatePosition(bounds, window, direction, size)

  @Test
  fun overflowHangsFromTheTabsRuleAtTheScreenEnd() {
    // The top bar and tabs end at 240 px; the menu's top border overlaps their 2 px rule, and its
    // end edge is 8 px (4.27 dp, the bar's edge) from the screen's end, wherever the anchor ends.
    val chrome = IntRect(0, 45, 600, 240)
    assertEquals(IntOffset(824 - 8 - 480, 238), place(MenuAnchor.BelowTabsAtEnd, chrome))
    assertEquals(
      IntOffset(8, 238),
      place(MenuAnchor.BelowTabsAtEnd, chrome, LayoutDirection.Rtl),
    )
  }

  @Test
  fun mastheadMenuHangsFromTheMastheadBlockAtItsStart() {
    // The masthead's inverted block spans 8..262 px across and 51..156 px down.
    val masthead = IntRect(8, 51, 262, 156)
    assertEquals(IntOffset(8, 156), place(MenuAnchor.BelowMasthead, masthead))
    // Right to left, the masthead sits at the end and the menu's end edge is on the block's.
    val rtlMasthead = IntRect(562, 51, 816, 156)
    assertEquals(
      IntOffset(816 - 480, 156),
      place(MenuAnchor.BelowMasthead, rtlMasthead, LayoutDirection.Rtl),
    )
  }

  @Test
  fun dialogValueRowMenuEndsOnTheRowEnd() {
    // A dialog row spans the dialog's content (16 + 24 dp in from each screen edge: 75 px).
    val row = IntRect(75, 700, 749, 798)
    assertEquals(IntOffset(749 - 480, 798 - 11), place(MenuAnchor.BelowValueRowAtEnd, row))
    assertEquals(
      IntOffset(75, 798 - 11),
      place(MenuAnchor.BelowValueRowAtEnd, row, LayoutDirection.Rtl),
    )
  }

  @Test
  fun valueRowMenuEndsOnTheRuleEndAndOverlapsTheRow() {
    // Rule end: 12 dp (23 px) in from the row's end. Overlap: 6 dp (11 px).
    val row = IntRect(0, 280, 824, 385)
    assertEquals(IntOffset(824 - 23 - 480, 385 - 11), place(MenuAnchor.BelowValueRowAtRuleEnd, row))
    assertEquals(
      IntOffset(23, 385 - 11),
      place(MenuAnchor.BelowValueRowAtRuleEnd, row, LayoutDirection.Rtl),
    )
  }

  @Test
  fun longPressMenuHangsFromTheBlockStart() {
    // A feed row nested under its group: the block starts 44 dp (83 px) in.
    val row = IntRect(0, 845, 824, 928)
    val anchor = MenuAnchor.BelowRowAtBlockStart(blockStart = 44.dp)
    assertEquals(IntOffset(83, 928), place(anchor, row, size = IntSize(480, 400)))
    assertEquals(
      IntOffset(824 - 83 - 480, 928),
      place(anchor, row, LayoutDirection.Rtl, IntSize(480, 400)),
    )
  }

  @Test
  fun longPressMenuOnTheLastRowOfAGroupHangsFromTheBlockBottom() {
    val row = IntRect(0, 845, 824, 943)
    val anchor = MenuAnchor.BelowRowAtBlockStart(blockStart = 44.dp, blockBottom = 8.dp)
    assertEquals(IntOffset(83, 943 - 15), place(anchor, row, size = IntSize(480, 400)))
  }

  @Test
  fun menuThatDoesNotFitBelowHangsAbove() {
    val row = IntRect(0, 1400, 824, 1483)
    val anchor = MenuAnchor.BelowRowAtBlockStart()
    // Its bottom border meets the block, which reaches one hairline above the row.
    assertEquals(IntOffset(23, 1400 - 1 - 600), place(anchor, row))
    val valueRow = IntRect(0, 1400, 824, 1505)
    assertEquals(
      IntOffset(824 - 23 - 480, 1400 + 11 - 600),
      place(MenuAnchor.BelowValueRowAtRuleEnd, valueRow),
    )
  }

  @Test
  fun menuThatFitsNeitherWaySitsAsLowAsItFits() {
    val row = IntRect(0, 700, 824, 800)
    val tall = IntSize(480, 1200)
    assertEquals(
      IntOffset(23, 1648 - 1200),
      place(MenuAnchor.BelowRowAtBlockStart(), row, size = tall),
    )
    // The overflow menu never flips above the bar.
    val chrome = IntRect(0, 45, 824, 1500)
    assertEquals(IntOffset(824 - 8 - 480, 1648 - 600), place(MenuAnchor.BelowTabsAtEnd, chrome))
  }

  @Test
  fun menuStaysInsideTheWindowHorizontally() {
    val narrow = IntRect(0, 280, 300, 385)
    assertEquals(0, place(MenuAnchor.BelowValueRowAtRuleEnd, narrow).x)
    val wide = IntRect(600, 280, 824, 385)
    assertEquals(
      824 - 480,
      place(MenuAnchor.BelowRowAtBlockStart(blockStart = 100.dp), wide).x,
    )
  }
}
