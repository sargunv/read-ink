package dev.sargunv.ink

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import dev.sargunv.ink.screenshot.Palma
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class SwitchTest {
  @get:Rule val rule: InkTestRule = createAndroidComposeRule<ComponentActivity>()

  @Test
  fun interactiveSwitchTogglesWithSwitchSemantics() {
    var checked by mutableStateOf(false)
    rule.setInkContent { Switch(checked, { checked = it }, Modifier.testTag("switch")) }
    rule
      .onNodeWithTag("switch")
      .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
      .assertIsOff()
      .performClick()
    rule.onNodeWithTag("switch").assertIsOn()
    assertEquals(true, checked)
  }

  @Test
  fun displayOnlySwitchHasNoActionOrTarget() {
    rule.setInkContent {
      Switch(checked = true, onCheckedChange = null, Modifier.testTag("switch"))
    }
    rule.onNodeWithTag("switch").assert(SemanticsMatcher.keyNotDefined(SemanticsActions.OnClick))
    val size = rule.onNodeWithTag("switch").fetchSemanticsNode().size
    // 46x26 dp at 1.875 px per dp: the pill alone, with no 48 dp target around it.
    assertEquals(86, size.width)
    assertEquals(49, size.height)
  }

  @Test
  fun knobMovesToTheEndAndInvertsWhenOn() {
    var checked by mutableStateOf(false)
    rule.setInkContent { Switch(checked, onCheckedChange = null, Modifier.testTag("switch")) }
    fun pixels(): Pair<Color, Color> {
      val map = rule.pixelsOf("switch")
      val cap = map.height / 2
      return map[cap, cap] to map[map.width - 1 - cap, cap]
    }
    val (offStart, offEnd) = pixels()
    assertEquals("off: ink knob at the start", Color.Black, offStart)
    assertEquals("off: paper track at the end", Color.White, offEnd)
    checked = true
    val (onStart, onEnd) = pixels()
    assertEquals("on: ink track at the start", Color.Black, onStart)
    assertEquals("on: paper knob at the end", Color.White, onEnd)
  }

  @Test
  fun settingsRowCarriesItsSwitchStateAsOneTarget() {
    var checked by mutableStateOf(true)
    rule.setInkContent {
      SettingsRow(
        "Hyphenation",
        onClick = { checked = !checked },
        modifier = Modifier.testTag("row"),
        end = SettingsRowEnd.Switch(checked),
      )
    }
    rule
      .onNodeWithTag("row")
      .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
      .assertIsOn()
    // The switch inside is drawn only, so the row is the one clickable node.
    assertEquals(1, rule.onAllNodesWithClickAction().size)
    rule.onNodeWithTag("row").performClick()
    rule.onNodeWithTag("row").assertIsOff()
  }

  @Test
  fun disabledRowShowsItsReasonAndIgnoresTaps() {
    var clicks = 0
    rule.setInkContent {
      SettingsRow(
        "Match Boox dark mode",
        onClick = { clicks++ },
        modifier = Modifier.testTag("row"),
        description = "Follows the device",
        end = SettingsRowEnd.Switch(false),
        enabled = false,
        disabledReason = "Unavailable while Boox dark mode is off",
      )
    }
    rule.onNodeWithTag("row").assertIsNotEnabled().performClick()
    rule.onNodeWithText("Unavailable while Boox dark mode is off").assertExists()
    rule.onNodeWithText("Follows the device").assertDoesNotExist()
    assertEquals(0, clicks)
  }

  @Test
  fun radioAndCheckRowsAreSelectable() {
    rule.setInkContent {
      Column {
        SettingsRow(
          "Every hour",
          onClick = {},
          modifier = Modifier.testTag("radio"),
          end = SettingsRowEnd.Radio(true),
        )
        SettingsRow(
          "Literata",
          onClick = {},
          modifier = Modifier.testTag("check"),
          end = SettingsRowEnd.Check(true),
        )
      }
    }
    rule.onNodeWithTag("radio").assertIsSelected()
    rule.onNodeWithTag("check").assertIsSelected()
  }

  @Test
  fun interactiveRadioSelects() {
    var selected by mutableStateOf(false)
    rule.setInkContent { Radio(selected, onClick = { selected = true }, Modifier.testTag("radio")) }
    rule.onNodeWithTag("radio").performClick()
    rule.onNodeWithTag("radio").assertIsSelected()
  }

  private fun androidx.compose.ui.test.junit4.ComposeContentTestRule.onAllNodesWithClickAction() =
    onAllNodes(hasClickAction()).fetchSemanticsNodes()
}
