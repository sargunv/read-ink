package dev.sargunv.ink.screenshot

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.InkSpace
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text

// The scaffolding of Paper's system sheets (`design/paper2/png/01` to `05`), after the `.cs`
// classes in `paper.css`, shared by the screenshot tests that lay components out like them.

/** How many system sheets Paper has, for the "n of 5" in each header. */
const val SHEET_COUNT: Int = 5

/**
 * A system sheet: a column on the gutter under a header with the sheet's [title], its [page] number
 * and a 2 px rule. Full-width parts go in a [Bleed].
 */
@Composable
fun Sheet(title: String, page: Int, content: @Composable ColumnScope.() -> Unit) {
  Column(Modifier.padding(horizontal = InkTheme.space.gutter)) {
    SheetHeader(title, "$page of $SHEET_COUNT")
    content()
  }
}

/** `.cs-h`: Literata 26/32 over a 2 px rule, the page number in ink 2 on its baseline. */
@Composable
fun SheetHeader(title: String, page: String) {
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
    Text(
      page,
      Modifier.alignBy(FirstBaseline),
      color = colors.ink2,
      style = InkTheme.type.source.copy(lineHeight = 14.sp),
    )
  }
}

/** `.cs-s`: a sheet's section heading, Literata 500 17/22, [top] above it and 6 dp below. */
@Composable
fun SheetHeading(text: String, top: Dp = 18.dp) {
  Text(
    text,
    Modifier.padding(top = top, bottom = 6.dp),
    style =
      TextStyle(
        fontFamily = InkTheme.type.reading,
        fontWeight = FontWeight.Medium,
        fontSize = 17.sp,
        lineHeight = 22.sp,
      ),
  )
}

/** `.cs-note`: a sheet's note, Source Sans 13.5/18 in ink 2. */
@Composable
fun SheetNote(text: String, modifier: Modifier = Modifier, top: Dp = 0.dp) {
  Text(
    text,
    modifier.padding(top = top),
    color = InkTheme.colors.ink2,
    style = InkTheme.type.source.copy(fontSize = 13.5.sp, lineHeight = 18.sp),
  )
}

/**
 * `.bleed`: lays [content] out a gutter wider on each side than the column, so full-width parts
 * (bars, rows) span the screen inside a [Sheet].
 */
@Composable
fun Bleed(content: @Composable ColumnScope.() -> Unit) {
  val overhang = InkTheme.space.gutter
  Column(
    Modifier.fillMaxWidth().layout { measurable, constraints ->
      val extra = overhang.roundToPx()
      val placeable =
        measurable.measure(
          constraints.copy(
            minWidth = constraints.maxWidth + 2 * extra,
            maxWidth = constraints.maxWidth + 2 * extra,
          ),
        )
      layout(constraints.maxWidth, placeable.height) { placeable.place(-extra, 0) }
    },
    content = content,
  )
}

/**
 * Draws a popup's box in place, filling the column. A popup's box keeps [InkSpace.popupMargin] from
 * its window's sides, so it is offered the column plus that margin on each side.
 */
@Composable
fun PopupInPlace(content: @Composable () -> Unit) {
  val margin = InkTheme.space.popupMargin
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

/**
 * An interaction source pressed from the first frame and held, to draw pressed states. A held press
 * shows once it passes the long-press timeout, so captures wait [HeldPressMillis] first.
 */
@Composable
fun pressed(): MutableInteractionSource {
  val source = remember { MutableInteractionSource() }
  LaunchedEffect(source) {
    // After the components have started collecting their interactions.
    withFrameNanos {}
    source.emit(PressInteraction.Press(Offset.Zero))
  }
  return source
}

/** No window insets: renders lay bars out from the top of the page. */
val NoInsets: WindowInsets = WindowInsets(0)

/** How long a capture waits for a [pressed] source's press to show: past the long-press timeout. */
const val HeldPressMillis: Long = 1_000
