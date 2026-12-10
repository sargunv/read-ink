# Boox e-ink (EPD) internals

What we learned by pulling the stock apps and `framework.jar` off a BOOX Palma
(Android 11, Qualcomm `bengal`, build
`ONYX/BOOX/BOOX:11/RKQ1.210614.002/200:userdebug/release-keys`) and decompiling
them with jadx. This is the background for the `ink` design system: it explains
which refresh idioms the design system encapsulates and why.

Nothing here is official Onyx documentation. Method names and constants come
from decompiled code and may differ on other devices or firmware versions.
Decompiled Onyx code is not committed to this repository.

## TL;DR

- Most of the e-ink handling lives in Onyx's **modified Android framework**, not
  in apps. Every `View` invalidation carries an e-ink _update mode_ (waveform),
  `ViewRootImpl` attaches dirty rects plus modes to every frame, and
  SurfaceFlinger drives the EPD controller with them. Generic apps send mode `5`
  ("auto") and rely on per-app system settings.
- The stock apps bundle the public **Onyx SDK** (`onyxsdk-device`, class
  `com.onyx.android.sdk.api.device.epd.EpdController`). It reaches hidden
  framework methods by reflection and sends raw binder transactions to
  SurfaceFlinger.
- Apps use a small set of idioms on top of that: choose a waveform per view, go
  fast (A2-like) while things move, turn REGAL off for transient UI, force a
  full GC flash after big changes, and wait for the panel before dismissing
  things.
