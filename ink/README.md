# ink

An e-ink design system for Jetpack Compose, built for Onyx Boox devices.

`ink` is a small component library on Compose Foundation implementing **Paper**,
an e-ink design system that treats the screen as a printed page you can touch:
content is never boxed, type and whitespace carry the hierarchy, and controls
look the way they do on Kindle, Kobo and reMarkable. The full spec, with every
token and component size, is [docs/paper.md](../docs/paper.md); where the code
differs from it, its "As built" notes say so. The API is shaped like Material 3
(a theme object over composition locals, `Defaults` objects, modifier-first
parameters, slots), but the components and visuals come from Paper. It does not
depend on any Material artifact.

Paper lives in `dev.sargunv.ink` (and `dev.sargunv.ink.icons`).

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
    Page(topBar = { TopBar(title = "Technology") }) { padding ->
      Text("Nothing new today.", Modifier.padding(padding), style = InkTheme.type.entry)
    }
  }
}
```

## Theme and tokens

| API                                                          | Notes                                                                                                                                                                                                                                                                                                                                                             |
| ------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `InkTheme(colors, type, stroke)`                             | Nest it to override part of the theme; parameters default to the enclosing values. Draws nothing: give screens a `Page` or a `paper` background. Sets up the e-ink behaviour below.                                                                                                                                                                               |
| `InkTheme.colors` / `.type` / `.stroke` / `.space` / `.size` | Read the current values, like `MaterialTheme`.                                                                                                                                                                                                                                                                                                                    |
| `InkColors`, `lightInk()`, `darkInk()`                       | `ink`, `ink2` (secondary text), `line` (hairlines), `rule` (under bars), `paper`, `wash` (empty image slots), all on panel gray levels. Dark is a straight inversion with dim hairlines. `inverted()` gives the colors inside a pressed element.                                                                                                                  |
| `InkType`                                                    | Paper's roles: reading (`title`, `head`, `headRead`, `group`, `entry`, `body`, `dek`, `display`) and interface (`rowTitle`, `item`, `label`, `action`, `divider`, `meta`, `source`, `tool`, `caption`, `aa`), plus `codeText`. `label`, `meta`, `source` and `tool` have tabular figures built in. Families are injected; `boldShift` for a reader's bolder text. |
| `InkFonts`, `InkWebFonts`                                    | The bundled families, and the same files for a `WebView` (see [Fonts](#fonts)).                                                                                                                                                                                                                                                                                   |
| `InkStroke`, `InkStroke.forDensity()`                        | Hairline, rule, tab underline and icon strokes in whole device pixels (1, 2, 6, 3 on a Palma), with `Dp` getters for layout.                                                                                                                                                                                                                                      |
| `InkSpace`, `InkSize`                                        | Gutter 24, rule overhang 12 and the other spacings; targets, bars and row heights, and glyph sizes that land on whole pixels. Component dimensions (a button's height, a switch's size) live in each component's `Defaults` object.                                                                                                                               |
| `LocalContentColor`, `LocalTextStyle`, `ProvideTextStyle`    | Content color and text style propagation. The default style is `type.item`.                                                                                                                                                                                                                                                                                       |
| `InvertedScope(inverted)`, `UninvertedScope`                 | Draws a pressed element's content in paper on ink, without blending and without recomposing it into a new structure; `UninvertedScope` gives part of it (a photo) the page's colors back.                                                                                                                                                                         |
| `Text`                                                       | Reads the theme. Each line is exactly the style's line height, drawn at the nearest whole device pixel, with taller glyphs overflowing the line box as in CSS.                                                                                                                                                                                                    |
| `Icon(imageVector)`, `Icon(painter)`                         | Draws a glyph at `size.icon` (24 grid units of whole pixels) unless told otherwise. `InkIcons` glyphs are redrawn with whole-pixel strokes for the screen's grid; the painter overload is for brand marks.                                                                                                                                                        |
| `InkIcons` (`dev.sargunv.ink.icons`)                         | Paper's 69 glyphs as `ImageVector`s, 1.5-unit stroke on a 24-unit grid; directional ones mirror in right-to-left layouts. Generated from `tools/icons/svg/` by `tools/icons/generate.py` (see its docstring to add a glyph); don't edit `InkIcons.kt` by hand.                                                                                                    |

## Layout primitives

| API                                      | Use                                                                                                                                                               |
| ---------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Modifier.pixelSnap(minHeight)`          | A row's minimum height rounded up to whole device pixels (Compose rounds to nearest), so every hairline after it lands on a pixel.                                |
| `Hairline()`, `Rule()`, `VerticalRule()` | Page-level lines in whole device pixels: a 1 px `line` hairline on the rule extent, a 2 px `rule` across the width, and a 2 px rule between two panes.            |
| `Modifier.rowBoundary()`                 | Registers a row in the window's `LocalRowBoundaries`, so a dialog can move its top edge up to a boundary between rows. Rows are measured only when a popup asks.  |
| `Modifier.invertedBlock(inverted, …)`    | A pressed or selected row's block within its rule extent, covering its own hairline and the previous row's. Pair it with `InvertedScope` and `indication = null`. |
| `Modifier.touchTarget(48.dp)`            | Grows a control to a 48 dp touch target without drawing anything.                                                                                                 |

