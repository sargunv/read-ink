package dev.sargunv.ink

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Rect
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
import dev.sargunv.ink.internal.LocalEpdSession
import dev.sargunv.ink.internal.MotionRefreshController
import dev.sargunv.ink.internal.epd.FastMode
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
  fun scrollingAListEntersFastModeAndFlashesOnceSettled() {
    scrollingList()
    rule.mainClock.autoAdvance = false

    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeByFrame()
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)

    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
  }

  @Test
  fun aNewGestureBeforeSettlingPostponesTheFlash() {
    scrollingList()
    rule.mainClock.autoAdvance = false

    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis / 4)
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis / 2)
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)

    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
  }

  @Test
  fun scrollingUnderAnotherFastModeLeavesTheWaveformAloneButStillFlashes() {
    // For example the app's Boox E-ink setting keeps it in A2, which never clears the ghosting.
    test.epd.fastMode = FastMode.Persistent
    scrollingList()
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(listOf("applyGCOnce"), test.epd.calls)
  }

  @Test
  fun scrollingUnderBooxsOwnScrollHandlingLeavesTheRefreshToBoox() {
    // Boox's scroll handling leaves its transient fast mode and refreshes when the scroll ends.
    test.epd.fastMode = FastMode.Transient
    scrollingList()
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(emptyList<String>(), test.epd.calls)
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
        dev.sargunv.ink.Dialog(onDismissRequest = { showing = false }, transient = false) {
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
  fun fullRefreshEffectFlashesWhenItsKeyChangesButNotInitially() {
    var screen by mutableIntStateOf(0)
    setInkContent {
      FullRefreshEffect(screen)
      Text("Screen $screen")
    }
    rule.waitForIdle()
    assertEquals(emptyList<String>(), test.epd.calls)

    screen = 1
    rule.waitForIdle()
    assertEquals(listOf("applyGCOnce"), test.epd.calls)
  }

  @Test
  fun fullRefreshEffectSkipsChangesWhileDisabled() {
    var content by mutableStateOf("loading")
    setInkContent {
      FullRefreshEffect(content, enabled = content != "loading")
      Text(content)
    }
    rule.waitForIdle()

    content = "page"
    rule.waitForIdle()
    assertEquals(listOf("applyGCOnce"), test.epd.calls)

    content = "loading"
    rule.waitForIdle()
    assertEquals(listOf("applyGCOnce"), test.epd.calls)
  }

  @Test
  fun reportMotionEffectEntersFastModeAndSettlesOnceBoundsRest() {
    var bounds by mutableStateOf(Rect(0f, 0f, 100f, 100f))
    setInkContent {
      ReportMotionEffect { bounds }
      Text("Image")
    }
    rule.mainClock.autoAdvance = false
    rule.mainClock.advanceTimeByFrame()

    repeat(5) {
      rule.runOnIdle { bounds = bounds.translate(Offset(200f, 0f)) }
      rule.mainClock.advanceTimeByFrame()
    }
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)

    // Settles well before the watchdog would, which only catches motion with no reported end.
    rule.mainClock.advanceTimeBy(
      ReportMotionDefaults.IdleMillis + MotionRefreshController.DefaultSettleDelayMillis * 3 / 2,
    )
    assertTrue(
      ReportMotionDefaults.IdleMillis + MotionRefreshController.DefaultSettleDelayMillis * 3 / 2 <
        MotionRefreshController.DefaultWatchdogMillis,
    )
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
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
  fun pullingAListAtItsTopDoesNotEnterFastMode() {
    setInkContent {
      PullToRefreshBox(isRefreshing = false, onRefresh = {}) {
        LazyColumn(Modifier.fillMaxSize().testTag("list")) {
          items(200) { Text("Item $it", Modifier.height(48.dp)) }
        }
      }
    }
    rule.onNodeWithTag("list").performTouchInput { swipeDown() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis * 2)
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  /** A list that navigates to a detail screen, with a full refresh, when [screen] becomes 1. */
  private fun listThatNavigates(screen: () -> Int) {
    setInkContent {
      FullRefreshEffect(screen())
      if (screen() == 0) {
        LazyColumn(Modifier.fillMaxSize().testTag("list")) {
          items(2_000) { Text("Item $it", Modifier.height(48.dp)) }
        }
      } else {
        Text("Detail")
      }
    }
    rule.mainClock.autoAdvance = false
  }

  @Test
  fun aFullRefreshRightAfterAScrollEndsFastModeAndFlashesOnce() {
    var screen by mutableIntStateOf(0)
    listThatNavigates { screen }

    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeByFrame()
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)

    // Navigate mid-fling, before the scroll settles.
    screen = 1
    rule.mainClock.advanceTimeBy(100)
    val flashed = listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce")
    assertEquals(flashed, test.epd.calls)

    // No settle flash follows.
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis * 2)
    test.advanceBy(1_000)
    assertEquals(flashed, test.epd.calls)
  }

  @Test
  fun aFullRefreshRightAfterAScrollUnderAnotherFastModeFlashesOnce() {
    test.epd.fastMode = FastMode.Persistent
    var screen by mutableIntStateOf(0)
    listThatNavigates { screen }

    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeByFrame()
    screen = 1
    rule.mainClock.advanceTimeBy(100)
    assertEquals(listOf("applyGCOnce"), test.epd.calls)

    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis * 2)
    test.advanceBy(1_000)
    assertEquals(listOf("applyGCOnce"), test.epd.calls)
  }

  @Test
  fun aFlingSoonAfterASettleWaitsLongerForItsOwn() {
    scrollingList()
    rule.mainClock.autoAdvance = false
    val settled = listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce")

    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    var waited = 0L
    while (test.epd.calls != settled && waited < MotionRefreshController.DefaultWatchdogMillis) {
      rule.mainClock.advanceTimeByFrame()
      waited += 16
    }
    assertEquals(settled, test.epd.calls)
    test.advanceBy(1_000)

    // Another fling soon after the settle waits longer before its own settle. The first fling's
    // flash has happened already; only the flings after it can merge.
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3 / 2)
    assertEquals(settled + "applyTransientUpdate", test.epd.calls)
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(settled + settled, test.epd.calls)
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
  fun nestedThemesInstallTheWindowBehaviorOnce() {
    setInkContent {
      InkTheme(
        typography =
          InkTheme.typography.withFontFamily(androidx.compose.ui.text.font.FontFamily.Serif),
      ) {
        LazyColumn(Modifier.fillMaxSize().testTag("list")) {
          items(200) { Text("Item $it", Modifier.height(48.dp)) }
        }
      }
    }
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis * 3)
    assertTrue(test.epd.calls.count { it == "applyTransientUpdate" } == 1)
    assertTrue(test.epd.calls.count { it == "applyGCOnce" } == 1)
  }

  @Test
  fun aSmallScrollRepaintsWithoutFlashing() {
    scrollingList()
    rule.mainClock.autoAdvance = false

    rule.onNodeWithTag("list").performTouchInput {
      swipeUp(startY = bottom - 10f, endY = bottom - 60f, durationMillis = 1_000)
    }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis * 2)
    assertEquals(listOf("applyTransientUpdate", "clearTransientUpdate(true)"), test.epd.calls)
  }

  @Test
  fun aSmallScrollUnderAnotherFastModeDoesNothing() {
    test.epd.fastMode = FastMode.Persistent
    scrollingList()
    rule.mainClock.autoAdvance = false

    rule.onNodeWithTag("list").performTouchInput {
      swipeUp(startY = bottom - 10f, endY = bottom - 60f, durationMillis = 1_000)
    }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis * 2)
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun aListLeavingMidFlingStillSettles() {
    var showList by mutableStateOf(true)
    setInkContent {
      if (showList) {
        LazyColumn(Modifier.fillMaxSize().testTag("list")) {
          items(2_000) { Text("Item $it", Modifier.height(48.dp)) }
        }
      } else {
        Text("Detail")
      }
    }
    rule.mainClock.autoAdvance = false

    rule.onNodeWithTag("list").performTouchInput { swipeUp(durationMillis = 50) }
    rule.mainClock.advanceTimeByFrame()
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)
    showList = false
    rule.mainClock.advanceTimeByFrame()

    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis * 2)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
  }

  @Test
  fun reportedMotionUsesFastModeAndSettlesEvenWithoutAnEnd() {
    lateinit var display: InkDisplay
    setInkContent {
      display = LocalInkDisplay.current
      Text("Web content")
    }
    rule.mainClock.autoAdvance = false

    rule.runOnIdle { repeat(10) { display.reportMotion(-50f) } }
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)

    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultWatchdogMillis - 100)
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)
    rule.mainClock.advanceTimeBy(200)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
  }

  @Test
  fun reportedMotionEndSettlesAfterTheShortDelay() {
    lateinit var display: InkDisplay
    setInkContent {
      display = LocalInkDisplay.current
      Text("Web content")
    }
    rule.mainClock.autoAdvance = false

    rule.runOnIdle {
      repeat(10) { display.reportMotion(50f) }
      display.reportMotionEnded()
    }
    rule.mainClock.advanceTimeBy(MotionRefreshController.DefaultSettleDelayMillis + 100)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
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