- **All stock Boox apps are View-based.** None of them use Jetpack Compose, so
  mapping these idioms onto Compose is our own design (see
  [Compose implications](#compose-implications)).

## The framework layer

Onyx patched AOSP classes in `framework.jar`:

- `android.view.View` gains a `defaultUpdateMode` field (default `5`, auto) and
  overloads such as `invalidate(int updateMode)`,
  `invalidate(l, t, r, b, updateMode)`, `postInvalidate(int updateMode)`,
  `setDefaultUpdateMode(int)`, `getDefaultUpdateMode()`, `resetUpdateMode()`,
  `refreshScreen(int)`, and `enableA2()` / `disableA2()`.
- `android.view.ViewRootImpl` collects dirty regions with their update mode
  (`viewUpdateHelper.addUpdateEntry(...)`). In `addEpdc()` it flattens them and
  calls `Surface.addEpdc(int[])`, so every frame carries per-rect waveform
  metadata to SurfaceFlinger. It also forwards input events to
  `EInkHelper.inputEventChangedAsync(...)` and runs per-app scroll handling
  (`OnyxScrollRefreshManager`, `OnyxEpdBypassManager`) depending on the app's
  configured scroll style.
- `android.onyx.ViewUpdateHelper` is the static API surface. Most methods build
  a `Parcel` with interface token `android.ui.ISurfaceComposer` and `transact()`
  a custom code on the `SurfaceFlinger` service: transient update, app-scope
  update, repaint everything, wait for update finished, display scheme, pen and
  stroke drawing, and so on.
- `android.onyx.optimization.*` is the per-app "E-ink Center" (EAC)
  configuration the system applies to **every** app. `EACRefreshConfig` has
  `updateMode`, `refreshModeIndex`, `supportRegal`, `useGCForNewSurface`,
  `gcInterval` (default 20), `turbo`, `antiFlicker`, and animation settings.
  These are the per-app optimization settings users can change.

### Waveform constants (`ViewUpdateHelper`)

| Constant                 | Value    | Meaning                                         |
| ------------------------ | -------- | ----------------------------------------------- |
| `UI_DEFAULT_MODE`        | 5        | Auto: system picks (what generic apps send)     |
| `UI_DU_MODE`             | 1        | DU: fast, 1-bit, for monochrome changes         |
| `UI_GU_MODE`             | 2        | GU: partial grayscale update, no flash          |
| `UI_GC4_MODE`            | 3        | GC4: 4-level full update                        |
| `UI_A2_PERFORMANCE_MODE` | 4        | A2: fastest, 1-bit, heavy ghosting (animation)  |
| `UI_REGAL_MODE`          | 6        | REGAL: partial update with reduced ghosting     |
| `UI_REGAL_PLUS_MODE`     | 9        | REGAL+                                          |
| `UI_GC_MODE`             | 98       | GC: full flashing refresh, clears ghosting      |
| `UI_GCC_MODE`            | 107      | GCC (color variant)                             |
| `UI_DEEP_GC_MODE`        | 108      | Deep GC: stronger full refresh                  |
| `UI_A2_QUALITY_MODE`     | 2308     | A2 "quality": animation mode with less ghosting |
| `UI_DU_QUALITY_MODE`     | 2305     | DU "quality"                                    |
| `UI_X_A2_MODE`           | 16777220 | A2 with Onyx "X" processing                     |
| `UI_MONO_A2_MODE`        | 33554436 | A2 with forced monochrome                       |

The low nibble is the hardware waveform (`EINK_WAVEFORM_MODE_*`: INIT 0, DU 1,
GC16 2, GC4 3, ANIM/A2 4, AUTO 5, REAGL 6, DU4 8, REAGL_PLUS 9, GCC16 11,
DEEP_GC16 12). Higher bits are flags: full vs partial (`0x20`), wait (`0x40`),
dither, invert, mono, and Onyx-specific processing.

## The SDK layer (`onyxsdk-device`)

Published on Onyx's Maven repository:

```kotlin
repositories { maven("https://repo.boox.com/repository/maven-public/") }
dependencies { implementation("com.onyx.android.sdk:onyxsdk-device:1.3.7") }
```

`EpdController` is a static facade over `Device.currentDevice()`, chosen from
`ro.board.platform`. The Palma reports `bengal`, which maps to `SDMDevice`
(Qualcomm). Other values: `msm8953`, `sdm660`, `msmnile`, `lito`, `volcano`
(SDM); `rk3288`, `rk312x`, `rk3368` (Rockchip); `imx6`/`imx7` (Freescale).
Unknown platforms get `BaseDevice`, whose methods are no-ops, so the SDK is safe
to call on non-Boox devices.

`SDMDevice` looks up hidden methods once by reflection (`View.invalidate(int)`,
`View.setDefaultUpdateMode(int)`, `android.onyx.ViewUpdateHelper.*`,
`android.onyx.hardware.DeviceController.*`) and invokes them "safely" (missing
methods become no-ops). The `UpdateMode` enum (`DU`, `GU`, `GU_FAST`, `GC`,
`DEEP_GC`, `ANIMATION`, `ANIMATION_QUALITY`, `REGAL`, `REGAL_PLUS`, and so on)
is mapped to the integer constants above.

Third-party apps can use it: GentleGlow, an unrelated third-party app installed
on the test device and targeting SDK 35, bundles the same `android.onyx.*`
calls.

**Hidden API policy.** `android.onyx.ViewUpdateHelper` and the `View` overloads
are on the hidden-API blacklist. Onyx's stock apps are system apps and may call
them; a normal app on Android 9+ is denied
(`Accessing hidden method ... (blacklist, reflection, denied)` in logcat).
`ReflectUtil`'s static initializer tries to lift this with
`VMRuntime.setHiddenApiExemptions(["L"])`, but that call is itself denied on the
Palma's Android 11 (`reflect bootstrap failed`). The SDK's method table then
holds nulls and every call silently does nothing. `:ink` exempts
`Landroid/onyx/` and `Landroid/view/View;` with HiddenApiBypass before `Device`
loads, then checks each method itself. Verified on the Palma: `blocked=[]` and
every call reports `-> ok`.

**The system's own scroll handling, and per-app fast modes.** `ViewRootImpl`
drives `OnyxScrollRefreshManager`, which calls `EInkHelper.beforeScroll` /
`afterScroll` (`ScrollHelper`) on touch scrolls when the app's EAC scroll style
is 1. That enters the configured scrolling refresh mode with
`applyTransientUpdate`, and on exit calls
`clearTransientUpdate(gcAfterScrolling)` (or `applyGCOnce` +
`repaintEverything`). Separately, the app's per-app E-ink setting can keep it in
a fast waveform the whole time. `ViewUpdateHelper.isInFastMode()` is
`getFastModeIndex() != 0`, not "something is moving right now": 1 is the
system-wide fast mode (`isInSystemFastMode`), 2 the app-scope one
(`isInAppFastMode`), and a transient update, such as the scroll handling's,
reads as 3. The SDK exposes the three booleans but not the index.

The two cases need opposite handling, measured on the Palma by polling
`service call SurfaceFlinger 1048656` (the `IS_IN_FAST_MODE` transaction) during
swipes:

- **App mode Speed (EinkWise "Customize / Speed").** `dumpsys oec_service` shows
  Read Ink's EAC config as `refreshModeIndex "refresh_mode_3"`, the index is 2
  the whole time, and the SDM panel log shows every app update since launch
  drawn with `waveform_mode = 4` (A2). `beforeScroll` / `afterScroll` still run,
  but no non-A2 update follows a scroll: the system does not clear the ghosting,
  which stays until the next full refresh. The same holds for the system-wide
  fast mode (index 1), which stays on until the user turns it off.
- **App mode Regal.** The index is 0 at rest. A touch scroll switches it to 3
  for about 1.1 s (the scroll draws with `waveform_mode = 4`), and when it drops
  back to 0 the system issues its own full refresh
  (`waveform_mode = 2, update_mode = 1`). Ink's motion check runs after touch
  slop plus 5 px, by which time the index is usually 3 already; an extra settle
  flash from ink then lands about 1.7 s after the system's, a visible double
  flash.

So ink reads the mode at the start of each motion (`isInFastMode`, then
`isInAppFastMode` and `isInSystemFastMode` only when it is on). With index 1 or
2 it leaves the waveform alone (no `applyTransientUpdate` /
`clearTransientUpdate` of its own) but still issues its settle `applyGCOnce`
after a large move; check it on the device: after a scroll settles, the SDM log
shows an `update_to_display ... waveform_mode = 2, update_mode = 1` line. With
index 3 it does nothing for that gesture and leaves the refresh to the system,
which flashes only when the device's "GC after scrolling" config
(`gcAfterScrolling`) is on, as it is on the Palma in Regal mode; with it off the
ghosting stays until the next full refresh, as the user configured. If ink's
check wins the race against the system's asynchronous `beforeScroll` (index
still 0), ink applies its own fast mode and the system's exit may flash before
ink's settle does; QA saw this only on the first slow scroll after a mode
switch.

**App freezing.** Boox's `ApplicationFreezeHelper` disables idle third-party
packages (`dumpsys package` shows `enabled=3 ... lastDisabledCaller: com.onyx`),
after which the launcher cannot start them. Re-enable with
`adb shell pm enable <package>`, or turn off auto-freeze for the app in Boox's
app management settings.

## How the stock apps use it

Call-site counts of `EpdController` methods, from `dexdump` of each APK:

| Method                                              | Reader | Launcher | Gallery |  Dict |  Mail |
| --------------------------------------------------- | -----: | -------: | ------: | ----: | ----: |
| `setViewDefaultUpdateMode`                          |     49 |       64 |      24 |    23 |    23 |
| `enableRegal` / `disableRegal`                      |  20/16 |    14/10 |   13/10 | 13/10 | 15/10 |
| `applyTransientUpdate` / `clearTransientUpdate`     |    7/9 |     7/11 |   14/18 |  7/10 |  6/10 |
| `repaintEveryThing`                                 |     20 |        – |       3 |     – |     2 |
| `applyGCOnce`                                       |      4 |        8 |       3 |     2 |     5 |
| `resetUpdateMode`                                   |      9 |        4 |       4 |     4 |     4 |
| `setEpdTurbo`                                       |     10 |        – |       – |     – |     – |
| `useGCForNewSurface`                                |      3 |        4 |       – |     1 |     – |
| `waitForUpdateFinished`                             |      – |        – |       – |     1 |     2 |
| `applyAppScopeUpdate` / `clearAppScopeUpdate`       |    5/6 |        – |       – |     – |     – |
| `setDisplayScheme`                                  |      3 |        – |       – |     2 |     2 |
| Pen (`setScreenHandWritingPenState`, `moveTo`, ...) |    yes |      yes |     yes |   yes |   yes |

Many of these calls come from Onyx's shared UI kit (`com.onyx.android.sdk.kui`),
bundled in every app. The recurring idioms:

1. **Per-view waveform.** `setViewDefaultUpdateMode(view, mode)` is the most
   common call: pick the waveform for a view's future invalidations, and
   `resetUpdateMode(view)` to restore the default.
2. **REGAL off for transient UI.** REGAL (the low-ghosting partial waveform) is
   on by default: `EpdController.isRegalEnabled` starts `true`, and the
   framework's per-app refresh setup enables it. `OnyxBaseDialog.show()` and the
   alert dialog fragments' `show()` call `disableRegal()`, and their
   `dismiss()`/`cancel()` call `enableRegal()` again
   (`kui/dialog/OnyxBaseDialog.java`, `OnyxAlertDialogFragment.java`,
   `fragment/BaseSupportDialogFragment.java`). Turning it back on is the
   dismiss-side call, so a dialog that only enables REGAL on show would leave it
   off for the rest of the session once dismissed.
3. **Fast mode while moving.** `FastModeController` calls
   `applyTransientUpdate(UpdateMode.ANIMATION_QUALITY)` once a drag moves at
   least 5px (`MIN_A2_TRIGGER_DISTANCE`), and `clearTransientUpdate(true)` 3
   seconds after the motion stops (or immediately). `ViewDragHelper` and
   `ItemDragHelper` do the same for drags. The Clock app's stopwatch turns fast
   mode on while it ticks.
4. **Full refresh once motion settles.** `OnyxLinearSnapHelper` enters fast mode
   during a fling, then calls `clearTransientUpdate(false)` and `applyGCOnce()`
   on a debounce after scrolling stops. The ghosting from the fast frames is
   wiped with a single flash.
5. **Full refresh after big content changes.** The Reader calls
   `repaintEveryThing()` 20 times (page turns, layout changes), and apps call
   `applyGCOnce()` after navigation. `useGCForNewSurface(true)` makes the system
   flash when a new window surface appears.
6. **Wait for the panel.** `OnyxAppCompatActivity.dismissProgressDialog` calls
   `waitForUpdateFinished()` first, so the dialog does not vanish mid-update and
   leave a ghost.
7. **Explicit full refresh for heavy imagery.** `CropImageView` calls
   `refreshScreen(view, UpdateMode.GC)`.
8. **Respect system fast mode.** Before applying its own transient update, the
   stopwatch checks `isInFastMode`, `isInAppFastMode` and `isInSystemFastMode`
   and backs off if the user already chose a fast system mode.

Beyond refresh calls, a large part of the "Boox apps look better" effect is
design: flat black and white, high contrast, hairline borders instead of shadows
and tonal surfaces, no ripples or animations, and no spinning progress
indicators. The Clock app is a fork of Simple Mobile Tools Clock; apart from the
stopwatch, its UI is ordinary Android with Onyx styling.

## Compose implications

Compose renders an entire window into one `AndroidComposeView`. Onyx's
per-`View` APIs therefore apply to a whole window, not to a single composable:

- `setViewDefaultUpdateMode(composeView, mode)` changes the waveform for
  everything in that window. A `Dialog` or `Popup` gets its own window and view,
  so it can have its own mode.
- Region invalidation (`invalidate(l, t, r, b, mode)`) does not map well to
  Compose, which issues its own invalidations.
- System-scope calls (`applyTransientUpdate`, `enableRegal`, `applyGCOnce`,
  `repaintEveryThing`, `waitForUpdateFinished`) are not tied to a view and map
  cleanly onto Compose effects such as scroll state, dialog lifecycle, and
  navigation transitions.

So the design system encapsulates the idioms at the component level: scrolling
containers drive fast mode and a settle-time full refresh, dialogs and popups
turn REGAL off while showing, navigation changes trigger a full refresh, and the
theme is designed for a monochrome panel. App code never calls `EpdController`
directly.

## Reproducing this

```sh
S=<adb serial>
adb -s $S shell pm list packages -f | grep -i onyx
# `adb pull` from /system silently wrote nothing on the Palma; use exec-out:
adb -s $S exec-out cat /system/app/Clock-release/Clock-release.apk > Clock.apk
adb -s $S exec-out cat /system/framework/framework.jar > framework.jar
jadx --no-res -d out/clock Clock.apk
jadx --no-res -d out/framework framework.jar
# Call-site counts:
dexdump -d classes.dex | grep -oE \
  'Lcom/onyx/android/sdk/api/device/epd/EpdController;\.[a-zA-Z]+' | sort | uniq -c
```

Useful files in the decompiled output:

- `com/onyx/android/sdk/api/device/epd/EpdController.java`: SDK facade
- `com/onyx/android/sdk/device/SDMDevice.java`: Qualcomm backend, with the
  reflection table of every hidden method
- `com/onyx/android/sdk/kui/utils/FastModeController.java`,
  `OnyxLinearSnapHelper.java`, `kui/dialog/OnyxBaseDialog.java`: the idioms
- `android/onyx/ViewUpdateHelper.java`: constants and SurfaceFlinger
  transactions
- `android/view/ViewRootImpl.java` (`addEpdc`, `deliverInputEvent`): per-frame
  waveform plumbing
