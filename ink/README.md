# ink

An e-ink design system for Jetpack Compose, built for Onyx Boox devices.

`ink` is a small component library on Compose Foundation, with an API shaped
like Material 3 (`InkTheme.colors`, `Text`, `Button`, `Scaffold`, ...), but with
e-ink idioms built in: a monochrome palette, borders instead of shadows, no
animation, and automatic control of the e-ink panel's refresh modes. It does not
depend on any Material artifact.

On Boox devices it drives the panel through the Onyx SDK
(`com.onyx.android.sdk:onyxsdk-device`). On any other device the panel calls are
no-ops, so the same UI runs on phones and emulators.

The behaviors under [E-ink behavior](#e-ink-behavior) mirror how Onyx's own
framework and stock apps drive the panel: a fast waveform while content moves,
one full flash once it settles or the screen changes, and REGAL off under
dialogs.

## Setup

```kotlin
// settings.gradle.kts
dependencyResolutionManagement {
  repositories {
    maven("https://repo.boox.com/repository/maven-public/") {
      content { includeGroup("com.onyx.android.sdk") }
    }
  }
}

// build.gradle.kts
dependencies { implementation(project(":ink")) }
```

The Onyx SDK's manifest sets `android:label="@string/app_name"` on
`<application>`. If the app's label is a different resource, add
`tools:replace="android:label"` to its `<application>` element.

Wrap the app's content in `InkTheme`:

```kotlin
setContent {
  InkTheme(colors = if (dark) darkInkColors() else lightInkColors()) {
    Scaffold(topBar = { TopAppBar(title = { Text("Inbox") }) }) { padding ->
      LazyColumn(contentPadding = padding) { /* ... */ }
    }
  }
}
```

## Theme

| API                                                                          | Notes                                                                                                                                                                                                                                                                         |
| ---------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `InkTheme(colors, typography, shapes)`                                       | Nest it to override part of the theme; parameters default to the enclosing values.                                                                                                                                                                                            |
| `InkTheme.colors` / `.typography` / `.shapes`                                | Read the current values, like `MaterialTheme`.                                                                                                                                                                                                                                |
| `InkColors`, `lightInkColors()`, `darkInkColors()`                           | Material role names that make sense on a grayscale panel: `background`, `surface`, `surfaceVariant`, `primary`, `inverseSurface`, `outline`, `outlineVariant`, `error`, `disabled`, and their `on*` pairs. Grays sit on exact panel levels. Dark is inverted black and white. |
| `InkTypography`                                                              | Material's 15 roles and sizes, one weight step heavier. `withFontFamily()` and `map()` restyle every role.                                                                                                                                                                    |
| `InkShapes`                                                                  | `extraSmall` to `extraLarge`, 2 to 12 dp radii.                                                                                                                                                                                                                               |
| `LocalContentColor`, `LocalTextStyle`, `ProvideTextStyle`, `contentColorFor` | Content color and text style propagation, set by containers.                                                                                                                                                                                                                  |

## Components

| Component                                                                       | E-ink behavior                                                                                                                                                                 |
| ------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `Text`, `Icon`                                                                  | Default to `LocalContentColor`; no alpha de-emphasis.                                                                                                                          |
| `Surface` (plain and clickable)                                                 | Optional `border` replaces elevation.                                                                                                                                          |
| `Button`, `OutlinedButton`, `TextButton`                                        | Gray disabled states instead of alpha; no shape change on press.                                                                                                               |
| `IconButton`                                                                    | Pressed state is a solid inverted disc.                                                                                                                                        |
| `OutlinedIconButton`                                                            | Opaque disc with a hairline ring, legible over images.                                                                                                                         |
| `IconToggleButton`                                                              | Checked is a solid inverted disc, so state never depends on color.                                                                                                             |
| `OutlinedCard` (plain and clickable)                                            | Hairline border on the surface color instead of elevation or a tonal fill.                                                                                                     |
| `FloatingActionButton`, `ExtendedFloatingActionButton`                          | 2 dp border instead of a shadow.                                                                                                                                               |
| `Scaffold`, `FabPosition`                                                       | Bars and the button appear instantly.                                                                                                                                          |
| `TopAppBar`                                                                     | Flat, hairline bottom divider, never collapse or recolor on scroll.                                                                                                            |
| `HorizontalDivider`, `VerticalDivider`                                          | One physical pixel by default.                                                                                                                                                 |
| `Dialog`, `AlertDialog`, `BasicAlertDialog`                                     | No window animation or dim; REGAL off while showing.                                                                                                                           |
| `DropdownMenu`, `DropdownMenuItem`                                              | Bordered card in a popup; no scale or fade; REGAL off while open.                                                                                                              |
| `ModalBottomSheet`, `SheetState`, `rememberModalBottomSheetState`               | Appears at full height instantly; no slide, drag or dim; REGAL off while showing. A hoisted `rememberModalBottomSheetState()` starts hidden; the default state starts visible. |
| `Switch`, `RadioButton`, `FilterChip`                                           | Thumb, dot and check appear instantly in their final state.                                                                                                                    |
| `TextField`, `OutlinedTextField`, `SecureTextField`, `OutlinedSecureTextField`  | `TextFieldState` or `value`/`onValueChange`; static label; non-blinking cursor; errors shown by weight and a mark. `TextField(showIndicator = false)` drops the underline.     |
| `NavigationBar`, `NavigationBarItem`                                            | Selection is an inverted pill and a bold label; hairline top divider.                                                                                                          |
| `Badge`, `BadgedBox`                                                            | Black dot or pill with a surface-colored ring; no red.                                                                                                                         |
| `CircularProgressIndicator`                                                     | Determinate only, moving in 10 coarse steps with no animation.                                                                                                                 |
| `LoadingIndicator`                                                              | A static hourglass glyph where other systems spin.                                                                                                                             |
| `PullToRefreshBox`                                                              | Content does not follow the finger; a static indicator appears once past the threshold.                                                                                        |
| `PullToRefreshDefaults.Indicator(progress, isRefreshing)`, `IndicatorContainer` | For an app's own pull gesture: a fixed disc whose ring fills in steps, then a static glyph; or the bare disc for a custom glyph.                                               |

Only components an app built on `ink` has needed are included. Add new ones in
the same style rather than reaching for Material. Likewise, `OutlinedCard`,
`FilterChip`, `Switch`, `RadioButton`, `DropdownMenuItem` and the text fields
take no color parameters and use the theme's roles until an app needs more.

Press feedback inverts the pressed element, so clip a custom clickable to its
shape before `Modifier.clickable` (otherwise its square corners invert too). Two
indications that share one interaction source cancel out where they overlap: a
switch or radio button inside a pressable row should be display-only
(`onCheckedChange = null`) rather than share the row's source.

## E-ink behavior

Most behavior is automatic.

- **Static press feedback.** `InkTheme` replaces the ripple with an indication
  that draws the pressed element inverted, instantly, for at least 80 ms. Pure
  black and white changes are what the panel draws fastest. Below API 29, which
  lacks the difference blend mode, the pressed element is shaded gray instead.
- **No overscroll stretch.** `InkTheme` disables the overscroll effect.
- **Fast mode while scrolling.** The outermost `InkTheme` in a window installs a
  nested scroll connection that sees every scrollable inside it (lazy lists,
  scrolling columns, pagers). Once content moves 5 px it calls
  `applyTransientUpdate(ANIMATION_QUALITY)`; when the gesture and fling end and
  1 s passes without motion it calls `clearTransientUpdate(false)` and
  `applyGCOnce()` to clear the ghosting. After a move shorter than 200 dp it
  calls `clearTransientUpdate(true)` without the flash. Motion that stops
  without a reported end (a fling cancelled by a programmatic scroll, a list
  removed mid-fling) settles after 3 s. Flings less than 1 s apart settle once,
  after the last. Motion that resumes within 1.5 s of a settle waits 2 s for its
  own settle, so later flings in a run merge more readily; the first fling of
  the run has flashed already. If a persistent fast mode is already on (the
  app's Boox E-ink setting or the user's system-wide fast mode), it leaves the
  waveform alone for that gesture but still flashes once after a large move,
  since nothing else clears that ghosting. If Boox's own scroll handling has the
  panel in a transient fast mode, it does nothing for that gesture: Boox leaves
  that mode and refreshes the panel itself when the scroll ends. A
  `PullToRefreshBox` pull is not counted as motion. Dialogs, menus and sheets
  install the same connection for their own windows. Programmatic scrolls
  (`scrollToItem`) are not observed; pair them with a full refresh.
- **Dialogs fit the screen.** Every `AlertDialog` and `BasicAlertDialog` has the
  same width (the window less 24 dp on each side, up to 560 dp) and keeps 24 dp
  clear of the system bars and the keyboard; an `AlertDialog`'s `text` shrinks
  first, so give a tall body a scrollable container.
- **REGAL off for transient windows.** REGAL is on by default. Like Onyx's own
  dialogs, ink's dialogs, menus and sheets call `disableRegal()` when the first
  one shows and `enableRegal()` shortly after the last one closes.
- **Full refreshes end fast mode.** A full refresh first clears any fast mode
  held by motion (`clearTransientUpdate(false)` then `applyGCOnce()`, as Onyx's
  snap helper does) and cancels that motion's settle, so navigating right after
  a scroll flashes once.
- **Coalesced full refreshes.** A request within 300 ms of the previous flash is
  deferred to the end of that window, not dropped; requests deferred together
  share one flash.
- **System bars follow the theme.** The activity window and ink's dialogs and
  sheets get status and navigation bar icons that contrast with
  `InkColors.background`, with no translucent system scrim.

For app-level moments (navigation, page turns, large images), use the small
public API:

```kotlin
// Flash once after the current screen changes and has been drawn.
FullRefreshEffect(backStack.last())

// Skip changes that should not flash, such as a loading placeholder.
FullRefreshEffect(page.id, page.content, enabled = page.content !is Loading)

// Or steer the panel directly.
val display = LocalInkDisplay.current
display.requestFullRefresh()
scope.launch {
  display.awaitUpdateFinished() // before dismissing a progress dialog
  dismiss()
}
```

Motion that Compose scrolling does not see (a `WebView`, drags, swipe actions,
pinch zoom) can drive the same fast mode and settle refresh:

```kotlin
val display = LocalInkDisplay.current
webView.setOnScrollChangeListener { _, _, y, _, oldY ->
  display.reportMotion((y - oldY).toFloat())
}
// On ACTION_UP / ACTION_CANCEL, or when a drag ends:
display.reportMotionEnded()
```

For content moved by pinch zoom or pan, `ReportMotionEffect` reports changes in
its bounds and ends the motion once they stay still for 300 ms:

```kotlin
ReportMotionEffect(enabled = isImageLoaded) { zoomState.transformedContentBounds }
```

`LocalInkDisplay.current.isEink` tells whether a Boox panel is present.

Compose's own `Dialog` or `Popup` gets this behavior only if its content is
wrapped in its own `InkTheme`; ink's `Dialog` (with `transient = false` for
windows that are content, such as a full-screen image viewer), dialogs, menus
and sheets set it up themselves.

