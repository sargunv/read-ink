package dev.sargunv.ink.screenshot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.ArticleRow
import dev.sargunv.ink.CheckMark
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRow
import dev.sargunv.ink.DateDivider
import dev.sargunv.ink.DateDividerDefaults
import dev.sargunv.ink.InkFonts
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Radio
import dev.sargunv.ink.SearchField
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SecureTextField
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.SliderRow
import dev.sargunv.ink.Switch
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextField
import dev.sargunv.ink.darkInk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The rows and controls family laid out like the Paper mockups in `design/paper2/png` (03, 06, 07,
 * 12, 13, 14, 15 and 18), at the BOOX Palma's size and density. Bars come from another family, so
 * these renders leave their space blank and start the rows where the mockups do.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class RowsScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test fun rowsAndFields() = rule.capturePalma("paper-rows-fields") { RowsAndFieldsSheet() }

  @Test fun feeds() = rule.capturePalma("paper-rows-feeds") { Feeds(pressed = null) }

  @Test
  fun feedsDark() = rule.capturePalma("paper-rows-feeds-dark", darkInk()) { Feeds(pressed = null) }

  @Test fun feedActions() = rule.capturePalma("paper-rows-feed-actions") { Feeds("The Verge") }

  @Test fun articles() = rule.capturePalma("paper-rows-articles") { Articles() }

  @Test fun settings() = rule.capturePalma("paper-rows-settings") { Settings() }

  @Test fun settingsReading() = rule.capturePalma("paper-rows-settings-reading") { Reading() }

  @Test fun feedSettings() = rule.capturePalma("paper-rows-feed-settings") { FeedSettings() }

  @Test fun controls() = rule.capturePalma("paper-rows-controls") { Controls() }

  @Test fun controlsDark() = rule.capturePalma("paper-rows-controls-dark", darkInk()) { Controls() }
}

/** Every state of the controls, and inverted rows of each kind, for review. */
@Composable
private fun Controls() {
  Column(Modifier.fillMaxSize()) {
    SheetSection("Switch, radio, check")
    Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
      Switch(checked = false, onCheckedChange = {})
      Switch(checked = true, onCheckedChange = {})
      Switch(checked = false, onCheckedChange = {}, enabled = false)
      Switch(checked = true, onCheckedChange = {}, enabled = false)
      Radio(selected = false, onClick = {})
      Radio(selected = true, onClick = {})
      Radio(selected = true, onClick = {}, enabled = false)
      CheckMark()
    }
    SheetSection("Fields")
    Column(
      Modifier.padding(horizontal = 24.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      TextField(
        remember { TextFieldState() },
        placeholder = "Site or feed address",
        label = "Server",
      )
      TextField(
        remember { TextFieldState("https://example.com") },
        enabled = false,
        help = "Unavailable while offline",
      )
      SecureTextField(remember { TextFieldState("hunter2") }, placeholder = "Password")
      SearchField(remember { TextFieldState() }, placeholder = "Search")
    }
    SheetSection("Inverted rows")
    SettingsRow("Hyphenation", {}, end = SettingsRowEnd.Switch(true), inverted = true)
    SettingsRow("Justify text", {}, end = SettingsRowEnd.Switch(false), inverted = true)
    SettingsRow("Line spacing", {}, end = SettingsRowEnd.Value("Normal"), inverted = true)
    SettingsRow(
      "Manually",
      {},
      description = "Only when you tap sync",
      end = SettingsRowEnd.Radio(false),
      inverted = true,
    )
    ArticleRow(
      headline = "Inside the volunteer network keeping a decade of old Kindles online",
      onClick = {},
      source = "404 Media · 8h",
      starred = true,
      summary = "Hobbyists are patching certificates and running their own sync servers.",
      thumbnail = { FakePhoto(dark = true) },
      inverted = true,
    )
    SliderRow("Text size", value = 26, onValueChange = {}, valueRange = 12..26 step 2)
  }
}

