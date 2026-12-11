# Read Ink

An RSS reader for Boox e-ink Android devices, forked from
[Read You](https://github.com/ReadYouApp/ReadYou) (GPL-3.0).

Background on how Boox devices drive the e-ink panel, and the refresh idioms the
UI should follow, is in [docs/boox-epd.md](docs/boox-epd.md). Read it before
touching UI or refresh behavior.

The UI follows Paper, the approved e-ink design system specified in
[docs/paper.md](docs/paper.md) and implemented by `:ink`. Read it before
building or changing a screen or component.

## Project map

```
app/                      Android app (upstream Read You, Kotlin package me.ash.reader)
  src/main/java/me/ash/reader/
    domain/               models, repositories, services (upstream, keep untouched)
    infrastructure/       Android, database, DI, networking, RSS providers
    ui/                   Compose UI layer (pages, components, theme)
  src/main/res/           resources and translations (translations come from upstream)
  schemas/                Room database schemas
ink/                      e-ink design system (Android library, package dev.sargunv.ink)
  src/main/kotlin/dev/sargunv/ink/            public theme and components
  src/main/kotlin/dev/sargunv/ink/internal/   EPD wrapper, window setup, indication
docs/                     Read Ink design notes (boox-epd.md, paper.md)
fastlane/                 upstream store metadata
fdroid/                   fdroidserver config for the F-Droid repo on GitHub Pages
fnox.toml                 release and F-Droid signing keys, age-encrypted
gradle/libs.versions.toml dependency versions
signature/                debug keystore (committed upstream)
.github/workflows/        CI, releases, snapshots and the F-Droid repo for this fork
```

## Dev tool commands

Mise pins host tools (JDK, hk, dprint, jactionlint). Run Gradle through mise so
it uses the pinned JDK.

- `mise install`: install pinned tools and the hk git hook
- `mise run check`: run all linters and format checks (hk)
- `mise run fix`: apply formatter fixes (hk)
- `mise x -- ./gradlew :app:assembleGithubDebug`: build the debug APK
- `mise x -- ./gradlew :app:installGithubDebug`: build and install on a
  connected device
- `mise x -- ./gradlew :app:testGithubDebugUnitTest`: run unit tests
- `mise x -- ./gradlew :ink:assembleDebug :ink:testDebugUnitTest`: build and
  test the ink design system (Robolectric)
- `mise x -- ./gradlew :app:recordRoborazziGithubDebug`: render the app's
  screenshot tests (`app/src/test/.../ui/screenshot`, helper
  `capturePalmaScreen`) at the Palma's size to `app/build/outputs/roborazzi/`,
  for comparison with Paper's mockups
- `mise x -- ./gradlew :ink:recordRoborazziDebug`: render ink's screenshot tests
  at the Palma's size to `ink/build/outputs/roborazzi/` (see
  [ink/README.md](ink/README.md#screenshots))

- `mise run build:android:release`: build a release APK signed with the key in
  `fnox.toml` (needs the age identity)
- `mise run secrets:push`: copy the signing keys from `fnox.toml` to the
  repository's Actions secrets

Releases: pushing a `vX.Y.Z` tag builds the `github` and `fdroid` flavours,
signed with the release key, publishes both to a GitHub release (Obtainium
follows it) and rebuilds the F-Droid repo from the `fdroid` APKs. Each push to
`main` replaces the `snapshot` prerelease. The version name comes from the tag
(`dev` locally) and the version code is the commit count.

Upstream files (`app/`, root Gradle scripts, fastlane metadata) are excluded
from dprint so upstream merges stay clean. Edits there follow upstream's
existing style. `ink/` is ours and is formatted (ktfmt, Google style, 100
columns).

## Project invariants

- `ink/` depends on Compose Foundation, UI and Runtime (plus androidx.core, the
  Onyx SDK and HiddenApiBypass): no Material, Material 3 or material-icons
  artifact, even transitively in release.
- `ink/` contains original code only, with no Read You code and nothing copied
  from decompiled Onyx sources, and no Read You concepts or strings, so it can
  be extracted and relicensed. See [ink/README.md](ink/README.md).
- App code never calls the Onyx SDK (`EpdController`) directly; panel control
  goes through `:ink`.

## Shared UI layer

Screens build on `:ink`'s Paper components directly and on a few app-level
wrappers that keep upstream's names:

- `ui/theme/Theme.kt`: `AppTheme` provides Paper's `InkTheme` (Literata and
  Source Sans 3, light or dark from the dark theme preference). `ReadingTheme`
  applies the reading face and "Bolder text" to article text only.
- `ui/component/base/`: `RYScaffold` (Paper `Page` + `TopBar`, with `title` and
  `tabs` slots), `BackIconButton`, `FeedbackIconButton`, `ChoiceMenuRow` /
  `ValueMenuRow` (value row with an anchored menu, replacing `RadioDialog`),
  `ChoicePage`, `RYDialog` / `TextFieldDialog` / `RYTextField2` (Paper dialogs
  and fields), `AppToasts` (Paper toasts behind `Context.showToast`), and
  `Eink.kt` (the E-ink display settings as modifiers and effects).
- `ui/component/menu/LongPressMenuBox`: a row that stays inverted while its
  long-press menu is open. Paper has no sheets, chips, FABs or pull-to-refresh;
  upstream's bottom drawer, selection chip, block buttons and animated dropdown
  are deleted.
- `ui/component/FilterBar`: the Unread / Starred / All tabs for the `tabs` slot.

Panel refreshes: the app never requests a full refresh on navigation. The only
app-driven ones are the user's opt-ins on the E-ink display page
(`einkScrollCleanup`, `EinkFullRefreshEveryEffect`, popups' flash) and explicit
"Refresh screen" actions (`LocalInkDisplay.current.requestFullRefresh()`).

Read Ink's own strings go in `res/values/strings_read_ink_*.xml`, one file per
area (`strings_read_ink_shared.xml` for the shared layer), named with the
`read_ink_` prefix (`:ink` reserves `ink_` for its own resources), never in
upstream's `strings.xml`. Upstream's strings are translated on Weblate and ours
are English only, so UI text uses an upstream string wherever one means the same
thing, even with different wording from Paper's mockups (a menu item that opens
a dialog uses upstream's label without an ellipsis). A `read_ink_` string is
only for UI with no upstream equivalent, with a comment saying where it shows.

## Upstream merge conventions

- Upstream's shared wrappers (`RYScaffold`, `FilterBar`, `ArticleList`, ...)
  keep their tonal-elevation parameters for signature parity, and call sites
  keep passing them as upstream does. E-ink has no tonal surfaces, so the
  wrappers ignore them (`@Suppress("UNUSED_PARAMETER")`). The tonal-elevation
  preferences stay stored but have no UI.
- Preferences whose UI Paper removes (swipe actions, pull to load or switch,
  filter bar style, tonal elevation, previews' color controls) stay stored and
  keep their keys; only their UI goes.
- Upstream code that the port leaves unused stays in place rather than being
  deleted, so upstream changes to it merge cleanly, unless it depends on a
  Material or legacy component (which no longer exist) or exists only to animate
  (e-ink UI does not animate: motion specs, pager fades, pull to load, animated
  color helpers are deleted). Kept examples: the color-science package
  `ui/theme/palette`, upstream's rounded shapes in `ui/theme/Shapes.kt`,
  `CurlyCornerShape`, and the scroll indicator, which Paper doesn't draw.
- `FlowPage`'s title is in its top bar, not item 0 of its `LazyColumn` as
  upstream has it, so list indices equal paging indices (`HEADER_ITEM_COUNT` is
  0). Index math still goes through `toListIndex()` / `toPagingIndex()`, and
  upstream changes that add index math to `FlowPage` must be checked against
  upstream's offset of one.
- Change only the value of upstream resource strings, never their keys (for
  example `read_you` holds "Read Ink"), so upstream call sites keep compiling.
