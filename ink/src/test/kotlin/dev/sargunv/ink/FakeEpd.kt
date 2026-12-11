package dev.sargunv.ink

import dev.sargunv.ink.internal.epd.Epd
import dev.sargunv.ink.internal.epd.EpdSession

/** Records the panel calls ink makes, by Onyx SDK method name. */
internal class FakeEpd : Epd {
  val calls: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())

  override val isEink: Boolean = true

  override fun applyGcOnce(reason: String) {
    calls += "applyGCOnce"
  }

  override fun setRegal(enabled: Boolean, reason: String) {
    calls += if (enabled) "enableRegal" else "disableRegal"
  }

  override fun waitForUpdateFinished(reason: String) {
    calls += "waitForUpdateFinished"
  }

  override fun setNightMode(enabled: Boolean, reason: String) {
    calls += if (enabled) "enableNightMode" else "disableNightMode"
  }

  /** What [fastModeIndex] reports, in turn; the last value repeats. */
  var fastModes: List<Int?> = listOf(0)

  override fun fastModeIndex(reason: String): Int? {
    calls += "getFastModeIndex"
    val index = calls.count { it == "getFastModeIndex" } - 1
    return fastModes[minOf(index, fastModes.size - 1)]
  }
}

/** A session over [epd] whose delayed actions the test controls. */
internal class TestSession(val epd: FakeEpd = FakeEpd()) {
  private var now = 0L
  val warnings = mutableListOf<String>()
  private val pending = mutableListOf<Pair<Long, () -> Unit>>()

  val session =
    EpdSession(
      epd,
      postDelayed = { delay, action -> pending += (now + delay) to action },
      warn = { warnings += it },
    )

  fun advanceBy(millis: Long) {
    now += millis
    val due = pending.filter { it.first <= now }
    pending.removeAll(due)
    due.forEach { it.second() }
  }
}
