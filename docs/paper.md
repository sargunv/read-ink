# Paper: an e-ink design system for Read Ink

Revision 4, approved. The basis for rebuilding `:ink` (package
`dev.sargunv.ink`), shown on Read Ink. Target: BOOX Palma, 824x1648 px, 300 ppi,
16 gray levels, 1.875 px per dp, about 440x879 dp. Mockups are laid out at
440x879 CSS px (1 CSS px = 1 dp) and rendered at 1.875x.

This is a copy of the spec from the design workspace (`design/paper2/`), which
is not part of this repository. The files it names live there:

- `index.html`: the gallery.
- `01-05-*.html`: system sheets. `06-18-*.html`: Read Ink screens.
- `assets/paper.css`: the reference implementation of every token and component.
- `assets/snap.js`: row pixel-snapping, menu anchoring, dialog placement and the
  reader's whole-line page end (section 7).
- `assets/icons.js` and `icons/*.svg`: the icon set (built into `:ink` as
  `dev.sargunv.ink.icons`).
- `src/*.mjs`: the page generator. Run `node src/build.mjs`.
- `png/`: 824x1648 grayscale renders. `:ink`'s screenshot tests render at the
  same size for comparison (see [ink/README.md](../ink/README.md#screenshots)).
- `../references/`: the product screenshots the design was calibrated against.

How `:ink` implements it, and where the build departs from the letter of section
8, is in [As built](#as-built) at the end of section 8.

---

## 1. The idea

Paper treats the screen as a printed page you can touch. Content sits on the
page and is never boxed. Structure comes from type, whitespace and a few rules.
Controls look the way they look in the products people already use on e-ink
(Kindle, Kobo, reMarkable) and in good reading apps (Apple Books, Instapaper,
Reeder): an icon in the top bar, a chevron at the end of a row, a switch, a
filled button at the foot of a dialog.

The test for every screen: **would it look at home in one of those products?**
If a screen has more lines, boxes, labels or bold type than the matching Kindle
or Kobo screen, take some out. Calibrate against the products, not against a
checklist: a checklist rule ("no bare word is ever a control") is what boxed
revision 2 in, and a checklist rule ("nothing is gray") is what made revision 3
louder than its references.

### Principles

1. **Affordance comes from convention and placement, not from boxes.** A glyph
   in the top bar is a button because that is where buttons are. A word at the
   foot of a dialog is an action. A row with a chevron opens a page. Nothing
   gets a box just to say "tap me".
2. **Targets are large even when nothing is drawn.** Every control has at least
   a 48 dp target; rows are full-width.
3. **Boxes are earned.** Only a button that commits, a text field, a popup, and
   a switch or radio have an outline. Content never does.
4. **Literata on a diet.** Literata for what you read, Source Sans 3 for what
   you operate. Literata is set at 400 almost everywhere. 600 appears for
   exactly two things: an unread headline and the article title. Group names
   take 500. Page titles and section heads are regular.
5. **One signal per state.** Unread is weight, not weight plus a dot. Starred
   and listening are the filled glyph, not a filled glyph plus a bold label.
   Chosen is a check or a radio, never also bold. (The chosen tab is the one
   exception, section 4.3.)
6. **Rules only where whitespace can't do the job.** Between article items,
   between settings rows, and between groups of feeds. Not between feeds inside
   a group, not between options in a list of choices, never around a single
   element.
7. **Black, one gray for text, one gray for lines.** Pure black for text, the
   rule under the bar and the tab underline. `ink2` (#666) for meta, summaries,
   descriptions and counts. `line` (#888) for hairlines.
8. **The page holds still.** No motion, no shadows, no dim. Popups appear in
   their final form; the app never flashes the panel on its own (section 7).

---

## 2. Tokens

### 2.1 Ink

| Token   | Light          | Dark      | Use                                                                                                                                 |
| ------- | -------------- | --------- | ----------------------------------------------------------------------------------------------------------------------------------- |
| `ink`   | `#000000`      | `#FFFFFF` | Text, glyphs, fills, the tab underline, popup borders, button outlines                                                              |
| `ink2`  | `#666666` (L6) | `#AAAAAA` | Source lines, timestamps, summaries, row descriptions, counts, help text, captions, the bar status line; disabled text and controls |
| `line`  | `#888888` (L8) | `#555555` | Hairlines between rows and groups, menu group separators, the slider track                                                          |
| `rule`  | `#000000`      | `#BBBBBB` | The 2 px rule under a bar and above a bottom toolbar                                                                                |
| `paper` | `#FFFFFF`      | `#000000` | Page, inside of popups, knock-outs                                                                                                  |
| `wash`  | `#EEEEEE`      | `#222222` | An image slot before its image loads                                                                                                |

All values sit on the panel's 16 levels, so HD mode draws them without
dithering. In Speed mode's 1-bit draw `ink2` thresholds to black (still
readable) and `line` to white, so hairlines drop out there and whitespace alone
carries the structure; that is acceptable because no screen depends on a
hairline to be understood. A disabled control is told from an enabled one by its
gray title and its reason in words ("Unavailable while Boox dark mode is off"),
and in Speed mode by the reason alone.

Images keep their own tones: grayscale, contrast x1.06-1.08, dimmed to 82% in
dark mode.

### 2.2 Type

Families (all SIL OFL 1.1, bundled):

| Role                  | Family                                                           |
| --------------------- | ---------------------------------------------------------------- |
| Reading and editorial | **Literata**: made for e-reading, with optical sizes             |
| Interface             | **Source Sans 3**: humanist, tabular figures, sturdy at 14-17 sp |
| Reader alternatives   | Source Serif 4, Atkinson Hyperlegible Next                       |
| Code in articles      | Source Code Pro                                                  |

**Literata: three steps, plus the article title.**

| Token     | Size / line, weight                     | Used for                                                                                                  |
| --------- | --------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| `title`   | 22 / 28, 400                            | Page titles in the bar, section heads on settings pages; "Read Ink" masthead at 500; dialog titles at 500 |
| `head`    | 18 / 23.5, **600 unread**, 400 read     | Article headlines in lists                                                                                |
| `group`   | 18 / 24, 500                            | Group names, "All unread"                                                                                 |
| `entry`   | 17 / 22, 400                            | Feed names, typeface choices                                                                              |
| `body`    | 18 / 28, 400 (12-26 by the size slider) | Article text                                                                                              |
| `dek`     | italic 17 / 26, 400                     | Standfirst, one step under the body                                                                       |
| `display` | 30 / 36, **600**                        | The article title in the reader, nothing else                                                             |

**Source Sans 3.**

| Token      | Size / line, weight              | Used for                                                            |
| ---------- | -------------------------------- | ------------------------------------------------------------------- |
| `rowTitle` | 17 / 22, 600                     | Settings row titles                                                 |
| `item`     | 17 / 22, 400                     | Menu items, values in fields, the reader bar label ("← Technology") |
| `label`    | 16, 400 (600 for the chosen tab) | Tabs, values at a row's end                                         |
| `action`   | 16 / 20, 600                     | Button labels, text actions ("Cancel", "Undo")                      |
| `divider`  | 15 / 20, 600                     | Date dividers ("Today")                                             |
| `meta`     | 15 / 20-21, 400, `ink2`          | Summaries (2 lines), descriptions, counts, help text                |
| `source`   | 14 / 18, 400, `ink2`             | Source and age over a headline; bar status ("Synced 10:40")         |
| `tool`     | 13 / 16, 400                     | Toolbar labels, always regular                                      |
| `caption`  | italic 14 / 19, `ink2`           | Image captions                                                      |
| `aa`       | 22, 400                          | "Aa" in the reader bar, at the glyphs' height                       |

Rules: 13 sp is the floor and only in toolbar labels under a glyph. Nothing
lighter than 400. No caps, no letter-spacing on interface text. Hyphenation on
in articles, ragged right by default. Counts and times use tabular lining
figures.

**Dark mode keeps light's weights.** Revision 3 raised every weight one step in
dark; on the renders that made group names look bolder still. The art director
asked to go the other way and drop one step. Revision 4 does neither: a straight
inversion with identical weights, which is what Kindle and Kobo do and which
keeps line breaks identical between light and dark (section 4.15 says why).

### 2.3 Strokes

Written in device pixels and converted with the density, so they never straddle
pixels:

| Token      | Width | Color  | Job                                                                           |
| ---------- | ----- | ------ | ----------------------------------------------------------------------------- |
| `rule`     | 2 px  | `rule` | Under the top bar (or under the tabs, which carry it), above a bottom toolbar |
| `hairline` | 1 px  | `line` | Between rows; between groups; menu group separators                           |
| `tab`      | 6 px  | `ink`  | The chosen tab's underline                                                    |

Edges that hold on their own take 2 px of `ink`: a popup's border, a button's
outline, a switch or radio ring, a text field while typing. A text field at rest
has a 1 px `ink` outline.

Rows run their text on the 24 dp gutter; their hairline runs 12 dp past it on
both sides (12 to 428 dp), as on Kobo, and an inverted row fills the same
extent. Row heights are rounded up to whole device pixels, so every hairline
after a row lands on a pixel (`assets/snap.js`; a layout modifier in `:ink`).

### 2.4 Shape

- Square corners on content, buttons, fields and popups.
- Round where convention says round: the switch (a pill), the radio, the slider
  knob, and round dots in glyphs.

### 2.5 Space and size

- Base unit 4 dp. Gutter 24 dp everywhere (about 44 characters at 18 sp in the
  reader). Rules and inverted rows run 12 dp past the gutter.
- Targets at least 48x48 dp. Icon buttons 48x48 with a 25.6 dp glyph, edge to
  edge, 8 device px (4.27 dp) from the screen edge so every glyph lands on whole
  pixels.
- Top bar 56 dp; tabs 48; toolbar 64.
- Rows: feed 44 (the last in a group 52, with 8 dp before the group's rule),
  group and "All unread" 56, settings 56 (one line) or 74 (two lines), value and
  switch rows 52-56, typeface choice 48, menu item 48, article row by content
  (about 115-150).
- Controls: button 46 tall with 22 dp padding; text field 50; switch 46x26;
  radio 22; slider knob 18.
- Leading under two-line titles: 4 dp between "Read Ink" and "Synced 10:40", 10
  dp between a dialog title and what follows.

---

## 3. Navigation

No bottom navigation bar.

1. **Contents and drill-down.** Home is a table of contents: "All unread", then
   groups with their feeds indented beneath. Tap a name to open its articles, an
   article to read it. Every drilled page starts with a back arrow.
2. **Tabs** (Unread / Starred / All) sit under the top bar on home and in
   article lists. They filter in place. They carry no counts: on home the "All
   unread 142" row right below gives the number and is the tap target, and
   Kobo's tabs carry none either.
3. **Title as menu.** The home masthead "Read Ink ⌄" opens the account menu.
4. **Long-press for actions.** Long-press a feed or group: the row inverts and a
   short action menu hangs from it (Rename…, Move to group…, Edit address…,
   Clear articles…, Unsubscribe…, then Feed settings), as Kindle does for a
   book. Per-feed switches live on the feed's settings page
   (`18-feed-settings`), not in a sheet. The article list's overflow menu has
   "Group options…" (or "Feed options…"), so nobody needs to know the gesture.
5. **Search** replaces the tabs with a search field in the same slot, so opening
   search moves nothing else.
6. **End of list** replaces pull-to-load: a "Mark all 61 as read" button and a
   "Next: Long reads" row with a chevron.
7. **Reader chrome waits for a tap.** The reader opens on the page alone; a tap
   in the middle summons both bars over it (section 4.13).

---

## 4. Components

### 4.1 States

| State                             | Drawing                                                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| --------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| Pressed                           | The element's own rectangle inverts (row within its rule extent, icon button target, menu item edge to edge inside the border, button). No hairline or paper gap touches the block: the row's own hairline and the one above it are hidden. Shown only once the touch is surely a press, never while it may still become a swipe: on release as a tap (held 80 ms), or once held past the long-press timeout, until it lifts. If the press navigates, it stays inverted until the destination's first frame. |
| Chosen / on                       | One convention per control: a check or a filled radio for a choice, a filled switch, a filled glyph in a toolbar (the label stays regular), the 6 px underline for a tab.                                                                                                                                                                                                                                                                                                                                    |
| Selected for options (long-press) | The row stays inverted while its menu is open, as reMarkable marks a selected file.                                                                                                                                                                                                                                                                                                                                                                                                                          |
| Unread                            | Headline weight 600. Read is 400. No dot.                                                                                                                                                                                                                                                                                                                                                                                                                                                                    |
| Disabled                          | `ink2` text and strokes, and the reason in words.                                                                                                                                                                                                                                                                                                                                                                                                                                                            |
| Focused (keyboard, D-pad)         | A 2 px ring 3 dp outside the element.                                                                                                                                                                                                                                                                                                                                                                                                                                                                        |

### 4.2 Top bar

56 dp, paper, a 2 px `rule` along the bottom, never collapses.

- **Home:** masthead "Read Ink" (Literata 22/500) with a plain chevron 6-8 dp
  after it, drawn at the title's stroke weight and centred on its x-height (it
  opens the account menu). Under it, 4 dp down, the status line in `ink2`
  ("Synced 10:40", "Syncing 4 of 12 feeds"). At the end: sync, add, settings.
- **Page:** back arrow, title (Literata 22/400, as Kobo's "Reading settings"),
  up to three icons.
- **Reader:** back arrow plus the name of where it goes ("← Technology", Sans
  17/400, as Kindle's "← Library"), then "Aa" (Source Sans 22/400, the height of
  the glyphs beside it), share, more.
- Icons are plain glyphs on 48 dp targets. No cells, no dividers, no boxes.
- When tabs follow, the bar has no rule of its own; the tabs carry it, so the
  chrome has one line.
- Syncing: the status line counts, at most one update a second. The sync icon
  does not change, so nothing blinks.

### 4.3 Tabs

Words, left-aligned on the gutter, 28 dp apart, 48 dp tall, on the 2 px rule.
The chosen tab has a 6 px underline the width of its label sitting on the rule,
and its label is 600. That is two signals, kept on purpose: it is how Kindle's
and Kobo's own tabs look ("Books | Authors | Collections"), and on a 300 ppi
panel the weight change is what you see first at arm's length. No counts.
Tapping a tab swaps the list in one frame once the data is ready.

### 4.4 Toolbar

Icon over a word (Sans 13/400), equal columns, 64 dp tall, no dividers, a 2 px
rule on top. Off: outline glyph and a verb ("Mark unread", "Listen"). On: filled
glyph; the label states the state ("Starred") but stays regular. Read aloud is a
process: while it runs the item reads "Stop · 40%" with the `stop` glyph, the
percentage changing once per paragraph, still regular.

### 4.5 Buttons, text actions, links

| Kind                 | Look                                                       | Where                                                                                                                    |
| -------------------- | ---------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------ |
| **Primary button**   | Ink fill, paper label, Sans 16/600, 46 dp tall             | The one committing action of a dialog or form ("Find feed", "Unsubscribe"). One per surface.                             |
| **Secondary button** | 2 px outline, ink label                                    | A second committing action, or a lone one on a page ("Unsubscribe" at the foot of a feed's settings, "Try again"). Rare. |
| **Text action**      | A word, Sans 16/600, on a 48 dp target, nothing drawn      | Where an action is expected: a dialog's foot ("Cancel", "Keep"), a toast's end ("Undo").                                 |
| **Link**             | Underlined text in the running sentence, 2 px, 3 dp offset | An alternative inside a dialog or note ("Have a list of feeds? Import an OPML file"), as Kindle links "Device Options."  |

Pressed inverts (a primary button's pressed state is paper with an ink outline).
Disabled is `ink2` ("Finding…" while a search runs). Destructive actions are
primary only inside their own confirmation, named for what they do, with the
safe choice as a text action beside it.

Never a settings row (title plus chevron) inside a dialog; never a bare centred
word as a control where a product would put a status (the image viewer's
revision-3 "Fit to screen").

### 4.6 Rows

**Contents (feeds home).** Kobo's collections list with Reeder's foldable
groups.

- "All unread" (Literata 18/500) and its count, then a hairline.
- Group: a plain chevron at the start (down when open, right when closed) on its
  own 48 dp target, which folds and unfolds; the name (Literata 18/500), which
  opens the group; the count.
- Feed: indented to the group name (56 dp), Literata 17/400, count. Feeds inside
  a group have **no hairlines**: the indent and the spacing group them. One
  hairline closes each group (after its last feed, or under a closed group's
  row).
- Counts: Sans 15/400 in `ink2`, tabular, right-aligned on the name's baseline.
  Zero shows nothing. Cap at 999+.
- No per-row control. Long-press inverts the row from the name's indent minus 12
  dp to 428 dp, and opens the action menu (4.11).
- Feed icons: a setting, off by default. When on: grayscale favicon, 22 dp, no
  frame; a missing one becomes the initial in Literata 500.

**Article row** (Instapaper's list).

- Source line: "The Verge · 2h" in Sans 14 `ink2`, plus a small filled star when
  starred.
- Headline: Literata 18/23.5, 600 unread, 400 read, up to 3 lines. Weight is the
  only unread mark.
- Summary: Source Sans 15/21 in `ink2`, 2 lines at most. This is the page's
  lighter level; with it each item reads as a headline and a whisper rather than
  two blocks of near-black serif.
- Thumbnail: 72 dp square at the end, no frame, its top edge on the headline's
  cap height (not the source line), its slot reserved before it loads.
- A hairline between rows; date dividers ("Today", Sans 15/600) between days.
  Pressed inverts the row within its rule extent. Long-press opens the row menu
  (star, mark read above / below, share, open in browser).

**Settings rows** (Kindle's Device options). Title in Sans 17/600, a description
under it in Sans 15 `ink2`, and an end that says what a tap does:

| End                       | Meaning                                                                     |
| ------------------------- | --------------------------------------------------------------------------- |
| Chevron right (`forward`) | Opens a page                                                                |
| Value + chevron down      | Opens an anchored menu of values with a check (Kobo)                        |
| Switch                    | Changes in place                                                            |
| Check                     | The current choice in a list of options on a page (typeface)                |
| Radio                     | The current choice on a sub-page of options that need explanations (Kindle) |

No leading icons. The whole row is the target. Hairlines between rows; none
between the options of one choice (typeface, radio sub-page).

### 4.7 Section heading and date divider

- **Section heading** on pages of controls: Literata 22/400, sentence case, 30
  dp of space above and 4 below, no rule ("Reading", "Feeds"), as reMarkable's
  Gestures page.
- **Date divider** in article lists ("Today", "Yesterday"): Sans 15/600. A serif
  heading there would read as another headline.
- Short surfaces (a menu, a dialog) have no headings. A menu may carry one
  `ink2` label over a group when it removes repeated words ("Mark as read: All /
  Older than a day / Older than a week").

### 4.8 Switch, radio, check

- **Switch:** a 46x26 pill with a 2 px ring. Off: paper track, small ink knob at
  the start. On: ink track, paper knob at the end. The whole row toggles.
  Two-valued settings are switches, not menus ("Justify text", not "Alignment:
  Left ⌄").
- **Radio:** 22 dp ring; chosen has a 12 dp dot. At the end of the row. Used
  only on a Kindle-style sub-page where options need a line of explanation each.
  Never in a dialog.
- **Check:** the `check` glyph at the end of the chosen row, in `ink`, no box.
  Used in lists of options on a page and in menus.
- No checkbox. A multi-select list uses switches.

### 4.9 Slider

For a value with many steps (text size), as Kindle draws it: a 2 px track in
`line`, the filled part 4 px of `ink` up to an 18 dp filled round knob, no tick
marks. A small serif "A" at the start, a large one at the end, the value
right-aligned above. Dragging moves step by step; tapping the track jumps; the
panel redraws only the slider's rectangle.

### 4.10 Text field

The field (50 dp, Sans 17), help below (Sans 15 `ink2`). 1 px `ink` outline at
rest, 2 px while typing. Nothing inside but the text and a steady 2 px cursor:
no action cells, no clear cell. The keyboard covers paste and clear; a password
field adds a "Show" text action after the field, not inside it.

- No separate label when the dialog's title already says what the field is for;
  the placeholder (`ink2`, "Site or feed address") and the help line carry it.
  On a form with several fields, a label above in Sans 15/600.
- Error: 2 px outline and a 600 message in `ink`, led by the inline `alert`
  glyph ("No feed found here").
- Disabled: `ink2` outline and text, with the reason as help text.
- Search: the same field in the tabs' slot, with a search glyph at its start and
  "Done" as a text action at the end of the bar.

### 4.11 Popups

All popups: paper, square corners, a 2 px `ink` border and nothing else. No halo
of paper around them, no band, no shadow, no dim, no motion. The page behind
stays exactly as it was; a popup's border may cross page text, as Kobo's
dropdown does. Each appears in its final form in its own window (section 7).

**Menu** (Kobo's dropdown, Kindle's long-press menu). A compact list anchored to
its trigger:

- Overflow: right edge 8 px from the screen edge, hanging from the bottom of the
  tabs so its top border sits on their rule.
- Value row: right edge on the row's rule end (428 dp), overlapping the row's
  bottom by 6 dp, so it reads as dropping from the value.
- Long-press: from the bottom of the inverted row, its left edge on the block's
  left edge, so the two read as one shape.

Width fits the longest item (216-256 dp). 8 dp of paper inside the border at top
and bottom. Items 48 dp, Sans 17/400, with an end slot for a count (`ink2`) or a
check (`ink`). The item you touch inverts edge to edge inside the border. Groups
are split by a `line` hairline with 8 dp of space on each side, so a separator
never sits right under a pressed row. A value that opens another step ends in
"…". Disabled items are `ink2` and say why ("Share (offline)"). Dismiss on
outside tap or choice.

A menu replaces both of revision 3's Android patterns: the radio choice dialog
(six options are a menu with a check) and the options sheet with a toolbar
(long-press is a menu; switches are on a page).

**Dialog** (Kindle's tutorial dialog). 16 dp from the screen sides, **24 dp of
padding on every side**, so the right edge of the primary button lines up with
the right edge of the body and the field. Title Literata 22/500, 10 dp to what
follows; body Sans 16/400; content; a foot aligned to the end: text actions,
then at most one filled button.

- Placed at the vertical centre of the page, then moved up to the nearest
  boundary between page rows, so its top border never cuts a row's text in half.
  With the keyboard up, the same rule applies to the space above it
  (`SOFT_INPUT_ADJUST_RESIZE` on the dialog window only).
- Confirm: "Keep" (text action) and "Unsubscribe" (primary).
- Text entry: the field, its help, an optional link, the foot.
- Never stack dialogs: a second step replaces the content in the same box. A
  taller step may grow the box once, downward: its top edge stays and its foot
  moves down. It never shrinks, moves or stacks. An action in progress keeps its
  place ("Find feed" becomes a disabled "Finding…").

**Toast.** A bordered strip 16 dp from the bottom and sides: a message in Sans
16, and an optional text action ("Undo"). It stays at least 5 s.

There is no sheet component. Options for one thing are a long-press menu and,
for anything with switches, a page.

### 4.12 Loading, progress, empty, error

- Loading: a static italic line in `ink2` where the content will appear,
  optionally led by `hourglass`. No spinners, no skeletons.
- Progress: the count in words ("Syncing 4 of 12 feeds"), at most one update a
  second. A bar only where a long task runs in view: the slider's track and
  fill, in coarse steps.
- Empty: a dinkus (`* * *`), one sentence in Literata italic, one secondary
  button ("Show all articles").
- Error: the `alert` glyph and a 600 one-line summary, a plain explanation in
  `ink2`, a "Try again" secondary button.

### 4.13 Reader

- **At rest** (`08-reader`): the page alone, as Kindle and Instapaper open a
  book. A quiet footer in Sans 13 `ink2` ("7 min left in article", "12%"). The
  page ends on a whole line above it. Pages turn as 4.18 says: a tap in the
  start or end third, a swipe, the volume keys.
- **Summoned** (`16-reader-dark`): a tap in the middle of the page draws the top
  bar (4.2) and the bottom toolbar (4.4: Starred, Mark unread, Full text,
  Listen, Next) over the same page, without reflowing it. "Hide toolbars while
  reading" defaults **on**; turned off, both bars stay.
- Head: source and section (Sans 15 `ink2`), headline (Literata 30/36/600),
  standfirst (Literata italic 17/26, one step under the body), byline (Sans 15
  `ink2`), then the body. No rule between head and body; space does it. The
  page's top margin (72 dp below the status bar) is where the bar lands when
  summoned, so nothing important hides under it.
- Body Literata 18/28, 24 dp margins, 14 dp between paragraphs, hyphenated,
  ragged (justify optional). No invented lead-in caps.
- Light and dark set the same hyphenation, measure, weights and headline breaks;
  only the colors swap.
- Links underlined, 2 px, 3 dp offset. Pull quotes: a 4 px start bar, Literata
  italic 21/28. Subheads Literata 21/600. Code in Source Code Pro 15.
- End of article: a hairline, "Next in Technology" (Sans 15/600), then the next
  headline as a row with a chevron.

**WebView renderer.** The default renderer gets the same tokens through injected
CSS so the two renderers match:

- Fonts load from the app's bundled files through `WebViewAssetLoader`, one
  `@font-face` per static instance, `font-display: block`.
- Custom properties set from Kotlin on load and on every settings change:
  `--ink`, `--ink2`, `--line`, `--paper`, `--face`, `--size`, `--lh`,
  `--measure`, `--justify`, `--weight-shift` (Bolder text only), and
  `--px: calc(1px / <devicePixelRatio>)` so strokes are written as
  `calc(2 * var(--px))`.
- `hyphens: auto` with the article's `lang`, in both themes.
- `img { max-width: 100%; height: auto; filter: grayscale(1) contrast(1.06) }`
  (plus `brightness(.82)` in dark), explicit image sizes from the parser so
  loading never reflows,
  `* { animation: none !important; transition: none !important }`. Publisher
  colors, backgrounds, shadows and radii are stripped. `video` and `iframe`
  become a 16:9 `wash` slot with the `play` glyph.

**Reading view settings** (`13-settings-reading`, Kobo's Reading settings and
Kindle's Aa panel): a live specimen at the top; typeface as a list with a check,
each name in its own face, no hairlines between them; text size as the slider;
line spacing as a value row that opens a menu; Justify text, Hyphenation, Bolder
text and Hide toolbars as switches.

### 4.14 Image viewer

A full-screen window (content, not a popup), paper background. Top bar: close at
the start; fit / actual size (`fit`), save and share at the end. The image fits
the width, centred, caption below in Sans italic 15. Bottom bar, Kindle-style:
previous arrow, "2 of 3" centred as a status, next arrow; a swipe, or a volume
or page key, goes to the next or previous image as it turns a page (4.18).
Double-tap and pinch zoom too, redrawing only the image's rectangle.

### 4.15 Dark mode

A straight inversion, as on Kindle and Kobo: the tokens swap, row hairlines
become `#555` so they don't ladder, the bar rule dims to `#BBB`, the tab
underline and text stay white, photos dim to 82%.

Weights do not change. The art director asked for one step lighter in dark to
offset blooming; I did not take that, for two reasons. Blooming is an
emissive-display effect: on a reflective e-ink panel, white strokes on black
read thinner if anything, which is why Boox offers bold text in dark mode (and
why revision 3 went one step heavier). And any weight change reflows the text,
which breaks the other request, that light and dark set identical lines and
headline breaks. What made revision 3's dark screens look bold was its extra
weight step, now gone, and the white hairline ladder, now dim and mostly
removed. "Bolder text" remains a reader setting for anyone who wants heavier
strokes. Check on the device (section 9).

Pressed rows still invert (briefly white); the row selected for options is the
one lasting white block, and it is one row tall. (Boox turned out to have no
per-app dark mode that could invert the app twice; see As built.)

### 4.16 Two-pane

On wide windows: a 360 dp list pane and a reader pane, separated by a 2 px rule.
Each pane has its own top bar; the tabs belong to the list pane; the open
article's row stays inverted, like a row selected for options. Rows are minimum
heights: at large font scales they grow.

### 4.17 Scripts and right-to-left

- Literata and Source Sans 3 cover Latin, Greek, Cyrillic and Vietnamese. Other
  scripts fall back to the system's Noto serif and sans for the same role
  (`Typeface.CustomFallbackBuilder`, and the same order in the WebView), so
  nothing extra is bundled.
- RTL mirrors by start and end: back arrow, chevrons, `arrow-*`, `undo` and
  `browser` mirror; counts and row ends move to the left edge; menus anchor to
  the left; the dialog foot reverses (primary still at the end).

### 4.18 Pages

Most e-ink products page instead of scrolling: Kindle's and Kobo's books, and
the lists of Boox's own Library, turn one screen at a time. Every frame a scroll
draws is a panel update, and on e-ink each leaves a ghost, so a screen that
jumps once reads better than one that slides. Paper pages by default, lists and
the reader alike; continuous scrolling is a setting (below).

**A page is a whole screen of whole rows.**

- The next page starts at the first row that was not fully visible; the previous
  page ends at the row just above the current first row. No row is ever cut at
  the top or bottom of a page. A row is anything a popup's edge may not cut
  either (4.11's row boundaries): list rows, section heads, date dividers, the
  slider row. Space between rows (a section head's padding) is never a row of
  its own.
- A row taller than the page is the one exception: it is shown a page at a time,
  so nothing is ever out of reach and no gesture is ever stuck.
- The last page starts on a row like every other, with paper below its last row,
  as the last page of a chapter does; it does not pull earlier rows back to fill
  the screen. Padding at the end of a list (up to 24 dp, with no row in it)
  never makes a page of its own.
- Pages are counted from the top: page 1 starts at the first row, and each page
  starts where the one before it ended. Turning back and forth lands on the same
  pages, so "3 of 7" always shows the same rows.

**Turning.** There is no animation and no drag-follow: a turn is one jump, drawn
as one partial update of the content area (section 7).

- **Swipe** up or left for the next page, down or right for the previous one
  (mirrored in right-to-left layouts), one page per gesture however long or fast
  it is. The list does not move under the finger; nothing flings.
- **Volume keys**: volume down for the next page, volume up for the previous
  one, as Boox's Reader does by default. On by default ("Turn pages with volume
  keys"); turned off, the keys change the volume again.
- **Page Down / Page Up** on a keyboard or a page-turner remote, always.
- In the reader, a tap in the left third turns back and a tap in the right third
  turns forward, Kindle's zones (mirrored in right-to-left layouts); the middle
  third still summons the chrome (4.13). Taps on links and images go to them,
  not to the zones.
- Keys go to the page in front: the screen on top of the back stack, or, in two
  panes, the pane touched last. Taps on rows, long-presses and buttons work
  exactly as on a scrolling page; a swipe that starts on a row turns the page
  and does not press it.
- At the first or last page a turn back or forward does nothing and draws
  nothing.

**The page footer.** Lists show where they are in a quiet footer at the foot of
the page: "2 of 7", Sans 13 (`tool`) in `ink2`, centred on a 36 dp strip of
paper above the navigation bar, like the folio in Boox's Library and Kindle's
"Page 2 of 7". No arrows, no rule, no box. The count is honest: until every row
of a list has been measured (a list that loads as it goes, such as an article
list before its end, cannot be), it shows the page alone, "2", and never a
guessed total. A list that fits on one page keeps the empty strip, so nothing
moves when it grows. The reader keeps its own footer (4.13), whose notes
describe the article rather than the page count.

**The reader.** Each page ends on a whole line above the footer (the whole-line
page end the WebView renderer already sets with `inkPageEnd`), and the next page
starts with the line after it. Head, paragraphs, quotes and code break between
lines, never through one. An image taller than a page is scaled down to fit one
page with its caption; one that cannot be (a very tall infographic) is shown a
page at a time, as a tall row is. Both renderers, the default WebView one and
the native one, page the same way.

- Every page runs from 24 dp under the status bar to the footer. The first
  page's head still starts at the 72 dp top margin (4.13); later pages start
  their text 24 dp down, so a page holds two more lines, and the summoned top
  bar covers their first line or two, as Kindle's covers a book's.
- The "Next in Technology" block is one row: it ends the last page whole, or
  starts a page of its own.
- The footer's percentage is the page's share of the pages ("3 of 9" reads 33%),
  100% and "End of article" on the last page only; the minutes left follow it.
  It changes in the same frame as the page.
- A tap on a link or an image goes to it wherever it is on the page. A tap that
  only clears a text selection turns nothing. A long press still selects text.
- A turn by any means dismisses summoned bars with it, as on Kindle. With "Hide
  toolbars while reading" off, the bars stay and each page runs between them.
- A reader left between two page starts (its text restyled from the Aa page)
  moves to the start of the page it is on; one left scrolled to its end shows
  the last page.

**Settings.** On the E-ink display page, in a "Pages" section above "Refresh":

- "Turn pages instead of scrolling", a switch, on by default. Off, lists and the
  reader scroll continuously as before, with no footer count; the volume keys
  and Page Down / Page Up then move one screen at a time, snapped to rows the
  same way.
- "Turn pages with volume keys", a switch, on by default.

"Clean up after long scrolls" only applies to continuous scrolling, so it is
shown disabled, with that reason, while pages are on.

---

## 5. Icons

A custom set drawn for Paper: `assets/icons.js`, exported as `icons/*.svg`, 69
glyphs, original work under Read Ink's license.

- Grid 24 units, live area 3-21.
- **Stroke 1.5 units**, down from 2, so a glyph at bar size is about as dark as
  the Source Sans regular label beside it (Kindle's and Kobo's icons are light;
  revision 3's were reMarkable-heavy). Square caps on open strokes; round joins
  where the object is round (star, bookmark, speaker, folder).
- **Pixel-snapped.** Drawn at a whole number of device pixels per unit:
  `k = max(1, round(density))` for bars, rows and toolbars. On the Palma that is
  2 px per unit (48 px, 25.6 dp) and a 3 px stroke. Paths are written on whole
  units and the glyph is shifted by a quarter unit, so the 3 px stroke's
  straight edges fall on whole pixels. The inline size (`k = 1`, 12.8 dp) is for
  a filled star in meta and the alert glyph in an error line only. In Compose
  the stroke comes from `LocalIconStroke` in px (3 at k = 2) and the
  quarter-unit offset is a `translate` in the `ImageVector`.
- Outline at rest, filled when on: `star`/`star-on`, `article`/`article-on`,
  `listen`/`listen-on`.
- Revision 4 changes: `settings` is an eight-tooth gear with finer teeth and a
  smaller hub; `unread` is a closed envelope and `read` an open one, both to the
  full live area (the small dot and ring looked like bullets and radios); `stop`
  is a full-size media square; `mark-all-read` is a double check; `sort` is a
  pair of up and down arrows; `fit` (four corners) is new for the image viewer;
  `more` and `share` have slightly smaller dots to match the thinner stroke.
- "Aa" is set as type (Source Sans 22/400), not drawn.

Role to glyph:

| Role                                                  | Glyph                                                                     |
| ----------------------------------------------------- | ------------------------------------------------------------------------- |
| Back; close                                           | `back`; `close`                                                           |
| Drill in (row end); open menu (row end); fold group   | `forward`; `chevron-down`; `chevron-down` / `chevron-right`               |
| More options                                          | `more`                                                                    |
| Settings; sync; add / subscribe; search; share        | `settings`; `sync`; `add`; `search`; `share`                              |
| Account menu (masthead)                               | `chevron-down`                                                            |
| Star; mark unread / read                              | `star` / `star-on`; `unread` / `read`                                     |
| Full text; read aloud / stop; next / previous         | `article` / `article-on`; `listen` / `stop`; `arrow-right` / `arrow-left` |
| Fit / actual size; save image                         | `fit`; `download`                                                         |
| Open in browser; rename; clear articles; unsubscribe  | `browser`; `edit`; `clear`; `delete`                                      |
| Mark all / above / below as read                      | `mark-all-read`, `mark-above`, `mark-below`                               |
| Sort; expand / collapse all; scroll to top / bottom   | `sort`; `unfold` / `fold`; `arrow-up` / `arrow-down`                      |
| Feed / local account; group; new group; move to group | `feed`; `folder`; `folder-add`; `folder-move`                             |
| Notifications                                         | `bell` / `bell-off`                                                       |
| Accounts                                              | `person`, `people`, `person-add`, `person-off`                            |
| Update available                                      | `upload`                                                                  |
| Paste, copy, undo                                     | `paste`, `copy`, `undo`                                                   |
| Show / hide password; certificate                     | `eye` / `eye-off`; `key`                                                  |
| Info, error, help; loading; language                  | `info`, `alert`, `help`; `hourglass`; `globe`                             |
| Image, video, play; bookmark                          | `image`, `video`, `play`; `bookmark`                                      |
| E-ink display / refresh screen                        | `display`                                                                 |

Menus and settings rows carry no icons. Brand marks (FreshRSS, Feedly,
Inoreader, Fever, GitHub) stay as their own drawables, drawn in ink.

---

## 6. Reading the references

What each screen borrows, so later changes can be checked against the same
products (`../references/`):

| Screen                           | Closest references                                                                                                          |
| -------------------------------- | --------------------------------------------------------------------------------------------------------------------------- |
| 06 Feeds                         | Kobo Collections (name, count, rule extent past the text), Reeder sources (plain group chevrons, whitespace inside a group) |
| 07 Article list                  | Instapaper (serif title, gray sans summary, thumbnail at the end), Kindle and Kobo tabs                                     |
| 08 Reader at rest                | Kindle reader (page alone, quiet footer)                                                                                    |
| 16 Reader summoned               | Kindle reader top bar ("← Library", Aa, icons) and toolbar; reMarkable selection bar (icon over word)                       |
| 09 Overflow menu, 11 Choice menu | Kobo settings dropdown (bordered, check on the current value)                                                               |
| 10 Subscribe                     | Kindle tutorial dialog (title, body, filled OK), Kindle's inline "Device Options." link                                     |
| 12 Settings, 18 Feed settings    | Kindle Device options (bold title, gray description, chevron); reMarkable Gestures (regular serif section heads)            |
| 13 Reading view                  | Kobo Reading settings (value rows), Kindle Aa panel (slider without ticks), Apple Books themes (a live specimen)            |
| 14 Feed actions                  | reMarkable long-press (the selected item inverts), Kindle long-press on a book (a short action menu)                        |
| 17 Image viewer                  | Kindle reader chrome (icons above, arrows and a status below)                                                               |

---

## 7. How things appear on the panel

Grounded in SDM traces of stock apps (about 60 traces: all partial updates with
the HAL's default waveform, no full refresh for any navigation, dialog, menu,
switch, tab, typing or launch). Paper's rules make that default look good: few
pixels change, in clean rectangles, between black and white.

| Event                                                                                                     | What draws                                                                                             | Refresh policy                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| --------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Press                                                                                                     | The target's rectangle inverts; if it navigates, it stays inverted until the destination's first frame | Nothing extra.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| Switch, check, slider                                                                                     | The control's own rectangle (and the row while pressed)                                                | Nothing extra.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| Tab change                                                                                                | The two tab labels and underline, and the list, in one frame once data is ready                        | Nothing extra.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                              |
| Navigation                                                                                                | The content area and the bar's title and status                                                        | No `applyGCOnce`, no forced redraw. Remove `FullRefreshEffect` from the back-stack, filter, theme, article-open, top-bar-tap and subscribe paths. Ghosts are left to the system and to the opt-in counter below.                                                                                                                                                                                                                                                                                            |
| Reader chrome                                                                                             | The two bars' rectangles, drawn over the page                                                          | Summon and dismiss are one update each; the page under them does not redraw.                                                                                                                                                                                                                                                                                                                                                                                                                                |
| Menu                                                                                                      | One window exactly the size of the menu's border box                                                   | No enter or exit animation (drop `AnimatedDropdownMenu`'s ~10 frames), no dim, no GC. Dismiss redraws exactly that rectangle.                                                                                                                                                                                                                                                                                                                                                                               |
| Dialog                                                                                                    | One window exactly the size of the dialog                                                              | Same as menus. Multi-step dialogs change content inside the same box: it may grow once downward (one update of the new box); it never shrinks, moves or stacks.                                                                                                                                                                                                                                                                                                                                             |
| Toast                                                                                                     | One window at the bottom                                                                               | Appears and leaves in one update each.                                                                                                                                                                                                                                                                                                                                                                                                                                                                      |
| Counts, status, sync                                                                                      | The count and the status line                                                                          | At most one update a second.                                                                                                                                                                                                                                                                                                                                                                                                                                                                                |
| Scrolling (continuous mode)                                                                               | Content area                                                                                           | In HD the system already draws A2 during the drag and GC16 after. In app-scope Speed (`ViewUpdateHelper.getFastModeIndex() == 2`), "Clean up after long scrolls" defaults on: one full refresh once the panel is idle after a scroll of more than a screen. Off by default in every other mode.                                                                                                                                                                                                             |
| Page turn (4.18)                                                                                          | Content area, and the footer's count                                                                   | One jump (`scrollToItem` / `scrollTo`, never an animated scroll), so the panel gets one partial update and no intermediate frames. No full refresh of the app's own; "Full refresh every N screens" counts each turn as a screen, as Boox's Reader counts pages for its GC every N pages. The system's scroll handling (A2 while the finger moves, a GC after) is turned off for the window while it shows paged content, as it is for Onyx's own apps, so a vertical swipe turns as a horizontal one does. |
| "Refresh screen" (overflow menu, E-ink display settings) and "Full refresh every N screens" (default off) | Whole screen                                                                                           | Only after the new content has drawn: `awaitUpdateFinished`, then `applyGCOnce` and invalidate.                                                                                                                                                                                                                                                                                                                                                                                                             |
| Experiment: "Flash new popups once" (default off)                                                         | The popup's window only                                                                                | One GC limited to that rect after its first frame, like Kindle's menus. Ship on in Speed only if it clears ghosts in under ~300 ms.                                                                                                                                                                                                                                                                                                                                                                         |

**Popup windows.** Revision 3 drew dialogs in a full-width paper band snapped to
row edges, and menus with an 8 dp paper halo. Both are gone: the band blanked
part of the page behind a dialog, and the halo cut page text mid-glyph, which on
a still screen looked like a render glitch. A popup's window is now its own
border box. A dialog's top edge still moves up to a row boundary
(`Modifier.rowBoundary()`), so it never halves a row at the top. Keep
`disableRegal` on popup show and `enableRegal` on dismiss.

**Mode.** Stock apps run in HD; third-party apps default to Speed (A2). Paper
reads in both, but text edges, the gray inks and photos look much better in HD.
The E-ink display page says which mode Read Ink is in, recommends HD and offers
"Open E-ink Center".

---

## 8. Building it in `:ink`

### 8.1 Tokens

- `InkColors(ink, ink2, line, rule, paper, wash)`, `lightInk()`, `darkInk()`.
- `InkStroke(hairline, rule, tab)` in px (1, 2, 6), exposed as `Dp` for layout.
- `InkType`: the roles in 2.2, with the reading and interface families injected
  so other apps can swap them. No dark weight shift; a `boldShift` for the
  reader's Bolder text only.
- `InkSpace` (gutter 24, rule overhang 12), `InkSize` (targets, bars, rows),
  `LocalIconStroke` (3 px at k = 2).
- `InvertedScope`: swaps ink and paper for a pressed element's content.

### 8.2 Layout primitives

- `Modifier.pixelSnap()`: rounds a row's height up to whole device px.
- `Modifier.rowBoundary()`: registers a row's top and bottom in
  `LocalRowBoundaries` (visible lazy items only), for dialog placement.
- `Modifier.invertedBlock(start, end)`: the pressed background within the rule
  extent, hiding the row's hairline and the previous row's.
- `Modifier.touchTarget(48.dp)`: grows the hit area without drawing.
- `AnchoredMenuPosition`: a `PopupPositionProvider` with three anchors: below
  the tabs at the trigger's end edge, below a value row at the rule end, below a
  long-pressed row at its block start.
- `CenteredDialogPosition`: centre, then up to the nearest row boundary; a
  dialog that grows keeps its top edge.

### 8.3 Components and migration

| Today                                           | Paper                                                                                                                                                                                                                                  |
| ----------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `InkTheme(colors, typography, shapes)`          | `InkTheme(colors, type, stroke)`; shapes removed                                                                                                                                                                                       |
| `Button` / `OutlinedButton`                     | `Button(kind = Primary)` / `Button(kind = Secondary)`                                                                                                                                                                                  |
| `TextButton`                                    | `TextAction`; `InlineLink` for an alternative in running text                                                                                                                                                                          |
| `IconButton` (circle)                           | `IconButton`: a glyph on a 48 dp target, nothing drawn; pressed inverts the target                                                                                                                                                     |
| `IconToggleButton`                              | `ToolbarItem(on = …)`: filled glyph when on, label always regular                                                                                                                                                                      |
| `OutlinedCard`                                  | Removed: rows, `Specimen`, section headings                                                                                                                                                                                            |
| `FloatingActionButton`                          | Removed: a bar icon or an end-of-list button                                                                                                                                                                                           |
| `Scaffold`, `TopAppBar`                         | `Page(topBar, tabs, bottomBar)`, `TopBar(back, title \| label \| masthead, status, actions)`; `ReaderChrome(visible)` overlays                                                                                                         |
| `NavigationBar`                                 | `Tabs(items)`, words only                                                                                                                                                                                                              |
| `HorizontalDivider`                             | `Hairline` (in `line`), `Rule`                                                                                                                                                                                                         |
| `AlertDialog`                                   | `Dialog(title, body, actions)`, `ConfirmDialog`, `TextDialog`                                                                                                                                                                          |
| `DropdownMenu`, `DropdownMenuItem`              | `Menu(anchor)`, `MenuItem(end = Count \| Check)`, `MenuLabel`, `MenuDivider`                                                                                                                                                           |
| `ModalBottomSheet`                              | Removed: `Menu` from a long-press; a settings page for switches                                                                                                                                                                        |
| Radio choice dialog                             | Removed: `Menu` with a check from a value row; `ChoicePage` with radios when options need explanations                                                                                                                                 |
| `Switch`, `RadioButton`, `Checkbox`             | `Switch` (pill), `Radio`, `CheckMark`; no checkbox                                                                                                                                                                                     |
| `Slider`                                        | `StepSlider`: thin track, filled part, round knob, no ticks                                                                                                                                                                            |
| `FilterChip`                                    | Removed: tabs, value rows, or switches                                                                                                                                                                                                 |
| `TextField` family                              | `TextField(placeholder, help, error, label?)`, `SecureTextField` (with a "Show" text action), `SearchField`                                                                                                                            |
| `Badge`                                         | Removed: counts are `ink2` text                                                                                                                                                                                                        |
| `CircularProgressIndicator`, `LoadingIndicator` | `LoadingLine`, `ProgressBar`                                                                                                                                                                                                           |
| `PullToRefreshBox`                              | Removed: the sync icon and status line; end-of-list rows                                                                                                                                                                               |
| `FullRefreshEffect`                             | Removed from navigation; `InkDisplay.requestFullRefresh()` for explicit refreshes                                                                                                                                                      |
| New                                             | `ContentsGroup`, `ContentsRow`, `ArticleRow`, `SettingsRow(end = Chevron \| Value \| Switch \| Check \| Radio)`, `SectionHeading`, `DateDivider`, `Toolbar`, `Toast`, `ReaderFooter`, `EmptyState`, `ErrorState`, `InkIcons`/`InkIcon` |

Keep from today's `:ink`: inverted press indication, no animation, the static
cursor, transient-window REGAL handling, `InkEpd` logging,
`awaitUpdateFinished`.

### 8.4 Fonts

Bundle static instances, so they render the same everywhere and the WebView can
load the same files: Literata text (12 pt) Regular, Italic, Medium, SemiBold and
display (24 pt) Regular, SemiBold; Source Sans 3 Regular, Italic, SemiBold, Bold
(Bold for Bolder text only); Source Serif 4 and Atkinson Hyperlegible Next
Regular, Italic, Bold (loaded only when chosen); Source Code Pro Regular. About
17 files, 2.5 MB.

### As built

Where the `:ink` code differs from the text above, and why:

- `Modifier.pixelSnap(minHeight)` takes the row's minimum height. Compose
  already lays out in whole pixels; what it does not do is round a dp minimum up
  (it rounds to nearest), so the modifier does that.
- `InkStroke` is `InkStroke(hairlinePx, rulePx, tabPx, iconPx)`, picked per
  screen by `InkStroke.forDensity()` from `k = max(1, round(density))` (1, 2, 6
  and 3 px on the Palma); `LocalIconStroke` is the icon stroke in px.
- `InkType.boldShift` counts weight steps among the weights the role's family
  bundles (regular Literata becomes Medium, regular Source Serif becomes Bold),
  since a fixed weight delta lands on weights some families do not ship.
- Literata display Medium is bundled as well (18 files), for the 22 sp masthead
  and dialog titles at 500.
- `InkType` also has `headRead` (the read headline) and `codeText` (Source Code
  Pro 15/22); `label` has a 20 sp line height.
- The icon set is `dev.sargunv.ink.icons.InkIcons`, generated from
  `ink/tools/icons/svg/`. `Icon` redraws an `InkIcons` glyph for any size that
  is a whole multiple of 24 px: `LocalIconStroke` at the screen's grid
  (`k = max(1, round(density))`), `round(1.5 * unitPx)` px at other multiples
  such as the inline size, shifted half a pixel when the stroke is odd. On the
  Palma (k = 2, 3 px) the vectors are drawn as built.
- Directional glyphs (back, forward, the left and right chevrons and arrows,
  undo, browser) are `autoMirror` and flip in right-to-left layouts.
- Line heights are drawn at the nearest whole device pixel, halves rounding
  down: Compose rounds every line box up, which made a 23.5 sp headline 45 px
  instead of 44 and a reader page a quarter line too tall. On the Palma the 28
  sp body line is 52 px (52.5 in the mockup), 21 sp is 39, 18 sp is 34.
- `label`, `meta`, `source` and `tool` have tabular lining figures built in.
- A dialog's outer edges are on the rule extent (12 dp from the sides, not the
  16 dp of 4.11), so its 2 px border covers the ends of every page hairline it
  crosses; at 16 dp the hairlines poked 4 dp out on both sides. It is centred in
  the space the status bar and keyboard leave, then snapped up to a row
  boundary. Toasts are on the rule extent at the sides too, for the same reason,
  and keep 16 dp at the bottom (above a bottom bar while one shows). A dialog
  snapped to the boundary right under the top bar's or the tabs' rule puts its
  top border on the rule: side by side, the two 2 px lines read as one 4 px
  slab.
- A group row's long-press block starts on the rule extent, not at the name's
  indent minus 12 dp (4.6): it takes in the fold chevron, so the whole row reads
  as one selected shape. Feed rows start at the indent as specified.
- A menu's minimum width depends on its anchor, as the mockups draw them: 256 dp
  for the overflow and long-press menus (a long-press menu then reads as one
  shape with its inverted row), 240 dp for a value menu. Longer items grow it to
  256 dp. A value menu's items are `ChoiceMenuItem`s, read as radio choices by
  accessibility services.
- The switch knob is concentric with the pill's end cap; the mockup's CSS knob
  sits about 1 dp nearer the top and the end (2-3 device px).
- The home masthead's status line sits 2-3 px lower than in `06-feeds`, and the
  tabs after the chosen one about 2 px further along (each tab reserves its bold
  label's width). Not yet fixed.
- `InkDisplay.refreshMode()` reads `ViewUpdateHelper.getFastModeIndex()`, which
  tells HD and Regal (0, `Standard`) from app-scope Speed (2) and the
  system-wide fast mode (1), but not HD from Regal. `openRefreshSettings()`
  returns false until an intent that opens Boox's per-app E-ink settings is
  confirmed on a device; the page then says where to find them.
- The step slider starts dragging only past the horizontal touch slop, so a
  vertical scroll that starts on it scrolls the page; a tap jumps to its step on
  release.
- `Hairline`, `Rule` and `VerticalRule` are the page-level lines (8.3), sized in
  whole device pixels.
- The fonts stay `res/font` resources; `InkWebFonts` serves the same files to a
  WebView by resource id, with matching `@font-face` rules. Their OFL texts ship
  in the APK's assets under `ink/licenses/`.
- Parts the spec implies but does not name, added while porting Read Ink:
  `MenuAnchor.BelowMasthead` (the masthead's account menu, hanging from the
  inverted masthead over the tabs, as a long-press menu hangs from its row) with
  `TopBarMasthead(inverted, menu)` while it is open; `DialogRow` (a switch or a
  value with a chevron-down inside a dialog step, no hairline, on the dialog's
  content edge) with `MenuAnchor.BelowValueRowAtEnd`; `TabsSlot` (the search
  field in the tabs' box, 4.10); `TextField(trailing)` for a glyph after a
  picker field, as "Show" follows a password; an `ErrorState` whose explanation
  is a slot (a link to a bug tracker) and can sit at the start;
  `ToolbarItem(onLongClick)`; `ImageDefaults.colorFilter`;
  `ReaderChromeDefaults.isSummonTap` (the middle third); and
  `ArticleRow(sourceIcon)`, a 16 dp feed icon before the source line, off by
  default like the contents rows' icons.
- A page-level primary button has no foot bar: a page's one committing action
  ("Done") is a text action at the end of its top bar.
- Dark mode (4.15) and "Boox's per-app dark mode": on the Palma Boox has none,
  system-wide or per app. Android's dark theme is hidden and locked off, the
  framework refuses AOSP color inversion, and E-ink Center has no dark or invert
  item, so nothing can invert Read Ink a second time. "Use device theme" follows
  `uiMode` (always light on a Boox) and the in-app Light / Dark choice is the
  real control, as the Reader's Night is for books. Like the Reader, a dark
  window switches the panel to its night-mode waveform (15, flag `0x1000`) while
  its activity is resumed, with no refresh. Details in
  [boox-epd.md](boox-epd.md#dark-mode).
- Upstream's "Sticky publication date header" (off by default) pins the date
  divider (4.7) under the tabs on paper. While rows scroll under it, 12 dp of
  paper and a row hairline continue below it, drawn outside its bounds so
  pinning never moves the list, and the row under it is cut cleanly. The band
  goes once the next day's divider is within it, so while that divider pushes
  the pinned one off no hairline crosses its top padding.
- Labels are upstream's translated strings wherever one means the same thing, so
  some read differently from the mockups: the list overflow says "Options" (not
  "Feed options…"), items that open a dialog carry no ellipsis, the filter is
  "Unread" (not "All unread"), and the reader's toolbar and menus use upstream's
  "Mark as starred", "Mark as unread", "Read aloud", "Next article", "Move to
  group" and "Parse full content". The overflow's "Mark as read older than 1 / 3
  / 7 days" items say what they do in full, so they have no "Mark as read" group
  label, and "Mark all as read" (in the overflow and at the end of the list)
  shows no count, as upstream's has none.
- "Flash new popups once" refreshes the popup's rectangle with
  `ViewUpdateHelper.refreshScreen` once the popup is on the panel and at rest,
  not with `applyGCOnce`, which flashed the whole screen before the popup drew
  (see [boox-epd.md](boox-epd.md#compose-implications)).
- Pages (4.18) are `rememberPagedState` with `Modifier.paged` (a `LazyColumn`)
  or `Modifier.pagedVerticalScroll` (a `Column`), and `PageFooter`. Rows are the
  `rowBoundary` elements; in a lazy list an item with no row inside is one row.
  To count pages a lazy list measures every item once, between two frames: it
  jumps to its top with `scrollToItem` (which measures and places the items at
  once; a small scroll back that keeps the same items shown would leave their
  rows at their old places until the next frame, and record them shifted), steps
  to its end with `dispatchRawDelta`, and jumps back; nothing is drawn
  meanwhile. The article list counts only once its last page of articles has
  loaded (until then it shows "3" alone), since measuring it all would load it
  all.
- A page draws nothing below its last whole row, so the top of the next page's
  first row never shows at its foot (the space reads as the paper under a short
  page), and takes no taps there either: the clip is a `graphicsLayer` clip,
  which hit testing respects, inside the node that takes swipes, so a swipe that
  starts there still turns the page. Until a list has been measured (its first
  frame, or new rows such as a tab's articles arriving, or a column's content
  laid out again), a draw-time clip ends it on the last whole row placed, so no
  frame shows a cut row while the count catches up (the footer's count follows a
  frame later). That clip only draws: for that frame or so a tap below the last
  whole row still reaches the hidden row.
- A lazy list keeps an item that has just left the screen attached, unplaced and
  still at its old coordinates, until the next frame (then in its reuse pool,
  where it is reset). Its rows are not the rows of whatever item is there now:
  each row records the key of the item it was last placed in, and a list counts
  a row only for that item. Counting them by place made the Reading page, after
  a turn and back, take its next items' rows for rows of the long Layout item,
  count three pages and stick on the first. A section heading or date divider
  (or an app's heading with `rowBoundary(keepWithNext = true)`) never ends a
  page while a row follows it: it starts the next page with its first row, as a
  book keeps a heading with its text.
- The last page is drawn shifted up past the end of the list's scroll range (a
  `graphicsLayer` translation, clipped to the list), so it starts on a row
  without pulling earlier rows back. A list left between two page starts (a
  position restored from scrolling, rows changed above it) moves to the start of
  the page it is on once it settles. Rows added to a shifted last page (a group
  expanded there) end the shift, so the list scrolls to the page's start and
  composes them; rows removed from it keep the page on its first item, which the
  list's own pull back into its range would otherwise move to the page before.
- A lazy list's page is saved with the screen's state (`rememberSaveable`: the
  index of the item the page starts in, how far into it, and whether it is the
  last page), and a list that comes back goes to that page once it has been
  measured, before anything else settles it. The list's own saved position
  cannot hold a shifted last page: on the Palma the feeds page back from
  Settings, whose first frame had not yet placed its trailing spacer and so
  could still scroll, settled from the end of its range onto page 1. A last page
  comes back as the last page however the rows above it changed meanwhile.
- Swipes are taken before the list's own scrolling and its rows' clicks see
  them, once past the touch slop, so nothing scrolls or flings and a swipe that
  starts on a row does not press it. A finger held still past the long-press
  timeout is left to the row's long press; the drag that may follow on a row
  with no long press (a hesitant swipe on a heading or a settings row) would
  reach the list's own scrolling, so while paged the node is also the list's
  nested-scroll parent and takes every drag and fling of its scrolling, which
  never moves it. Turns jump with `scrollToItem` and `scrollTo`, which do not go
  through nested scrolling. The mouse wheel turns a page per notch. The node
  that takes them sits outside the last page's shift, over the list's whole
  bounds, so a swipe from the paper below a short last page turns back. A second
  finger down before a swipe starts makes it no swipe: a list takes the gesture
  whole and does nothing (it has no pinch, and must not scroll under two
  fingers); `pageSwipes` (the reader, the image viewer) leaves it alone, so a
  pinch from fit zooms the image instead of turning it.
- Keys are caught by wrapping ink's window's `Window.Callback`, before the view
  hierarchy, and go to the paged list attached or touched last. Compose would
  take Page Down and Page Up first: with nothing focused, the next presses after
  a touch move focus into the page, and with focus inside a list its scrollable
  scrolls a raw screen (and Page Up, snapped back, went two pages). A focused
  text field keeps them (its cursor moves a page); keys it leaves, and the
  volume keys, still reach the list through
  `ViewCompat.addOnUnhandledKeyEventListener`, before the activity's volume
  handling. A held key turns one page. Android eats the first Page Down or Page
  Up after a touch to leave touch mode (`ViewRootImpl`, before any view sees
  it), so on a keyboard the first press after a tap does nothing; the volume
  keys are not navigation keys and always turn. The page in front decides about
  the volume keys: one that leaves them alone leaves them to the system, not to
  a page behind it. A menu or dialog over a page that turns on the volume keys
  takes them and does nothing, as Boox's Reader does: no turn behind it, and no
  system volume panel drawn over it.
- With pages off, the keys move one screen from wherever the list is, to the
  first row the screen cuts (back: the first row that fits whole above), not to
  the nearest page start counted from the top, which may be pixels away. Near
  the end they stop at the end of the scroll range: a continuous list is never
  drawn shifted, so a drag after a key moves it as before.
- The page footer pads for the keyboard too (`imeAnimationTarget`, so it jumps
  once to where the keyboard ends up), so while searching the list's pages end
  at the keyboard's top and no row is turned past unseen.
- While a list is paged it takes the navigation bar's inset away from its
  content (the footer keeps clear of the bar instead), so a list's trailing
  navigation-bar spacer is not a page of its own. The footer's empty strip shows
  on every paged list, one page or more.
- Upstream's "Sticky publication date header" does not pin while pages are on: a
  pinned divider would cover the first row of every page.
- "Full refresh every N screens" counts page turns as screens (each window
  counts its turns in `LocalPageTurns`).
- Onyx's scroll handling would take a vertical swipe for a scroll, drawing it in
  A2 and asking for a GC on lift, though the list never moves (Palma, HD: two A2
  frames, then a full GC 1.1 s later). Ink turns it off for a window while it
  shows paged content (`ViewRootImpl.topScrollBounds`), so every swipe, the
  volume keys and Page Down / Page Up turn in W255 partial updates only. See
  [boox-epd.md](boox-epd.md#page-turns).
- The reader pages a `Column` (`pagedVerticalScroll`, the WebView renderer) or
  its `LazyColumn` (`paged`, the native renderer), sized from 24 dp under the
  status bar to the footer's top; the first page's head keeps the 72 dp margin
  as content padding. In continuous mode the same box scrolls, with 54 dp of
  bottom padding so the last line clears the toolbar, and the WebView renderer
  keeps covering a cut last line with paper once a scroll settles
  (`inkPageEnd`).
- The WebView renderer's lines come from script: `inkLines()` returns every line
  box of text and every image, video slot and rule, merged where they overlap,
  in CSS px; `RYWebView` measures them again each time the page draws, restyles
  or changes size, and marks them with `Modifier.pageLines`. Turning pages,
  `--ink-page-h` is set on the page, and `img` gets
  `max-height: calc(var(--ink-page-h) - 72px)` with `object-fit: contain`;
  `inkFitImage` gives an image that would then be narrower than 40% of its width
  `ink-tall`, which lifts the cap. The native renderer gets the same from
  `LocalImageMaxHeight` and `fitPage`.
- The native renderer is line-accurate where the text is an `InlineLink`
  (paragraphs, subheads, quotes, list items), which marks its own lines.
  Captions and code blocks are ink `Text` and stay whole; a code block taller
  than a page is shown a page at a time, which can cut a line. Its lazy list
  measures every item once to count pages, so opening an article composes all of
  it and starts loading all its images.
- A swipe on the reader's margins (above the text, the footer) turns it too:
  `pageSwipes` on the whole reader, and the paged column inside leaves a swipe
  the reader took.
- Any turn of the reader's own (a key, a swipe, a tap in an edge zone; its
  `PagedState.turnCount`, not the window's `LocalPageTurns`, which counts the
  other pane's list too) dismisses summoned bars, as on Kindle, so no line
  passes under them unseen. With "Automatically hide toolbars" off the bars
  stay, and the page runs between them instead: from under the top bar to the
  toolbar's top, the head still 72 dp under the status bar where it can be.
- The WebView renderer keeps its place across the Aa page and back: the WebView
  loads again and is short until it has, which would cut the column's saved
  position to its top, so the reader saves its place (and the article's height)
  as it settles and scrolls back once the page's height and count have held
  still: to the same pixel if the article is as tall as before, otherwise to the
  same share of it, as a setting changed there (the text size) reflows it. A
  page turned while it waits cancels it. The native renderer's list keeps its
  own, and its page with it (see the saved page above), so a reader left on its
  last page comes back on it, not on a view between pages. Both renderers
  therefore reopen the article just left where it was left (the reader pane's
  state is saved per pane, so only the last article read keeps its place; others
  open on their first page). Switching renderers starts the article on its first
  page, as the two lay it out differently. Coming back to the article it shows,
  the reader keeps its content as it was left (full text toggled on a summary
  feed, or off on a full-text one), where upstream renders it again from the
  feed's setting.
- The bars' heights are saved with the reader, so with "Automatically hide
  toolbars" off a reader coming back from the Aa page lays its page out between
  them from its first frame. Opened for the first time, it measures them in its
  first frame and lays the page out again in the next.
- A turn of the reader's own clears a WebView text selection, so the next tap is
  a tap and not one that only clears a selection no longer shown. The WebView
  reports a tap's place across itself; the reader turns it into a place across
  the page before choosing a zone, as the WebView is at most the text's width.
- `inkLines()` groups text boxes into lines by where they start (a box starting
  above the middle of the line before is on it) and ends each line where the
  next begins: a text box spans its font's whole height, which at a tight line
  height overlaps the next line, and merging by overlap made a paragraph one
  line. Lines that overlap by a quarter of a line or more are still merged: that
  is text side by side on other baselines (table cells, a float), which a page
  must not end between.
- While it reads aloud, or gets ready to, the reader gives the volume keys back
  to the speech (`PagingPolicy.copy(volumeKeys = false)`), as Boox's Reader
  does, the image viewer over it included.
- The image viewer turns between images as the reader turns pages: a swipe on an
  image that is not zoomed in, and the volume and page keys.
- On the Palma in HD a WebView turn draws the whole new page in its first frame,
  then Chromium posts two or three more frames as its tiles settle, with the
  same pixels; the SDM trace shows two W255 partial updates about 200 ms apart
  and no full one, and a screen recording shows the page complete in the first.
  The native renderer draws a turn in one frame.

---

## 9. Verify on the Palma

1. Photograph `06-feeds`, `07-articles` and `12-settings` in HD and Speed at
   arm's length: Literata 400 at 17 sp, Sans 15 in `#666`, the `#888` 1 px
   hairlines (expected to drop out in Speed; check the screens still read), the
   6 px tab underline.
2. Icon weight: a 3 px stroke beside Source Sans 17 regular in the top bar and
   the toolbar should look equally dark. If they look faint in Speed, try 4 px
   (2 units) for bar icons only.
3. Dark mode with identical weights: compare `15-feeds-dark` and
   `16-reader-dark` with their light twins on the panel. If white text looks
   heavy (the art director's concern), drop Literata headings one step in dark
   and accept the reflow; if it looks thin (revision 3's assumption), leave it
   and point people to Bolder text.
4. Disabled rows in Speed: `ink2` thresholds to black, so check the reason line
   is enough to tell them apart.
5. Icon buttons with nothing drawn: hand the device to someone new and ask them
   to sync, subscribe and open settings without help.
6. Discovery: confirm "Group options…" in the overflow menu and the long-press
   menu are found; confirm people find the reader chrome with a tap in the
   middle (Kindle teaches this; first launch could show a toast "Tap the middle
   of the page for options").
7. SDM `Rect` for menu, dialog and toast show and dismiss equals the popup's
   border box.
8. Ghosting after a tab change, after closing a menu over article text, and
   after summoning and dismissing reader chrome, in Speed, after 20 interactions
   without a GC.

---

## 10. What changed, and why

### 10.1 Revision 4 (this revision)

An art director compared every revision-3 screen with its closest Kindle, Kobo,
reMarkable or Instapaper screen. Revision 3 already had the right structure;
what still gave it away was weight, extra rules and a few Android patterns.

| Revision 3                                                                                                | Why it went                                                                                                         | Revision 4                                                                                                                        |
| --------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------- |
| Literata 600 for page titles, section heads, group names, dialog titles; a 700 masthead and article title | Bold serif everywhere was the main reason screens felt loud; reMarkable and Kobo set titles in regular serif        | 400 for titles and section heads, 500 for groups, masthead and dialog titles; 600 only for unread headlines and the article title |
| Serif sizes 17, 18, 19, 21, 23, 24                                                                        | Too many close steps                                                                                                | 22 / 18 / 17 and the article title at 30                                                                                          |
| "Nothing is gray except a disabled control"                                                               | Rubric thinking; Kindle and Instapaper use gray for meta and dividers, and the renders already had stray gray lines | `ink2` #666 for meta, summaries, counts; `line` #888 for hairlines                                                                |
| A hairline under every feed, a rule under every group                                                     | A striped ladder; Reeder groups with whitespace                                                                     | Hairlines between groups only, gray                                                                                               |
| Full-bleed inverted rows under inset hairlines                                                            | The black slab ignored the column and doubled against the hairline                                                  | Inversion within the rule extent; no hairline touches it                                                                          |
| Counts in the tabs ("Unread 142")                                                                         | Repeated by the "All unread 142" row just below                                                                     | Words only                                                                                                                        |
| Unread dot in the margin plus a bold headline                                                             | Two signals, and the list read as bullets                                                                           | Weight alone                                                                                                                      |
| Summaries in Literata 15                                                                                  | No lighter level on the page                                                                                        | Source Sans 15/21 in `ink2`, two lines                                                                                            |
| Thumbnail aligned to the source line                                                                      | Text and image didn't share a top                                                                                   | Thumbnail top on the headline                                                                                                     |
| 2-unit (4 px) icon stroke; blunt six-tooth gear; small dot / ring / square glyphs                         | Heavier than the type beside it; bullets and radios in a toolbar                                                    | 1.5-unit (3 px) stroke, finer gear, envelope for unread, full-size stop                                                           |
| "Aa" in Literata 21/600                                                                                   | Shouted next to the icons                                                                                           | Source Sans 22/400 at icon height                                                                                                 |
| Bold toolbar label when on ("Starred", "Stop · 40%")                                                      | Read as a selected tab                                                                                              | Labels always regular; the filled glyph says "on"                                                                                 |
| Reader bars always shown                                                                                  | Kindle and Instapaper hide them                                                                                     | Hidden by default; a tap summons both over the page                                                                               |
| Dek in Literata italic 18                                                                                 | Three heavy serif blocks at the top                                                                                 | Italic 17, one step under the body                                                                                                |
| Light and dark readers set differently (dark weights +1 step)                                             | Different hyphenation and headline breaks                                                                           | Identical metrics; colors only                                                                                                    |
| 8 dp paper halo around menus; full-width paper band behind dialogs                                        | The halo cut page text mid-glyph; the band blanked the page                                                         | A 2 px border alone; dialogs centred, top on a row boundary                                                                       |
| Dialog padding 24 left, 12 right of the button                                                            | Unbalanced box                                                                                                      | 24 on every side; the button ends on the body's edge                                                                              |
| "Import an OPML file instead ›" as a settings row in the dialog; a body sentence repeating the label      | A list inside a dialog; two lines saying one thing                                                                  | An underlined link; the help line alone explains the field                                                                        |
| Radio choice dialog (`11-dialog-choice`)                                                                  | Stock Android; the boxiest thing left                                                                               | An anchored menu with a check (`11-choice-menu`)                                                                                  |
| Long-press sheet with switches and an icon toolbar (`14-feed-options`)                                    | Two idioms in one Android bottom sheet                                                                              | A long-press action menu (`14-feed-actions`) and a feed settings page (`18-feed-settings`)                                        |
| Slider with eight ticks, a heavy track and a big hollow knob                                              | The one drawn-looking control                                                                                       | Thin track, filled part, modest knob, no ticks                                                                                    |
| "Alignment: Left ⌄" with two values                                                                       | A menu for a yes/no                                                                                                 | "Justify text" switch                                                                                                             |
| "Fit to screen" as a bare centred word between arrows                                                     | Sat where Kindle puts a status                                                                                      | `fit` icon in the top bar; "← 2 of 3 →" below                                                                                     |
| The sheet component                                                                                       | Nothing needs it now                                                                                                | Removed                                                                                                                           |
| Gutter 20 with rules on the gutter                                                                        | Rules flush with text crowd the inversion                                                                           | Gutter 24, rules and inversions 12 dp past it (Kobo)                                                                              |

Notes I did not take, or took differently:

- **Dark weights one step lighter.** Not taken; same weights as light (4.15). It
  fixes the bold look the note was about, keeps light and dark reflow identical
  as another note asked, and avoids guessing at blooming on a panel that doesn't
  emit light. Section 9 says how to settle it on the device.
- **Bold plus underline on the chosen tab.** Kept, against "never also bold",
  because Kindle's and Kobo's own tabs do exactly this (4.3).
- **Dim bar rules in dark.** Taken halfway: the bar rule is `#BBB` in dark,
  dimmer than text but clearly brighter than the `#555` hairlines, so the one
  structural line still reads as the line under the bar.
- **Narrow the overflow menu to fall beside the thumbnail column.** Not possible
  at 17 sp without truncating items; the halo went instead.
- **Clear, sort and mark-all-read look generic.** `sort` and `mark-all-read`
  were redrawn; `clear` stays, since it now appears only as a menu word, not a
  glyph.

### 10.2 Revision 3

The user's complaint about revision 1 ("buttons with no fill or outline are just
tiny text labels") was turned by a review rubric into "no bare word or glyph is
ever a control". That rewarded boxing everything, and revision 2 grew boxes,
cells and labels that no shipping e-ink product has. Revision 3 kept the
complaint's real point (an action that commits gets a real button) and dropped
the rule.

| Revision 2 rule                                                                                              | Revision 3                                                                       |
| ------------------------------------------------------------------------------------------------------------ | -------------------------------------------------------------------------------- |
| Every key is a ruled cell in a strip (top bar, filter line, command strip, dialog foot, toast, field action) | Plain icons on 48 dp targets; one rule under the bar                             |
| A bare word or glyph is never a control                                                                      | Affordance from placement and convention; boxes only for buttons, fields, popups |
| An options column (`…` behind a vertical hairline) on every feed and group row                               | Long-press; "Group options…" in the overflow menu                                |
| Boxed carets for folding groups                                                                              | A plain chevron at the start of the group row                                    |
| "Clear" / "Paste" / "Show" cells inside text fields                                                          | A plain field                                                                    |
| Filter line of three boxed cells                                                                             | Tabs: words, a 6 px underline                                                    |
| Segmented controls, stepper, select boxes                                                                    | Value rows, a slider, a check list                                               |
| Lettered "ON / OFF" switch and checkbox                                                                      | Kindle's pill switch; no checkbox                                                |
| 4 px frame and 8 px cap on popups; the 8 px mark                                                             | 2 px border; chosen states use their own conventions                             |
| Dashed outline and italic label for disabled                                                                 | Gray plus the reason in words                                                    |
| 13 sp tracked capitals for feed names, section heads, labels, menu groups                                    | Sentence case; serif section heads; unlabelled menu groups                       |
| Square dots, a two-slider settings glyph, a lozenge eye                                                      | Round dots, a gear, curved eye and bell                                          |
| Reader lead-in caps and a rule under the byline                                                              | The article's own text; space between head and body                              |

Kept throughout: Literata and Source Sans 3 and their split, content never
boxed, rules and whitespace for structure, the contents-style home, the reader,
menus where the touched row inverts, real buttons in dialogs and forms,
pixel-snapped icons and rows, the panel policy in section 7.
