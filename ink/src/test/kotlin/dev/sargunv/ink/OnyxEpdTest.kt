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
}
