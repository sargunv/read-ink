package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRow
import dev.sargunv.ink.DialogBox
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.InkColors
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.MenuBox
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.MenuItemEnd
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Tab
import dev.sargunv.ink.Tabs
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.TextField
import dev.sargunv.ink.Toast
import dev.sargunv.ink.Toolbar
import dev.sargunv.ink.ToolbarItem
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.TopBarLabel
import dev.sargunv.ink.TopBarMasthead
import dev.sargunv.ink.darkInk
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.lightInk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The gallery of the merged Paper design system, at the BOOX Palma's size and density: Paper's four
 * component sheets (`design/paper2/png/01-foundations` to `04-popups`, same content and layout,
 * built from the real components) and one representative screen, the feeds home (`06-feeds` and
 * `15-feeds-dark`), in light and dark. The icon sheet (05) is [IconsScreenshotTest].
 *
 * Renders go to `ink/build/outputs/roborazzi/paper-gallery-*.png` with `./gradlew
 * :ink:recordRoborazziDebug`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class GalleryScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private fun capture(name: String, colors: InkColors, content: @Composable () -> Unit) =
    rule.capturePalma("paper-gallery-$name", colors, content)

  @Test fun foundations() = capture("01-foundations", lightInk()) { FoundationsSheet() }

  @Test fun foundationsDark() = capture("01-foundations-dark", darkInk()) { FoundationsSheet() }

  @Test fun barsAndButtons() = capture("02-bars-buttons", lightInk()) { BarsAndButtonsSheet() }

  @Test
  fun barsAndButtonsDark() = capture("02-bars-buttons-dark", darkInk()) { BarsAndButtonsSheet() }

  @Test fun rowsAndFields() = capture("03-rows-fields", lightInk()) { RowsAndFieldsSheet() }

  @Test fun rowsAndFieldsDark() = capture("03-rows-fields-dark", darkInk()) { RowsAndFieldsSheet() }

  @Test fun popups() = capture("04-popups", lightInk()) { PopupsSheet() }

  @Test fun popupsDark() = capture("04-popups-dark", darkInk()) { PopupsSheet() }

  @Test fun feeds() = capture("06-feeds", lightInk()) { FeedsHome() }

  @Test fun feedsDark() = capture("15-feeds-dark", darkInk()) { FeedsHome("Syncing 4 of 12 feeds") }

  @Test fun articlesPaged() = capture("16-articles-paged", lightInk()) { PagedArticleList() }
}

// ---------------------------------------------------------------------------------------------
// 01: Foundations

@Composable
private fun FoundationsSheet() {
  val type = InkTheme.type
  val colors = InkTheme.colors
  Sheet("Foundations", 1) {
    SheetHeading("Literata: three steps and the article title")
    TypeSpecimen("22 · 400", "page title, section head") { Text("Technology", style = type.title) }
    TypeSpecimen("18 · 600 unread only", "400 read · 500 group") {
      Text("Unread", Modifier.alignBy(FirstBaseline), style = type.head)
      Text(" · read", Modifier.alignBy(FirstBaseline), style = type.headRead)
      Text(
        " · Group",
        Modifier.alignBy(FirstBaseline),
        style = type.group.copy(lineHeight = type.head.lineHeight),
      )
    }
    TypeSpecimen("17-18 · 400", "feed name, body 18/28") {
      Text("The Marginalian", style = type.entry)
    }
    TypeSpecimen("30 · 600", "the article title only") {
      Text("Afterlife of RSS", style = type.display)
    }

    SheetHeading("Source Sans 3: what you operate")
    TypeSpecimen("17 · 600", "settings row title") { Text("Reading view", style = type.rowTitle) }
    TypeSpecimen("17 · 400", "menu item, value") { Text("Older than a day", style = type.item) }
    TypeSpecimen("15 · 600", "date divider") { Text("Today", style = type.divider) }
    TypeSpecimen("14-15 · 400 · #666", "meta, summary, help") {
      Text("The Verge · 2h · summary", color = colors.ink2, style = type.meta)
    }
    SheetNote(
      "Sentence case everywhere, no tracked capitals. Weight carries one thing at a time: " +
        "unread, or a row title.",
      top = 6.dp,
    )

    SheetHeading("Ink: black, one gray for text, one for lines")
    Row(Modifier.fillMaxWidth().border(InkTheme.stroke.hairline, colors.ink)) {
      Swatch("Ink", "#000 text, bar rule", colors.ink, colors.paper)
      Swatch("Ink 2", "#666 meta, disabled", colors.ink2, colors.paper)
      Swatch("Line", "#888 row hairlines", colors.line, colors.paper)
      Swatch("Paper", "#FFF", colors.paper, colors.ink)
    }
    SheetNote(
      "Dark: #FFF text, #AAA ink 2, #555 lines, #BBB bar rule, on #000. Same weights as light.",
      top = 6.dp,
    )

    SheetHeading("Three strokes")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      StrokeSample(
        InkTheme.stroke.rule,
        colors.ink,
        "Rule · 2 px ink",
        "under the bar; popup and button edges",
      )
      StrokeSample(
        InkTheme.stroke.hairline,
        colors.line,
        "Hairline · 1 px gray",
        "between rows and groups, never inside a group",
      )
      StrokeSample(InkTheme.stroke.tab, colors.ink, "Tab · 6 px ink", "the chosen tab")
    }
  }
}

