package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkColors
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.InvertedScope
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.MenuItemEnd
import dev.sargunv.ink.MenuLabel
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextDialog
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.invertedBlock
import dev.sargunv.ink.lightInk
import dev.sargunv.ink.pixelSnap
import dev.sargunv.ink.rowBoundary
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Popups in their own windows over a page, captured as the whole screen (every window), like
 * `design/paper2/png/09-menu.png`, `10-dialog-subscribe.png`, `11-choice-menu.png` and
 * `14-feed-actions.png`. The pages are stand-ins drawn here, since the rows and bars are other
 * components; the popups and their placement are the real thing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
@OptIn(ExperimentalRoborazziApi::class)
class PopupScreensScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private fun ComposeContentTestRule.captureScreen(
    name: String,
    colors: InkColors = lightInk(),
    content: @Composable () -> Unit,
  ) {
    setContent {
      CompositionLocalProvider(LocalDensity provides Density(Palma.DENSITY, fontScale = 1f)) {
        InkTheme(colors = colors) {
          Box(Modifier.fillMaxSize().background(InkTheme.colors.paper)) { content() }
        }
      }
    }
    waitForIdle()
    captureScreenRoboImage("${Palma.OUTPUT_DIR}/$name.png")
  }

  @Test
  fun choiceMenu() =
    rule.captureScreen("paper-screen-choice-menu") {
      Column {
        StatusBar()
        PageBar("Sync")
        val intervals =
          listOf(
            "Manually",
            "Every 30 minutes",
            "Every hour",
            "Every 3 hours",
            "Every 6 hours",
            "Once a day",
          )
        SettingsRow("Sync interval", value = "Every hour", height = 56.dp) {
          Menu(expanded = true, onDismissRequest = {}, anchor = MenuAnchor.BelowValueRowAtRuleEnd) {
            intervals.forEach {
              MenuItem(it, onClick = {}, end = if (it == "Every hour") MenuItemEnd.Check else null)
            }
          }
        }
        SettingsRow(
          "Sync on start",
          description = "Check feeds each time the app opens",
          height = 74.dp,
        )
        SettingsRow("Only on Wi-Fi", height = 56.dp)
        SettingsRow("Only while charging", height = 56.dp)
        SettingsRow("Keep read articles", value = "1 month", height = 56.dp)
        SettingsRow("Download images", value = "On Wi-Fi", height = 56.dp)
      }
    }

  @Test
  fun overflowMenu() =
    rule.captureScreen("paper-screen-overflow-menu") {
      Column {
        StatusBar()
        Column {
          PageBar("Technology", rule = false)
          Tabs()
          Menu(expanded = true, onDismissRequest = {}, anchor = MenuAnchor.BelowTabsAtEnd) {
            MenuLabel("Mark as read")
            MenuItem("All", onClick = {}, end = MenuItemEnd.Count(61))
            MenuItem("Older than a day", onClick = {}, end = MenuItemEnd.Count(48))
            MenuItem("Older than a week", onClick = {}, end = MenuItemEnd.Count(12))
            MenuDivider()
            MenuItem("Newest first", onClick = {}, end = MenuItemEnd.Check)
            MenuItem("Oldest first", onClick = {})
            MenuDivider()
            MenuItem("Group options…", onClick = {})
            MenuItem("Refresh screen", onClick = {})
          }
        }
        repeat(6) { ArticleStandIn(it) }
      }
    }

  @Test
  fun feedActions() =
    rule.captureScreen("paper-screen-feed-actions") {
      Column {
        StatusBar()
        Feeds(pressed = "The Verge") {
          Menu(
            expanded = true,
            onDismissRequest = {},
            anchor = MenuAnchor.BelowRowAtBlockStart(blockStart = 44.dp),
          ) {
            listOf("Rename…", "Move to group…", "Edit address…", "Clear articles…", "Unsubscribe…")
              .forEach { MenuItem(it, onClick = {}) }
            MenuDivider()
            MenuItem("Feed settings", onClick = {})
          }
        }
      }
    }

  @Test
  fun subscribeDialog() =
    rule.captureScreen("paper-screen-subscribe") {
      Column {
        StatusBar()
        Feeds(pressed = null)
      }
      TextDialog(
        onDismissRequest = {},
        title = "Subscribe",
        confirmLabel = "Find feed",
        onConfirm = {},
        dismissLabel = "Cancel",
        help = "A site or feed address. The app finds the feed for you.",
        link = {
          InlineLink(
            buildAnnotatedString {
              append("Have a list of feeds? ")
              withLink(LinkAnnotation.Clickable("import") {}) { append("Import an OPML file") }
            },
          )
        },
      ) {
        FieldStandIn("theverge.com")
      }
    }
}

// Stand-ins for the page behind the popups. Rows register their boundaries, as Paper's rows do.

@Composable
private fun StatusBar() {
  Box(Modifier.fillMaxWidth().height(24.dp))
}

@Composable
private fun PageBar(title: String, rule: Boolean = true) {
  val colors = InkTheme.colors
  val rulePx = InkTheme.stroke.rulePx
  Row(
    Modifier.fillMaxWidth()
      .height(56.dp)
      .rowBoundary()
      .drawBehind {
        if (rule) {
          drawRect(
            colors.rule,
            Offset(0f, size.height - rulePx),
            Size(size.width, rulePx.toFloat()),
          )
        }
      }
      .padding(start = InkTheme.size.barEdge),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(Modifier.padding(12.dp)) { Icon(InkIcons.Back, null) }
    Text(title, Modifier.padding(start = 6.dp), style = InkTheme.type.title)
  }
}

