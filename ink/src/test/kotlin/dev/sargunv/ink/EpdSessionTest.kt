package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.EpdSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpdSessionTest {
  @Test
  fun regalIsOffWhileAnyTransientWindowIsShowing() {
    val test = TestSession()
    test.session.transientWindowShown("dialog")
    test.session.transientWindowShown("menu")
    test.session.transientWindowDismissed("menu")
    test.advanceBy(EpdSession.RegalRestoreDelayMillis)
    assertEquals(listOf("disableRegal"), test.epd.calls)

    test.session.transientWindowDismissed("dialog")
    test.advanceBy(EpdSession.RegalRestoreDelayMillis - 1)
    assertEquals(listOf("disableRegal"), test.epd.calls)
    test.advanceBy(1)
    assertEquals(listOf("disableRegal", "enableRegal"), test.epd.calls)
  }

  @Test
  fun unbalancedCallsAreIgnoredInsteadOfThrowing() {
    val test = TestSession()
    test.session.transientWindowDismissed("dialog")
    test.advanceBy(EpdSession.RegalRestoreDelayMillis)
    test.session.exitFastMode(repaint = false, reason = "scroll")
    assertEquals(emptyList<String>(), test.epd.calls)
    assertEquals(2, test.warnings.size)

    // The counters stay balanced afterwards.
    test.session.transientWindowShown("dialog")
    assertEquals(listOf("disableRegal"), test.epd.calls)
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