/**
 * `.ty`: the sample at the start, its size and use at the end, a hairline 12 dp past the column.
 */
@Composable
private fun TypeSpecimen(size: String, use: String, sample: @Composable RowScope.() -> Unit) {
  val colors = InkTheme.colors
  Row(
    Modifier.fillMaxWidth()
      .bottomLine(InkTheme.stroke.hairlinePx, colors.line, overhang = InkTheme.space.ruleOverhang)
      .padding(top = 6.dp, bottom = 7.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(Modifier.weight(1f).alignBy(FirstBaseline)) { sample() }
    Text(
      "$size\n$use",
      Modifier.width(140.dp).alignBy(FirstBaseline),
      color = colors.ink2,
      style = InkTheme.type.source.copy(fontSize = 12.5.sp, lineHeight = 15.sp),
      textAlign = TextAlign.End,
    )
  }
}

@Composable
private fun RowScope.Swatch(name: String, use: String, fill: Color, text: Color) {
  Column(
    Modifier.weight(1f)
      .heightIn(min = 50.dp)
      .background(fill)
      .padding(horizontal = 8.dp, vertical = 6.dp),
  ) {
    val sans = InkTheme.type.interfaceFace
    Text(
      name,
      color = text,
      style =
        TextStyle(
          fontFamily = sans,
          fontWeight = FontWeight.SemiBold,
          fontSize = 14.sp,
          lineHeight = 17.sp,
        ),
    )
    Text(
      use,
      color = text,
      style = TextStyle(fontFamily = sans, fontSize = 12.sp, lineHeight = 14.sp),
    )
  }
}

@Composable
private fun RowScope.StrokeSample(width: Dp, color: Color, name: String, use: String) {
  Column(Modifier.weight(1f)) {
    Box(Modifier.padding(top = 4.dp, bottom = 8.dp).fillMaxWidth().height(width).background(color))
    Text(
      name,
      style = InkTheme.type.source.copy(fontWeight = FontWeight.SemiBold, lineHeight = 17.sp),
    )
    Text(use, color = InkTheme.colors.ink2, style = InkTheme.type.tool)
  }
}

/** Draws a line [px] device pixels thick along the bottom of the box, [overhang] past its sides. */
@Composable
private fun Modifier.bottomLine(px: Int, color: Color, overhang: Dp): Modifier {
  val over = with(LocalDensity.current) { overhang.roundToPx().toFloat() }
  return drawBehind {
    drawRect(
      color,
      topLeft = Offset(-over, size.height - px),
      size = Size(size.width + 2 * over, px.toFloat()),
    )
  }
}

// ---------------------------------------------------------------------------------------------
// 02: Bars and buttons

@Composable
private fun BarsAndButtonsSheet() {
  Sheet("Bars and buttons", 2) {
    SheetHeading("Top bar: plain icons, one rule")
    Bleed {
      TopBar(
        title = { TopBarMasthead("Read Ink", onClick = {}, status = "Synced 10:40") },
        actions = {
          IconButton(onClick = {}, icon = InkIcons.Sync, contentDescription = "Sync")
          IconButton(onClick = {}, icon = InkIcons.Add, contentDescription = "Add")
          IconButton(onClick = {}, icon = InkIcons.Settings, contentDescription = "Settings")
        },
        rule = false,
        windowInsets = NoInsets,
      )
      Tabs {
        Tab(selected = true, onClick = {}, label = "Unread")
        Tab(selected = false, onClick = {}, label = "Starred")
        Tab(selected = false, onClick = {}, label = "All")
      }
      Spacer(Modifier.height(12.dp))
      TopBar(
        title = { TopBarLabel("Technology") },
        navigationIcon = {
          IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
        },
        actions = {
          IconButton(onClick = {}) { Text("Aa", style = InkTheme.type.aa) }
          IconButton(onClick = {}, icon = InkIcons.Share, contentDescription = "Share")
          IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
        },
        windowInsets = NoInsets,
      )
    }
    SheetNote(
      "Home: masthead (a menu of accounts), icons, tabs that carry the bar's rule. Reader: back " +
        "names where it goes, like Kindle's “← Library”; “Aa” is Source Sans at the icons' " +
        "height.",
      top = 8.dp,
    )

    SheetHeading("Toolbar: icon over word, labels all regular")
    Bleed {
      Toolbar(windowInsets = NoInsets) {
        ToolbarItem(on = true, onToggle = {}, icon = InkIcons.StarOn, label = "Starred")
        ToolbarItem(onClick = {}, icon = InkIcons.Unread, label = "Mark unread")
        ToolbarItem(on = false, onToggle = {}, icon = InkIcons.Article, label = "Full text")
        ToolbarItem(onClick = {}, icon = InkIcons.Listen, label = "Listen")
        ToolbarItem(onClick = {}, icon = InkIcons.ArrowRight, label = "Next")
      }
    }
    SheetNote("The filled star alone says “on”. Reader chrome is hidden until a tap.")

    SheetHeading("Buttons, only where an action commits")
    Row(
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextAction(onClick = {}) { Text("Cancel") }
      Button(onClick = {}) { Text("Find feed") }
      Button(onClick = {}, kind = ButtonKind.Secondary) { Text("Try again") }
    }
    Row(
      Modifier.padding(top = 10.dp),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      TextAction(onClick = {}, interactionSource = pressed()) { Text("Cancel") }
      Button(onClick = {}, interactionSource = pressed()) { Text("Pressed") }
      Button(onClick = {}, enabled = false) { Text("Finding…") }
    }
    SheetNote(
      "Filled: the one committing action of a dialog or form. Outlined: a second committing " +
        "action, rare. A word where an action is expected (a dialog's foot, a toast's end). An " +
        "underlined link for an alternative inside a dialog.",
      top = 8.dp,
    )

    SheetHeading("Page bar, touch targets drawn")
    Bleed {
      TopBar(
        title = "Reading view",
        navigationIcon = {
          IconButton(
            onClick = {},
            icon = InkIcons.Back,
            contentDescription = "Back",
            modifier = Modifier.dashedOutline(),
          )
        },
        actions = {
          IconButton(
            onClick = {},
            icon = InkIcons.Search,
            contentDescription = "Search",
            modifier = Modifier.dashedOutline(),
          )
          IconButton(
            onClick = {},
            icon = InkIcons.More,
            contentDescription = "More options",
            modifier = Modifier.dashedOutline(),
          )
        },
        windowInsets = NoInsets,
      )
    }
    SheetNote(
      "48 dp targets. Gutter 24 dp; rules run 12 dp past it. Bar 56 · tabs 48 · rows 44-74 · " +
        "menu item 48 · button 46 · toolbar 64.",
      top = 8.dp,
    )
  }
}

/** Outlines a touch target with a 1 px dashed line in ink 2, just inside its edges. */
@Composable
private fun Modifier.dashedOutline(): Modifier {
  val color = InkTheme.colors.ink2
  val px = InkTheme.stroke.hairlinePx.toFloat()
  return drawWithContent {
    drawContent()
    drawRect(
      color,
      topLeft = Offset(px / 2, px / 2),
      size = Size(size.width - px, size.height - px),
      style = Stroke(width = px, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))),
    )
  }
}

