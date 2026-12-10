package dev.sargunv.ink.legacy

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class DropdownMenuPositionProviderTest {
  // At density 1 the 8 dp edge margin is 8 px.
  private val provider = DropdownMenuPositionProvider(DpOffset(0.dp, 0.dp), Density(1f))
  private val window = IntSize(400, 800)
  private val menu = IntSize(200, 300)

  private fun position(
    anchor: IntRect,
    size: IntSize = menu,
    direction: LayoutDirection = LayoutDirection.Ltr,
  ) = provider.calculatePosition(anchor, window, direction, size)

  @Test
  fun opensBelowTheAnchorAtItsStartEdge() {
    assertEquals(IntOffset(50, 140), position(IntRect(50, 100, 150, 140)))
  }

  @Test
  fun opensAtTheAnchorsRightEdgeInRightToLeft() {
    assertEquals(
      IntOffset(250 - 200, 140),
      position(IntRect(150, 100, 250, 140), direction = LayoutDirection.Rtl),
    )
  }

  @Test
  fun alignsToTheAnchorsEndEdgeNearTheRightEdgeOfTheWindow() {
    // Start-aligned it would run off the right edge; end-aligned it fits.
    assertEquals(IntOffset(390 - 200, 140), position(IntRect(300, 100, 390, 140)))
  }

  @Test
  fun keepsAMarginFromTheWindowEdges() {
    // An anchor flush with the left edge: the menu moves in to the margin.
    assertEquals(IntOffset(8, 140), position(IntRect(0, 100, 40, 140)))
    // Fitting at neither anchor edge: it moves in to the margin at the right edge.
    assertEquals(
      IntOffset(400 - 8 - 260, 140),
      position(IntRect(150, 100, 400, 140), IntSize(260, 300)),
    )
  }

  @Test
  fun flipsAboveTheAnchorNearTheBottomOfTheWindow() {
    assertEquals(IntOffset(50, 700 - 300), position(IntRect(50, 700, 150, 740)))
  }

  @Test
  fun staysBelowAndInsideTheWindowWhenItFitsNeitherAboveNorBelow() {
    // Too tall for either side: it opens below, pushed up to keep the bottom margin.
    assertEquals(
      IntOffset(50, 800 - 8 - 600),
      position(IntRect(50, 250, 150, 290), size = IntSize(200, 600)),
    )
  }

  @Test
  fun centersAMenuWiderThanTheWindowLessItsMargins() {
    assertEquals(
      IntOffset((400 - 390) / 2, 140),
      position(IntRect(50, 100, 150, 140), IntSize(390, 300)),
    )
  }
}
