package dev.sargunv.ink.screenshot

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text
import dev.sargunv.ink.darkInk
import dev.sargunv.ink.icons.InkIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Paper icon sheet, laid out like the grid in `design/paper2/png/05-icons.png`: every glyph at
 * bar size through [Icon], so its strokes are snapped to the Palma's pixel grid.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class IconsScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test fun icons() = rule.capturePalma("paper-icons") { Icons() }

  @Test fun iconsDark() = rule.capturePalma("paper-icons-dark", darkInk()) { Icons() }
}

private val Glyphs: List<Pair<String, ImageVector>> =
  with(InkIcons) {
    listOf(
      "back" to Back,
      "forward" to Forward,
      "chevron-down" to ChevronDown,
      "chevron-up" to ChevronUp,
      "close" to Close,
      "more" to More,
      "settings" to Settings,
      "search" to Search,
      "sync" to Sync,
      "add" to Add,
      "check" to Check,
      "menu" to Menu,
      "arrow-left" to ArrowLeft,
      "arrow-right" to ArrowRight,
      "arrow-up" to ArrowUp,
      "arrow-down" to ArrowDown,
      "skip-back" to SkipBack,
      "skip-next" to SkipNext,
      "unread" to Unread,
      "read" to Read,
      "star" to Star,
      "star-on" to StarOn,
      "bookmark" to Bookmark,
      "share" to Share,
      "article" to Article,
      "article-on" to ArticleOn,
      "listen" to Listen,
      "listen-on" to ListenOn,
      "stop" to Stop,
      "browser" to Browser,
      "mark-all-read" to MarkAllRead,
      "mark-above" to MarkAbove,
      "mark-below" to MarkBelow,
      "sort" to Sort,
      "unfold" to Unfold,
      "fold" to Fold,
      "image" to Image,
      "video" to Video,
      "play" to Play,
      "fit" to Fit,
      "feed" to Feed,
      "folder" to Folder,
      "folder-add" to FolderAdd,
      "folder-move" to FolderMove,
      "bell" to Bell,
      "bell-off" to BellOff,
      "person" to Person,
      "people" to People,
      "person-add" to PersonAdd,
      "person-off" to PersonOff,
      "edit" to Edit,
      "delete" to Delete,
      "clear" to Clear,
      "paste" to Paste,
      "copy" to Copy,
      "undo" to Undo,
      "eye" to Eye,
      "eye-off" to EyeOff,
      "key" to Key,
      "download" to Download,
      "upload" to Upload,
      "display" to Display,
      "info" to Info,
      "alert" to Alert,
      "help" to Help,
      "hourglass" to Hourglass,
    )
  }

@Composable
private fun Icons() {
  val type = InkTheme.type
  val colors = InkTheme.colors
  Column(Modifier.padding(horizontal = InkTheme.space.gutter)) {
    Row(
      Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 12.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Text(
        "Icons",
        Modifier.alignBy(FirstBaseline),
        style = type.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
      )
      Text("5 of 5", Modifier.alignBy(FirstBaseline), color = colors.ink2, style = type.source)
    }
    Row(
      Modifier.padding(bottom = 12.dp),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(InkIcons.Star, null)
      Icon(InkIcons.StarOn, null)
      Text("Aa", style = type.aa)
      Text("Listen", style = type.item)
      Icon(InkIcons.StarOn, null, size = InkTheme.size.iconInline)
      Text("The Verge · 2h", color = colors.ink2, style = type.meta)
    }
    Glyphs.chunked(6).forEach { row ->
      Row(Modifier.fillMaxWidth()) {
        row.forEach { (name, glyph) ->
          Column(
            Modifier.weight(1f).padding(top = 5.dp, bottom = 3.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
          ) {
            Icon(glyph, name)
            Text(
              name,
              color = colors.ink2,
              style = type.tool.copy(fontSize = 11.sp, lineHeight = 14.sp),
              textAlign = TextAlign.Center,
              maxLines = 1,
            )
          }
        }
      }
    }
  }
}