// ---------------------------------------------------------------------------------------------
// 03: Rows and fields

@Composable
private fun RowsAndFieldsSheet() {
  Sheet("Rows and fields", 3) {
    SheetHeading("Contents: rules between groups only", top = 14.dp)
    Bleed {
      ContentsGroup("Technology", expanded = true, {}, onClick = {}, count = 61)
      ContentsRow("The Verge", onClick = {}, count = 24, nested = true)
      ContentsRow("Ars Technica", onClick = {}, count = 18, nested = true, inverted = true)
      ContentsRow("404 Media", onClick = {}, count = 3, nested = true, last = true)
      ContentsGroup("Design", expanded = false, {}, onClick = {}, count = 22, showHairline = false)
    }
    SheetNote(
      "Pressed or selected inverts within the rule's extent, from the name's indent; no " +
        "hairline touches it.",
      top = 4.dp,
    )

    SheetHeading("Settings rows: the end says what a tap does", top = 14.dp)
    Bleed {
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
    }
    SheetNote(
      "Chevron: opens a page. Value and caret: opens a menu. Switch: changes in place. Check: " +
        "the current choice.",
      top = 4.dp,
    )

    SheetHeading("Text field: an outline, help below", top = 14.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      val focus = remember { FocusRequester() }
      val typing = remember { TextFieldState("theverge.com").apply { edit { placeCursorAtEnd() } } }
      TextField(typing, Modifier.weight(1f).focusRequester(focus), help = "A site or feed address")
      TextField(
        remember { TextFieldState("theverge") },
        Modifier.weight(1f),
        error = "No feed found here",
      )
      LaunchedEffect(Unit) { focus.requestFocus() }
    }
    SheetNote("1 px at rest, 2 px while typing or in error. No cells inside.", top = 8.dp)
  }
}

