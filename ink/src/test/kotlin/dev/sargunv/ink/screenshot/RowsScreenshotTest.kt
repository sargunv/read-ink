package dev.sargunv.ink.screenshot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.ArticleRow
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.CheckMark
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRow
import dev.sargunv.ink.InkFonts
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Radio
import dev.sargunv.ink.SearchField
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SecureTextField
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.SliderRow
import dev.sargunv.ink.Specimen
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
 * The rows and controls family laid out like the Paper mockups in `design/paper2/png` (07, 12, 13,
 * 14 and 18), at the BOOX Palma's size and density; 03, 06 and 15 are [GalleryScreenshotTest].
 * These renders leave the bars' space blank and start the rows where the mockups do;
 * [GalleryScreenshotTest] composes whole screens.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class RowsScreenshotTest {
  @get:Rule val rule = createComposeRule()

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

/** A section heading on the gutter, for a column of full-width rows. */
@Composable
private fun SheetSection(text: String) {
  Box(Modifier.padding(horizontal = 24.dp)) { SheetHeading(text, top = 14.dp) }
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

@Composable
private fun Articles() {
  Column(Page) {
    Chrome(128.dp)
    ArticleList()
  }
}

@Composable
private fun Settings() {
  Column(Page) {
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
  Column(Page) {
    Chrome(80.dp)
    Specimen {
      Text("Aeon Essays", color = InkTheme.colors.ink2, style = type.source)
      Text(
        "On the virtue of finishing things",
        Modifier.padding(vertical = 4.dp),
        style = type.head.copy(fontSize = 20.sp, lineHeight = 25.sp),
      )
      Text(
        "A list with an end is a kind of mercy. When the last item is read, the day is allowed " +
          "to move on.",
        style = type.body,
      )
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
  Column(Page) {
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
    Box(Modifier.padding(start = 24.dp, top = 26.dp)) {
      Button(onClick = {}, kind = ButtonKind.Secondary) { Text("Unsubscribe") }
    }
  }
}

/**
 * A page's column of rows, as tall as its content: the last rows run off the screen, unsqueezed.
 */
private val Page = Modifier.fillMaxSize().wrapContentHeight(Alignment.Top, unbounded = true)