## Observability

Ghosting cannot be screen-recorded, so every panel call ink makes is logged at
debug level under the tag `InkEpd`, with the reason it was made:

```sh
adb logcat -s InkEpd
# InkEpd: device manufacturer=ONYX brand=ONYX onyx=true board=bengal device=SDM backend=SDMDevice hiddenApiExempt=true blocked=[] eink=true
# InkEpd: isInFastMode -> ok reason=motion
# InkEpd: fastMode = Off reason=motion
# InkEpd: applyTransientUpdate(ANIMATION_QUALITY) -> ok reason=motion
# InkEpd: clearTransientUpdate(false) -> ok reason=motion settled
# InkEpd: applyGCOnce -> ok reason=motion settled
# InkEpd: disableRegal -> ok reason=dialog shown
# InkEpd: enableRegal -> ok reason=dialog dismissed
```

Each call logs `-> ok` (made, no failure reported), `-> FAILED` (threw, or the
SDK reported failure), or `-> SKIPPED` with the reason: `no Onyx panel` on other
devices, so the idioms can be checked on an emulator too, or `blocked` when the
framework method behind it is unreachable.

Ink detects the panel once, on a background thread at process start (from a
content provider in its manifest). On a Boox, loading the Onyx SDK there logs a
burst of expected errors from the SDK's `ReflectUtil`, on a thread named
`InkEpdDetect`: `reflect bootstrap failed` (`VMRuntime.setHiddenApiExemptions`,
which ink replaces with HiddenApiBypass) and `ClassNotFoundException` stack
traces for `android.onyx.handwriting.*` classes that ink never uses. They are
harmless; the `InkEpd` detection line that follows is what counts.