// ---------------------------------------------------------------------------------------------
// 04: Popups

@Composable
private fun PopupsSheet() {
  Sheet("Popups", 4) {
    SheetHeading("Menu: anchored to its trigger")
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      MenuBox(Modifier.width(216.dp)) {
        MenuItem("Newest first", onClick = {}, end = MenuItemEnd.Check)
        MenuItem("Oldest first", onClick = {})
        MenuDivider()
        MenuItem("Refresh screen", onClick = {}, interactionSource = pressed())
        MenuItem("Share (offline)", onClick = {}, enabled = false)
      }
      SheetNote(
        "A 2 px border and nothing else: no halo, no dim, no shadow. The current value has a " +
          "check; the row you touch inverts edge to edge inside the border. Groups are split " +
          "by a gray hairline with 8 dp of space each side. From a value row or a long-press, " +
          "a menu replaces a choice dialog or a sheet.",
        Modifier.weight(1f),
      )
    }

    SheetHeading("Dialog: one padding on every side")
    PopupInPlace {
      DialogBox(
        title = { Text("Unsubscribe from The Verge?") },
        body = { Text("Its 24 unread articles go too. Starred articles stay.") },
        actions = {
          TextAction(onClick = {}) { Text("Keep") }
          Button(onClick = {}) { Text("Unsubscribe") }
        },
      )
    }
    SheetNote(
      "24 dp inside on all sides; the button ends on the body's right edge. Centred on the " +
        "page, which stays visible around it.",
      top = 6.dp,
    )

    SheetHeading("Toast")
    PopupInPlace { Toast("Marked 48 articles as read", actionLabel = "Undo") }
  }
}
