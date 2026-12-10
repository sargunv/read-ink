# Read Ink

An RSS reader for [Boox](https://www.boox.com/) e-ink Android devices.

Read Ink is a fork of [Read You](https://github.com/ReadYouApp/ReadYou), the
Material You RSS reader by Ashinch and contributors. It keeps Read You's feed
handling, sync, and reading features, and replaces the Material UI with a
monochrome, high-contrast interface built for e-paper:

- Flat black-and-white design with hairline borders instead of shadows, tonal
  surfaces, and dynamic color.
- No ripples, animated transitions, spinners, or overscroll effects.
- Boox panel refresh handled for you: fast refresh while scrolling, a full
  refresh to clear ghosting once motion stops, and a crisper waveform for
  dialogs and menus.

It still runs on ordinary Android devices; the Boox-specific refresh calls are
skipped there.

Read Ink is a work in progress: the port away from Material is under way. See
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