@Composable
private fun Tabs() {
  val colors = InkTheme.colors
  val rulePx = InkTheme.stroke.rulePx
  Row(
    Modifier.fillMaxWidth()
      .height(48.dp)
      .rowBoundary()
      .drawBehind {
        drawRect(colors.rule, Offset(0f, size.height - rulePx), Size(size.width, rulePx.toFloat()))
      }
      .padding(horizontal = 24.dp),
    horizontalArrangement = Arrangement.spacedBy(28.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      "Unread",
      style =
        InkTheme.type.label.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold),
    )
    Text("Starred", style = InkTheme.type.label)
    Text("All", style = InkTheme.type.label)
  }
}

@Composable
private fun SettingsRow(
  title: String,
  height: Dp,
  value: String? = null,
  description: String? = null,
  popup: @Composable () -> Unit = {},
) {
  Box {
    Row(
      Modifier.fillMaxWidth()
        .pixelSnap(height)
        .rowBoundary()
        .hairline()
        .padding(horizontal = 24.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(Modifier.weight(1f)) {
        Text(title, style = InkTheme.type.rowTitle)
        if (description != null) {
          Text(description, color = InkTheme.colors.ink2, style = InkTheme.type.meta)
        }
      }
      if (value != null) {
        Text(value, style = InkTheme.type.label)
        Icon(InkIcons.ChevronDown, null, Modifier.padding(start = 12.dp))
      }
    }
    popup()
  }
}

@Composable
private fun Feeds(pressed: String?, popup: @Composable () -> Unit = {}) {
  Column {
    Row(Modifier.fillMaxWidth().height(80.dp).rowBoundary().padding(horizontal = 24.dp)) {
      Text("Read Ink", Modifier.padding(top = 8.dp), style = InkTheme.type.title)
    }
    Tabs()
    FeedRow("All unread", "142", indent = 24.dp, height = 56.dp, group = true, hairline = true)
    FeedRow("Technology", "61", indent = 56.dp, height = 56.dp, group = true)
    listOf("The Verge" to "24", "Ars Technica" to "18", "Hacker News" to "12", "404 Media" to "4")
      .forEach { (name, count) ->
        FeedRow(name, count, indent = 56.dp, height = 44.dp, pressed = name == pressed) {
          if (name == pressed) popup()
        }
      }
    FeedRow("Stratechery", "3", indent = 56.dp, height = 52.dp, hairline = true)
    FeedRow("Long reads", "47", indent = 56.dp, height = 56.dp, group = true)
    listOf("Aeon Essays" to "9", "The Marginalian" to "11", "Longreads" to "6").forEach {
      (name, count) ->
      FeedRow(name, count, indent = 56.dp, height = 44.dp)
    }
  }
}

@Composable
private fun FeedRow(
  name: String,
  count: String,
  indent: Dp,
  height: Dp,
  group: Boolean = false,
  hairline: Boolean = false,
  pressed: Boolean = false,
  popup: @Composable () -> Unit = {},
) {
  Box {
    Row(
      Modifier.fillMaxWidth()
        .pixelSnap(height)
        .rowBoundary()
        .then(if (hairline) Modifier.hairline() else Modifier)
        .invertedBlock(pressed, start = indent - 12.dp)
        .padding(start = indent, end = 24.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      InvertedScope(pressed) {
        Text(
          name,
          Modifier.weight(1f),
          style = if (group) InkTheme.type.group else InkTheme.type.entry,
        )
        Text(count, color = InkTheme.colors.ink2, style = InkTheme.type.meta)
      }
    }
    popup()
  }
}

@Composable
private fun ArticleStandIn(index: Int) {
  Column(
    Modifier.fillMaxWidth().rowBoundary().hairline().padding(horizontal = 24.dp, vertical = 16.dp),
  ) {
    Text("The Verge · ${index + 2}h", color = InkTheme.colors.ink2, style = InkTheme.type.source)
    Text(
      "Boox's Palma 2 Pro puts a color E Ink screen in your pocket",
      Modifier.padding(vertical = 4.dp),
      style = InkTheme.type.head,
    )
    Text(
      "The phone-shaped e-reader gets a Kaleido 3 panel and a faster chip, but the battery…",
      color = InkTheme.colors.ink2,
      style = InkTheme.type.meta,
      maxLines = 2,
    )
  }
}

@Composable
private fun FieldStandIn(text: String) {
  val colors = InkTheme.colors
  val edge = InkTheme.stroke.rulePx.toFloat()
  BasicTextField(
    value = text,
    onValueChange = {},
    textStyle = InkTheme.type.item.copy(color = colors.ink),
    cursorBrush = SolidColor(colors.ink),
    singleLine = true,
    decorationBox = { inner ->
      Box(
        Modifier.fillMaxWidth()
          .pixelSnap(50.dp)
          .drawBehind {
            drawRect(colors.ink, Offset.Zero, Size(size.width, edge))
            drawRect(colors.ink, Offset(0f, size.height - edge), Size(size.width, edge))
            drawRect(colors.ink, Offset.Zero, Size(edge, size.height))
            drawRect(colors.ink, Offset(size.width - edge, 0f), Size(edge, size.height))
          }
          .padding(horizontal = 14.dp),
        contentAlignment = Alignment.CenterStart,
      ) {
        inner()
      }
    },
  )
}

@Composable
private fun Modifier.hairline(): Modifier {
  val line = InkTheme.colors.line
  val px = InkTheme.stroke.hairlinePx
  val inset = with(LocalDensity.current) { 12.dp.roundToPx().toFloat() }
  return drawBehind {
    drawRect(line, Offset(inset, size.height - px), Size(size.width - 2 * inset, px.toFloat()))
  }
}
