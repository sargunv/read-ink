package dev.sargunv.ink.internal.epd

import android.content.Context
import androidx.startup.Initializer

/**
 * Detects the e-ink panel ([OnyxEpd.Detected]) on a background thread when the app process starts.
 *
 * Loading the Onyx SDK's device class takes tens of milliseconds and logs a burst of reflection
 * errors (see the README). Done here, it is usually finished before the first composition needs the
 * panel, instead of running on the main thread during it.
 */
internal class EpdInitializer : Initializer<Unit> {
  override fun create(context: Context) {
    Thread({ OnyxEpd.Detected }, "InkEpdDetect").apply { isDaemon = true }.start()
  }

  override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
