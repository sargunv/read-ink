package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text
import dev.sargunv.ink.darkInk
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Paper type and ink specimen, laid out like `design/paper2/png/01-foundations.png`, rendered
 * at the BOOX Palma's size and density.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class FoundationsScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test fun foundations() = rule.capturePalma("paper-foundations") { Foundations() }

  @Test
  fun foundationsDark() = rule.capturePalma("paper-foundations-dark", darkInk()) { Foundations() }

  @Test
  fun bundledFontsRenderInsteadOfAFallback() {
    val widths = mutableMapOf<String, Int>()
    rule.capturePalma("paper-fonts-probe") {
      val measurer = rememberTextMeasurer()
      val type = InkTheme.type
      fun width(style: TextStyle) = measurer.measure("Afterlife of RSS", style).size.width
      widths["literata"] = width(type.entry)
      widths["literataDisplay"] = width(type.entry.copy(fontFamily = type.readingDisplay))
      widths["serif"] = width(type.entry.copy(fontFamily = FontFamily.Serif))
      widths["sans"] = width(type.item)
      widths["default"] = width(type.item.copy(fontFamily = FontFamily.Default))
    }
    rule.waitForIdle()
    // A font that failed to load falls back to the system face, which measures differently.
    assertNotEquals("Literata fell back to the system serif", widths["serif"], widths["literata"])
    assertNotEquals("Source Sans 3 fell back to the default", widths["default"], widths["sans"])
    // Two optical sizes of one family: the display cut is set tighter than the text cut.
    assertNotEquals(
      "Literata display is the text cut",
      widths["literata"],
      widths["literataDisplay"],
    )
  }
}

@Composable
private fun Foundations() {
  val type = InkTheme.type
  val colors = InkTheme.colors
  Column(Modifier.padding(horizontal = InkTheme.space.gutter)) {
    Row(
      Modifier.fillMaxWidth()
        .bottomLine(InkTheme.stroke.rulePx, colors.ink, overhang = 0.dp)
        .padding(top = 14.dp, bottom = 8.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        "Foundations",
        Modifier.alignBy(FirstBaseline),
        style = type.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
      )
      Text("1 of 5", Modifier.alignBy(FirstBaseline), color = colors.ink2, style = type.source)
    }

    SheetHeading("Literata: three steps and the article title")
    Specimen("22 · 400", "page title, section head") { Text("Technology", style = type.title) }
    Specimen("18 · 600 unread only", "400 read · 500 group") {
      Text("Unread", Modifier.alignBy(FirstBaseline), style = type.head)
      Text(" · read", Modifier.alignBy(FirstBaseline), style = type.headRead)
      Text(
        " · Group",
        Modifier.alignBy(FirstBaseline),
        style = type.group.copy(lineHeight = type.head.lineHeight),
      )
    }
    Specimen("17-18 · 400", "feed name, body 18/28") { Text("The Marginalian", style = type.entry) }
    Specimen("30 · 600", "the article title only") {
      Text("Afterlife of RSS", style = type.display)
    }

    SheetHeading("Source Sans 3: what you operate")
    Specimen("17 · 600", "settings row title") { Text("Reading view", style = type.rowTitle) }
    Specimen("17 · 400", "menu item, value") { Text("Older than a day", style = type.item) }
    Specimen("15 · 600", "date divider") { Text("Today", style = type.divider) }
    Specimen("14-15 · 400 · #666", "meta, summary, help") {
      Text("The Verge · 2h · summary", color = colors.ink2, style = type.meta)
    }
    Note(
      "Sentence case everywhere, no tracked capitals. Weight carries one thing at a time: " +
        "unread, or a row title.",
      Modifier.padding(top = 6.dp),
    )

    SheetHeading("Ink: black, one gray for text, one for lines")
    Row(Modifier.fillMaxWidth().border(InkTheme.stroke.hairline, colors.ink)) {
      Swatch("Ink", "#000 text, bar rule", colors.ink, colors.paper)
      Swatch("Ink 2", "#666 meta, disabled", colors.ink2, colors.paper)
      Swatch("Line", "#888 row hairlines", colors.line, colors.paper)
      Swatch("Paper", "#FFF", colors.paper, colors.ink)
    }
    Note(
      "Dark: #FFF text, #AAA ink 2, #555 lines, #BBB bar rule, on #000. Same weights as light.",
      Modifier.padding(top = 6.dp),
    )

    SheetHeading("Three strokes")
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      Stroke(
        InkTheme.stroke.rule,
        colors.ink,
        "Rule · 2 px ink",
        "under the bar; popup and button edges",
      )
      Stroke(
        InkTheme.stroke.hairline,
        colors.line,
        "Hairline · 1 px gray",
        "between rows and groups, never inside a group",
      )
      Stroke(InkTheme.stroke.tab, colors.ink, "Tab · 6 px ink", "the chosen tab")
    }
  }
}

@Composable
private fun SheetHeading(text: String) {
  Text(
    text,
    Modifier.padding(top = 18.dp, bottom = 6.dp),
    style = InkTheme.type.group.copy(fontSize = 17.sp, lineHeight = 22.sp),
  )
}

/** A specimen line: the sample at the start, its size and use at the end, a hairline under it. */
@Composable
private fun Specimen(size: String, use: String, sample: @Composable RowScope.() -> Unit) {
  val colors = InkTheme.colors
  Row(
    Modifier.fillMaxWidth()
      .bottomLine(InkTheme.stroke.hairlinePx, colors.line, overhang = InkTheme.space.ruleOverhang)
      .padding(top = 6.dp, bottom = 7.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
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
  Column(Modifier.weight(1f).heightIn(min = 50.dp).background(fill).padding(6.dp, 6.dp)) {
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
private fun RowScope.Stroke(width: Dp, color: Color, name: String, use: String) {
  Column(Modifier.weight(1f)) {
    Box(Modifier.padding(top = 4.dp, bottom = 8.dp).fillMaxWidth().height(width).background(color))
    Text(
      name,
      style = InkTheme.type.source.copy(fontWeight = FontWeight.SemiBold, lineHeight = 17.sp),
    )
    Text(use, color = InkTheme.colors.ink2, style = InkTheme.type.tool)
  }
}

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
  Text(
    text,
    modifier,
    color = InkTheme.colors.ink2,
    style = InkTheme.type.source.copy(fontSize = 13.5.sp),
  )
}

/**
 * Draws a line [px] device pixels thick along the bottom of the box, [overhang] past its sides, as
 * Paper's rows and headings do.
 */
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
