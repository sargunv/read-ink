package dev.sargunv.ink

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScrollCleanupTest {
  @get:Rule val rule = createComposeRule()

  private class FakePanel(var speed: Boolean) : RefreshPanel {
    var refreshes = 0
    var idleWaits = 0

    override suspend fun isSpeedMode() = speed

    override suspend fun awaitUpdateFinished() {
      idleWaits++
    }

    override fun requestFullRefresh() {
      refreshes++
    }
  }

  private fun setScrollable(
    panel: FakePanel,
    cleanup: () -> LongScrollCleanup = { LongScrollCleanup.InSpeedMode },
  ) {
    rule.setContent {
      CompositionLocalProvider(LocalRefreshPanel provides panel) {
        InkTheme {
          val state = rememberScrollState()
          Box(Modifier.size(200.dp)) {
            Column(
              Modifier.fillMaxSize()
                .testTag("list")
                .cleanUpAfterLongScroll(state, cleanup = cleanup())
                .verticalScroll(state),
            ) {
              Box(Modifier.height(5000.dp))
            }
          }
        }
      }
    }
  }

  private fun swipe(times: Int) {
    repeat(times) {
      rule.onNodeWithTag("list").performTouchInput {
        swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.1f), durationMillis = 400)
      }
      rule.waitForIdle()
    }
  }

  @Test
  fun longScrollInSpeedModeRefreshesOnceAfterItStops() {
    val panel = FakePanel(speed = true)
    setScrollable(panel)
    swipe(3)
    assertEquals(1, panel.refreshes)
    assertTrue(panel.idleWaits >= 1)
  }

  @Test
  fun shortScrollDoesNothing() {
    val panel = FakePanel(speed = true)
    setScrollable(panel)
    rule.onNodeWithTag("list").performTouchInput {
      // Slowly, so it does not fling.
      swipe(center, center - Offset(0f, 80f), durationMillis = 2000)
    }
    rule.waitForIdle()
    assertEquals(0, panel.refreshes)
  }

  @Test
  fun otherModesNeverRefresh() {
    val panel = FakePanel(speed = false)
    setScrollable(panel)
    swipe(3)
    assertEquals(0, panel.refreshes)
  }

  @Test
  fun alwaysRefreshesInOtherModes() {
    val panel = FakePanel(speed = false)
    setScrollable(panel, cleanup = { LongScrollCleanup.Always })
    swipe(3)
    assertEquals(1, panel.refreshes)
  }

  @Test
  fun disabledNeverRefreshes() {
    val panel = FakePanel(speed = true)
    setScrollable(panel, cleanup = { LongScrollCleanup.Off })
    swipe(3)
    assertEquals(0, panel.refreshes)
    assertEquals(0, panel.idleWaits)
  }

  @Test
  fun trackerNeedsMoreThanOneViewport() {
    val tracker = LongScrollTracker()
    tracker.viewport = IntSize(100, 400)
    tracker.add(Offset(0f, -250f))
    assertFalse(tracker.isLong)
    tracker.add(Offset(0f, 150f))
    assertFalse(tracker.isLong) // exactly one viewport
    tracker.add(Offset(0f, -1f))
    assertTrue(tracker.isLong)
    tracker.reset()
    assertFalse(tracker.isLong)
    tracker.add(Offset(101f, 0f))
    assertTrue(tracker.isLong)
  }

  @Test
  fun screenCounterRefreshesEveryNScreens() {
    val counter = ScreenCounter()
    // The first screen is not counted.
    assertFalse(counter.onScreen("a", 2))
    assertFalse(counter.onScreen("b", 2))
    assertTrue(counter.onScreen("c", 2))
    // The same screen again is not a new screen.
    assertFalse(counter.onScreen("c", 2))
    assertFalse(counter.onScreen("d", 2))
    assertTrue(counter.onScreen("e", 2))
  }

  @Test
  fun screenCounterIsOffAtZero() {
    val counter = ScreenCounter()
    for (key in 0..10) assertFalse(counter.onScreen(key, 0))
  }

  @Test
  fun fullRefreshEveryCountsScreenKeys() {
    val panel = FakePanel(speed = false)
    var screen by mutableIntStateOf(0)
    var every by mutableStateOf(3)
    rule.setContent {
      CompositionLocalProvider(LocalRefreshPanel provides panel) {
        InkTheme { FullRefreshEveryEffect(screens = every, screenKey = screen) }
      }
    }
    repeat(7) {
      screen++
      rule.waitForIdle()
    }
    assertEquals(2, panel.refreshes)
    // Turning it off stops it, and changing the setting is not a screen.
    every = 0
    rule.waitForIdle()
    repeat(5) {
      screen++
      rule.waitForIdle()
    }
    assertEquals(2, panel.refreshes)
  }
}
