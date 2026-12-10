package dev.sargunv.ink.icons

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class InkIconsTest {
  @get:Rule val rule = createComposeRule()

  private val glyphs: Map<String, ImageVector> =
    InkIcons::class
      .java
      .methods
      .filter { it.parameterCount == 0 && it.returnType == ImageVector::class.java }
      .associate { it.name.removePrefix("get") to it.invoke(InkIcons) as ImageVector }

  @Test
  fun everyGlyphBuildsOnceInsideTheSnapGroup() {
    assertEquals(69, glyphs.size)
    for ((name, vector) in glyphs) {
      assertEquals(name, vector.name)
      assertSame(name, vector, InkIcons::class.java.getMethod("get$name").invoke(InkIcons))
      val snap = vector.root.single() as VectorGroup
      assertEquals(IconSnapGroupName, snap.name)
      assertEquals(IconShiftUnits, snap.translationX)
      assertTrue(name, snap.toList().isNotEmpty())
      for (path in snap.filterIsInstance<VectorPath>()) {
        if (path.stroke != null) assertEquals(name, IconStrokeUnits, path.strokeLineWidth)
      }
    }
  }

  @Test
  fun directionalGlyphsMirrorInRightToLeftLayouts() {
    val mirrored =
      setOf(
        "ArrowLeft",
        "ArrowRight",
        "Back",
        "Browser",
        "ChevronLeft",
        "ChevronRight",
        "Forward",
        "Undo",
      )
    for ((name, vector) in glyphs) assertEquals(name, name in mirrored, vector.autoMirror)
    assertTrue(InkIcons.Back.snappedTo(unitPx = 3, strokePx = 5).autoMirror)
  }

  @Test
  fun gridFollowsDensity() {
    assertEquals(1, iconUnitPx(1f))
    assertEquals(2, iconUnitPx(1.875f))
    assertEquals(3, iconUnitPx(2.625f))
    assertEquals(listOf(2, 3, 5, 6), (1..4).map(::iconStrokePx))
  }

  @Test
  fun snappingAtTheBuiltGridReturnsTheSameVector() {
    assertSame(InkIcons.Add, InkIcons.Add.snappedTo(unitPx = 2, strokePx = 3))
  }

  @Test
  fun snappingRestrokesOnlyStrokedPaths() {
    val more = InkIcons.Info.snappedTo(unitPx = 3, strokePx = 5)
    val paths = (more.root.single() as VectorGroup).filterIsInstance<VectorPath>()
    assertEquals(5f / 3f, paths.first { it.stroke != null }.strokeLineWidth)
    assertTrue(paths.any { it.stroke == null && it.fill != null })
  }

  /** The plus sign's strokes cover whole pixels: solid inside, untouched outside. */
  @Test fun strokesLandOnWholePixelsAtTwoPixelsPerUnit() = assertCrispPlus(unitPx = 2)

  @Test fun strokesLandOnWholePixelsAtOnePixelPerUnit() = assertCrispPlus(unitPx = 1)

  @Test fun strokesLandOnWholePixelsAtThreePixelsPerUnit() = assertCrispPlus(unitPx = 3)

  private fun assertCrispPlus(unitPx: Int) {
    val strokePx = iconStrokePx(unitPx)
    val pixels = render(InkIcons.Add.snappedTo(unitPx, strokePx), IconGridUnits * unitPx)
    // The vertical bar: centred on x = 12 units plus the shift, ends 4 and 20 units, square caps.
    val shift = (strokePx % 2) / 2f
    val left = (12 * unitPx + shift - strokePx / 2f).toInt()
    val top = (4 * unitPx + shift - strokePx / 2f).toInt()
    val bottom = (20 * unitPx + shift + strokePx / 2f).toInt()
    val row = 8 * unitPx
    for (x in left until left + strokePx) assertInk(pixels, x, row)
    assertPaper(pixels, left - 1, row)
    assertPaper(pixels, left + strokePx, row)
    for (y in top until bottom) assertInk(pixels, 12 * unitPx, y)
    assertPaper(pixels, 12 * unitPx, top - 1)
    assertPaper(pixels, 12 * unitPx, bottom)
  }

  /** Draws [vector] at [sizePx] square, tinted black on white, as Icon's painter would. */
  private fun render(vector: ImageVector, sizePx: Int): PixelMap {
    lateinit var painter: Painter
    rule.setContent { painter = rememberVectorPainter(vector) }
    return rule.runOnIdle {
      val size = Size(sizePx.toFloat(), sizePx.toFloat())
      val bitmap = ImageBitmap(sizePx, sizePx)
      CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(bitmap), size) {
        drawRect(Color.White)
        with(painter) { draw(size, colorFilter = ColorFilter.tint(Color.Black)) }
      }
      bitmap.toPixelMap()
    }
  }

  private fun assertInk(pixels: PixelMap, x: Int, y: Int) =
    assertTrue("($x, $y) is ${pixels[x, y]}, not ink", pixels[x, y].red < 0.02f)

  private fun assertPaper(pixels: PixelMap, x: Int, y: Int) =
    assertTrue("($x, $y) is ${pixels[x, y]}, not paper", pixels[x, y].red > 0.98f)
}
