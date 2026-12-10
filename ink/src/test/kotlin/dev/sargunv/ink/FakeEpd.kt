package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.Epd
import dev.sargunv.ink.internal.epd.EpdSession
import dev.sargunv.ink.internal.epd.FastMode

/** Records the panel calls ink makes, by Onyx SDK method name. */
internal class FakeEpd(var fastMode: FastMode = FastMode.Off) : Epd {
  val calls = mutableListOf<String>()

  override val isEink: Boolean = true

  override fun fastMode(reason: String): FastMode = fastMode

  override fun applyTransientUpdate(reason: String) {
    calls += "applyTransientUpdate"
  }

  override fun clearTransientUpdate(repaint: Boolean, reason: String) {
    calls += "clearTransientUpdate($repaint)"
  }

  override fun applyGcOnce(reason: String) {
    calls += "applyGCOnce"
  }

  override fun setRegal(enabled: Boolean, reason: String) {
    calls += if (enabled) "enableRegal" else "disableRegal"
  }

  override fun waitForUpdateFinished(reason: String) {
    calls += "waitForUpdateFinished"
  }
}

/** A session over [epd] whose clock and delayed actions the test controls. */
internal class TestSession(val epd: FakeEpd = FakeEpd()) {
  var now = 0L
  val warnings = mutableListOf<String>()
  private val pending = mutableListOf<Pair<Long, () -> Unit>>()

  val session =
    EpdSession(
      epd,
      uptimeMillis = { now },
      postDelayed = { delay, action -> pending += (now + delay) to action },
      warn = { warnings += it },
      debug = {},
    )

  fun advanceBy(millis: Long) {
    now += millis
    val due = pending.filter { it.first <= now }
    pending.removeAll(due)
    due.forEach { it.second() }
  }
}