/** The status bar and the bars above the rows, left blank, with the 2 px rule under them. */
@Composable
private fun Chrome(height: Dp, rule: Boolean = true) {
  Box(Modifier.fillMaxWidth().height(height)) {
    if (rule) {
      val colors = InkTheme.colors
      val px = InkTheme.stroke.rulePx.toFloat()
      Canvas(Modifier.fillMaxSize()) {
        drawRect(colors.rule, Offset(0f, size.height - px), size.copy(height = px))
      }
    }
  }
}

@Composable
private fun SheetTitle(text: String) {
  Text(
    text,
    Modifier.padding(start = 24.dp, top = 14.dp, end = 24.dp, bottom = 8.dp),
    style = InkTheme.type.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
  )
}

@Composable
private fun SheetSection(text: String) {
  Text(
    text,
    Modifier.padding(start = 24.dp, top = 14.dp, end = 24.dp, bottom = 6.dp),
    style = InkTheme.type.entry.copy(fontWeight = FontWeight.Medium),
  )
}

@Composable
private fun SheetNote(text: String) {
  Text(
    text,
    Modifier.padding(start = 24.dp, top = 4.dp, end = 24.dp),
    style = InkTheme.type.meta.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
    color = InkTheme.colors.ink2,
  )
}

@Composable
private fun RowsAndFieldsSheet() {
  Column(Modifier.fillMaxSize()) {
    SheetTitle("Rows and fields")
    Chrome(2.dp)
    SheetSection("Contents: rules between groups only")
    ContentsGroup("Technology", expanded = true, {}, onClick = {}, count = 61)
    ContentsRow("The Verge", onClick = {}, count = 24, nested = true)
    ContentsRow("Ars Technica", onClick = {}, count = 18, nested = true, inverted = true)
    ContentsRow("404 Media", onClick = {}, count = 3, nested = true, last = true)
    ContentsGroup("Design", expanded = false, {}, onClick = {}, count = 22, showHairline = false)
    SheetNote(
      "Pressed or selected inverts within the rule's extent, from the name's indent; no " +
        "hairline touches it.",
    )
    SheetSection("Settings rows: the end says what a tap does")
    SettingsRow(
      "Reading view",
      onClick = {},
      description = "Literata, 18 pt, left aligned",
      end = SettingsRowEnd.Chevron,
    )
    SettingsRow("Line spacing", onClick = {}, end = SettingsRowEnd.Value("Normal"))
    SettingsRow("Hyphenation", onClick = {}, end = SettingsRowEnd.Switch(true))
    SettingsRow(
      "Match Boox dark mode",
      onClick = {},
      end = SettingsRowEnd.Switch(false),
      enabled = false,
      disabledReason = "Unavailable while Boox dark mode is off",
      minHeight = 70.dp,
      showHairline = false,
    )
    SheetNote(
      "Chevron: opens a page. Value and caret: opens a menu. Switch: changes in place. Check: " +
        "the current choice.",
    )
    SheetSection("Text field: an outline, help below")
    Row(Modifier.padding(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      val focus = remember { FocusRequester() }
      val typing = remember { TextFieldState("theverge.com").apply { edit { placeCursorAtEnd() } } }
      TextField(
        typing,
        Modifier.weight(1f).focusRequester(focus),
        help = "A site or feed address",
      )
      TextField(
        remember { TextFieldState("theverge") },
        Modifier.weight(1f),
        error = "No feed found here",
      )
      LaunchedEffect(Unit) { focus.requestFocus() }
    }
    SheetNote("1 px at rest, 2 px while typing or in error. No cells inside.")
  }
}

@Composable
private fun Feeds(pressed: String?) {
  Column(Modifier.fillMaxSize()) {
    Chrome(128.dp)
    ContentsRow("All unread", onClick = {}, count = 142)
    ContentsGroup("Technology", expanded = true, {}, onClick = {}, count = 61)
    val technology =
      listOf("The Verge" to 24, "Ars Technica" to 18, "Hacker News: Front Page" to 12)
    for ((name, count) in technology) {
      ContentsRow(name, onClick = {}, count = count, nested = true, inverted = name == pressed)
    }
    ContentsRow("Stratechery", onClick = {}, count = 4, nested = true)
    ContentsRow("404 Media", onClick = {}, count = 3, nested = true, last = true)
    ContentsGroup("Long reads", expanded = true, {}, onClick = {}, count = 47)
    ContentsRow("The Atlantic", onClick = {}, count = 21, nested = true)
    ContentsRow("Aeon Essays", onClick = {}, count = 9, nested = true)
    ContentsRow("The Marginalian", onClick = {}, count = 11, nested = true)
    ContentsRow("Longreads", onClick = {}, count = 6, nested = true, last = true)
    ContentsGroup("Design", expanded = false, {}, onClick = {}, count = 22)
    ContentsGroup("Kitchen", expanded = false, {}, onClick = {}, count = 12, showHairline = false)
  }
}

/** A stand-in photo: a grayscale gradient. */
@Composable
private fun FakePhoto(dark: Boolean) {
  val stops =
    if (dark) listOf(Color(0xFF222222), Color(0xFF999999))
    else listOf(Color(0xFFDDDDDD), Color(0xFF333333))
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(stops)))
}

