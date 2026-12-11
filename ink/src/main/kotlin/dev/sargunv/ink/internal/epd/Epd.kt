package dev.sargunv.ink.internal.epd

import android.graphics.Rect
import android.os.Build
import android.util.Log
import android.view.View
import com.onyx.android.sdk.api.device.epd.EpdController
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

  /** Makes the panel's next update a full flashing (GC) refresh, which clears ghosting. */
  fun applyGcOnce(reason: String)

  /**
   * Refreshes one rectangle of the screen now with a full flashing (GC) update, from what is
   * already on screen, and leaves the rest of the panel alone. [left], [top], [width] and [height]
   * are in screen pixels, in the display's current orientation.
   */
  fun refreshRegion(left: Int, top: Int, width: Int, height: Int, reason: String)

  /**
   * Turns the low-ghosting REGAL waveform for partial updates on or off. Onyx's own dialogs turn it
   * off while they show and back on when they close. It only changes anything for apps whose Boox
   * refresh mode uses REGAL.
   */
  fun setRegal(enabled: Boolean, reason: String)

  /** Blocks until the panel finishes the update in progress. */
  fun waitForUpdateFinished(reason: String)

  /**
   * `ViewUpdateHelper.getFastModeIndex()`: the panel's fast mode right now. 0 none (the app is in
   * HD or Regal, and the system picks each update's waveform), 1 the system-wide fast mode, 2 the
   * app-scope one (the app's Boox refresh mode is Speed), 3 a transient update in progress (the
   * system's scroll handling, for instance). Null where it cannot be read.
   */
  fun fastModeIndex(reason: String): Int?

  /**
   * Turns the panel's night mode on or off, without a full refresh. Night mode is the waveform set
   * for light content on a dark page: on a BOOX Palma partial updates switch from the HAL's auto
   * waveform (255) to waveform 15 with the REAGL-D flag (`0x1000`), and the pixels themselves are
   * not changed (it is not an inversion). It is global to the device and cannot be read back, so it
   * must be turned off when the dark content leaves the screen. Skipped on panels that do not
   * support it.
   */
  fun setNightMode(enabled: Boolean, reason: String)

  /**
   * Turns the framework's own scroll handling off or back on for [view]'s window. On Onyx firmware,
   * `ViewRootImpl` passes every touch in a third-party app's window to `OnyxScrollRefreshManager`,
   * which treats any vertical drag past the touch slop as a scroll: it puts the panel in a
   * transient fast (A2) mode for the drag and has it issue a full GC refresh after the finger
   * lifts. It skips Onyx's own apps by package name, which is why their paged views turn on a
   * vertical swipe without either. It only looks at touches inside the window's
   * `ViewRootImpl.topScrollBounds`, which the framework sets once, from the root view's visible
   * rectangle, at the first focused traversal while the field is null; an empty rectangle there
   * leaves every touch outside it. Turning it back on restores what the window had.
   *
   * This is not part of the Onyx SDK: it writes a hidden field of the firmware's `ViewRootImpl`.
   */
  fun setSystemScrollRefresh(view: View, enabled: Boolean, reason: String)
}

/**
 * The framework methods (on `android.onyx.ViewUpdateHelper`) that the Onyx SDK calls for each [Epd]
 * operation. The SDK resolves them by reflection when its device class loads, and silently does
 * nothing when that fails, so [OnyxEpd.detect] resolves them too to learn which operations really
 * reach the panel.
 */
