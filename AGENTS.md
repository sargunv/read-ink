# Read Ink

An RSS reader for Boox e-ink Android devices, forked from
[Read You](https://github.com/ReadYouApp/ReadYou) (GPL-3.0).

Background on how Boox devices drive the e-ink panel, and the refresh idioms the
UI should follow, is in [docs/boox-epd.md](docs/boox-epd.md). Read it before
touching UI or refresh behavior.

## Project map

```
app/                      Android app (upstream Read You, Kotlin package me.ash.reader)
  src/main/java/me/ash/reader/
    domain/               models, repositories, services (upstream, keep untouched)
    infrastructure/       Android, database, DI, networking, RSS providers
    ui/                   Compose UI layer (pages, components, theme)
  src/main/res/           resources and translations (translations come from upstream)
  schemas/                Room database schemas
docs/                     Read Ink design notes (boox-epd.md)
fastlane/                 upstream store metadata
gradle/libs.versions.toml dependency versions
signature/                debug keystore (committed upstream)
.github/workflows/        CI for this fork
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

Upstream files (`app/`, root Gradle scripts, translated READMEs, fastlane
metadata) are excluded from dprint so upstream merges stay clean. Edits there
follow upstream's existing style.

## Project invariants

<!-- List non-negotiable rules for this project -->