@Composable
private fun Articles() {
  Column(Modifier.fillMaxSize()) {
    Chrome(128.dp)
    DateDivider("Today", contentPadding = DateDividerDefaults.FirstContentPadding)
    ArticleRow(
      headline = "Boox’s Palma 2 Pro puts a color E Ink screen in your pocket",
      onClick = {},
      source = "The Verge · 2h",
      summary =
        "The phone-shaped e-reader adds a Kaleido 3 panel and a faster chip, but color costs " +
          "it some of the contrast that made the original so easy to read.",
      thumbnail = { FakePhoto(dark = false) },
    )
    ArticleRow(
      headline = "The long, strange afterlife of RSS",
      onClick = {},
      source = "Ars Technica · 3h",
      starred = true,
      summary =
        "Two decades after it was declared dead, the humble feed quietly powers podcasts, " +
          "newsletters and a new wave of independent readers.",
    )
    ArticleRow(
      headline = "Show HN: A weather service that fits in a single text message",
      onClick = {},
      source = "Hacker News · 5h",
      unread = false,
      summary =
        "412 points, 186 comments. “I wanted a forecast I could read on a feature phone in " +
          "one glance.”",
    )
    ArticleRow(
      headline = "Inside the volunteer network keeping a decade of old Kindles online",
      onClick = {},
      source = "404 Media · 8h",
      summary =
        "Hobbyists are patching certificates and running their own sync servers so that " +
          "2014-era readers can still fetch books.",
      thumbnail = { FakePhoto(dark = true) },
      showHairline = false,
    )
    DateDivider("Yesterday")
    ArticleRow(
      headline = "The aggregator’s dilemma, revisited",
      onClick = {},
      source = "Stratechery · Tue",
      summary =
        "Why the platforms that won the last decade by owning demand are now paying for " +
          "supply, and what it means for everyone who writes on the web.",
    )
  }
}

@Composable
private fun Settings() {
  Column(Modifier.fillMaxSize()) {
    Chrome(80.dp)
    SectionHeading("Reading")
    SettingsRow(
      "Reading view",
      {},
      description = "Literata, 18 pt, left aligned",
      end = SettingsRowEnd.Chevron,
    )
    SettingsRow(
      "Article list",
      {},
      description = "Thumbnails and summaries, newest first",
      end = SettingsRowEnd.Chevron,
    )
    SettingsRow(
      "Appearance",
      {},
      description = "Light, follows the system language",
      end = SettingsRowEnd.Chevron,
      showHairline = false,
    )
    SectionHeading("Feeds")
    SettingsRow(
      "Accounts",
      {},
      description = "Local account, 42 feeds, syncs hourly",
      end = SettingsRowEnd.Chevron,
    )
    SettingsRow(
      "Behavior",
      {},
      description = "Opens on Unread, marks read when opened",
      end = SettingsRowEnd.Chevron,
      showHairline = false,
    )
    SectionHeading("Device")
    SettingsRow(
      "E-ink display",
      {},
      description = "Speed mode, cleans up after long scrolls",
      end = SettingsRowEnd.Chevron,
      showHairline = false,
    )
    SectionHeading("About")
    SettingsRow(
      "Troubleshooting",
      {},
      description = "Export settings, background sync status",
      end = SettingsRowEnd.Chevron,
    )
    SettingsRow(
      "About Read Ink",
      {},
      description = "Version 1.2.0, licenses, source code",
      end = SettingsRowEnd.Chevron,
      showHairline = false,
    )
  }
}

