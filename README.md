# Read Ink

An RSS reader for e-ink Android devices, made for BOOX.

<p>
  <img src="docs/screenshots/feeds.png" width="32%" alt="The feed list, grouped by category with unread counts">
  <img src="docs/screenshots/articles.png" width="32%" alt="A category's articles, with their sources, headlines and summaries">
  <img src="docs/screenshots/reader.png" width="32%" alt="An article in the reader">
</p>

Read Ink is a fork of [Read You](https://github.com/ReadYouApp/ReadYou). It
keeps Read You's feeds and sync (local feeds, Fever, Google Reader, FreshRSS and
OPML) and replaces its Material You interface with one drawn for e-ink: black
type on white with no animation, and lists and articles that turn a page at a
time instead of scrolling.

On BOOX devices it uses the BOOX SDK to keep menus and dialogs from ghosting, to
switch the panel to night mode in the dark theme, and to fully refresh the
screen when you ask. It turns off the swipe flash while you turn pages. Other
refreshes are left to the system, as BOOX's own apps leave them.

It works on other Android devices too.

## Download

Get the APK from [Releases](https://github.com/sargunv/read-ink/releases). `v*`
tags publish stable releases, and `snapshot` is a floating prerelease replaced
on every push to `main`.

To receive automatic updates:

- **F-Droid client:** open
  [Read Ink's repo](https://code.sargunv.dev/read-ink/repo) on your device, or
  scan its QR code with F-Droid:

  <a href="https://code.sargunv.dev/read-ink/repo"><img src="https://code.sargunv.dev/read-ink/repo/index.png" width="160" alt="QR code that adds Read Ink's F-Droid repo"></a>

- **Obtainium (releases):**
  [add Read Ink](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.sargunv.readink%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fsargunv%2Fread-ink%22%2C%22author%22%3A%22sargunv%22%2C%22name%22%3A%22Read%20Ink%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22releaseTitleAsVersion%5C%22%3Atrue%2C%5C%22versionDetection%5C%22%3Atrue%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22%5ERead-Ink-%28%3F%21F-Droid-%29.%2A%5C%5C%5C%5C.apk%24%5C%22%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%2C%5C%22trackOnly%5C%22%3Afalse%7D%22%2C%22overrideSource%22%3Anull%7D).
- **Obtainium (snapshots):**
  [add Read Ink (snapshots)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22dev.sargunv.readink%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Fsargunv%2Fread-ink%22%2C%22author%22%3A%22sargunv%22%2C%22name%22%3A%22Read%20Ink%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Atrue%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22releaseTitleAsVersion%5C%22%3Atrue%2C%5C%22versionDetection%5C%22%3Atrue%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22%5ERead-Ink-%28%3F%21F-Droid-%29.%2A%5C%5C%5C%5C.apk%24%5C%22%2C%5C%22autoApkFilterByArch%5C%22%3Atrue%2C%5C%22trackOnly%5C%22%3Afalse%7D%22%2C%22overrideSource%22%3Anull%7D).

Read Ink installs as `dev.sargunv.readink`, so it can sit next to Read You.

## Development

Building needs [mise](https://mise.jdx.dev) and the Android SDK:

```sh
mise install

# Run lints and format checks
mise run check

# Build or install the debug APK
mise x -- ./gradlew :app:assembleGithubDebug
mise x -- ./gradlew :app:installGithubDebug
```

[docs/paper.md](docs/paper.md) describes the design system, and
[docs/boox-epd.md](docs/boox-epd.md) how BOOX devices drive the e-ink panel.

To release, push a `vX.Y.Z` tag: CI builds the signed APKs, publishes a GitHub
release and updates the F-Droid repo. The signing keys are age-encrypted in
[`fnox.toml`](./fnox.toml); `mise run secrets:push` copies them to the
repository's Actions secrets, and `mise run build:android:release` builds a
signed release APK locally.

## Credits

Read Ink exists because of Read You and everyone who built it. Please
[sponsor Read You](https://ash7.io/sponsor). Most of Read Ink's text comes from
Read You's translations, so
[translating Read You on Weblate](https://hosted.weblate.org/engage/readyou/)
helps both apps; text new to Read Ink is in English only for now.

## License

Licensed under the [GNU General Public License v3.0](./LICENSE). Read Ink is a
modified version of Read You, © Read You contributors, under the same license.
