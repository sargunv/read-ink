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

  /** The rectangles [refreshRegion] was asked for, as `[left,top widthxheight]`. */
  val regions: MutableList<String> = java.util.Collections.synchronizedList(mutableListOf())

  override fun refreshRegion(left: Int, top: Int, width: Int, height: Int, reason: String) {
    // The region first: a test that sees the call in another thread then finds its region.
    regions += "[$left,$top ${width}x$height]"
    calls += "refreshScreen"
  }

  override fun setRegal(enabled: Boolean, reason: String) {
    calls += if (enabled) "enableRegal" else "disableRegal"
  }

  /** How long [waitForUpdateFinished] blocks, as a busy panel would. */
  var waitMillis: Long = 0

  override fun waitForUpdateFinished(reason: String) {
    calls += "waitForUpdateFinished"
    if (waitMillis > 0) Thread.sleep(waitMillis)
  }

  override fun setNightMode(enabled: Boolean, reason: String) {
    calls += if (enabled) "enableNightMode" else "disableNightMode"
  }

  override fun setSystemScrollRefresh(view: android.view.View, enabled: Boolean, reason: String) {
    calls += if (enabled) "restoreSystemScrollRefresh" else "suppressSystemScrollRefresh"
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