private val SubHeadingPadding =
  PaddingValues(start = 24.dp, top = 22.dp, end = 24.dp, bottom = 4.dp)

@Composable
private fun Reading() {
  val type = InkTheme.type
  Column(Modifier.fillMaxSize()) {
    Chrome(80.dp)
    // The specimen (another family) and its hairline.
    Box(Modifier.fillMaxWidth().height(168.dp)) {
      val colors = InkTheme.colors
      Canvas(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
        drawRect(colors.line, Offset(0f, size.height - 1f), size.copy(height = 1f))
      }
    }
    SectionHeading("Typeface", contentPadding = SubHeadingPadding)
    SettingsRow(
      "Literata",
      {},
      end = SettingsRowEnd.Check(true),
      titleStyle = type.entry.copy(fontSize = 18.sp),
      showHairline = false,
    )
    SettingsRow(
      "Source Serif",
      {},
      end = SettingsRowEnd.Check(false),
      titleStyle = type.entry.copy(fontFamily = InkFonts.SourceSerif4, fontSize = 18.sp),
      showHairline = false,
    )
    SettingsRow(
      "Atkinson Hyperlegible",
      {},
      end = SettingsRowEnd.Check(false),
      titleStyle = type.entry.copy(fontFamily = InkFonts.AtkinsonHyperlegibleNext),
      showHairline = false,
    )
    SectionHeading("Layout", contentPadding = SubHeadingPadding)
    SliderRow("Text size", value = 18, onValueChange = {}, valueRange = 14..22)
    SettingsRow("Line spacing", {}, end = SettingsRowEnd.Value("Normal"), minHeight = 54.dp)
    SettingsRow("Justify text", {}, end = SettingsRowEnd.Switch(false), minHeight = 54.dp)
    SettingsRow("Hyphenation", {}, end = SettingsRowEnd.Switch(true), minHeight = 54.dp)
    SettingsRow(
      "Bolder text",
      {},
      description = "Heavier strokes for dim light",
      end = SettingsRowEnd.Switch(false),
      minHeight = 70.dp,
    )
    SettingsRow(
      "Hide toolbars while reading",
      {},
      description = "Tap the middle of the page to show them",
      end = SettingsRowEnd.Switch(true),
      minHeight = 70.dp,
      showHairline = false,
    )
  }
}

@Composable
private fun FeedSettings() {
  Column(Modifier.fillMaxSize()) {
    Chrome(80.dp)
    SettingsRow(
      "Address",
      {},
      description = "theverge.com/rss/index.xml",
      end = SettingsRowEnd.Chevron,
    )
    SettingsRow("Group", {}, end = SettingsRowEnd.Value("Technology"), minHeight = 56.dp)
    SettingsRow(
      "Full article text",
      {},
      description = "Fetch whole pages for summary-only feeds",
      end = SettingsRowEnd.Switch(false),
    )
    SettingsRow(
      "Open in browser",
      {},
      description = "Skip the reader for this feed",
      end = SettingsRowEnd.Switch(false),
    )
    SettingsRow(
      "Notifications",
      {},
      description = "When new articles arrive",
      end = SettingsRowEnd.Switch(true),
      showHairline = false,
    )
    SectionHeading("Articles")
    SettingsRow(
      "Clear articles",
      {},
      description = "Remove the 412 articles kept from this feed",
      end = SettingsRowEnd.Chevron,
      showHairline = false,
    )
  }
}
