package dev.sargunv.ink

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.IntRect
import dev.sargunv.ink.screenshot.Palma
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class RowsTest {
  @get:Rule val rule: InkTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun countsHideZeroAndCapAt999() {
    assertNull(ContentsRowDefaults.formatCount(0))
    assertNull(ContentsRowDefaults.formatCount(-3))
    assertEquals("7", ContentsRowDefaults.formatCount(7))
    assertEquals("999", ContentsRowDefaults.formatCount(999))
    assertEquals("999+", ContentsRowDefaults.formatCount(1000))
  }

  @Test
  fun groupChevronFoldsWithoutOpeningTheGroup() {
    var expanded by mutableStateOf(true)
    var opened = 0
    rule.setInkContent {
      ContentsGroup("Technology", expanded, { expanded = it }, onClick = { opened++ }, count = 61)
    }
    rule.onNodeWithContentDescription("Collapse").performClick()
    assertEquals(false, expanded)
    assertEquals(0, opened)
    rule.onNodeWithContentDescription("Expand").assertExists()
    rule.onNodeWithText("Technology").performClick()
    assertEquals(1, opened)
  }

  @Test
  fun blockBoundsStartAtTheNameIndentLessTheOverhang() {
    var block: IntRect? = null
    rule.setInkContent {
      Column {
        ContentsRow("All unread", onClick = {}, count = 142)
        ContentsRow(
          "The Verge",
          onClick = {},
          nested = true,
          last = true,
          onBlockPlaced = { block = it },
        )
      }
    }
    rule.waitForIdle()
    val rect = checkNotNull(block)
    // 44 dp and 12 dp at 1.875 px per dp, rounded as the block is drawn.
    assertEquals(83, rect.left)
    assertEquals(Palma.WIDTH_PX - 23, rect.right)
    // Under a 56 dp row (105 px); 52 dp (98 px) less the 8 dp (15 px) kept below the text.
    assertEquals(105, rect.top)
    assertEquals(105 + 98 - 15, rect.bottom)
  }

  @Test
  fun pressInvertsWithinTheRuleExtentAndHidesTheHairline() {
    rule.setInkContent {
      SettingsRow(
        "Reading view",
        onClick = {},
        Modifier.testTag("row"),
        end = SettingsRowEnd.Chevron,
      )
    }
    fun pixels(): Triple<Color, Color, Color> {
      val map = rule.pixelsOf("row")
      // Outside the extent, inside it, and on the hairline under the text column.
      return Triple(map[5, map.height / 2], map[400, map.height / 2], map[400, map.height - 1])
    }
    val (restOutside, restInside, restHairline) = pixels()
    assertEquals(Color.White, restOutside)
    assertEquals(Color.White, restInside)
    assertEquals(Color(0xFF888888), restHairline)

    rule.mainClock.autoAdvance = false
    rule.onNodeWithTag("row").performTouchInput { down(center) }
    rule.mainClock.advanceTimeByFrame()
    val (pressedOutside, pressedInside, pressedHairline) = pixels()
    assertEquals(Color.White, pressedOutside)
    assertEquals(Color.Black, pressedInside)
    assertEquals(Color.Black, pressedHairline)

    rule.onNodeWithTag("row").performTouchInput { up() }
    rule.mainClock.advanceTimeBy(200)
    assertEquals(Color(0xFF888888), pixels().third)
  }

  @Test
  fun lastItemKeepsPaperBetweenItsBlockAndTheGroupHairline() {
    rule.setInkContent {
      ContentsRow(
        "404 Media",
        onClick = {},
        Modifier.testTag("row"),
        nested = true,
        last = true,
        inverted = true,
      )
    }
    val map = rule.pixelsOf("row")
    assertEquals(Color.Black, map[400, map.height / 3])
    // The 8 dp below the block stays paper, and the hairline is hidden while inverted.
    assertEquals(Color.White, map[400, map.height - 5])
    assertEquals(Color.White, map[400, map.height - 1])
  }
}
