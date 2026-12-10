package dev.sargunv.ink

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PaperThemeTest {
  @get:Rule val rule = createComposeRule()

  private val palma = Density(1.875f, fontScale = 1f)

  private fun setPalmaContent(content: @androidx.compose.runtime.Composable () -> Unit) {
    rule.setContent {
      CompositionLocalProvider(LocalDensity provides palma) { InkTheme(content = content) }
    }
  }

  @Test
  fun strokesAreWholePixelsForTheScreen() {
    val palmaStroke = InkStroke.forDensity(palma)
    assertEquals(InkStroke(hairlinePx = 1, rulePx = 2, tabPx = 6, iconPx = 3), palmaStroke)
    val phone = InkStroke.forDensity(Density(2.625f))
    assertEquals(InkStroke(hairlinePx = 1, rulePx = 3, tabPx = 9, iconPx = 5), phone)
    assertEquals(
      InkStroke(hairlinePx = 1, rulePx = 1, tabPx = 3, iconPx = 2),
      InkStroke.forDensity(Density(1f)),
    )
  }

  @Test
  fun glyphSizesLandOnWholePixels() {
    val size = InkSize.forDensity(palma)
    with(palma) {
      assertEquals(48, size.icon.roundToPx())
      assertEquals(24, size.iconInline.roundToPx())
      assertEquals(8, size.barEdge.roundToPx())
    }
  }

  @Test
  fun themeProvidesTokensAndContentColor() {
    lateinit var stroke: InkStroke
    var iconStroke = 0
    var content = Color.Unspecified
    rule.setContent {
      CompositionLocalProvider(LocalDensity provides palma) {
        InkTheme(colors = darkInk()) {
          stroke = InkTheme.stroke
          iconStroke = LocalIconStroke.current
          content = LocalContentColor.current
        }
      }
    }
    rule.waitForIdle()
    assertEquals(2, stroke.rulePx)
    assertEquals(3, iconStroke)
    assertEquals(Color.White, content)
  }

  @Test
  fun invertedScopeKnocksEverythingOutInPaper() {
    lateinit var inverted: InkColors
    var content = Color.Unspecified
    setPalmaContent {
      InvertedScope {
        inverted = InkTheme.colors
        content = LocalContentColor.current
      }
    }
    rule.waitForIdle()
    val light = lightInk()
    assertEquals(light.ink, inverted.paper)
    assertEquals(light.paper, inverted.ink)
    assertEquals(light.paper, inverted.ink2)
    assertEquals(light.paper, content)
  }

  @Test
  fun boldShiftStepsToTheNextBundledWeight() {
    val bolder = InkType(boldShift = 1)
    assertEquals(FontWeight.Medium, bolder.body.fontWeight) // Literata 400 -> 500
    assertEquals(FontWeight.SemiBold, bolder.head.fontWeight) // already Literata's heaviest
    assertEquals(FontWeight.SemiBold, bolder.item.fontWeight) // Source Sans 400 -> 600
    assertEquals(FontWeight.Bold, bolder.rowTitle.fontWeight) // Source Sans 600 -> 700
    val serif = InkType(reading = InkFonts.SourceSerif4, boldShift = 1)
    assertEquals(FontWeight.Bold, serif.body.fontWeight) // Source Serif 400 -> 700
    assertEquals(FontWeight.Normal, InkType().body.fontWeight)
  }

  @Test
  fun textIsExactlyItsLineHeightsTall() {
    val heights = mutableMapOf<String, Int>()
    setPalmaContent {
      val measurer = rememberTextMeasurer()
      val type = InkTheme.type
      val styles = mapOf("title" to type.title, "head" to type.head, "display" to type.display)
      for ((name, style) in styles + ("item" to type.item)) {
        heights[name] = measurer.measure("Afterlife of RSS", style).size.height
      }
    }
    rule.waitForIdle()
    // Literata's ascent and descent (1.485 em) exceed every Literata line height, yet each line is
    // its line height (rounded up to a pixel), not the font's height, as in CSS.
    assertEquals(53, heights["title"]) // 28 sp = 52.5 px
    assertEquals(45, heights["head"]) // 23.5 sp = 44.06 px
    assertEquals(68, heights["display"]) // 36 sp = 67.5 px
    assertEquals(42, heights["item"]) // 22 sp = 41.25 px
  }

  @Test
  fun pixelSnapRoundsMinimumHeightsUp() {
    setPalmaContent {
      Column {
        Box(Modifier.width(10.dp).pixelSnap(46.dp).testTag("snapped"))
        Box(Modifier.width(10.dp).pixelSnap(48.dp).testTag("exact"))
      }
    }
    // 46 dp is 86.25 px: rounded up to 87, where Modifier.heightIn would round to 86.
    assertEquals(87, sizeOf("snapped").height)
    assertEquals(90, sizeOf("exact").height)
  }

  @Test
  fun touchTargetGrowsTheClickableAreaToTheTarget() {
    setPalmaContent {
      Box(Modifier.touchTarget().clickable {}.testTag("target")) { Box(Modifier.size(20.dp)) }
    }
    assertEquals(IntSize(90, 90), sizeOf("target"))
  }

  @Test
  fun rulesAreWholePixels() {
    setPalmaContent {
      Column {
        Hairline(Modifier.testTag("hairline"))
        Rule(Modifier.testTag("rule"))
        Box(Modifier.height(40.dp)) { VerticalRule(Modifier.testTag("vertical")) }
      }
    }
    assertEquals(1, sizeOf("hairline").height)
    assertEquals(2, sizeOf("rule").height)
    assertEquals(IntSize(2, 75), sizeOf("vertical"))
  }

  private fun sizeOf(tag: String): IntSize = rule.onNodeWithTag(tag).fetchSemanticsNode().size

  @Test
  fun rowBoundariesSnapAPointUpToTheTopOfItsRow() {
    var boundaries: RowBoundaries? = null
    setPalmaContent {
      boundaries = LocalRowBoundaries.current
      Column {
        Box(Modifier.size(10.dp, 48.dp).rowBoundary()) // 0 until 90 px
        Box(Modifier.size(10.dp, 56.dp).rowBoundary()) // 90 until 195 px
      }
    }
    rule.waitForIdle()
    val rows = checkNotNull(boundaries)
    assertEquals(listOf(0 until 90, 90 until 195), rows.rowRanges)
    assertEquals(90, rows.snapUp(150))
    assertEquals(90, rows.snapUp(90))
    assertEquals(0, rows.snapUp(45))
    assertEquals(300, rows.snapUp(300))
    assertEquals(195, rows.snapUp(195))
  }
}
