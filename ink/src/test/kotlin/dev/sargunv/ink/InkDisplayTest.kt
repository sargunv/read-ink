package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.OnyxEpd
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class InkDisplayTest {
  private fun display(epd: FakeEpd) =
    WindowInkDisplay(TestSession(epd).session, view = null, CoroutineScope(Dispatchers.Unconfined))

  @Test
  fun fastModeIndicesMapToRefreshModes() {
    assertEquals(InkRefreshMode.Standard, refreshModeOf(0))
    assertEquals(InkRefreshMode.SystemSpeed, refreshModeOf(1))
    assertEquals(InkRefreshMode.Speed, refreshModeOf(2))
    assertEquals(InkRefreshMode.Unknown, refreshModeOf(3))
    assertEquals(InkRefreshMode.Unknown, refreshModeOf(null))
  }

  @Test
  fun aTransientUpdateIsWaitedOutBeforeTheModeIsRead() {
    val epd = FakeEpd().apply { fastModes = listOf(3, 2) }
    assertEquals(InkRefreshMode.Speed, runBlocking { display(epd).refreshMode() })
    assertEquals(listOf("getFastModeIndex", "waitForUpdateFinished", "getFastModeIndex"), epd.calls)
  }

  @Test
  fun aTransientIndexIsReadAgainUntilItEnds() {
    val epd = FakeEpd().apply { fastModes = listOf(3, 3, 2) }
    assertEquals(InkRefreshMode.Speed, runBlocking { display(epd).refreshMode() })
    assertEquals(3, epd.calls.count { it == "getFastModeIndex" })
  }

  @Test
  fun aTransientIndexThatOutlastsTheWaitGivesTheLastSettledMode() {
    val epd = FakeEpd().apply { fastModes = listOf(2, 3) }
    val display = display(epd)
    assertEquals(InkRefreshMode.Speed, runBlocking { display.refreshMode() })
    assertEquals(InkRefreshMode.Speed, runBlocking { display.refreshMode() })
    assertEquals(
      InkRefreshMode.Unknown,
      runBlocking { display(FakeEpd().apply { fastModes = listOf(3) }).refreshMode() },
    )
  }

  @Test
  fun aBusyPanelDoesNotStretchTheWaitPastAboutASecond() {
    val epd =
      FakeEpd().apply {
        fastModes = listOf(3)
        waitMillis = 400
      }
    val start = System.nanoTime()
    assertEquals(InkRefreshMode.Unknown, runBlocking { display(epd).refreshMode() })
    val elapsedMillis = (System.nanoTime() - start) / 1_000_000
    assertTrue("waited $elapsedMillis ms", elapsedMillis < 2_000)
    assertEquals(1, epd.calls.count { it == "waitForUpdateFinished" })
  }

  @Test
  fun theModeIsReadAgainEachTime() {
    val epd = FakeEpd().apply { fastModes = listOf(2, 0) }
    val display = display(epd)
    assertEquals(InkRefreshMode.Speed, runBlocking { display.refreshMode() })
    assertEquals(InkRefreshMode.Standard, runBlocking { display.refreshMode() })
  }

  @Test
  fun withoutAWindowRefreshSettingsDoNotOpen() {
    assertFalse(display(FakeEpd()).openRefreshSettings())
  }

  @Test
  fun aReadLogsItsResult() {
    val log = mutableListOf<String>()
    val epd = OnyxEpd(isPanel = true, log = { log += it })
    assertEquals(
      2,
      epd.read(dev.sargunv.ink.internal.epd.PanelOp.GetFastModeIndex, "getFastModeIndex", "test") {
        2
      },
    )
    val offBoox = OnyxEpd(isPanel = false, log = { log += it })
    assertEquals(null, offBoox.fastModeIndex("test"))
    assertEquals(
      listOf(
        "getFastModeIndex -> ok 2 reason=test",
        "getFastModeIndex -> SKIPPED (no Onyx panel) reason=test",
      ),
      log,
    )
  }
}
