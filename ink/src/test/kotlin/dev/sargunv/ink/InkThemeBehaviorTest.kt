package dev.sargunv.ink

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.LocalEpdSession
import dev.sargunv.ink.internal.ScrollRefreshController
import org.junit.Assert.assertEquals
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

    rule.mainClock.advanceTimeBy(ScrollRefreshController.DefaultSettleDelayMillis * 3)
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
    rule.mainClock.advanceTimeBy(ScrollRefreshController.DefaultSettleDelayMillis / 4)
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(ScrollRefreshController.DefaultSettleDelayMillis / 2)
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)

    rule.mainClock.advanceTimeBy(ScrollRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
  }

  @Test
  fun scrollingBacksOffWhenTheSystemIsAlreadyFast() {
    test.epd.systemFastMode = true
    scrollingList()
    rule.onNodeWithTag("list").performTouchInput { swipeUp() }
    rule.mainClock.advanceTimeBy(ScrollRefreshController.DefaultSettleDelayMillis * 3)
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun dialogsHoldRegalWhileShowing() {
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
    assertEquals(listOf("enableRegal"), test.epd.calls)

    showing = false
    rule.waitForIdle()
    test.advanceBy(1_000)
    assertEquals(listOf("enableRegal", "disableRegal"), test.epd.calls)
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
    rule.mainClock.advanceTimeBy(ScrollRefreshController.DefaultSettleDelayMillis * 3)
    assertTrue(test.epd.calls.count { it == "applyTransientUpdate" } == 1)
    assertTrue(test.epd.calls.count { it == "applyGCOnce" } == 1)
  }
}
