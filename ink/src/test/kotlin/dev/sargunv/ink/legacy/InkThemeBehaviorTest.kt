package dev.sargunv.ink.legacy

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import dev.sargunv.ink.InkDisplay
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.TestSession
import dev.sargunv.ink.internal.LocalEpdSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class InkThemeBehaviorTest {
  @get:Rule val rule = createComposeRule()

  private val test = TestSession()

  private fun setInkContent(content: @androidx.compose.runtime.Composable () -> Unit) {
    rule.setContent {
      CompositionLocalProvider(LocalEpdSession provides test.session) {
        InkTheme(content = content)
      }
    }
  }

  private fun scrollingList() {
    setInkContent {
      LazyColumn(Modifier.fillMaxSize().testTag("list"), state = rememberLazyListState()) {
        items(200) { Text("Item $it", Modifier.height(48.dp)) }
      }
    }
  }

  @Test
  fun scrollingLeavesThePanelToTheSystem() {
    // Boox's framework handles every touch scroll itself (or the app's E-ink mode keeps it fast);
    // Onyx's own apps make no panel calls around scrolling, and neither does ink.
    scrollingList()
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.onNodeWithTag("list").performTouchInput { swipeUp(durationMillis = 50) }
    rule.mainClock.advanceTimeBy(10_000)
    test.advanceBy(10_000)
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun changingScreensDoesNotFlash() {
    var screen by mutableIntStateOf(0)
    setInkContent { if (screen == 0) Text("List") else Text("Detail") }
    rule.waitForIdle()
    screen = 1
    rule.waitForIdle()
    test.advanceBy(10_000)
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun aMenuOnlyTogglesRegalAndNeverFlashes() {
    var expanded by mutableStateOf(true)
    setInkContent {
      Box {
        Text("Anchor")
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
          DropdownMenuItem(text = { Text("Mark as read") }, onClick = { expanded = false })
        }
      }
    }
    rule.onNodeWithText("Mark as read").performClick()
    rule.waitForIdle()
    test.advanceBy(1_000)
    assertEquals(listOf("disableRegal", "enableRegal"), test.epd.calls)
  }

  @Test
  fun anExplicitFullRefreshWaitsForThePanelThenFlashesOnce() {
    lateinit var display: InkDisplay
    setInkContent {
      display = LocalInkDisplay.current
      Text("Page")
    }
    rule.runOnIdle {
      display.requestFullRefresh()
      display.requestFullRefresh()
    }
    rule.waitUntil { "applyGCOnce" in test.epd.calls }
    rule.waitForIdle()
    // Requests made while one waits share it; the flash comes after the panel is idle.
    assertEquals(listOf("waitForUpdateFinished", "applyGCOnce"), test.epd.calls)
  }

  @Test
  fun dialogsTurnRegalOffWhileShowing() {
    var showing by mutableStateOf(true)
    setInkContent {
      if (showing) {
        AlertDialog(
          onDismissRequest = { showing = false },
          confirmButton = { TextButton(onClick = { showing = false }) { Text("OK") } },
          text = { Text("Hello") },
        )
      }
    }
    rule.waitForIdle()
    assertEquals(listOf("disableRegal"), test.epd.calls)

    showing = false
    rule.waitForIdle()
    test.advanceBy(1_000)
    assertEquals(listOf("disableRegal", "enableRegal"), test.epd.calls)
  }

  @Test
  fun aNonTransientDialogLeavesRegalOn() {
    var showing by mutableStateOf(true)
    setInkContent {
      if (showing) {
        dev.sargunv.ink.legacy.Dialog(onDismissRequest = { showing = false }, transient = false) {
          Text("Image")
        }
      }
    }
    rule.onNodeWithText("Image").assertExists()
    showing = false
    rule.waitForIdle()
    test.advanceBy(1_000)
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun aTallAlertDialogKeepsItsButtonsInTheWindow() {
    setInkContent {
      AlertDialog(
        onDismissRequest = {},
        confirmButton = { TextButton(onClick = {}) { Text("Add") } },
        title = { Text("Account") },
        text = {
          Column(Modifier.verticalScroll(rememberScrollState())) {
            repeat(100) { Text("Field $it") }
          }
        },
      )
    }
    rule.onNodeWithText("Account").assertIsDisplayed()
    rule.onNodeWithText("Add").assertIsDisplayed()
  }

  @Test
  fun tappingOutsideAnAlertDialogDismissesIt() {
    var showing by mutableStateOf(true)
    setInkContent {
      if (showing) {
        AlertDialog(
          onDismissRequest = { showing = false },
          confirmButton = { TextButton(onClick = {}) { Text("OK") } },
          text = { Text("Hello") },
        )
      }
    }
    // A tap on the card itself does not dismiss.
    rule.onNodeWithText("Hello").performClick()
    assertTrue(showing)
    // A tap in the corner of the window, outside the card, does.
    rule.onNodeWithContentDescription("Close dialog").performTouchInput { click(Offset(2f, 2f)) }
    rule.waitForIdle()
    assertFalse(showing)
  }

  @Test
  fun pullToRefreshTriggersOnlyAfterAPullPastTheThreshold() {
    var refreshes = 0
    setInkContent {
      PullToRefreshBox(isRefreshing = false, onRefresh = { refreshes++ }) {
        LazyColumn(Modifier.fillMaxSize().testTag("list")) {
          items(200) { Text("Item $it", Modifier.height(48.dp)) }
        }
      }
    }
    rule.onNodeWithTag("list").performTouchInput {
      swipeDown(startY = top + 10f, endY = top + 30f)
    }
    rule.waitForIdle()
    assertEquals(0, refreshes)

    rule.onNodeWithTag("list").performTouchInput { swipeDown() }
    rule.waitForIdle()
    assertEquals(1, refreshes)
  }

  @Test
  fun displayOnlyTogglesExposeTheirStateThroughTheirRow() {
    setInkContent {
      Column {
        Row(Modifier.testTag("switchRow").clickable {}) {
          Text("Sync on start")
          Switch(checked = true, onCheckedChange = null)
        }
        Row(Modifier.testTag("radioRow").clickable {}) {
          Text("Dark")
          RadioButton(selected = true, onClick = null)
        }
      }
    }
    rule.onNodeWithTag("switchRow").assertIsOn()
    rule.onNodeWithTag("radioRow").assertIsSelected()
  }

  @Test
  fun tapsInsideABottomSheetDoNotDismissIt() {
    var dismissals = 0
    setInkContent {
      ModalBottomSheet(onDismissRequest = { dismissals++ }) {
        Text("Sheet body", Modifier.height(48.dp).testTag("body"))
      }
    }
    rule.onNodeWithTag("body").performClick()
    rule.waitForIdle()
    assertEquals(0, dismissals)

    rule.onNodeWithContentDescription("Close sheet").performTouchInput {
      click(Offset(centerX, top + 10f))
    }
    rule.waitForIdle()
    assertEquals(1, dismissals)
  }

  @Test
  fun aPlainDialogWrappedInInkThemeGetsItsOwnDisplay() {
    lateinit var outer: InkDisplay
    lateinit var inner: InkDisplay
    setInkContent {
      outer = LocalInkDisplay.current
      Dialog(onDismissRequest = {}) {
        InkTheme {
          inner = LocalInkDisplay.current
          Text("Plain dialog")
        }
      }
    }
    rule.waitForIdle()
    assertNotSame(outer, inner)
  }
}
