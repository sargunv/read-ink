package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.EpdSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpdSessionTest {
  @Test
  fun regalIsHeldWhileAnyTransientWindowIsShowing() {
    val test = TestSession()
    test.session.acquireRegal("dialog")
    test.session.acquireRegal("menu")
    test.session.releaseRegal("menu")
    test.advanceBy(EpdSession.RegalReleaseDelayMillis)
    assertEquals(listOf("enableRegal"), test.epd.calls)

    test.session.releaseRegal("dialog")
    test.advanceBy(EpdSession.RegalReleaseDelayMillis - 1)
    assertEquals(listOf("enableRegal"), test.epd.calls)
    test.advanceBy(1)
    assertEquals(listOf("enableRegal", "disableRegal"), test.epd.calls)
  }

  @Test
  fun fullRefreshesCloseTogetherAreMerged() {
    val test = TestSession()
    assertTrue(test.session.fullRefresh("navigation"))
    test.advanceBy(EpdSession.FullRefreshCoalesceMillis - 1)
    assertFalse(test.session.fullRefresh("scroll settled"))
    test.advanceBy(1)
    assertTrue(test.session.fullRefresh("page turn"))
    assertEquals(listOf("applyGCOnce", "applyGCOnce"), test.epd.calls)
  }

  @Test
  fun fastModeBacksOffWhenTheSystemIsAlreadyFast() {
    val test = TestSession(FakeEpd(systemFastMode = true))
    assertFalse(test.session.enterFastMode("scroll"))
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun fastModeIsReferenceCounted() {
    val test = TestSession()
    assertTrue(test.session.enterFastMode("main window"))
    assertTrue(test.session.enterFastMode("dialog"))
    test.session.exitFastMode(repaint = false, reason = "dialog")
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)
    test.session.exitFastMode(repaint = false, reason = "main window")
    assertEquals(listOf("applyTransientUpdate", "clearTransientUpdate(false)"), test.epd.calls)
  }
}
