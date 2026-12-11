package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.OnyxEpd
import dev.sargunv.ink.internal.epd.PanelOp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class OnyxEpdTest {
  private val log = mutableListOf<String>()

  private fun epd(isPanel: Boolean = true, blocked: Set<PanelOp> = emptySet()) =
    OnyxEpd(isPanel = isPanel, blocked = blocked, log = { log += it })

  @Test
  fun aCallThatReportsSuccessLogsOk() {
    epd().call(PanelOp.ApplyGcOnce, "applyGCOnce", "refresh button") { true }
    assertEquals(listOf("applyGCOnce -> ok reason=refresh button"), log)
  }

  @Test
  fun aCallThatReportsFailureOrThrowsLogsFailed() {
    val epd = epd()
    epd.call(PanelOp.EnableRegal, "enableRegal", "dialog dismissed") { false }
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "refresh button") { error("firmware changed") }
    assertEquals(
      listOf(
        "enableRegal -> FAILED reason=dialog dismissed",
        "applyGCOnce -> FAILED reason=refresh button",
      ),
      log,
    )
  }

  @Test
  fun aBlockedOperationIsSkippedAsBlocked() {
    var called = false
    val epd = epd(blocked = setOf(PanelOp.ApplyGcOnce))
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "refresh button") {
      called = true
      true
    }
    assertFalse(called)
    assertTrue(epd.isEink)
    assertEquals(listOf("applyGCOnce -> SKIPPED (blocked) reason=refresh button"), log)
  }

  @Test
  fun aPanelWithEveryOperationBlockedSaysSoAndIsNotEink() {
    val epd = epd(blocked = PanelOp.entries.toSet())
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "refresh button") { true }
    assertFalse(epd.isEink)
    assertEquals(listOf("applyGCOnce -> SKIPPED (blocked) reason=refresh button"), log)
  }

  @Test
  fun withoutAPanelEveryCallIsSkipped() {
    val epd = epd(isPanel = false)
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "refresh button") { true }
    assertFalse(epd.isEink)
    epd.setRegal(false, "menu shown")
    assertEquals(
      listOf(
        "applyGCOnce -> SKIPPED (no Onyx panel) reason=refresh button",
        "disableRegal -> SKIPPED (no Onyx panel) reason=menu shown",
      ),
      log,
    )
  }

  @Test
  fun nightModeIsSkippedOnAPanelWithoutIt() {
    // Robolectric is no Boox, so the SDK reports no night mode. Support is asked once.
    val epd = epd()
    epd.setNightMode(true, "dark window resumed")
    epd.setNightMode(false, "dark window paused")
    assertEquals(
      listOf(
        "supportNightMode -> ok false reason=night mode",
        "enableNightMode -> SKIPPED (unsupported) reason=dark window resumed",
        "disableNightMode -> SKIPPED (unsupported) reason=dark window paused",
      ),
      log,
    )
  }

  @Test
  fun nightModeIsSkippedWithoutAPanel() {
    epd(isPanel = false).setNightMode(true, "dark window resumed")
    assertEquals(
      listOf("enableNightMode -> SKIPPED (no Onyx panel) reason=dark window resumed"),
      log,
    )
  }
}
