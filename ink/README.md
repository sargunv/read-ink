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

Background on how Boox refreshes the panel, and where the idioms below come
from, is in [docs/boox-epd.md](../docs/boox-epd.md).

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

Wrap the app's content in `InkTheme`:

```kotlin
setContent {
  InkTheme(colors = if (dark) darkInkColors() else lightInkColors()) {
    Scaffold(topBar = { TopAppBar(title = { Text("Feeds") }) }) { padding ->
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

| Component                                                                      | E-ink behavior                                                                           |
| ------------------------------------------------------------------------------ | ---------------------------------------------------------------------------------------- |
| `Text`, `Icon`                                                                 | Default to `LocalContentColor`; no alpha de-emphasis.                                    |
| `Surface` (plain and clickable)                                                | Optional `border` replaces elevation.                                                    |
| `Button`, `OutlinedButton`, `TextButton`                                       | Gray disabled states instead of alpha; no shape change on press.                         |
| `IconButton`                                                                   | Pressed state is a solid inverted disc.                                                  |
| `FloatingActionButton`, `ExtendedFloatingActionButton`                         | 2 dp border instead of a shadow.                                                         |
| `Scaffold`, `FabPosition`                                                      | Bars and the button appear instantly.                                                    |
| `TopAppBar`, `LargeTopAppBar`                                                  | Flat, hairline bottom divider, never collapse or recolor on scroll.                      |
| `HorizontalDivider`, `VerticalDivider`                                         | One physical pixel by default.                                                           |
| `AlertDialog`, `BasicAlertDialog`                                              | No window animation or dim; REGAL while showing.                                         |
| `DropdownMenu`, `DropdownMenuItem`                                             | Bordered card in a popup; no scale or fade; REGAL while open.                            |
| `ModalBottomSheet`, `SheetState`, `rememberSheetState`                         | Appears at full height instantly; no slide, drag or dim; REGAL while showing.            |
| `Switch`, `RadioButton`, `FilterChip`                                          | Thumb, dot and check appear instantly in their final state.                              |
| `TextField`, `OutlinedTextField`, `SecureTextField`, `OutlinedSecureTextField` | `TextFieldState`-based; static label above; non-blinking cursor; errors shown by weight. |
| `NavigationBar`, `NavigationBarItem`                                           | Selection is an inverted pill and a bold label; hairline top divider.                    |
| `Badge`, `BadgedBox`                                                           | Black dot or pill with a surface-colored ring; no red.                                   |
| `LinearProgressIndicator`, `CircularProgressIndicator`                         | Determinate only, moving in 10 coarse steps with no animation.                           |
| `LoadingIndicator`                                                             | A static hourglass glyph where other systems spin.                                       |
| `PullToRefreshBox`                                                             | Content does not follow the finger; a static indicator appears once past the threshold.  |

Only components an app built on `ink` has needed are included. Add new ones in
the same style rather than reaching for Material.

## E-ink behavior

Most behavior is automatic.

- **Static press feedback.** `InkTheme` replaces the ripple with an indication
  that draws the pressed element inverted, instantly, for at least 80 ms. Pure
  black and white changes are what the panel draws fastest.
- **No overscroll stretch.** `InkTheme` disables the overscroll effect.
- **Fast mode while scrolling.** The outermost `InkTheme` in a window installs a
  nested scroll connection that sees every scrollable inside it (lazy lists,
  scrolling columns, pagers). Once content moves 5 px it calls
  `applyTransientUpdate(ANIMATION_QUALITY)`; when the gesture and fling end and
  1 s passes without motion it calls `clearTransientUpdate(false)` and
  `applyGCOnce()` to clear the ghosting. If the user or system already runs a
  fast mode (`isInFastMode`, `isInAppFastMode`, `isInSystemFastMode`) it backs
  off for that gesture. Dialogs, menus and sheets install the same connection
  for their own windows. Programmatic scrolls (`scrollToItem`) are not observed;
  pair them with a full refresh.
- **REGAL for transient windows.** Dialogs, menus and sheets call
  `enableRegal()` when shown and `disableRegal()` shortly after they close,
  reference-counted across windows.
- **Coalesced full refreshes.** Full refresh requests within 300 ms of each
  other produce one flash.

For app-level moments (navigation, page turns, large images), use the small
public API:

```kotlin
// Flash once after the current screen changes and has been drawn.
FullRefreshEffect(backStack.last())

// Or steer the panel directly.
val display = LocalInkDisplay.current
display.requestFullRefresh()
scope.launch {
  display.awaitUpdateFinished() // before dismissing a progress dialog
  dismiss()
}
```

`LocalInkDisplay.current.isEink` tells whether a Boox panel is present.

## Observability

Ghosting cannot be screen-recorded, so every panel call ink makes is logged at
debug level under the tag `InkEpd`, with the reason it was made:

```sh
adb logcat -s InkEpd
# InkEpd: applyTransientUpdate(ANIMATION_QUALITY) reason=scroll
# InkEpd: clearTransientUpdate(false) reason=scroll settled
# InkEpd: applyGCOnce reason=scroll settled
# InkEpd: enableRegal reason=dialog shown
```

On devices without an Onyx panel the same lines appear with
`skipped (no Onyx panel)`, so the idioms can be checked on an emulator too.

## Module rules

- Compose Foundation, UI and Runtime only. No Material, Material 3 or
  material-icons dependency; the few glyphs components need are drawn in
  `internal/InkGlyphs.kt`.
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
dialogs hold REGAL, and `FullRefreshEffect` flashes only on change.
