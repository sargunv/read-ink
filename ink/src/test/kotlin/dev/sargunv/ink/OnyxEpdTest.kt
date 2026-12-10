package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.FastMode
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
    epd().call(PanelOp.ApplyGcOnce, "applyGCOnce", "navigation") { true }
    assertEquals(listOf("applyGCOnce -> ok reason=navigation"), log)
  }

  @Test
  fun aCallThatReportsFailureOrThrowsLogsFailed() {
    val epd = epd()
    epd.call(PanelOp.ClearTransientUpdate, "clearTransientUpdate(true)", "settled") { false }
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "navigation") { error("firmware changed") }
    assertEquals(
      listOf(
        "clearTransientUpdate(true) -> FAILED reason=settled",
        "applyGCOnce -> FAILED reason=navigation",
      ),
      log,
    )
  }

  @Test
  fun aBlockedOperationIsSkippedAsBlocked() {
    var called = false
    val epd = epd(blocked = setOf(PanelOp.ApplyGcOnce))
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "navigation") {
      called = true
      true
    }
    assertFalse(called)
    assertTrue(epd.isEink)
    assertEquals(listOf("applyGCOnce -> SKIPPED (blocked) reason=navigation"), log)
  }

  @Test
  fun aPanelWithEveryOperationBlockedSaysSoAndIsNotEink() {
    val epd = epd(blocked = PanelOp.entries.toSet())
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "navigation") { true }
    assertFalse(epd.isEink)
    assertEquals(listOf("applyGCOnce -> SKIPPED (blocked) reason=navigation"), log)
  }

  @Test
  fun withoutAPanelEveryCallIsSkipped() {
    val epd = epd(isPanel = false)
    epd.call(PanelOp.ApplyGcOnce, "applyGCOnce", "navigation") { true }
    assertFalse(epd.isEink)
    assertEquals(FastMode.Off, epd.fastMode("motion"))
    assertEquals(
      listOf(
        "applyGCOnce -> SKIPPED (no Onyx panel) reason=navigation",
        "isInFastMode -> SKIPPED (no Onyx panel) reason=motion",
      ),
      log,
    )
  }
}
