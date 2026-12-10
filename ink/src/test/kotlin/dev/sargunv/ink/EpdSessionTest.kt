package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.EpdSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EpdSessionTest {
  /** A moving content holder that ends its motion when asked. */
  private class Holder(val session: EpdSession) : EpdSession.MotionHolder {
    var released = 0

    override fun releaseForFullRefresh() {
      released++
      session.endMotion(this, repaint = false, reason = "full refresh")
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
    test.session.endMotion(Holder(test.session), repaint = false, reason = "scroll")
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
    assertTrue(test.session.beginMotion(main, "scroll"))
    assertTrue(test.session.beginMotion(dialog, "scroll"))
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
    assertFalse(test.session.beginMotion(Holder(test.session), "scroll"))
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun aFullRefreshEndsMotionEvenWithoutAFastModeHold() {
    val test = TestSession(FakeEpd(systemFastMode = true))
    val main = Holder(test.session)
    assertFalse(test.session.beginMotion(main, "scroll"))
    test.session.fullRefresh("navigation") {}
    assertEquals(1, main.released)
    // The holder never applied fast mode, so it is not cleared either.
    assertEquals(listOf("applyGCOnce"), test.epd.calls)
    assertEquals(emptyList<String>(), test.warnings)
  }

  @Test
  fun fastModeIsHeldUntilEveryHolderExits() {
    val test = TestSession()
    val main = Holder(test.session)
    val dialog = Holder(test.session)
    assertTrue(test.session.beginMotion(main, "main window"))
    assertTrue(test.session.beginMotion(dialog, "dialog"))
    test.session.endMotion(dialog, repaint = false, reason = "dialog")
    assertEquals(listOf("applyTransientUpdate"), test.epd.calls)
    test.session.endMotion(main, repaint = false, reason = "main window")
    assertEquals(listOf("applyTransientUpdate", "clearTransientUpdate(false)"), test.epd.calls)
  }
}
