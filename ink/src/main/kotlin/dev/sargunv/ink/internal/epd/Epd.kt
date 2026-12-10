package dev.sargunv.ink.internal.epd

import android.os.Build
import android.util.Log
import com.onyx.android.sdk.api.device.epd.EpdController
import com.onyx.android.sdk.api.device.epd.UpdateMode
import com.onyx.android.sdk.device.BaseDevice
import com.onyx.android.sdk.device.Device

/** Logcat tag for every panel call ink makes. QA can follow along with `adb logcat -s InkEpd`. */
internal const val EpdLogTag: String = "InkEpd"

/**
 * Raw operations on the e-ink panel, named after the Onyx SDK calls they make.
 *
 * Implementations never throw: panel control is best effort, and a failure must not crash the app.
 * Every call is logged at debug level under [EpdLogTag], including calls skipped on devices without
 * an Onyx panel, so the idioms can be verified on any device.
 */
internal interface Epd {
  /** Whether calls reach a real Onyx e-ink panel. When false, every call is a logged no-op. */
  val isEink: Boolean

  /** Whether the user or the system already selected a fast (A2-like) refresh mode. */
  fun isFastModeActive(reason: String): Boolean

  /** Switches the panel to the fast, low-fidelity waveform until [clearTransientUpdate]. */
  fun applyTransientUpdate(reason: String)

  /** Returns from the fast waveform. [repaint] asks the panel to redraw the screen afterwards. */
  fun clearTransientUpdate(repaint: Boolean, reason: String)

  /** Makes the next update a full flashing (GC) refresh, which clears ghosting. */
  fun applyGcOnce(reason: String)

  /**
   * Turns the low-ghosting REGAL waveform for partial updates on or off. It is on by default, and
   * Onyx's own dialogs turn it off while they show.
   */
  fun setRegal(enabled: Boolean, reason: String)

  /** Blocks until the panel finishes the update in progress. */
  fun waitForUpdateFinished(reason: String)
}

/** [Epd] backed by the Onyx SDK's `EpdController`. Calls are no-ops unless [isEink]. */
internal class OnyxEpd(
  override val isEink: Boolean,
  private val log: (String) -> Unit = { Log.d(EpdLogTag, it) },
) : Epd {

  private inline fun call(operation: String, reason: String, block: () -> Unit) {
    if (!isEink) {
      log("$operation skipped (no Onyx panel) reason=$reason")
      return
    }
    log("$operation reason=$reason")
    try {
      block()
    } catch (t: Throwable) {
      // The SDK reaches hidden framework methods by reflection; firmware can change under it.
      Log.w(EpdLogTag, "$operation failed", t)
    }
  }

  /**
   * Like [call], for SDK methods that report whether the hidden framework method was reached. The
   * SDK swallows reflection failures, so the result is the only sign that a call did nothing.
   */
  private inline fun checkedCall(operation: String, reason: String, block: () -> Boolean) {
    if (!isEink) {
      log("$operation skipped (no Onyx panel) reason=$reason")
      return
    }
    val ok =
      try {
        block()
      } catch (t: Throwable) {
        Log.w(EpdLogTag, "$operation failed", t)
        false
      }
    log("$operation -> ${if (ok) "ok" else "FAILED"} reason=$reason")
  }

  override fun isFastModeActive(reason: String): Boolean {
    if (!isEink) return false
    val active =
      try {
        val device = Device.currentDevice()
        device.isInFastMode || device.isInAppFastMode || device.isInSystemFastMode
      } catch (t: Throwable) {
        Log.w(EpdLogTag, "isInFastMode failed", t)
        false
      }
    log("isInFastMode/isInAppFastMode/isInSystemFastMode -> $active reason=$reason")
    return active
  }

  override fun applyTransientUpdate(reason: String) =
    checkedCall("applyTransientUpdate(ANIMATION_QUALITY)", reason) {
      EpdController.applyTransientUpdate(UpdateMode.ANIMATION_QUALITY)
    }

  // EpdController.clearTransientUpdate always returns true; the device method reports the result.
  override fun clearTransientUpdate(repaint: Boolean, reason: String) =
    checkedCall("clearTransientUpdate($repaint)", reason) {
      Device.currentDevice().clearTransientUpdate(repaint)
    }

  override fun applyGcOnce(reason: String) =
    call("applyGCOnce", reason) { EpdController.applyGCOnce() }

  override fun setRegal(enabled: Boolean, reason: String) =
    if (enabled) call("enableRegal", reason) { EpdController.enableRegal() }
    else call("disableRegal", reason) { EpdController.disableRegal() }

  override fun waitForUpdateFinished(reason: String) =
    call("waitForUpdateFinished", reason) { EpdController.waitForUpdateFinished() }

  companion object {
    /**
     * Creates an [OnyxEpd] that is active only on Onyx (Boox) hardware whose panel the SDK
     * recognizes.
     *
     * The SDK picks a backend from the board platform and falls back to `BaseDevice`, whose methods
     * all do nothing, on boards it does not know. Such a device is treated as having no panel, so
     * the log does not claim calls that cannot take effect.
     */
    fun detect(): OnyxEpd {
      val isOnyx = isOnyxDevice()
      var detail = ""
      val isEink =
        isOnyx &&
          try {
            val backend = Device.currentDevice().javaClass
            val helper =
              try {
                Class.forName("android.onyx.ViewUpdateHelper")
                true
              } catch (_: Throwable) {
                false
              }
            detail =
              " board=${Device.getBoardPlatform()} backend=${backend.simpleName}" +
                " viewUpdateHelper=$helper"
            backend != BaseDevice::class.java
          } catch (t: Throwable) {
            Log.w(EpdLogTag, "Onyx SDK device detection failed", t)
            false
          }
      Log.d(
        EpdLogTag,
        "device manufacturer=${Build.MANUFACTURER} brand=${Build.BRAND} onyx=$isOnyx$detail " +
          "eink=$isEink",
      )
      return OnyxEpd(isEink = isEink)
    }

    private fun isOnyxDevice(): Boolean =
      listOf(Build.MANUFACTURER, Build.BRAND).any {
        it.equals("onyx", ignoreCase = true) || it.equals("boox", ignoreCase = true)
      }
  }
}
