# ink

An e-ink design system for Jetpack Compose, built for Onyx Boox devices.

`ink` is a small component library on Compose Foundation implementing **Paper**,
an e-ink design system that treats the screen as a printed page you can touch:
content is never boxed, type and whitespace carry the hierarchy, and controls
look the way they do on Kindle, Kobo and reMarkable. The full spec, with every
token and component size, is [docs/paper.md](../docs/paper.md). The API is
shaped like Material 3 (`InkTheme.colors`, `Text`, `LocalContentColor`, ...),
but the components and visuals come from Paper. It does not depend on any
Material artifact.

> **Transition.** Paper is being built in `dev.sargunv.ink` (so far: the theme,
> tokens, fonts, `Text`, `Icon` and the layout primitives). The previous
> components live in `dev.sargunv.ink.legacy` (see
> [Legacy components](#legacy-components)) until every screen of the app has
> moved. The e-ink panel layer (`InkDisplay`, `LocalInkDisplay`,
> `dev.sargunv.ink.internal.epd`, the window setup and the press indication in
> `dev.sargunv.ink.internal`) is shared by both.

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
  InkTheme(colors = if (dark) darkInk() else lightInk()) {
    Box(Modifier.fillMaxSize().background(InkTheme.colors.paper)) {
      Text("Technology", style = InkTheme.type.title)
    }
  }
}
```

## Paper theme and tokens

| API                                                          | Notes                                                                                                                                                                                                                                                                                         |
| ------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `InkTheme(colors, type, stroke)`                             | Nest it to override part of the theme; parameters default to the enclosing values. Draws nothing: give screens a `paper` background.                                                                                                                                                          |
| `InkTheme.colors` / `.type` / `.stroke` / `.space` / `.size` | Read the current values, like `MaterialTheme`.                                                                                                                                                                                                                                                |
| `InkColors`, `lightInk()`, `darkInk()`                       | `ink`, `ink2` (secondary text), `line` (hairlines), `rule` (under bars), `paper`, `wash` (empty image slots), all on panel gray levels. Dark is a straight inversion with dim hairlines. `inverted()` gives the colors inside a pressed element.                                              |
| `InkType`                                                    | Paper's roles: reading (`title`, `head`, `headRead`, `group`, `entry`, `body`, `dek`, `display`) and interface (`rowTitle`, `item`, `label`, `action`, `divider`, `meta`, `source`, `tool`, `caption`, `aa`), plus `codeText`. Families are injected; `boldShift` for a reader's bolder text. |
| `InkFonts`                                                   | The bundled families (see [Fonts](#fonts)).                                                                                                                                                                                                                                                   |
| `InkStroke`, `InkStroke.forDensity()`                        | Hairline, rule, tab underline and icon strokes in whole device pixels (1, 2, 6, 3 on a Palma), with `Dp` getters for layout.                                                                                                                                                                  |
| `InkSpace`, `InkSize`                                        | Gutter 24, rule overhang 12 and the other spacings; targets, bars, rows and controls, and glyph sizes that land on whole pixels.                                                                                                                                                              |
| `LocalIconStroke`                                            | The bar-size glyph stroke in px, for icon sets.                                                                                                                                                                                                                                               |
| `LocalContentColor`, `LocalTextStyle`, `ProvideTextStyle`    | Content color and text style propagation. The default style is `type.item`.                                                                                                                                                                                                                   |
| `InvertedScope(inverted)`                                    | Draws a pressed element's content in paper on ink, without blending.                                                                                                                                                                                                                          |
| `Text`, `Icon`                                               | Read the theme. `Icon` draws an `ImageVector` at `size.icon` (24 grid units of whole pixels) unless told otherwise, and redraws `InkIcons` glyphs with whole-pixel strokes for the screen's grid.                                                                                             |
| `InkIcons` (`dev.sargunv.ink.icons`)                         | Paper's 69 glyphs as `ImageVector`s, 1.5-unit stroke on a 24-unit grid. Generated from `tools/icons/svg/` by `tools/icons/generate.py` (see its docstring to add a glyph); don't edit `InkIcons.kt` by hand.                                                                                  |

## Layout primitives

| API                                   | Use                                                                                                                                                               |
| ------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Modifier.pixelSnap(minHeight)`       | A row's minimum height rounded up to whole device pixels (Compose rounds to nearest), so every hairline after it lands on a pixel.                                |
| `Modifier.rowBoundary()`              | Registers a visible row's edges in the window's `LocalRowBoundaries`, so a popup can move its top edge to a boundary between rows (`RowBoundaries.snapUp`).       |
| `Modifier.invertedBlock(inverted, …)` | A pressed or selected row's block within its rule extent, covering its own hairline and the previous row's. Pair it with `InvertedScope` and `indication = null`. |
| `Modifier.touchTarget(48.dp)`         | Grows a control to a 48 dp touch target without drawing anything.                                                                                                 |

## Legacy components

The pre-Paper API, in `dev.sargunv.ink.legacy`. Do not use it for new screens.

### Theme

| API                                                                          | Notes                                                                                                                                                                                                                                                                         |
| ---------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `InkTheme(colors, typography, shapes)`                                       | Nest it to override part of the theme; parameters default to the enclosing values.                                                                                                                                                                                            |
| `InkTheme.colors` / `.typography` / `.shapes`                                | Read the current values, like `MaterialTheme`.                                                                                                                                                                                                                                |
| `InkColors`, `lightInkColors()`, `darkInkColors()`                           | Material role names that make sense on a grayscale panel: `background`, `surface`, `surfaceVariant`, `primary`, `inverseSurface`, `outline`, `outlineVariant`, `error`, `disabled`, and their `on*` pairs. Grays sit on exact panel levels. Dark is inverted black and white. |
| `InkTypography`                                                              | Material's 15 roles and sizes, one weight step heavier. `withFontFamily()` and `map()` restyle every role.                                                                                                                                                                    |
| `InkShapes`                                                                  | `extraSmall` to `extraLarge`, 2 to 12 dp radii.                                                                                                                                                                                                                               |
| `LocalContentColor`, `LocalTextStyle`, `ProvideTextStyle`, `contentColorFor` | Content color and text style propagation, set by containers.                                                                                                                                                                                                                  |

### Components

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
| `Dialog`, `AlertDialog`, `BasicAlertDialog`                                     | Own window with no animation or dim, so opening and closing redraw only what changed; REGAL off while showing; no full refresh.                                                |
| `DropdownMenu`, `DropdownMenuItem`                                              | Bordered card in a content-sized popup window; no scale or fade; REGAL off while open; no full refresh.                                                                        |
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
- **Refreshing is left to the system.** Ink requests no full refresh on its own:
  not on navigation, dialogs, menus, sheets, scrolling or content changes, and
  it does not switch waveforms while content moves. Onyx's framework already
  handles every touch scroll (a transient fast mode, then one full refresh when
  the app's mode asks for it), and the user's per-app E-ink settings (refresh
  mode, full refresh every N taps, the Smart Button) deal with ghosting. Panel
  traces of Boox's own apps show the same.
- **Dialogs fit the screen.** Every `AlertDialog` and `BasicAlertDialog` has the
  same width (the window less 24 dp on each side, up to 560 dp) and keeps 24 dp
  clear of the system bars and the keyboard; an `AlertDialog`'s `text` shrinks
  first, so give a tall body a scrollable container.
- **Static transient windows.** Dialogs, menus and sheets are their own windows
  with no animation, dim or shadow, so showing or closing one changes only the
  pixels it covers, as with Onyx's own dialogs. Like Onyx's kui dialogs, they
  call `disableRegal()` when the first one shows and `enableRegal()` shortly
  after the last one closes; this only matters for apps in a REGAL refresh mode.
- **System bars follow the theme.** The activity window and ink's dialogs and
  sheets get status and navigation bar icons that contrast with
  `InkColors.background`, with no translucent system scrim.

For the rare moment an app really needs to steer the panel, there is a small
public API:

```kotlin
val display = LocalInkDisplay.current

// A user-invoked "Refresh screen" action, or an opt-in "full refresh every N
// pages" setting. Never for navigation or ordinary content changes.
Button(onClick = { display.requestFullRefresh() }) { Text("Refresh screen") }

// Before dismissing a progress dialog, so it does not vanish mid-update.
scope.launch {
  display.awaitUpdateFinished()
  dismiss()
}
```

`requestFullRefresh()` waits until the current content has been drawn and the
panel is idle, then flashes once (`applyGCOnce` plus a window redraw), so it
never flashes a screen that is going away. Requests made while one waits share
it.

The app's per-app refresh mode matters more than anything ink can do. Boox gives
third-party apps "Speed" by default, which draws every update with the 1-bit A2
waveform; Boox's own apps run in "HD". Suggest HD to users (Control Center >
EinkWise > Refresh Mode) if the app should look like the stock apps.

`LocalInkDisplay.current.isEink` tells whether a Boox panel is present.

Compose's own `Dialog` animates and dims the screen; use ink's `Dialog` (with
`transient = false` for windows that are content, such as a full-screen image
viewer), dialogs, menus and sheets, which set themselves up.

## Observability

Ghosting cannot be screen-recorded, so every panel call ink makes is logged at
debug level under the tag `InkEpd`, with the reason it was made:

What the panel itself did is in SurfaceFlinger's SDM log, one line per panel
update with its waveform, partial or full mode and rect; see
[Measuring the panel](../docs/boox-epd.md#measuring-the-panel).

```sh
adb logcat -s InkEpd SDM
# InkEpd: device manufacturer=ONYX brand=ONYX onyx=true board=bengal device=SDM backend=SDMDevice hiddenApiExempt=true blocked=[] eink=true
# InkEpd: disableRegal -> ok reason=menu shown
# InkEpd: enableRegal -> ok reason=menu dismissed
# InkEpd: waitForUpdateFinished -> ok reason=full refresh requested
# InkEpd: applyGCOnce -> ok reason=app request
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

## Fonts

Ink bundles static instances of five OFL 1.1 families in `src/main/res/font`,
exposed as `FontFamily` values on `InkFonts`. The license texts are in
[licenses/](licenses/).

| `InkFonts`                 | Files                                          | Source                                                                                                                   |
| -------------------------- | ---------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| `Literata`                 | text (12 pt) Regular, Italic, Medium, SemiBold | [googlefonts/literata](https://github.com/googlefonts/literata) 3.103, instanced from the variable font                  |
| `LiterataDisplay`          | display (24 pt) Regular, Medium, SemiBold      | same                                                                                                                     |
| `SourceSans3`              | Regular, Italic, SemiBold, Bold                | [adobe-fonts/source-sans](https://github.com/adobe-fonts/source-sans) 3.052R, Adobe's static TTFs unmodified             |
| `SourceSerif4`             | Regular, Italic, Bold                          | [adobe-fonts/source-serif](https://github.com/adobe-fonts/source-serif) 4.005R, Adobe's static TTFs unmodified           |
| `AtkinsonHyperlegibleNext` | Regular, Italic, Bold                          | [google/fonts](https://github.com/google/fonts/tree/main/ofl/atkinsonhyperlegiblenext), instanced from the variable font |
| `SourceCodePro`            | Regular                                        | [adobe-fonts/source-code-pro](https://github.com/adobe-fonts/source-code-pro) 2.042R, Adobe's static TTF unmodified      |

Adobe's fonts reserve the name "Source", so they are bundled as released.
Literata Display Medium is one more file than the Paper spec lists: the masthead
and dialog titles are 22 sp at weight 500, which would otherwise fall back to
Regular. `scripts/build_fonts.py` rebuilds every file from these releases.

## Module rules

- Compose Foundation, UI and Runtime, plus androidx.core, the Onyx SDK and
  HiddenApiBypass. No Material, Material 3 or material-icons dependency; Paper's
  glyphs are ink's own icon set.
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

The unit tests run on Robolectric with a fake panel and check the policy end to
end: scrolling and screen changes make no panel calls, menus and dialogs only
toggle REGAL, an explicit full refresh waits for the panel and flashes once, and
taps inside a bottom sheet do not close it. One test runs on API 28 for the
press feedback fallback.

### Screenshots

Composables can be rendered to PNG on the JVM at the BOOX Palma's exact size and
density (824x1648 px, density 1.875), with
[Roborazzi](https://github.com/takahirom/roborazzi) on Robolectric's native
graphics, and compared with Paper's mockups (`design/paper2/png`, rendered at
the same size). Write a test like `screenshot/GalleryScreenshotTest.kt`, which
uses `capturePalma(name) { ... }` from `screenshot/Palma.kt` and the sheet
scaffolding in `screenshot/Sheet.kt`, then:

```sh
# Render every screenshot test to ink/build/outputs/roborazzi/<name>.png
mise x -- ./gradlew :ink:recordRoborazziDebug
# One test class
mise x -- ./gradlew :ink:recordRoborazziDebug --tests '*GalleryScreenshotTest*'
# Diff against a mockup: put it where the screenshot goes, then compare.
# Writes <name>_compare.png (reference | new | diff) next to it.
cp design/paper2/png/01-foundations.png ink/build/outputs/roborazzi/paper-gallery-01-foundations.png
mise x -- ./gradlew :ink:compareRoborazziDebug --tests '*GalleryScreenshotTest*'
```

The gallery (`GalleryScreenshotTest`) renders Paper's four component sheets from
the real components, `paper-gallery-01-foundations.png` to
`paper-gallery-04-popups.png` (each with a `-dark` variant), beside
`01-foundations.png` to `04-popups.png`, and the feeds home in light and dark
(`paper-gallery-06-feeds.png`, `paper-gallery-15-feeds-dark.png`) beside
`06-feeds.png` and `15-feeds-dark.png`. `IconsScreenshotTest` renders the icon
sheet (`paper-icons.png`), to set beside `05-icons.png`.
`PopupScreensScreenshotTest` captures popups in their own windows over a page
(`paper-screen-*.png`, beside 09, 10, 11 and 14); the bars, rows and states
tests render their families' other screens. App-like compositions shared by
these tests are in `screenshot/Screens.kt`.

A plain `testDebugUnitTest` composes the screenshot tests but writes nothing.
Screenshots render the bundled fonts, not a fallback;
`bundledFontsRenderInsteadOfAFallback` checks it. Robolectric's text
rasterization is close to the device's but not identical, so check final details
on the panel.