## Components

Every component draws its pressed state inverted (paper on ink), instantly and
for at least 80 ms, and nothing moves, fades or ripples.

| Group    | Components                                                                                                                                                                                                                                                                                                                                                                                             |
| -------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Screens  | `Page` (top bar, tabs, content, bottom bar; the content is laid out between the bars, never under them), `ReaderChrome` (bars summoned over a page without reflowing it; `ReaderChromeDefaults.isSummonTap` for the middle-third tap), `ReaderFooter`, `FullScreenWindow` (an image viewer's own window).                                                                                              |
| Bars     | `TopBar` with `TopBarTitle`, `TopBarLabel` or `TopBarMasthead` (inverted while its menu is open), `IconButton`, `Tabs` and `Tab`, `TabsSlot` (a search field or other content in the tabs' box), `Toolbar` and `ToolbarItem` (glyph over word; a two-state item fills its glyph when on; an optional long-press shortcut), `BottomBar`.                                                                |
| Rows     | `ContentsRow` and `ContentsGroup` (a table of contents with counts and foldable groups), `ArticleRow` (source with an optional icon, headline, summary, thumbnail; weight marks unread), `SettingsRow` with a `SettingsRowEnd` (chevron, value, switch, check, radio), `DialogRow` with a `DialogRowEnd` (switch or value, inside a dialog), `SliderRow`, `SectionHeading`, `DateDivider`, `Specimen`. |
| Controls | `Button` (`ButtonKind.Primary` filled or `Secondary` outlined), `TextAction` (a word where an action is expected), `InlineLink`, `Switch`, `Radio`, `CheckMark`, `StepSlider`, `TextField` (with an optional `trailing` glyph or action after the field; read-only fields look at rest, for pickers), `SecureTextField`, `SearchField`.                                                                |
| Popups   | `Menu` with `MenuItem`, `ChoiceMenuItem`, `MenuLabel`, `MenuDivider`; `Dialog`, `ConfirmDialog`, `TextDialog`; `ToastHost` with `ToastHostState`. See [Popups](#popups).                                                                                                                                                                                                                               |
| States   | `LoadingLine` (one static line, no spinner), `ProgressBar` (coarse steps), `EmptyState`, `ErrorState` (a plain explanation, or a slot for one with a link, centred or at the start).                                                                                                                                                                                                                   |
| Images   | `ImageDefaults.colorFilter` (grayscale, contrast ×1.06 for article photos or ×1.08 for thumbnails, dimmed to 82% on dark), `ArticleRowDefaults.thumbnailColorFilter`.                                                                                                                                                                                                                                  |

A row's menu is called from a `Box` around the row, and the row stays inverted
while it is open:

```kotlin
Box {
  ContentsRow("The Verge", onClick = open, nested = true, inverted = menu, onLongClick = { menu = true })
  Menu(menu, { menu = false }, ContentsRowDefaults.menuAnchor(nested = true)) {
    MenuItem("Rename…", onClick = { menu = false; rename() })
  }
}
```

## Popups

Menus, dialogs and toasts each get a window of their own that is exactly their
border box: no shadow surface, no dim, no animation, and until the content has
been measured the window is 0x0, so it appears in its final form in one panel
update and closing it redraws only that rectangle. A touch outside a menu or
dialog is swallowed and dismisses it. REGAL is turned off while any popup shows
and back on shortly after the last one closes, as Onyx's own dialogs do.

- **Menus** hang from the layout they are called from, at a `MenuAnchor`: below
  the tabs at the end (overflow) or the start (a masthead's menu), below a value
  row at its rule end (values) or a dialog row at its end, or below a row's
  inverted block (long-press). They are at least 256 dp wide (240 dp for values)
  and at most 256 dp.
- **Dialogs** have their outer edges on the rule extent (12 dp from the sides),
  so the 2 px border covers the ends of every hairline behind them. They are
  centred in the space the status bar and keyboard leave, then moved up to the
  nearest row boundary (`rowBoundary`), so the top border never cuts a row's
  text. Change what a dialog shows for a second step; never stack dialogs. A
  taller step grows the box downward, its top edge staying put; a shorter one
  keeps the box's height.
- **Toasts** sit 16 dp above the bottom, take no focus and block nothing, and
  stay at least 5 s (longer when accessibility services ask). A bar fixed to the
  bottom of the screen applies `Modifier.toastClearance()` (`Toolbar` and
  `BottomBar` do it themselves), and toasts then sit 16 dp above it instead. A
  toast shows over the window in front: while a `FullScreenWindow` is open, the
  activity's toasts are drawn over it, clear of its bar.

`LocalPopupPolicy` can turn on `flashOnShow`, an experiment for Boox's Speed
mode: one full refresh limited to a new popup's rectangle once it is on the
panel and at rest (after it has drawn, moved for the keyboard, and the panel has
finished drawing it).

## Pages

Lists turn pages instead of scrolling (Paper 4.18): a page is a screen of whole
rows, a turn is one jump drawn as one partial update, and a footer says where
you are. Rows are the `rowBoundary` elements (ink's rows, section headings and
date dividers mark themselves) and, in a lazy list, items with no row inside. A
heading never ends a page while a row follows it
(`rowBoundary(keepWithNext = true)` makes an app's own heading one). Running
text can make each of its lines a row (`pageLines`; `InlineLink` does it
itself), so a page ends between two lines of a paragraph, never through one:
that is how a reader pages.

Below a page's last whole row the list draws nothing, from the first frame a row
is drawn in, so the start of the next page's first row is plain paper; once the
page has been measured (a frame or so later) it takes no taps there either. A
list comes back on the page it was left on (its page is saved with the screen's
state), its last page included. A menu or dialog over a page that turns on the
volume keys takes them and does nothing. Page keys are taken before the focused
element sees them (Compose's own lists would otherwise scroll a screen on Page
Down), except by a focused text field. The `PageFooter` stays above the
keyboard, so a list's pages end at the keyboard's top while it shows.

```kotlin
val listState = rememberLazyListState()
val paged = rememberPagedState(listState)
Page(bottomBar = { PageFooter(paged) }) { padding ->
  LazyColumn(Modifier.fillMaxSize().padding(padding).paged(paged), listState) { … }
}

// A Column: pagedVerticalScroll replaces verticalScroll.
val pagedColumn = rememberPagedState(rememberScrollState())
Column(Modifier.fillMaxSize().pagedVerticalScroll(pagedColumn)) { … }
```

| API                                                       | Notes                                                                                                                                                                                                                                                                                                                                                                                                                                 |
| --------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `rememberPagedState(listState, countAllPages = true)`     | A `LazyListPagedState`. To count pages it measures every item once, between two frames. Pass `countAllPages = false` for paging data until its last item has loaded; the footer then shows the page alone. `showItem(index)` jumps to the page holding an item (a list reopened on the article just read).                                                                                                                            |
| `rememberPagedState(scrollState)`                         | A `ScrollPagedState` for a `Column`; always counted.                                                                                                                                                                                                                                                                                                                                                                                  |
| `Modifier.paged(state)`, `Modifier.pagedVerticalScroll()` | Apply last in the chain. While paged: a swipe (up or left forward, mirrored in right-to-left) turns one page and nothing scrolls or flings, not even a drag after a long hold (the list takes its own scrolling's drags and flings); taps and long presses on rows work as before; the navigation bar's inset is taken from the content. Page Down / Page Up, and the volume keys when the policy allows, turn a page in either mode. |
| `PagedState`                                              | `isPaged`, `currentPage` and `pageCount` (1-based; null until known, never guessed), `canTurnBackward`, `canTurnForward`, `turnPage(direction)`, `turnCount` (this list's own turns, to follow them apart from the window's `LocalPageTurns`).                                                                                                                                                                                        |
| `PageFooter(state)`                                       | "2 of 7" (or "2") in `tool` and `ink2`, centred on a 36 dp strip above the navigation bar. Nothing when the list is not paged.                                                                                                                                                                                                                                                                                                        |
| `LocalPagingPolicy`, `PagingPolicy(paged, volumeKeys)`    | Pages or continuous scrolling, and whether the volume keys turn pages. Both default on; provide the user's settings. `copy(volumeKeys = false)` around content that leaves the keys to the system for a while (a reader reading aloud).                                                                                                                                                                                               |
| `Modifier.pageTurnKeys(enabled, onTurn)`                  | Page keys for content that pages itself (a reader). The keys go to the paged element attached or touched last in the window.                                                                                                                                                                                                                                                                                                          |
| `Modifier.pageSwipes(enabled, onTurn)`                    | The same swipes, for content that pages itself, or around a paged list to take swipes on its margins too: a swipe one element takes is not turned again by a paged element inside it. A gesture with a second finger down before it is a swipe is left alone (a pinch to zoom); a paged list takes it and does nothing.                                                                                                               |
| `Modifier.pageLines(lines)`                               | Marks lines inside an element (`top until bottom` in its pixels, null while unknown) as rows of the paged list around it, such as a `WebView`'s article measured from script. Pass them again when they move without the element resizing, and the list counts its pages again. `InlineLink` marks its own lines.                                                                                                                     |
| `ReaderChromeDefaults.pageTurnOf(x, layoutDirection)`     | Kindle's tap zones for a paged reader: the start third turns back, the end third forward (mirrored in right-to-left), null for the middle third that summons the chrome.                                                                                                                                                                                                                                                              |
| `LocalPageTurns`                                          | The window's count of page turns. `FullRefreshEveryEffect` counts each turn as a screen.                                                                                                                                                                                                                                                                                                                                              |

## E-ink behavior

Most behavior is automatic inside `InkTheme`.

- **Static press feedback.** The ripple is replaced by an indication that draws
  the pressed element inverted, instantly, for at least 80 ms. Pure black and
  white changes are what the panel draws fastest. Below API 29, which lacks the
  difference blend mode, the pressed element is shaded gray instead.
- **No overscroll stretch.**
- **Refreshing is left to the system.** Ink requests no full refresh on its own:
  not on navigation, popups, scrolling or content changes, and it does not
  switch waveforms while content moves. Onyx's framework already handles every
  touch scroll (a transient fast mode, then one full refresh when the app's mode
  asks for it), and the user's per-app E-ink settings (refresh mode, full
  refresh every N taps, the Smart Button) deal with ghosting. Panel traces of
  Boox's own apps show the same.
- **System bars follow the theme.** The activity window and ink's popups get
  status and navigation bar icons that contrast with `InkColors.paper`, with no
  translucent system scrim.
- **Panel night mode follows a dark theme.** While a window's outermost
  `InkTheme` is dark (`darkInk()`) and its activity is resumed, the panel is
  switched to its night-mode waveform for light content on a dark page, as
  Boox's Reader does in its Night; it goes back on pause, when the theme turns
  light, and when the window goes, since the mode is global to the device. It
  changes no pixel and requests no refresh. Choose light or dark yourself: Boox
  has no dark mode of its own for an app to follow (no system or per-app
  setting, and its framework refuses Android's color inversion), so follow the
  system's `uiMode` (`isSystemInDarkTheme()`, always light on a Boox) and the
  user's own choice. See [Dark mode](../docs/boox-epd.md#dark-mode).

For the rare moment an app needs to steer the panel, there is a small API:

```kotlin
val display = LocalInkDisplay.current

// A user-invoked "Refresh screen" action. Never for navigation or content changes.
TextAction(onClick = { display.requestFullRefresh() }) { Text("Refresh screen") }

// An E-ink display settings page: say which mode the app is in, recommend HD,
// and link to Boox's settings only where a confirmed way to open them exists.
val mode by produceState(InkRefreshMode.Unknown, display) { value = display.refreshMode() }
if (mode == InkRefreshMode.Speed) {
  Text("This app is in Speed mode. HD draws gray text and images better.")
}
if (display.canOpenRefreshSettings) {
  TextAction(onClick = { display.openRefreshSettings() }) { Text("Open E-ink Center") }
} else {
  Text("Control Center › EinkWise › Refresh Mode")
}

// Opt-in settings: clean up after long scrolls (by default in Speed only), and
// a full refresh every N screens, counted when a new screen's content has drawn
// (here, the id of the article whose page last finished loading).
LazyColumn(Modifier.cleanUpAfterLongScroll(listState, cleanup = cleanUp), listState) { … }
FullRefreshEveryEffect(screens = everyN, screenKey = drawnArticleId)
```

- `requestFullRefresh()` waits until the current content has been drawn, the
  pressed control's hold has ended, any menu or dialog that just closed has gone
  from the panel, and the panel is idle, then flashes once (`applyGCOnce` plus a
  window redraw), so it never flashes a screen that is going away or a menu
  whose removal would then be drawn over the clean screen. Call it straight from
  a menu item. Requests made while one waits share it.
- `refreshMode()` reads the app's Boox refresh mode now: `Standard` (HD, Regal),
  `Speed` (the app's own fast mode, 1-bit A2 for every update), `SystemSpeed`,
  or `Unknown`. Read it again when it matters (it is the user's setting), not
  once.
- `canOpenRefreshSettings` tells whether a confirmed way to open Boox's per-app
  E-ink settings exists on this device; `openRefreshSettings()`, called from a
  click, opens them, and otherwise returns false so the app can say where they
  are.
- `awaitUpdateFinished()` suspends until the panel finishes its update, for
  short-lived UI that should not vanish mid-update.
- `isEink` tells whether a Boox panel is present. On other devices every call is
  a logged no-op.

The app's refresh mode matters more than anything ink can do. Boox gives
third-party apps Speed by default, where Paper's gray text and hairlines dither
or drop out; Boox's own apps run in HD. Recommend HD.

## Fonts

Ink bundles static instances of five OFL 1.1 families in `src/main/res/font`,
exposed as `FontFamily` values on `InkFonts`. The license texts ship in every
APK, in the assets under `ink/licenses/`
([src/main/assets/ink/licenses](src/main/assets/ink/licenses)).

| `InkFonts`                 | Files                                          | Source                                                                                                                                                                                  |
| -------------------------- | ---------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `Literata`                 | text (12 pt) Regular, Italic, Medium, SemiBold | [googlefonts/literata](https://github.com/googlefonts/literata) 3.103, instanced from the variable font                                                                                 |
| `LiterataDisplay`          | display (24 pt) Regular, Medium, SemiBold      | same                                                                                                                                                                                    |
| `SourceSans3`              | Regular, Italic, SemiBold, Bold                | [adobe-fonts/source-sans](https://github.com/adobe-fonts/source-sans) 3.052R, Adobe's static TTFs unmodified                                                                            |
| `SourceSerif4`             | Regular, Italic, Bold                          | [adobe-fonts/source-serif](https://github.com/adobe-fonts/source-serif) 4.005R, Adobe's static TTFs unmodified                                                                          |
| `AtkinsonHyperlegibleNext` | Regular, Italic, Bold                          | 2.001 from [google/fonts](https://github.com/google/fonts/tree/afbb27a87bc4be2b0005e17c144831438e82ab37/ofl/atkinsonhyperlegiblenext) (pinned commit), instanced from the variable font |
| `SourceCodePro`            | Regular                                        | [adobe-fonts/source-code-pro](https://github.com/adobe-fonts/source-code-pro) 2.042R, Adobe's static TTF unmodified                                                                     |

Adobe's fonts reserve the name "Source", so they are bundled as released.
Literata Display Medium is one more file than the Paper spec lists: the masthead
and dialog titles are 22 sp at weight 500, which would otherwise fall back to
Regular. `scripts/build_fonts.py` rebuilds every file from these releases.

A `WebView` (a reader's article) uses the same files through `InkWebFonts`:
serve them from the app's origin with a `WebViewAssetLoader` path handler that
answers with `InkWebFonts.open(context, path)`, and add
`InkWebFonts.fontFaceCss(prefix)` to the page's style sheet. The files are read
by resource id, so shrinking and obfuscation leave them reachable.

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
# InkEpd: refreshScreen GC [23,156 778x545] -> ok reason=dialog flash
# InkEpd: getFastModeIndex -> ok 2 reason=refresh mode
# InkEpd: supportNightMode -> ok true reason=night mode
# InkEpd: enableNightMode -> ok reason=dark window resumed
# InkEpd: disableNightMode -> ok reason=dark window paused
```

Each call logs `-> ok` (made, no failure reported), `-> FAILED` (threw, or the
SDK reported failure), or `-> SKIPPED` with the reason: `no Onyx panel` on other
devices, so the idioms can be checked on an emulator too, `blocked` when the
framework method behind it is unreachable, or `unsupported` for night mode on a
panel without it.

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
toggle REGAL, a dark theme turns night mode on only while its activity is
resumed, an explicit full refresh waits for the panel and flashes once, the
refresh mode is read again after a transient update, and every popup's window is
exactly its border box, placed where Paper puts it. One test runs on API 28 for
the press feedback fallback.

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
(`paper-screen-*.png`, beside 09, 10, 11 and 14), cropped to 824x1648 px. Its
window is 440x880 dp (825x1650 px), since a qualifier cannot name the Palma's
439.47x878.93 dp, so a popup placed against the window's end or centre lands up
to 1 px right of or below where it lands on the Palma. The bars, rows and states
tests render their families' other screens. App-like compositions shared by
these tests are in `screenshot/Screens.kt`.

A plain `testDebugUnitTest` composes the screenshot tests but writes nothing.
Screenshots render the bundled fonts, not a fallback;
`bundledFontsRenderInsteadOfAFallback` checks it. Robolectric's text
rasterization is close to the device's but not identical, so check final details
on the panel.
