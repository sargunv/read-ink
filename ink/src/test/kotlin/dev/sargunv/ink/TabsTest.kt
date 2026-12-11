package dev.sargunv.ink

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w440dp-h880dp-300dpi")
class TabsTest {
  @get:Rule val rule = createComposeRule()

  private val palma = Density(1.875f, fontScale = 1f)

  private fun setPalmaContent(content: @Composable () -> Unit) {
    rule.setContent {
      CompositionLocalProvider(LocalDensity provides palma) { InkTheme(content = content) }
    }
  }

  private fun DpRect.px(): List<Int> =
    listOf(left, top, right, bottom).map { Math.round(it.value * palma.density) }

  @Composable
  private fun ThreeTabs(chosen: Int, onChoose: (Int) -> Unit) {
    Tabs(Modifier.testTag("tabs")) {
      listOf("Unread", "Starred", "All").forEachIndexed { index, word ->
        Tab(
          selected = chosen == index,
          onClick = { onChoose(index) },
          label = word,
          modifier = Modifier.testTag(word),
        )
      }
    }
  }

  @Test
  fun tabsAreFortyEightDpTallInWholePixels() {
    setPalmaContent { ThreeTabs(chosen = 0, onChoose = {}) }
    val bounds = rule.onNodeWithTag("tabs").getBoundsInRoot().px()
    // 48 dp is exactly 90 px on the Palma, rule included.
    assertEquals(90, bounds[3] - bounds[1])
  }

  @Test
  fun tappingATabChoosesIt() {
    setPalmaContent {
      var chosen by remember { mutableIntStateOf(0) }
      ThreeTabs(chosen = chosen, onChoose = { chosen = it })
    }
    rule.onNodeWithTag("Unread").assertIsSelected()
    rule.onNodeWithTag("Starred").assertIsNotSelected()
    rule.onNodeWithTag("Starred").performClick()
    rule.onNodeWithTag("Starred").assertIsSelected()
    rule.onNodeWithTag("Unread").assertIsNotSelected()
  }

  @Test
  fun choosingATabMovesNoLabel() {
    var chosen by mutableIntStateOf(0)
    setPalmaContent { ThreeTabs(chosen = chosen, onChoose = { chosen = it }) }
    val words = listOf("Unread", "Starred", "All")
    fun positions() = words.map { rule.onNodeWithTag(it).getBoundsInRoot().px() }
    val before = positions()
    chosen = 2
    rule.waitForIdle()
    assertEquals(before, positions())
  }

  @Test
  fun firstLabelStartsOnTheGutter() {
    setPalmaContent { ThreeTabs(chosen = 0, onChoose = {}) }
    val text = rule.onNodeWithText("Unread", useUnmergedTree = true).getBoundsInRoot().px()
    assertEquals(45, text[0]) // 24 dp
  }

  @Test
  fun topBarAboveTabsInAPageDrawsNoRule() {
    val rules = mutableMapOf<String, Boolean>()
    setPalmaContent {
      Column {
        Page(
          topBar = { rules["withTabs"] = TopBarDefaults.rule },
          tabs = { ThreeTabs(chosen = 0, onChoose = {}) },
          contentWindowInsets = WindowInsets(0),
        ) {}
      }
    }
    rule.waitForIdle()
    assertFalse(rules.getValue("withTabs"))
  }

  @Test
  fun topBarOutsideTabsDrawsItsRule() {
    var ruled = false
    setPalmaContent {
      Page(topBar = { ruled = TopBarDefaults.rule }, contentWindowInsets = WindowInsets(0)) {}
    }
    rule.waitForIdle()
    assertTrue(ruled)
  }

  @Test
  fun topBarIsFiftySixDpTallWithOrWithoutItsRule() {
    setPalmaContent {
      Column {
        TopBar(
          title = "Ruled",
          modifier = Modifier.testTag("ruled"),
          windowInsets = WindowInsets(0),
        )
        TopBar(
          title = "Flush",
          modifier = Modifier.testTag("flush"),
          rule = false,
          windowInsets = WindowInsets(0),
        )
      }
    }
    for (tag in listOf("ruled", "flush")) {
      val bounds = rule.onNodeWithTag(tag).getBoundsInRoot().px()
      // 56 dp is 105 px on the Palma.
      assertEquals(tag, 105, bounds[3] - bounds[1])
    }
  }
}
