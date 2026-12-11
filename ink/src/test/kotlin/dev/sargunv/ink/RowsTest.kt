package dev.sargunv.ink

import androidx.activity.ComponentActivity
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
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.formatCount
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
    assertNull(formatCount(0))
    assertNull(formatCount(-3))
    assertEquals("7", formatCount(7))
    assertEquals("999", formatCount(999))
    assertEquals("999+", formatCount(1000))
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
  fun longPressMenusHangFromTheBlockOfEachRowKind() {
    assertEquals(MenuAnchor.BelowRowAtBlockStart(12.dp, 0.dp), ContentsRowDefaults.menuAnchor())
    assertEquals(
      MenuAnchor.BelowRowAtBlockStart(44.dp, 0.dp),
      ContentsRowDefaults.menuAnchor(nested = true),
    )
    assertEquals(
      MenuAnchor.BelowRowAtBlockStart(44.dp, 8.dp),
      ContentsRowDefaults.menuAnchor(nested = true, last = true),
    )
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
    // A touch is not drawn while it may still become a swipe.
    rule.onNodeWithTag("row").performTouchInput { down(center) }
    rule.mainClock.advanceTimeBy(150)
    assertEquals(Color.White, pixels().second)

    // Released as a tap, it inverts, for at least the minimum hold.
    rule.onNodeWithTag("row").performTouchInput { up() }
    rule.mainClock.advanceTimeByFrame()
    val (pressedOutside, pressedInside, pressedHairline) = pixels()
    assertEquals(Color.White, pressedOutside)
    assertEquals(Color.Black, pressedInside)
    assertEquals(Color.Black, pressedHairline)

    rule.mainClock.advanceTimeBy(200)
    assertEquals(Color(0xFF888888), pixels().third)
  }

  @Test
  fun aPressShowsOnlyOnceItIsSurelyAPress() {
    rule.setInkContent {
      SettingsRow(
        "Reading view",
        onClick = {},
        Modifier.testTag("row"),
        end = SettingsRowEnd.Chevron,
      )
    }
    fun inside() = rule.pixelsOf("row").let { it[400, it.height / 2] }
    rule.mainClock.autoAdvance = false

    // A swipe that starts on the row never draws it pressed.
    rule.onNodeWithTag("row").performTouchInput {
      down(center)
      moveBy(androidx.compose.ui.geometry.Offset(0f, 2f))
    }
    rule.mainClock.advanceTimeBy(150)
    assertEquals(Color.White, inside())
    rule.onNodeWithTag("row").performTouchInput {
      moveBy(androidx.compose.ui.geometry.Offset(0f, 200f))
      up()
    }
    rule.mainClock.advanceTimeBy(300)
    assertEquals(Color.White, inside())

    // A finger held still past the long-press timeout is surely a press: it shows until it lifts.
    rule.onNodeWithTag("row").performTouchInput { down(center) }
    rule.mainClock.advanceTimeBy(700)
    assertEquals(Color.Black, inside())
    rule.onNodeWithTag("row").performTouchInput { up() }
    rule.mainClock.advanceTimeByFrame()
    rule.mainClock.advanceTimeByFrame()
    assertEquals(Color.White, inside())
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
