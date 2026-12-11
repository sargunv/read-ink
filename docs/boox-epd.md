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
- The biggest factor is the app's **per-app refresh mode** (E-ink Center /
  EinkWise), which is system configuration, not app code. On the Palma, Onyx and
  system apps default to HD (the HAL picks the waveform, with a 50 ms
  debouncer); third-party apps, Read Ink included, default to Speed (every frame
  is 1-bit A2).
- Panel traces of the stock apps (see
  [Measuring the panel](#measuring-the-panel)) show **no full refresh** for
  navigation, dialogs, menus, switches, tabs, typing or app launches. The only
  full refreshes come from the system: one after a touch scroll in a non-Onyx
  app, and one on returning Home. A dialog or menu is its own window, so the
  panel only redraws the pixels it covers.
- The SDK idioms that do appear in stock apps are narrow: REGAL off under kui
  dialogs, A2 during drags and snap scrolls, `applyGCOnce` after a horizontal
  snap scroll or a Reader page count, and waiting for the panel before
  dismissing a progress dialog.
- **Boox has no dark mode to follow** on the Palma: Android's dark theme is
  hidden and locked off, AOSP color inversion is refused by the framework, and
  E-ink Center has no dark or invert setting. The one stock dark mode is the
  Reader's own Night, which draws dark itself and switches the panel to its
  night-mode waveform; ink does the same for Paper's dark theme (see
  [Dark mode](#dark-mode)).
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

**The system's own scroll handling.** `ViewRootImpl` forwards every motion event
to `OnyxScrollRefreshManager.deliverMotionEvent`, with the whole root view as
the scroll bounds (`checkHasScrollCallback` sets `topScrollBounds` to the root's
visible rect). When the app's EAC scroll style is 1 (Read Ink's is), a vertical
move past touch slop calls `EInkHelper.beforeScroll` (`ScrollHelper`), which
applies the configured scrolling refresh mode as a transient update, and
`ACTION_UP` calls `afterScroll`, which leaves it and, with `gcAfterScrolling`,
issues one GC about 400 ms after the last frame. This covers every vertical
touch drag in the window, whatever draws it (Compose lists, a `WebView`), so an
app has nothing to add. It skips packages whose name contains `com.onyx`, which
is why Boox Settings scrolls with no A2 frames and no GC.

In app-scope Speed mode the panel already draws every update with A2, and no GC
follows a scroll; the ghosting stays until the per-app "full refresh every N
taps" or the user's Smart Button refresh. `ViewUpdateHelper.isInFastMode()` is
`getFastModeIndex() != 0`: 1 is the system-wide fast mode, 2 the app-scope one
(Speed), and a transient update such as the scroll handling's reads as 3.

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
2. **REGAL off for transient UI.** REGAL is the low-ghosting partial waveform
   for apps in a REGAL refresh mode. `OnyxBaseDialog.show()` and the alert
   dialog fragments' `show()` call `disableRegal()`, and their
   `dismiss()`/`cancel()` call `enableRegal()` again
   (`kui/dialog/OnyxBaseDialog.java`, `OnyxAlertDialogFragment.java`,
   `fragment/BaseSupportDialogFragment.java`). Turning it back on is the
   dismiss-side call, so a dialog that only enables REGAL on show would leave it
   off for the rest of the session once dismissed. kui popup menus
   (`BasePopWindow`, `ContextPop*MenuView`) make no panel calls at all. Every
   app on the Palma has `supportRegal=false`, and AOSP Settings dialogs, which
   never toggle REGAL, trace the same as kui dialogs, so the toggle has no
   visible effect there.
3. **Fast mode while moving.** `FastModeController` calls
   `applyTransientUpdate(UpdateMode.ANIMATION_QUALITY)` once a drag moves at
   least 5px (`MIN_A2_TRIGGER_DISTANCE`), and `clearTransientUpdate(true)` 3
   seconds after the motion stops (or immediately). `ViewDragHelper` and
   `ItemDragHelper` do the same for drags. The Clock app's stopwatch turns fast
   mode on while it ticks.
4. **Full refresh once a snap scroll settles.** `OnyxLinearSnapHelper` enters
   fast mode during a fling, then calls `clearTransientUpdate(false)` and
   `applyGCOnce()` on a debounce after scrolling stops. The Launcher uses it for
   its horizontal page snap; no stock app traced does this for a vertical list.
5. **Full refresh in the Reader.** The Reader calls `repaintEveryThing()` (page
   turns, layout changes), but in practice turns pages with REGAL and issues a
   GC only every N pages (a user setting) or when a document opens. The
   `applyGCOnce` call sites in the other apps are not on navigation paths: no
   navigation trace in Boox Settings, Dictionary or Calendar shows a full
   refresh. `useGCForNewSurface` is off for every app on the Palma.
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

## Per-app refresh modes

`dumpsys oec_service` prints each app's EAC config
(`EACAppConfig.globalActivityConfig.refreshConfig`). Mode names come from
`res/raw/palma_systemui.json` in framework-res; the defaults from
`EACConstantDeviceConfig`: `getRefreshModeIndexDefault()` is `refresh_mode_3`
for third-party apps, `getRefreshModeIndexForOnyxOrSystemDefault()` is
`refresh_mode_4` for packages containing `com.onyx` and system apps.

| App                                                 | Mode                          | Config                                               |
| --------------------------------------------------- | ----------------------------- | ---------------------------------------------------- |
| Read Ink (default for any third-party app)          | `refresh_mode_3`, Speed       | updateMode 2, turbo 5, antiFlicker 10, gcInterval 20 |
| AOSP Settings, Launcher, Boox Settings, Calendar, … | `refresh_mode_4`, HD          | updateMode 0, turbo 0, antiFlicker 0, gcInterval 20  |
| Boox Reader                                         | `refresh_mode_4`, refresh off | the app drives the panel itself                      |

The test Palma (serial 99F2F522) has since been switched to HD for Read Ink
(`refresh_mode_4`, updateMode 0, turbo 0, antiFlicker 10, gcInterval 20, as of
2026-12-10), so checks of Speed-only behavior there (the long-scroll clean-up,
A2 dithering of `ink2` and `line`) need it switched back to Speed first, with
the owner's OK.

`TabletEACRefreshImpl.applyUpdateMode` handles the two kinds differently:

- **HD, Regal, REGAL+ (modes 0, 3, 5):** `clearAppScopeUpdate()` and a
  SurfaceFlinger debouncer (`EACUtils.applySFDebouncer`, short delay = the
  "Animation Filter Time", 50 ms by default) with waveform 5, auto. The SDM log
  shows `waveform_mode = 255`: the HAL picks the waveform per update.
- **Speed and other fast modes (1, 2, 4):** no debouncer, and
  `applyAppScopeUpdate(pkg, mode)`. Every update of the app is drawn with A2
  (`waveform_mode = 4`, flags `2000`) over a full-screen rect.

So Read Ink, left at its default, draws dialogs, text and images in 1-bit A2
with every animation frame pushed to the panel. That is a user setting, and the
app cannot change it (writing EAC config needs Onyx's system service). Users who
want Read Ink to look like Boox's own apps should pick **HD** for it in EinkWise
(Control Center > EinkWise > Refresh Mode), or long-press its icon > Optimize.

## Dark mode

Checked on the Palma (firmware `2026-06-04_00-21_4.2-rel`) on 2026-12-10, by
toggling each candidate and diffing `settings list`, `dumpsys oec_service`,
`dumpsys uimode`, `am get-config` and the SDM trace before and after. **Boox has
no dark mode an app could follow**, system-wide or per app:

- **Android's dark theme** (`uiMode` night, what Compose's
  `isSystemInDarkTheme()` reads) is hidden and locked. Boox removes the "Dark
  theme" entry from Settings, the Control Center has no dark tile, not even
  among the tiles that can be added (Accessibility and Gentle Glow are all), and
  `dumpsys uimode` shows `mNightMode=1 (no) mNightModeLocked=true`.
  `cmd uimode night yes` is refused silently, and writing `ui_night_mode` does
  nothing until a reboot. So "Use device theme" is always light on a Boox, as in
  Boox's own Clock and Calculator, which follow `uiMode` the same way.
- **AOSP color inversion** is refused by the framework. Boox Settings >
  Accessibility offers only large text, high contrast (Speed only), captions,
  touch and hold delay and NaviBall. Writing
  `accessibility_display_inversion_enabled=1` by adb changes nothing on screen,
  SurfaceFlinger's color transform stays the identity, and every process logs
  `Settings: device not support inversion, just return 0.`: Onyx's
  `Settings.Secure` returns 0 for the key, so even an app that reads it sees it
  off.
- **E-ink Center / EinkWise** (per app) has refresh, color, layout and
  "Recommend" pages (Refresh, Display, Color, Others) with no dark or invert
  item. Its color items are contrast, "Light Color Filter" (`monoLevel`), Text
  Outline, bold text, and the "App Bleaching" sliders Cover, Icon and Background
  Color. Background Color sets `paintConfig.fillEAC=true` and `fillContrast`; on
  Read Ink's dark theme at 5 it whitened the status bar strip and erased the 2
  px rule and the first hairline, and left the black page and white text. That
  is the user rewriting the app's colors on purpose, it is system-only state,
  and the app cannot read it (`oec_service` is a system service), so ink leaves
  it alone.
- **Boox Reader's "Night"** (NeoReader toolbox) is the one stock dark mode. The
  Reader draws the page white on black itself (screenshots are dark: it is not a
  compositor inversion) and, while it shows, turns the panel's night mode on:
  `EpdController.enableNightMode()`, the SurfaceFlinger transaction
  `ViewUpdateHelper.enableNightMode(enable, clear)`. Partial updates then log
  `waveform_mode = 15 ... flags = 1000` instead of `255 ... flags = 0`: the
  dark-content waveform with the REAGL-D flag (`0x1000`). Pixels are unchanged
  (a screenshot is identical), so this is not an inversion either. It turns
  night mode off when the book leaves the screen (Home draws with 255 again).
  The Control Center pulled over a night page also draws with waveform 15.

Panel night mode is global to the device and cannot be read back
(`supportNightMode()` only says whether the panel has it; the Palma does).
Turned on by adb and left on, the launcher and every other app keep drawing with
waveform 15, through the Home GC too. `clear = true` (the SDK's
`enableNightModeAndClear()`) makes the next update a full GC16 refresh
(`update_mode = 1, flags = 10001000`); `clear = false` (what the SDK's
`enableNightMode()` and `disableNightMode()` pass) only switches waveforms.

So ink follows the Reader: a window drawn in Paper's dark theme turns panel
night mode on (without a clear) while its activity is resumed, and off on pause,
when it turns light, or when it goes (`EpdSession.darkWindowShown`). Traced on
the Palma with Read Ink in Dark:
`enableNightMode -> ok reason=dark window resumed`, every update then waveform
15, flags 1000; on Home, `disableNightMode -> ok reason=dark window paused`
about 100 ms before the launcher's first update, which is waveform 255.
Switching the theme to light in the app logs `disableNightMode` and nothing
flashes. A light theme makes no night-mode call. A crash while dark would leave
it on until another app turns it off, as with the Reader.

Nothing double-inverts: Boox inverts no app's output, and Read Ink only follows
`uiMode` ("Use device theme") or the user's own Light/Dark choice, which is the
real dark-mode control on a Boox, as the Reader's Night is.

## Measuring the panel

Ghosting cannot be screen-recorded, but SurfaceFlinger's SDM HAL logs every
panel update:

```
I SDM : update_to_display[1/0] -- marker[15098] waveform_mode = 4, update_mode = 0, Rect[0 0 1648 824], flags = 2000
```

- `waveform_mode` is the hardware waveform: 1 DU, 2 GC16, 3 GC4, 4 A2, 5 AUTO, 6
  REAGL, 9 REAGL_PLUS, 15 night mode (light content on a dark page, see
  [Dark mode](#dark-mode)), 255 HAL auto (what HD apps get).
- `update_mode` 0 is partial, 1 full (a flashing refresh).
- `Rect` is `x y w h` in the panel's native landscape space, 1648x824 on the
  Palma. The portrait UI rect is `x' = 824 - (y + h)`, `y' = x`, `w' = h`,
  `h' = w` (checked with Calculator keys and corner rects).
- `flags`: `1000` a GC in HD, whether the system's (scroll end, Home) or an
  app's `applyGCOnce`, and also every night-mode partial (waveform 15; `0x1000`
  is `EINK_REAGL_MODE_REAGLD` in `ViewUpdateHelper`); `20` an app's
  `applyGCOnce` in the pre-Paper traces, taken in Speed; `2000` app-scope A2
  (Speed); `400000` seen while the IME is up. In HD the flags cannot tell an
  app's GC from the system's: ink's is the one that follows an `InkEpd`
  `applyGCOnce -> ok` line (Palma, Dec 2026: 30 ms after it).

`adb logcat -v epoch -s SDM InkEpd OnyxPowerManager` around one interaction,
with the interaction driven from the host and the host-to-device clock offset
measured first, gives an exact trace: when each update reached the panel, which
waveform, which region, and how long the screen took to settle.
`OnyxPowerManager`'s `GOING_TO_WAKEUP_FROM_IDLE` line lands about 5 ms before
the first update after a touch, so times below are measured from it. A trace
"settles" at the last update of the first burst (gaps of at most 400 ms).

A window stack change (an activity transition, a dialog or popup added or
removed) makes SurfaceFlinger recompose and log a full-screen rect, still
`update_mode = 0`: the panel only drives the pixels that changed. When only a
popup's content changes, the rect is the popup window or view.

### Golden traces: stock apps

About 60 traces of AOSP Settings, Launcher, Boox Settings, Dictionary, Calendar,
Calculator and Clock, all in HD:

| Interaction                                | Pattern                                                                                  | Settles    | Full refreshes |
| ------------------------------------------ | ---------------------------------------------------------------------------------------- | ---------- | -------------- |
| Navigate forward (Settings, Boox Settings) | W255 partials, full-screen and content rects                                             | 454–590 ms | 0              |
| Back                                       | 5–16 W255 partials                                                                       | 98–513 ms  | 0              |
| Dialog open (AOSP and kui)                 | 7–14 W255 full-screen partials, then the dialog window rect                              | 246–474 ms | 0              |
| Dialog cancel                              | 5–6 W255 partials                                                                        | 81–119 ms  | 0              |
| Radio tap in a dialog                      | the dialog window rect, then the radio list rect                                         | 73 ms      | 0              |
| Popup menu open (Launcher, Calendar)       | ~8 W255 full-screen partials, then the popup window rect                                 | 231 ms     | 0              |
| Popup menu dismiss                         | 5 W255 partials                                                                          | 69–123 ms  | 0              |
| Switch toggle (Dictionary, Calendar)       | touch partials, then the switch rect only (72x41)                                        | 106 ms     | 0              |
| Typing (Dictionary, Calendar)              | per-character partials on the field rect                                                 | 277–305 ms | 0              |
| Bottom tab switch (Calendar, Clock)        | 3–5 partials, content rect                                                               | 50–85 ms   | 0              |
| App launch from the dock                   | 13 W255 partials                                                                         | 280 ms     | 0              |
| Scroll (AOSP Settings)                     | transient A2 every ~19 ms during the drag, then one GC16 FULL (flags 1000) ~400 ms after | 1.5 s      | 1 (system)     |
| Scroll (Boox Settings)                     | 7–8 W255 partials, the list jumps one step                                               | 487–742 ms | 0              |
| Go Home                                    | GC16 FULL (flags 1000) mid-transition: "Full Refresh When Back to Home Screen"           | 1.0 s      | 1 (system)     |

37 injected Calculator taps did not trigger a GC. `gcInterval` is not a tap
count: `EACUtils.applySFDebouncer` hands it to SurfaceFlinger's debouncer
(`ViewUpdateHelper.debouncer(..., gcInterval)`), which counts the panel updates
it debounces and adds a full GC16 refresh every `gcInterval`th one (20 by
default, so a few taps of Calculator did not reach it). In Read Ink's HD mode
this counter runs whatever the app does: a full GC (`update_mode = 1`, flags
`1000`) with no `InkEpd` line before it can land on any tap, long after the last
scroll, and with the opt-in "Full refresh every N screens" on, it can come right
after the app's own GC (seen on the Palma, Dec 2026: the app's GC, then the
system's on the next navigation 1.6 s later). The app cannot read or reset the
counter (it lives in SurfaceFlinger; the setting is the user's, in E-ink
Center), so the two counters are independent: someone who wants the app's
every-N-screens refresh may want to turn the system's off, and the other way
round.

### Read Ink before and after

Read Ink used to request `applyGCOnce` plus a window redraw on every back-stack
change, filter change, theme change, article open, image load, subscribe-dialog
step and top-bar tap, and after large scrolls settled. The GC applies to the
panel's next update, which was often the old screen's last frame, so a
navigation flashed the old screen, then drew the new one in A2 after it: the "A,
white, A, black, B" sequence users saw, adding 0.4–1.1 s.

Traces on the Palma, same interactions, settle time from the touch:

| Interaction                 | Before (Speed)         | After (Speed) | After (HD)          | Stock (HD)  |
| --------------------------- | ---------------------- | ------------- | ------------------- | ----------- |
| Feeds → article list        | GC at 1097 ms, 1264 ms | no GC         | no GC, 219 ms       | 454–590 ms  |
| Article list → article      | GC at 760 ms, then A2  | no GC         | no GC, 596 ms       | 454–590 ms  |
| Back to list / to Feeds     | GC at 386–411 ms       | no GC         | no GC, 318–758 ms   | 98–513 ms   |
| Settings, Usage             | GC at 285 / 380 ms     | no GC         | no GC, 311 / 386 ms | 459–590 ms  |
| Menu open (long press)      | 15 A2 frames, 854 ms   | no GC, 849 ms | 5 partials, 886 ms  | 860 ms      |
| Menu dismiss                | 89 ms                  | 100 ms        | 130 ms              | 69–123 ms   |
| Radio dialog open / dismiss | 273 / 131 ms           | 284 / 37 ms   | 1 partial / 41 ms   | 279 / 81 ms |
| Bottom sheet open / dismiss | 830 / 148 ms           | 882 / 143 ms  | 801 / 121 ms        | n/a         |
| Switch toggle               | 148–360 ms             | 103–494 ms    | 101–102 ms          | 106 ms      |
| Large scroll                | ink GC at 1457 ms      | no GC         | system GC (1000)    | system GC   |

"Before" and "After (Speed)" are full-screen A2 updates throughout, because
Speed is app-scope A2. "After (HD)" was traced with Read Ink's per-app mode
switched to HD and then restored. In HD every update is a W255 partial, the
scroll gets the system's transient A2 and one system GC, exactly like AOSP
Settings, and ink itself makes no panel call except the REGAL toggle around
dialogs, menus and sheets. Long-press traces include the finger lifting after
the menu shows, as the Launcher's does.

These traces predate Paper. Then, ink's dialogs and sheets used full-screen
windows (so they could keep clear of the keyboard themselves), so a change
inside an open dialog (typing, a radio tap) logged a full-screen rect where a
stock dialog logs its own box. Paper has no sheets, and draws every menu, dialog
and toast in a window exactly the size of its border box (Paper section 7), so a
change inside a dialog should now log the dialog's own box, as a stock dialog's
does. Re-trace with `adb logcat -s SDM` to confirm on the panel.

### Page turns

Read Ink turns pages in its lists instead of scrolling (Paper 4.18): a turn is
one jump, never an animated scroll. Traced on the Palma in HD with
`adb logcat -s SDM`, on an article list, Dec 2026:

| Turn                            | Panel                                                                                                |
| ------------------------------- | ---------------------------------------------------------------------------------------------------- |
| Volume down / up                | one W255 partial (`waveform_mode = 255, update_mode = 0`)                                            |
| Page Down / Page Up             | one W255 partial                                                                                     |
| Horizontal swipe                | W255 partials only (3 for a slow test swipe before ink stopped drawing swipes as presses, see below) |
| Vertical swipe (the list fixed) | 2 A2 frames (`waveform_mode = 4`), a GC (`update_mode = 1`) 1.1 s after the lift, a W255 partial     |

The vertical swipe's A2 and GC come from the framework, not from Read Ink:
Onyx's scroll handling for non-Onyx apps reacts to a vertical drag past the
touch slop with a transient fast mode, and clears it with a GC after the finger
lifts, whether or not anything scrolled. Horizontal drags, keys and taps do not
trigger it. That row was traced before ink opted out of it; Read Ink no longer
gets it (below).

**Opting a window out.** Onyx's own apps never get this because
`OnyxScrollRefreshManager` skips any package whose name contains `com.onyx`;
their code does nothing about it. The manager also ignores a touch outside the
window's `ViewRootImpl.topScrollBounds`, a hidden field that `performTraversals`
sets once, to the root view's visible rect, at the first focused traversal while
it is null, and never again. `:ink` sets it to an empty `Rect` (exempting
`Landroid/view/ViewRootImpl;` from the hidden API policy) while a window shows
paged content, and puts the old value back when the content goes or the user
turns paging off, so continuous scrolling keeps the system's A2. Dialogs and
menus still scroll, so they are left alone. Traced on the Palma in HD, Dec 2026:
a vertical swipe turn is W255 partials only, with no `beforeScroll` in logcat;
with paging off the same swipe gets `beforeScroll`, two A2 frames and a GC 1.1 s
after the lift, as before.

A slow swipe used to press the row under the finger before it passed the touch
slop (a press shows after Compose's 100 ms tap timeout inside a scrolling list),
so it drew the row inverted, the turn, and the row released. Ink now draws a
press only once it is surely one (on release as a tap, or held past the
long-press timeout), so a swipe draws only the turn.

The reader (Dec 2026, Palma, HD) turns the same way. Counted with
`dumpsys gfxinfo` (frames the app drew) next to the SDM trace:

| Reader turn                         | App frames | Panel                                                       |
| ----------------------------------- | ---------- | ----------------------------------------------------------- |
| Native renderer, volume key         | 1          | one W255 partial                                            |
| WebView renderer, volume key or tap | 3-4        | two W255 partials about 200 ms apart, no full refresh       |
| Either, with "Full refresh every 5" | as above   | a GC (`update_mode = 1`) on every fifth screen or page turn |

A WebView moved by its parent draws the new page whole in its first frame (a
screen recording shows it complete); Chromium then posts two or three more
frames as its raster tiles settle, with the same pixels, which the panel merges
into a second update that changes nothing visible.
`WebView.enableSlowWholeDocumentDraw()` did not reduce them. The SDM trace also
shows the status bar's own updates (its Wi-Fi icon), so count app frames when a
turn's update count matters.

**System gestures.** Boox's gesture navigation is its own, in SystemUI's
`TouchInteractionService` (`system_navigation_mode_key=gesture`; Android's own
navigation mode stays three-button and no bottom gesture inset is reported). It
watches every touch through a gesture monitor named `swipe-up`: a horizontal
swipe in from either side edge goes back (`SideSlideInputConsumer`, the edge
strip about 38 px wide on a Palma), and swipes up from the bottom edge, in three
zones, are the user's configured actions (app switcher, home, ...). The app sees
the touch until the monitor recognizes its gesture and calls `pilferPointers`;
the window then gets a cancel. Compose stands for that cancel with a lift whose
change is already consumed, which ink's swipe detector treats as no turn, so a
back gesture navigates without first turning the page. The monitor also skips a
touch that starts in a region the app excludes with
`View.setSystemGestureExclusionRects`.

Android eats the first Page Down or Page Up after a touch to leave touch mode
(`ViewRootImpl`'s `checkForLeavingTouchModeAndConsume`, before any view sees the
key); it drew one partial update and turned nothing. The volume keys are not
navigation keys and always reach the app.

## Compose implications

Compose renders an entire window into one `AndroidComposeView`. Onyx's
per-`View` APIs therefore apply to a whole window, not to a single composable,
and a Compose window's damage is the whole window: a dialog or popup only stays
region-limited by being its own, content-sized window.

The policy ink follows, grounded in the traces above:

- **Navigation and content changes** (push, pop, tabs, filters, theme, article
  open, image loads, dialog steps): no app-driven refresh. The framework and the
  user's per-app settings (refresh mode, tap-count GC, Home refresh, Smart
  Button) handle ghosting, as they do for Boox's own apps.
- **Dialogs, menus, toasts:** each its own window, exactly the size of its
  border box, static: no dim, no shadow, no enter or exit animation, a flat box
  with a border. No refresh on show or dismiss. REGAL off while they show, as
  kui dialogs do; harmless, and only effective in a REGAL mode. There are no
  sheets.
- **Scrolling:** nothing by default in HD or Regal, where the framework's scroll
  handling covers every touch scroll. In app-scope Speed
  (`getFastModeIndex() == 2`), where nothing else cleans up, "Clean up after
  long scrolls" defaults on: one full refresh once the panel is idle after a
  scroll of more than a screen (`Modifier.cleanUpAfterLongScroll`). It defaults
  off in every other mode; a user who turns it on gets it in every mode
  (`LongScrollCleanup.Always`).
- **Page turns** (Paper 4.18): one jump (`scrollToItem`, `scrollTo`), drawn as
  one partial update, with no refresh of ink's own. "Full refresh every N
  screens" counts turns as screens. The system's scroll handling (A2 during a
  vertical drag, a GC after) is turned off for a window while it shows paged
  content ([Page turns](#page-turns)).
- **Switches, radios, text entry, pressed states:** nothing.
- **Dark theme:** panel night mode on, without a clear, while a window drawn in
  Paper's dark theme is in a resumed activity; off on pause, on turning light,
  and when the window goes, as the Reader does in its Night (see
  [Dark mode](#dark-mode)). No refresh either way.
- **An explicit full refresh** ("Refresh screen" in an overflow menu or the
  E-ink display settings, or the opt-in "Full refresh every N screens" counter,
  off by default): only after the new content has drawn and the panel is idle
  (`waitForUpdateFinished`, then `applyGCOnce` and a redraw). A GC issued before
  the destination's first frame is what produced the flash sequence above.
- **Experiment, "Flash new popups once"** (off by default): one GC limited to a
  new popup's rectangle, once the popup is on the panel and at rest.
  `applyGCOnce` cannot do this: it applies to the panel's next update, and a new
  window's first updates are the compositor's full-screen recompositions, so the
  GC flashed the whole screen before the popup had reached the panel (Palma, Dec
  2026: `applyGCOnce` 120 ms after the menu showed, then a full-screen GC, then
  the menu in the next partial). Instead the popup waits 250 ms after its first
  draw (longer while it moves, its insets animate, or a focused field waits for
  the keyboard, which on the Palma comes up about 600 ms after a dialog and then
  moves it), waits for the panel to finish, and calls
  `ViewUpdateHelper.refreshScreen(left, top, width, height, UI_GC_MODE)` on its
  window's screen rectangle. SurfaceFlinger refreshes that rectangle from what
  is on screen
  (`I SurfaceFlinger: refresh screen (...) waveform_mode 2 flags 0x1000`; there
  is no `SDM update_to_display` line for it), and `InkEpd` logs
  `refreshScreen GC [left,top widthxheight]` in portrait screen pixels. The
  `View` overload measures the view in its own window, which would put a popup's
  rectangle at the screen's corner.

The E-ink display settings page says which mode the app is in (from
`InkDisplay.refreshMode()`) and recommends HD. Where a way to open E-ink Center
is confirmed (`InkDisplay.canOpenRefreshSettings`), it offers an "Open E-ink
Center" row that calls `InkDisplay.openRefreshSettings()`; no intent is
confirmed yet, so for now the row is plain text that says where the setting is.

App code never calls `EpdController` directly.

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
- `android/onyx/optimization/OnyxScrollRefreshManager.java`,
  `impl/TabletEACRefreshImpl.java`, `EACUtils.java`: per-app scroll handling,
  refresh modes and the debouncer
- `com/onyx/android/sdk/kui/utils/FastModeController.java`,
  `OnyxLinearSnapHelper.java`, `kui/dialog/OnyxBaseDialog.java`: the idioms
- `android/onyx/ViewUpdateHelper.java`: constants and SurfaceFlinger
  transactions
- `android/view/ViewRootImpl.java` (`addEpdc`, `deliverInputEvent`): per-frame
  waveform plumbing
