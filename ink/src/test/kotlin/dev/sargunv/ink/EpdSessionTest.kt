package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.EpdSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpdSessionTest {
  /** A fast mode holder that gives its hold back when asked. */
  private class Holder(val session: EpdSession) : EpdSession.FastModeHolder {
    var released = 0

    override fun releaseForFullRefresh() {
      released++
      session.exitFastMode(this, repaint = false, reason = "full refresh")
    }
  }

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
    test.session.exitFastMode(Holder(test.session), repaint = false, reason = "scroll")
    assertEquals(emptyList<String>(), test.epd.calls)
    assertEquals(2, test.warnings.size)

    // The counters stay balanced afterwards.
    test.session.transientWindowShown("dialog")
    assertEquals(listOf("disableRegal"), test.epd.calls)
  }

  @Test
  fun aFullRefreshSoonAfterAnotherIsDeferredNotDropped() {
    val test = TestSession()
    var redraws = 0
    test.session.fullRefresh("navigation") { redraws++ }
    assertEquals(listOf("applyGCOnce"), test.epd.calls)
    assertEquals(1, redraws)

    test.advanceBy(EpdSession.FullRefreshCoalesceMillis - 100)
    test.session.fullRefresh("content loaded") { redraws++ }
    test.session.fullRefresh("image loaded") { redraws++ }
    assertEquals(listOf("applyGCOnce"), test.epd.calls)

    // The deferred requests share one flash at the end of the window.
    test.advanceBy(100)
    assertEquals(listOf("applyGCOnce", "applyGCOnce"), test.epd.calls)
    assertEquals(3, redraws)

    test.advanceBy(EpdSession.FullRefreshCoalesceMillis)
    test.session.fullRefresh("page turn") {}
    assertEquals(listOf("applyGCOnce", "applyGCOnce", "applyGCOnce"), test.epd.calls)
  }

  @Test
  fun aFullRefreshEndsFastModeBeforeFlashing() {
    val test = TestSession()
    val main = Holder(test.session)
    val dialog = Holder(test.session)
    assertTrue(test.session.enterFastMode(main, "scroll"))
    assertTrue(test.session.enterFastMode(dialog, "scroll"))
    test.session.fullRefresh("navigation") {}
    assertEquals(1, main.released)
    assertEquals(1, dialog.released)
    assertEquals(
      listOf("applyTransientUpdate", "clearTransientUpdate(false)", "applyGCOnce"),
      test.epd.calls,
    )
  }

  @Test
  fun fastModeBacksOffWhenTheSystemIsAlreadyFast() {
    val test = TestSession(FakeEpd(systemFastMode = true))
    assertFalse(test.session.enterFastMode(Holder(test.session), "scroll"))
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun fastModeIsHeldUntilEveryHolderExits() {
    val test = TestSession()
    val main = Holder(test.session)
    val dialog = Holder(test.session)
    assertTrue(test.session.enterFastMode(main, "main window"))
    assertTrue(test.session.enterFastMode(dialog, "dialog"))
    test.session.exitFastMode(dialog, repaint = false, reason = "dialog")
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)
    test.session.exitFastMode(main, repaint = false, reason = "main window")
    assertEquals(listOf("applyTransientUpdate", "clearTransientUpdate(false)"), test.epd.calls)
  }
}
