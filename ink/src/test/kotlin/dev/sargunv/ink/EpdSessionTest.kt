package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.EpdSession
import org.junit.Assert.assertEquals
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
    assertEquals(emptyList<String>(), test.epd.calls)
    assertEquals(1, test.warnings.size)

    // The counter stays balanced afterwards.
    test.session.transientWindowShown("dialog")
    assertEquals(listOf("disableRegal"), test.epd.calls)
  }

  @Test
  fun aFullRefreshFlashesThenRedraws() {
    val test = TestSession()
    test.session.fullRefresh("refresh button") { test.epd.calls += "redraw" }
    assertEquals(listOf("applyGCOnce", "redraw"), test.epd.calls)
  }
}