The panel methods are hidden framework APIs (`android.onyx.ViewUpdateHelper`).
Onyx's apps are system apps; a normal app is denied them on Android 9 and later,
and the SDK then silently does nothing. On Onyx devices ink exempts the Onyx and
`View` signatures from the hidden API policy with
[HiddenApiBypass](https://github.com/LSPosed/AndroidHiddenApiBypass) before the
SDK loads, resolves each method itself, and logs a warning naming any that stay
unreachable. A Boox whose board the SDK does not recognize (backend
`BaseDevice`, where every call does nothing) is treated as having no panel; on
one where every method is unreachable, every call is skipped as `blocked` and
`isEink` is false.

## Module rules

- Compose Foundation, UI and Runtime, plus androidx.core, the Onyx SDK and
  HiddenApiBypass. No Material, Material 3 or material-icons dependency; the few
  glyphs components need are drawn in `internal/InkGlyphs.kt`.
- Apps never call `EpdController`. The Onyx SDK stays behind the internal `Epd`
  interface in `internal/epd`, and every call is wrapped so a firmware change
  cannot crash the app.
- Original code only, with no code from Read You or from decompiled Onyx apps,
  so the module can be extracted and relicensed.
- Explicit API mode; every public declaration documents its e-ink behavior.

## Development

```sh
mise x -- ./gradlew :ink:assembleDebug :ink:testDebugUnitTest
```

The unit tests run on Robolectric with a fake panel and check the idioms end to
end: a swipe on a `LazyColumn` enters fast mode and flashes once after settling,
small or abandoned motion still settles, dialogs turn REGAL off, taps inside a
bottom sheet do not close it, and `FullRefreshEffect` flashes only on change.
One test runs on API 28 for the press feedback fallback.
