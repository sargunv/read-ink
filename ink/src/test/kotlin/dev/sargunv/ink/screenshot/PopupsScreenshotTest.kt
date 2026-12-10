package dev.sargunv.ink.screenshot

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.DialogBox
import dev.sargunv.ink.EmptyState
import dev.sargunv.ink.ErrorState
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.LoadingLine
import dev.sargunv.ink.MenuBox
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.MenuItemEnd
import dev.sargunv.ink.ProgressBar
import dev.sargunv.ink.Specimen
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.Toast
import dev.sargunv.ink.darkInk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Paper's popups, buttons and states drawn in place, laid out like
 * `design/paper2/png/04-popups.png` (and the buttons of `02-bars-buttons.png`), at the BOOX Palma's
 * size and density. The popups' windows hold exactly these boxes; [PopupScreensScreenshotTest]
 * shows them in their windows over a page.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class PopupsScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test fun popups() = rule.capturePalma("paper-popups") { Popups() }

  @Test fun popupsDark() = rule.capturePalma("paper-popups-dark", darkInk()) { Popups() }

  @Test fun states() = rule.capturePalma("paper-states") { States() }
}

@Composable
private fun Popups() {
  val colors = InkTheme.colors
  Column(Modifier.padding(horizontal = InkTheme.space.gutter)) {
    SheetHeader("Popups", "4 of 5")
    SheetHeading("Menu: anchored to its trigger")
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      MenuBox(Modifier.width(216.dp)) {
        MenuItem("Newest first", onClick = {}, end = MenuItemEnd.Check)
        MenuItem("Oldest first", onClick = {})
        MenuDivider()
        MenuItem("Refresh screen", onClick = {}, interactionSource = pressed())
        MenuItem("Share (offline)", onClick = {}, enabled = false)
      }
      Note(
        "A 2 px border and nothing else: no halo, no dim, no shadow. The current value has a " +
          "check; the row you touch inverts edge to edge inside the border.",
      )
    }

    SheetHeading("Dialog: one padding on every side")
    // The dialog's box is its offered width less 16 dp a side; offer it the column plus 16 dp.
    FullBleed(16.dp) {
      DialogBox(
        title = { Text("Unsubscribe from The Verge?") },
        body = { Text("Its 24 unread articles go too. Starred articles stay.") },
        actions = {
          TextAction(onClick = {}) { Text("Keep") }
          Button(onClick = {}) { Text("Unsubscribe") }
        },
      )
    }
    Note(
      "24 dp inside on all sides; the button ends on the body's right edge.",
      Modifier.padding(top = 6.dp),
    )

    SheetHeading("Toast")
    FullBleed(16.dp) { Toast("Marked 48 articles as read", actionLabel = "Undo") }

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
    InlineLink(
      buildAnnotatedString {
        append("Have a list of feeds? ")
        withLink(LinkAnnotation.Clickable("import") {}) { append("Import an OPML file") }
      },
      Modifier.padding(top = 16.dp),
      color = colors.ink,
      style = InkTheme.type.label.copy(lineHeight = 22.sp),
    )
  }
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
      retryLabel = "Try again",
      onRetry = {},
      explanation = "The server didn't answer. Check the connection and try again.",
    )
  }
}

/** An interaction source that is pressed from the first frame, to draw pressed states. */
@Composable
private fun pressed(): MutableInteractionSource {
  val source = remember { MutableInteractionSource() }
  LaunchedEffect(source) {
    // After the components have started collecting their interactions.
    withFrameNanos {}
    source.emit(PressInteraction.Press(Offset.Zero))
  }
  return source
}

/**
 * Offers [content] [margin] more width on each side than the column has, so a popup's box, which
 * keeps that margin from its window's sides, fills the column.
 */
@Composable
private fun FullBleed(margin: Dp, content: @Composable () -> Unit) {
  Box(
    Modifier.fillMaxWidth().layout { measurable, constraints ->
      val extra = 2 * margin.roundToPx()
      val placeable = measurable.measure(constraints.copy(maxWidth = constraints.maxWidth + extra))
      layout(constraints.maxWidth, placeable.height) { placeable.place(0, 0) }
    },
  ) {
    content()
  }
}

@Composable
internal fun SheetHeader(title: String, page: String) {
  val colors = InkTheme.colors
  val rulePx = InkTheme.stroke.rulePx
  Row(
    Modifier.fillMaxWidth()
      .drawBehind {
        drawRect(colors.ink, Offset(0f, size.height - rulePx), Size(size.width, rulePx.toFloat()))
      }
      .padding(top = 14.dp, bottom = 8.dp),
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Text(
      title,
      Modifier.alignBy(FirstBaseline),
      style = InkTheme.type.title.copy(fontSize = 26.sp, lineHeight = 32.sp),
    )
    Text(page, Modifier.alignBy(FirstBaseline), color = colors.ink2, style = InkTheme.type.source)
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

@Composable
private fun Note(text: String, modifier: Modifier = Modifier) {
  Text(
    text,
    modifier,
    color = InkTheme.colors.ink2,
    style = InkTheme.type.source.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
  )
}
