package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.ArticleRow
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRow
import dev.sargunv.ink.DateDivider
import dev.sargunv.ink.DateDividerDefaults
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InkType
import dev.sargunv.ink.Page
import dev.sargunv.ink.PageFooter
import dev.sargunv.ink.Tab
import dev.sargunv.ink.Tabs
import dev.sargunv.ink.Text
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.TopBarMasthead
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.borderPx
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState

// App-like compositions of real :ink components, laid out like Paper's screen mockups
// (`design/paper2/png/06` onwards), for the screenshot tests.

/**
 * A stand-in for Boox's status bar (system UI, not Paper), as the mockups draw it: 24 dp, the time
 * at the start, the battery at the end.
 */
@Composable
fun StatusBarStandIn() {
  val colors = InkTheme.colors
  val style =
    InkTheme.type.tool.copy(
      fontWeight = FontWeight.SemiBold,
      lineHeight = 13.sp,
      fontFeatureSettings = InkType.TabularFigures,
    )
  Row(
    Modifier.fillMaxWidth().height(24.dp).background(colors.paper).padding(horizontal = 14.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text("10:42", style = style)
    Row(verticalAlignment = Alignment.CenterVertically) {
      Text("84%", style = style)
      Box(
        Modifier.padding(start = 6.dp)
          .size(20.dp, 10.dp)
          .borderPx(InkTheme.stroke.rulePx, colors.ink)
          .padding(1.5.dp + InkTheme.stroke.rule),
      ) {
        Box(Modifier.fillMaxHeight().width(10.dp).background(colors.ink))
      }
    }
  }
}

/** The home screen's tabs: Unread, Starred, All. */
@Composable
fun ListTabs(selected: Int = 0) {
  Tabs {
    listOf("Unread", "Starred", "All").forEachIndexed { index, label ->
      Tab(selected = index == selected, onClick = {}, label = label)
    }
  }
}

/** The home screen's top bar: the masthead with its sync status, then sync, add and settings. */
@Composable
fun HomeTopBar(status: String = "Synced 10:40") {
  TopBar(
    title = { TopBarMasthead("Read Ink", onClick = {}, status = status) },
    actions = {
      IconButton(onClick = {}, icon = InkIcons.Sync, contentDescription = "Sync")
      IconButton(onClick = {}, icon = InkIcons.Add, contentDescription = "Add")
      IconButton(onClick = {}, icon = InkIcons.Settings, contentDescription = "Settings")
    },
    windowInsets = NoInsets,
  )
}

/**
 * The feeds home of `06-feeds.png` (and `15-feeds-dark.png`): status bar, masthead, tabs, then the
 * contents. The feed named [pressed] is drawn inverted, with [popup] composed in a box the row's
 * size (for a menu anchored to it).
 */
@Composable
fun FeedsHome(
  status: String = "Synced 10:40",
  pressed: String? = null,
  popup: @Composable () -> Unit = {},
) {
  Column(Modifier.fillMaxSize()) {
    StatusBarStandIn()
    Page(topBar = { HomeTopBar(status) }, tabs = { ListTabs() }, contentWindowInsets = NoInsets) {
      padding ->
      Column(Modifier.padding(padding)) {
        @Composable
        fun Feed(name: String, count: Int, last: Boolean = false) {
          Box {
            ContentsRow(
              name,
              onClick = {},
              count = count,
              nested = true,
              last = last,
              inverted = name == pressed,
            )
            if (name == pressed) popup()
          }
        }
        ContentsRow("All unread", onClick = {}, count = 142)
        ContentsGroup("Technology", expanded = true, {}, onClick = {}, count = 61)
        Feed("The Verge", 24)
        Feed("Ars Technica", 18)
        Feed("Hacker News: Front Page", 12)
        Feed("Stratechery", 4)
        Feed("404 Media", 3, last = true)
        ContentsGroup("Long reads", expanded = true, {}, onClick = {}, count = 47)
        Feed("The Atlantic", 21)
        Feed("Aeon Essays", 9)
        Feed("The Marginalian", 11)
        Feed("Longreads", 6, last = true)
        ContentsGroup("Design", expanded = false, {}, onClick = {}, count = 22)
        ContentsGroup(
          "Kitchen",
          expanded = false,
          {},
          onClick = {},
          count = 12,
          showHairline = false,
        )
      }
    }
  }
}

/**
 * The article list of `07-articles.png` under its bars: Today's four articles, then Yesterday's
 * first. The second photo is the darker one.
 */
@Composable
fun ArticleList() {
  Column {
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

/**
 * A paged article list (Paper 4.18) on its first page: whole rows only, paper below the last one,
 * and the page count in the footer.
 */
@Composable
fun PagedArticleList() {
  val listState = rememberLazyListState()
  val paged = rememberPagedState(listState)
  Column(Modifier.fillMaxSize()) {
    StatusBarStandIn()
    Page(
      topBar = { HomeTopBar() },
      tabs = { ListTabs() },
      bottomBar = { PageFooter(paged, windowInsets = NoInsets) },
      contentWindowInsets = NoInsets,
    ) { padding ->
      LazyColumn(Modifier.fillMaxSize().padding(padding).paged(paged), listState) {
        for (day in listOf("Today", "Yesterday", "Monday")) {
          item {
            DateDivider(
              day,
              contentPadding =
                if (day == "Today") DateDividerDefaults.FirstContentPadding
                else DateDividerDefaults.ContentPadding,
            )
          }
          items(6) { index ->
            ArticleRow(
              headline = "$day’s article ${index + 1}: a headline long enough to wrap to two lines",
              onClick = {},
              source = "The Verge · ${index + 1}h",
              summary = "A summary of the article, in a line or two of secondary text.",
              showHairline = index < 5,
            )
          }
        }
      }
    }
  }
}

/** A stand-in photo: a grayscale gradient. */
@Composable
fun FakePhoto(dark: Boolean) {
  val stops =
    if (dark) listOf(Color(0xFF222222), Color(0xFF999999))
    else listOf(Color(0xFFDDDDDD), Color(0xFF333333))
  Box(Modifier.fillMaxSize().background(Brush.verticalGradient(stops)))
}
