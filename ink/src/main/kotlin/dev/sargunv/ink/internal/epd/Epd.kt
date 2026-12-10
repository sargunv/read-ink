package dev.sargunv.ink.internal.epd

import android.os.Build
import android.util.Log
import com.onyx.android.sdk.api.device.epd.EpdController
import com.onyx.android.sdk.api.device.epd.UpdateMode
import com.onyx.android.sdk.device.BaseDevice
import com.onyx.android.sdk.device.Device
import org.lsposed.hiddenapibypass.HiddenApiBypass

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

  /** Which fast (A2-like) waveform, if any, the panel already draws app updates with. */
  fun fastMode(reason: String): FastMode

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

/**
 * A fast waveform the panel can be in, as the framework reports it (its fast mode index: 0 normal,
 * 1 system, 2 app, anything else a transient update).
 */
internal enum class FastMode {
  /** Normal waveforms. */
  Off,

  /**
   * A fast mode that stays on until whoever chose it turns it off: the system-wide one (index 1) or
   * the app-scope one (index 2), such as the app's Boox E-ink setting. Nothing clears the ghosting
   * it leaves after motion.
   */
  Persistent,

  /**
   * A transient update someone else applied (index 3), typically the framework's own handling of a
   * touch scroll. Its owner leaves it when the motion ends, refreshing the panel as the user's Boox
   * settings ask.
   */
  Transient,
}

/**
 * The framework methods (on `android.onyx.ViewUpdateHelper`) that the Onyx SDK calls for each [Epd]
 * operation. The SDK resolves them by reflection when its device class loads, and silently does
 * nothing when that fails, so [OnyxEpd.detect] resolves them too to learn which operations really
 * reach the panel.
 */
internal enum class PanelOp(val methodName: String, vararg val parameterTypes: Class<*>) {
  IsInFastMode("isInFastMode"),
  IsInAppFastMode("isInAppFastMode"),
  IsInSystemFastMode("isInSystemFastMode"),
  ApplyTransientUpdate("applyTransientUpdate", Int::class.javaPrimitiveType!!),
  ClearTransientUpdate("clearTransientUpdate", Boolean::class.javaPrimitiveType!!),
  ApplyGcOnce("applyGCOnce"),
  EnableRegal("enableRegal", Boolean::class.javaPrimitiveType!!),
  WaitForUpdateFinished("waitForUpdateFinished"),
}

/**
 * [Epd] backed by the Onyx SDK. Calls are no-ops unless [isPanel], and operations in [blocked] are
 * skipped because the framework method behind them is unreachable.
 *
 * Every call logs its outcome: `-> ok` only when the call was made and reported no failure, `->
 * FAILED` when it threw or the SDK reported failure, and `-> SKIPPED` with the reason when it was
 * not made.
 *
 * @param isPanel whether the SDK recognizes this device's Onyx e-ink panel.
 * @param blocked operations whose framework method is unreachable, for example because the hidden
 *   API exemption failed.
 */
