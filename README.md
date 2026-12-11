# Read Ink

An RSS reader for [Boox](https://www.boox.com/) e-ink Android devices.

Read Ink is a fork of [Read You](https://github.com/ReadYouApp/ReadYou), the
Material You RSS reader by Ashinch and contributors. It keeps Read You's feed
handling, sync, and reading features, and replaces the Material UI with Paper, a
calm black-and-white design for e-paper, in the spirit of Kindle and Kobo:

- Type and whitespace carry the hierarchy; content is never boxed. Popups are a
  2 px border on paper, with no shadow, dim, or halo.
- No ripples, animated transitions, animated images, spinners, or overscroll
  effects. A pressed control inverts.
- Refreshing is left to the Boox system, as Boox's own apps do: no full refresh
  on navigation, dialogs, or menus. The only full refreshes are ones you ask
  for: "Refresh screen", "Full refresh every N screens", and "Clean up after
  long scrolls" in Boox's Speed mode.
- HD is the recommended refresh mode; the E-ink display settings say which mode
  Read Ink is in.

It still runs on ordinary Android devices; the Boox-specific panel calls are
skipped there.

See [docs/paper.md](docs/paper.md) for the design system and
[docs/boox-epd.md](docs/boox-epd.md) for how Boox devices drive the e-ink panel
and which refresh idioms Read Ink follows.

## Features

Inherited from Read You:

- Subscribe to RSS links, and import or export OPML files
- Notifications for new articles
- Readability optimization and full-content parsing of original articles
- Multiple accounts, with Fever, Google Reader, and FreshRSS sync
- Read aloud

## Build

Read Ink uses [mise](https://mise.jdx.dev) to pin its toolchain (JDK, linters,
and formatters). With mise installed and an Android SDK available through
`ANDROID_HOME`:

```shell
git clone https://github.com/sargunv/read-ink.git
cd read-ink
mise install
mise x -- ./gradlew :app:assembleGithubDebug
```

The APK is written to `app/build/outputs/apk/github/debug/`. Read Ink installs
as `dev.sargunv.readink`, so it can sit next to Read You on the same device.

Run `mise run check` before sending changes; it runs the linters and format
checks that CI runs.

## Credits

Read Ink exists because of [Read You](https://github.com/ReadYouApp/ReadYou) and
everyone who built it. Please support the upstream project:

- [Sponsor Read You](https://ash7.io/sponsor)
- [Translate Read You on Weblate](https://hosted.weblate.org/engage/readyou/);
  Read Ink uses Read You's translations.

Read You credits these open source projects:
[MusicYou](https://github.com/Kyant0/MusicYou),
[ParseRSS](https://github.com/muhrifqii/ParseRSS),
[Readability4J](https://github.com/dankito/Readability4J),
[opml-parser](https://github.com/mdewilde/opml-parser),
[compose-html](https://github.com/ireward/compose-html),
[Rome](https://github.com/rometools/rome),
[Feeder](https://gitlab.com/spacecowboy/Feeder),
[Seal](https://github.com/JunkFood02/Seal),
[news-flash](https://gitlab.com/news-flash),
[besticon](https://github.com/mat/besticon), and
[Jiffy Reader](https://github.com/ansh/jiffyreader.com). It also thanks
[Kyant0](https://github.com/Kyant0) for its design inspiration and Monet engine,
JetBrains for open-source IDE licenses, and Weblate for hosting its
translations.

## License

GNU GPL v3.0. Read Ink is a modified version of
[Read You](https://github.com/ReadYouApp/ReadYou), © Read You contributors, also
licensed under the [GNU GPL v3.0](LICENSE).