internal enum class PanelOp(val methodName: String, vararg val parameterTypes: Class<*>) {
  ApplyGcOnce("applyGCOnce"),
  RefreshScreen(
    "refreshScreen",
    Int::class.javaPrimitiveType!!,
    Int::class.javaPrimitiveType!!,
    Int::class.javaPrimitiveType!!,
    Int::class.javaPrimitiveType!!,
    Int::class.javaPrimitiveType!!,
  ),
  EnableRegal("enableRegal", Boolean::class.javaPrimitiveType!!),
  WaitForUpdateFinished("waitForUpdateFinished"),
  GetFastModeIndex("getFastModeIndex"),
  SupportNightMode("supportNightMode"),
  EnableNightMode(
    "enableNightMode",
    Boolean::class.javaPrimitiveType!!,
    Boolean::class.javaPrimitiveType!!,
  ),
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
    read(op, label, reason) { if (block()) Unit else null }
  }

  /**
   * Runs [block] for [op] and logs the outcome with its result, like [call]. [block] returns null
   * for a failure; the result is null when the call failed or was skipped.
   */
  internal fun <T : Any> read(op: PanelOp, label: String, reason: String, block: () -> T?): T? {
    if (!isPanel) {
      log("$label -> SKIPPED (no Onyx panel) reason=$reason")
      return null
    }
    if (op in blocked) {
      log("$label -> SKIPPED (blocked) reason=$reason")
      return null
    }
    val result =
      try {
        block()
      } catch (t: Throwable) {
        // The SDK reaches hidden framework methods by reflection; firmware can change under it.
        Log.w(EpdLogTag, "$label failed", t)
        null
      }
    val outcome =
      when (result) {
        null -> "FAILED"
        Unit -> "ok"
        else -> "ok $result"
      }
    log("$label -> $outcome reason=$reason")
    return result
  }

  override fun applyGcOnce(reason: String) =
    call(PanelOp.ApplyGcOnce, "applyGCOnce", reason) {
      EpdController.applyGCOnce()
      true
    }

  override fun refreshRegion(left: Int, top: Int, width: Int, height: Int, reason: String) =
    call(PanelOp.RefreshScreen, "refreshScreen GC [$left,$top ${width}x$height]", reason) {
      // The framework's rectangle overload, called directly as for getFastModeIndex: its View
      // overload measures the view in its own window's coordinates, which would put a popup's
      // rectangle at the screen's corner.
      Class.forName(ViewUpdateHelperClass)
        .getMethod(PanelOp.RefreshScreen.methodName, *PanelOp.RefreshScreen.parameterTypes)
        .invoke(null, left, top, width, height, GcUpdateMode)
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

  override fun fastModeIndex(reason: String): Int? =
    read(PanelOp.GetFastModeIndex, "getFastModeIndex", reason) {
      // Not wrapped by the SDK; the framework method is static and takes no arguments.
      Class.forName(ViewUpdateHelperClass)
        .getMethod(PanelOp.GetFastModeIndex.methodName)
        .invoke(
          null,
        ) as? Int
    }

  /**
   * Whether the panel has a night mode (`ViewUpdateHelper.supportNightMode()`), asked once, when
   * night mode is first wanted. False where it cannot be read.
   */
  private val supportsNightMode: Boolean by lazy {
    read(PanelOp.SupportNightMode, "supportNightMode", "night mode") {
      EpdController.isSupportNightMode()
    } == true
  }

  override fun setNightMode(enabled: Boolean, reason: String) {
    val label = if (enabled) "enableNightMode" else "disableNightMode"
    if (isPanel && PanelOp.EnableNightMode !in blocked && !supportsNightMode) {
      log("$label -> SKIPPED (unsupported) reason=$reason")
      return
    }
    call(PanelOp.EnableNightMode, label, reason) {
      // The SDK's no-argument variants pass clear = false: switch waveforms without a GC.
      if (enabled) EpdController.enableNightMode() else EpdController.disableNightMode()
      true
    }
  }

  /**
   * `ViewRootImpl.topScrollBounds` (see [Epd.setSystemScrollRefresh]), or null where this firmware
   * has no such field.
   */
  private val scrollBoundsField by lazy {
    try {
      Class.forName("android.view.ViewRootImpl").getDeclaredField("topScrollBounds").apply {
        isAccessible = true
      }
    } catch (t: Throwable) {
      Log.d(EpdLogTag, "ViewRootImpl.topScrollBounds not found: $t")
      null
    }
  }

  /** The bounds each window had before its scroll handling was turned off, by `ViewRootImpl`. */
  private val savedScrollBounds = java.util.WeakHashMap<Any, Rect?>()

  override fun setSystemScrollRefresh(view: View, enabled: Boolean, reason: String) {
    val label = if (enabled) "restoreSystemScrollRefresh" else "suppressSystemScrollRefresh"
    if (!isPanel) {
      log("$label -> SKIPPED (no Onyx panel) reason=$reason")
      return
    }
    val field = scrollBoundsField
    val root = view.rootView.parent
    if (field == null || root == null || root.javaClass.name != "android.view.ViewRootImpl") {
      log("$label -> SKIPPED (no scroll bounds) reason=$reason")
      return
    }
    val outcome =
      try {
        if (enabled) {
          if (savedScrollBounds.containsKey(root)) field.set(root, savedScrollBounds.remove(root))
        } else {
          if (!savedScrollBounds.containsKey(root))
            savedScrollBounds[root] = field.get(root) as Rect?
          field.set(root, Rect())
        }
        "ok"
      } catch (t: Throwable) {
        Log.w(EpdLogTag, "$label failed", t)
        "FAILED"
      }
    log("$label -> $outcome reason=$reason")
  }

  companion object {
    private const val ViewUpdateHelperClass = "android.onyx.ViewUpdateHelper"

    /** `ViewUpdateHelper.UI_GC_MODE`: a full GC16 update (waveform 2, full and wait flags). */
    private const val GcUpdateMode = 98

    /**
     * The result of [detect] for this device, computed once. [EpdDetectProvider] computes it on a
     * background thread at process start, so the first composition does not wait for the SDK to
     * load; touching it earlier computes it on the calling thread instead.
     */
    val Detected: OnyxEpd by lazy { detect() }

    /**
     * Hidden API signature prefixes ink needs: the panel helper, `View`'s update-mode overloads of
     * `invalidate` (for the SDK), and `ViewRootImpl`'s scroll bounds ([setSystemScrollRefresh]).
     */
    private val HiddenApiPrefixes =
      arrayOf("Landroid/onyx/", "Landroid/view/View;", "Landroid/view/ViewRootImpl;")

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