internal class OnyxEpd(
  private val isPanel: Boolean,
  private val blocked: Set<PanelOp> = emptySet(),
  private val log: (String) -> Unit = { Log.d(EpdLogTag, it) },
) : Epd {

  /** A panel whose every method is blocked cannot be driven at all. */
  override val isEink: Boolean = isPanel && !blocked.containsAll(PanelOp.entries)

  /**
   * Runs [block] for [op] and logs the outcome. [block] returns whether the SDK reported success;
   * SDK methods without a result return true, since their framework method is known reachable.
   */
  internal fun call(op: PanelOp, label: String, reason: String, block: () -> Boolean) {
    if (!isPanel) {
      log("$label -> SKIPPED (no Onyx panel) reason=$reason")
      return
    }
    if (op in blocked) {
      log("$label -> SKIPPED (blocked) reason=$reason")
      return
    }
    val ok =
      try {
        block()
      } catch (t: Throwable) {
        // The SDK reaches hidden framework methods by reflection; firmware can change under it.
        Log.w(EpdLogTag, "$label failed", t)
        false
      }
    log("$label -> ${if (ok) "ok" else "FAILED"} reason=$reason")
  }

  override fun fastMode(reason: String): FastMode {
    // Each check is a binder call to SurfaceFlinger, so ask only what tells the modes apart; the
    // SDK has no call for the index itself. A check that cannot be made counts as false.
    val mode =
      when {
        !check(PanelOp.IsInFastMode, reason) { isInFastMode } -> FastMode.Off
        check(PanelOp.IsInAppFastMode, reason) { isInAppFastMode } -> FastMode.Persistent
        check(PanelOp.IsInSystemFastMode, reason) { isInSystemFastMode } -> FastMode.Persistent
        else -> FastMode.Transient
      }
    if (isPanel && PanelOp.IsInFastMode !in blocked) log("fastMode = $mode reason=$reason")
    return mode
  }

  private fun check(op: PanelOp, reason: String, query: BaseDevice.() -> Boolean): Boolean {
    var result = false
    call(op, op.methodName, reason) {
      result = Device.currentDevice().query()
      true
    }
    return result
  }

  override fun applyTransientUpdate(reason: String) =
    call(PanelOp.ApplyTransientUpdate, "applyTransientUpdate(ANIMATION_QUALITY)", reason) {
      EpdController.applyTransientUpdate(UpdateMode.ANIMATION_QUALITY)
    }

  // EpdController.clearTransientUpdate always returns true; the device method reports the result.
  override fun clearTransientUpdate(repaint: Boolean, reason: String) =
    call(PanelOp.ClearTransientUpdate, "clearTransientUpdate($repaint)", reason) {
      Device.currentDevice().clearTransientUpdate(repaint)
    }

  override fun applyGcOnce(reason: String) =
    call(PanelOp.ApplyGcOnce, "applyGCOnce", reason) {
      EpdController.applyGCOnce()
      true
    }

  override fun setRegal(enabled: Boolean, reason: String) =
    call(PanelOp.EnableRegal, if (enabled) "enableRegal" else "disableRegal", reason) {
      if (enabled) EpdController.enableRegal() else EpdController.disableRegal()
      true
    }

  override fun waitForUpdateFinished(reason: String) =
    call(PanelOp.WaitForUpdateFinished, "waitForUpdateFinished", reason) {
      EpdController.waitForUpdateFinished()
      true
    }

  companion object {
    private const val ViewUpdateHelperClass = "android.onyx.ViewUpdateHelper"

    /**
     * The result of [detect] for this device, computed once. [EpdDetectProvider] computes it on a
     * background thread at process start, so the first composition does not wait for the SDK to
     * load; touching it earlier computes it on the calling thread instead.
     */
    val Detected: OnyxEpd by lazy { detect() }

    /**
     * Hidden API signature prefixes the SDK needs: the panel helper, and `View`'s update-mode
     * overloads of `invalidate`.
     */
    private val HiddenApiPrefixes = arrayOf("Landroid/onyx/", "Landroid/view/View;")

    /**
     * Creates an [OnyxEpd] that is active only on Onyx (Boox) hardware whose panel the SDK
     * recognizes and whose panel methods are reachable.
     *
     * The panel methods are hidden framework APIs. Onyx's own apps are system apps and may call
     * them; a normal app is denied unless it is exempted from the hidden API policy first, which
     * must happen before the SDK's device class loads and resolves them. The SDK's own exemption
     * attempt fails on Android 11 and later, so ink makes one with HiddenApiBypass, on Onyx devices
     * only.
     *
     * The SDK picks a backend from the board platform and falls back to `BaseDevice`, whose methods
     * all do nothing, on boards it does not know. Such a device is treated as having no panel, and
     * an operation whose method is unreachable is skipped as blocked, so the log does not claim
     * calls that cannot take effect. A panel with every method unreachable is not [isEink].
     */
    fun detect(): OnyxEpd {
      val isOnyx = isOnyxDevice()
      if (!isOnyx) {
        Log.d(
          EpdLogTag,
          "device manufacturer=${Build.MANUFACTURER} brand=${Build.BRAND} onyx=false eink=false",
        )
        return OnyxEpd(isPanel = false)
      }
      val exempted = exemptFromHiddenApiPolicy()
      var detail = ""
      var blocked = PanelOp.entries.toSet()
      val isPanel =
        try {
          val device = Device.currentDevice()
          blocked = unreachableOps()
          detail =
            " board=${Device.getBoardPlatform()} device=${Device.currentDeviceIndex()}" +
              " backend=${device.javaClass.simpleName}"
          device.javaClass != BaseDevice::class.java
        } catch (t: Throwable) {
          Log.w(EpdLogTag, "Onyx SDK device detection failed", t)
          false
        }
      val epd = OnyxEpd(isPanel = isPanel, blocked = if (isPanel) blocked else emptySet())
      Log.d(
        EpdLogTag,
        "device manufacturer=${Build.MANUFACTURER} brand=${Build.BRAND} onyx=true$detail " +
          "hiddenApiExempt=$exempted blocked=${blocked.map { it.methodName }} eink=${epd.isEink}",
      )
      if (isPanel && blocked.isNotEmpty()) {
        Log.w(
          EpdLogTag,
          "PANEL NOT FULLY CONTROLLABLE: $ViewUpdateHelperClass methods " +
            "${blocked.map { it.methodName }} are unreachable (hidden API policy or firmware); " +
            "those calls will be skipped",
        )
      }
      return epd
    }

    private fun exemptFromHiddenApiPolicy(): Boolean {
      // The hidden API policy exists from Android 9; earlier versions need no exemption.
      if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return true
      return try {
        HiddenApiBypass.addHiddenApiExemptions(*HiddenApiPrefixes)
      } catch (t: Throwable) {
        Log.w(EpdLogTag, "hidden API exemption failed", t)
        false
      }
    }

    /** Resolves each operation's framework method the way the SDK does, by public reflection. */
    private fun unreachableOps(): Set<PanelOp> {
      val helper =
        try {
          Class.forName(ViewUpdateHelperClass)
        } catch (_: Throwable) {
          return PanelOp.entries.toSet()
        }
      return PanelOp.entries
        .filter {
          try {
            helper.getMethod(it.methodName, *it.parameterTypes)
            false
          } catch (_: Throwable) {
            true
          }
        }
        .toSet()
    }

    private fun isOnyxDevice(): Boolean =
      listOf(Build.MANUFACTURER, Build.BRAND).any {
        it.equals("onyx", ignoreCase = true) || it.equals("boox", ignoreCase = true)
      }
  }
}
