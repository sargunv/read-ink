package dev.sargunv.ink.screenshot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.EmptyState
import dev.sargunv.ink.ErrorState
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LoadingLine
import dev.sargunv.ink.ProgressBar
import dev.sargunv.ink.Specimen
import dev.sargunv.ink.Text
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Paper's loading, progress, empty and error states and the specimen block, at the BOOX Palma's
 * size and density. Popups and buttons drawn in place are in [GalleryScreenshotTest]'s sheets;
 * [PopupScreensScreenshotTest] shows popups in their windows over a page.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class StatesScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test fun states() = rule.capturePalma("paper-states") { States() }
}

@Composable
private fun States() {
  Column {
    Box(Modifier.padding(horizontal = InkTheme.space.gutter)) { SheetHeader("States", "") }
    Specimen {
      Text("Aeon Essays", color = InkTheme.colors.ink2, style = InkTheme.type.source)
      Text(
        "On the virtue of finishing things",
        Modifier.padding(vertical = 4.dp),
        style = InkTheme.type.head.copy(fontSize = 20.sp, lineHeight = 25.sp),
      )
      Text(
        "A list with an end is a kind of mercy. When the last item is read, the day is allowed " +
          "to move on.",
        style = InkTheme.type.body,
      )
    }
    LoadingLine("Loading articles…", showGlyph = true)
    ProgressBar(0.43f, Modifier.padding(horizontal = 24.dp, vertical = 8.dp))
    EmptyState("No unread articles.", actionLabel = "Show all articles")
    ErrorState(
      "Couldn't load articles",
      actionLabel = "Try again",
      onAction = {},
      explanation = "The server didn't answer. Check the connection and try again.",
    )
  }
}
