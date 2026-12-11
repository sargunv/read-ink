package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.LineBoxLayout
import dev.sargunv.ink.internal.borderPx
import dev.sargunv.ink.internal.collectIsHeldPressedAsState
import dev.sargunv.ink.internal.cssLineBoxes
import dev.sargunv.ink.internal.withPixelLineHeight
import kotlin.math.roundToInt

/** The two kinds of Paper [Button]. */
public enum class ButtonKind {
  /**
   * Ink fill and a paper label: the one committing action of a dialog or form ("Find feed",
   * "Unsubscribe"). One per surface.
   */
  Primary,

  /**
   * A 2 px ink outline and an ink label: a second committing action, or a lone one on a page ("Try
   * again", "Unsubscribe" at the foot of a settings page). Rare.
   */
  Secondary,
}

/** Default values for [Button] and [TextAction]. */
public object ButtonDefaults {
  /** 46 dp, a button's drawn height (rounded up to whole device pixels). */
  public val MinHeight: Dp = 46.dp

  /** 22 dp of padding at a button's sides. */
  public val ContentPadding: PaddingValues = PaddingValues(horizontal = 22.dp)

  /** 8 dp between a glyph and the label inside a button. */
  public val IconSpacing: Dp = 8.dp

  /** 48 dp, a text action's height and smallest width: its touch target, nothing drawn. */
  public val TextActionMinSize: Dp = 48.dp

  /** 12 dp of padding at a text action's sides, inside its target. */
  public val TextActionPadding: PaddingValues = PaddingValues(horizontal = 12.dp)

  /** 3 dp, how far an [InlineLink]'s underline sits below the text's baseline. */
  public val LinkUnderlineOffset: Dp = 3.dp
}

/**
 * A Paper button: a box, 46 dp tall, for an action that commits something.
 *
 * Paper keeps boxes for actions that commit; where an action is merely expected (a dialog's
 * "Cancel", a toast's "Undo") use a [TextAction], and for an alternative in running text an
 * [InlineLink]. A destructive action is a [ButtonKind.Primary] button only inside its own
 * confirmation, named for what it does, with the safe choice as a text action beside it.
 *
 * While pressed the button inverts, instantly and for at least 80 ms: a primary button becomes
 * paper with an ink outline, a secondary one fills with ink. Disabled, it is an outline and label
 * in [InkColors.ink2] ("Finding…" while a search runs). Its edge is 2 device pixels
 * ([InkStroke.rulePx]) with square corners, and its height is rounded up to whole pixels, so the
 * panel draws it crisply. The touch target is at least 48 dp tall, centred on the drawn box.
 *
 * @param onClick called when the button is tapped.
 * @param modifier the [Modifier] for the button's touch target.
 * @param kind [ButtonKind.Primary] (filled) or [ButtonKind.Secondary] (outlined).
 * @param enabled whether the button responds to taps.
 * @param contentPadding the padding inside the box's 2 px edge, around [content].
 * @param interactionSource an optional source of the button's interactions, for observing them.
 * @param content the label, usually a [Text]; drawn in [InkType.action].
 */
@Composable
public fun Button(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  kind: ButtonKind = ButtonKind.Primary,
  enabled: Boolean = true,
  contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable RowScope.() -> Unit,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val pressed by source.collectIsHeldPressedAsState()
  val colors = InkTheme.colors
  val rulePx = InkTheme.stroke.rulePx
  val filled = enabled && ((kind == ButtonKind.Primary) != pressed)
  val edge = if (enabled) colors.ink else colors.ink2
  TargetHeight(
    target = ButtonDefaults.TextActionMinSize,
    modifier =
      modifier.clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
      ),
  ) {
    Row(
      Modifier.pixelSnap(ButtonDefaults.MinHeight)
        .then(
          if (filled) Modifier.background(edge) else Modifier.borderPx(rulePx, edge, colors.paper),
        )
        // The edge is outside the content padding, filled or not, so both kinds are one width.
        .padding(horizontal = InkTheme.stroke.rule)
        .padding(contentPadding),
      horizontalArrangement =
        Arrangement.spacedBy(ButtonDefaults.IconSpacing, Alignment.CenterHorizontally),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      InvertedScope(filled) {
        val contentColor = if (enabled) InkTheme.colors.ink else InkTheme.colors.ink2
        CompositionLocalProvider(LocalContentColor provides contentColor) {
          ProvideTextStyle(InkTheme.type.action) { content() }
        }
      }
    }
  }
}

/**
 * A word where an action is expected, such as a dialog's "Cancel" or a toast's "Undo": the label in
 * [InkType.action] on a 48 dp touch target, with nothing drawn around it. Its place gives the
 * affordance, as on Kindle and Kobo.
 *
 * While pressed the whole target inverts, instantly and for at least 80 ms. Disabled, the label is
 * [InkColors.ink2].
 *
 * @param onClick called when the action is tapped.
 * @param modifier the [Modifier] for the action's target.
 * @param enabled whether the action responds to taps.
 * @param contentPadding the padding inside the target, around [content].
 * @param interactionSource an optional source of the action's interactions, for observing them.
 * @param content the label, usually a [Text].
 */
@Composable
public fun TextAction(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  contentPadding: PaddingValues = ButtonDefaults.TextActionPadding,
  interactionSource: MutableInteractionSource? = null,
  content: @Composable RowScope.() -> Unit,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val pressed by source.collectIsHeldPressedAsState()
  val ink = InkTheme.colors.ink
  Row(
    modifier
      .clickable(
        interactionSource = source,
        indication = null,
        enabled = enabled,
        role = Role.Button,
        onClick = onClick,
      )
      .then(if (pressed) Modifier.background(ink) else Modifier)
      .defaultMinSize(minWidth = ButtonDefaults.TextActionMinSize)
      .pixelSnap(ButtonDefaults.TextActionMinSize)
      .padding(contentPadding),
    horizontalArrangement = Arrangement.Center,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    InvertedScope(pressed) {
      val contentColor = if (enabled) InkTheme.colors.ink else InkTheme.colors.ink2
      CompositionLocalProvider(LocalContentColor provides contentColor) {
        ProvideTextStyle(InkTheme.type.action) { content() }
      }
    }
  }
}

/**
 * Running text with links in it, for an alternative inside a dialog or a note ("Have a list of
 * feeds? Import an OPML file"), as Kindle links "Device Options.".
 *
 * Mark each link in [text] with a [LinkAnnotation] (for example with
 * [androidx.compose.ui.text.withLink] and [LinkAnnotation.Clickable]); taps on it run its listener
 * or open its URL. A link keeps the text's color and is underlined 2 device pixels thick
 * ([InkStroke.rulePx]), [ButtonDefaults.LinkUnderlineOffset] below the baseline, at the same weight
 * on every line it spans. While pressed the link inverts. Any [TextLinkStyles] in the annotations
 * are replaced by Paper's.
 *
 * Inside a paged list or column ([paged], [pagedVerticalScroll]) each of its lines is a row of the
 * page ([pageLines]), so a long paragraph (an article's) breaks between pages on a whole line.
 *
 * @param text the text, with its links annotated.
 * @param modifier the [Modifier] for the text.
 * @param color the text and underline color; by default [LocalContentColor].
 * @param style the text style; by default [LocalTextStyle].
 */
@Composable
public fun InlineLink(
  text: AnnotatedString,
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  style: TextStyle = LocalTextStyle.current,
) {
  val colors = InkTheme.colors
  val lineStyle = style.withPixelLineHeight()
  val lineBoxes = remember { LineBoxLayout() }
  val textColor = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } }
  val linkStyles =
    remember(colors) {
      TextLinkStyles(pressedStyle = SpanStyle(color = colors.paper, background = colors.ink))
    }
  val styled = remember(text, linkStyles) { text.withLinkStyles(linkStyles) }
  val links = remember(styled) { styled.getLinkAnnotations(0, styled.length) }
  var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
  val thicknessPx = InkTheme.stroke.rulePx
  val offsetPx = with(LocalDensity.current) { ButtonDefaults.LinkUnderlineOffset.roundToPx() }
  val lines = remember(lineBoxes) { { lineBoxes.result?.lineRanges() } }
  BasicText(
    text = styled,
    modifier =
      modifier
        .cssLineBoxes(lineStyle.lineHeight, lineStyle.fontSize, lineBoxes)
        .pageLinesOf(lines)
        .drawBehind {
          val result = layout ?: return@drawBehind
          for (link in links) {
            val firstLine = result.getLineForOffset(link.start)
            val lastLine = result.getLineForOffset(maxOf(link.start, link.end - 1))
            for (line in firstLine..lastLine) {
              val start = maxOf(link.start, result.getLineStart(line))
              var last = minOf(link.end, result.getLineEnd(line)) - 1
              // A line break inside the link leaves its space at the end of the line: skip it.
              while (last > start && styled.text[last].isWhitespace()) last--
              if (last < start) continue
              val first = result.getBoundingBox(start)
              val end = result.getBoundingBox(last)
              val left = minOf(first.left, end.left)
              val right = maxOf(first.right, end.right)
              val top = (result.getLineBaseline(line) + offsetPx).roundToInt().toFloat()
              drawRect(
                textColor,
                topLeft = Offset(left, top),
                size = Size(right - left, thicknessPx.toFloat()),
              )
            }
          }
        },
    style = lineStyle.merge(TextStyle(color = textColor)),
    onTextLayout = {
      lineBoxes.result = it
      layout = it
    },
  )
}

/** Each line's extent, `top until bottom`, in the text's pixels. */
private fun TextLayoutResult.lineRanges(): List<IntRange> =
  List(lineCount) { line -> getLineTop(line).roundToInt() until getLineBottom(line).roundToInt() }

/** [this] with every link's styles replaced by [styles], keeping its span and paragraph styles. */
private fun AnnotatedString.withLinkStyles(styles: TextLinkStyles): AnnotatedString {
  val source = this
  val links = source.getLinkAnnotations(0, source.length)
  if (links.isEmpty()) return source
  return buildAnnotatedString {
    append(AnnotatedString(source.text, source.spanStyles, source.paragraphStyles))
    for (range in links) {
      when (val link = range.item) {
        is LinkAnnotation.Url ->
          addLink(
            LinkAnnotation.Url(link.url, styles, link.linkInteractionListener),
            range.start,
            range.end,
          )
        is LinkAnnotation.Clickable ->
          addLink(
            LinkAnnotation.Clickable(link.tag, styles, link.linkInteractionListener),
            range.start,
            range.end,
          )
      }
    }
  }
}

/**
 * Lays out [content] at its own height, centred in a box at least [target] tall, so a control drawn
 * smaller than a touch target still takes touches across the whole target. Widths pass through.
 */
@Composable
private fun TargetHeight(target: Dp, modifier: Modifier, content: @Composable () -> Unit) {
  Layout(content, modifier) { measurables, constraints ->
    val placeable = measurables.single().measure(constraints.copy(minHeight = 0))
    val height =
      maxOf(placeable.height, target.roundToPx())
        .coerceIn(constraints.minHeight, constraints.maxHeight)
    layout(placeable.width, height) { placeable.place(0, (height - placeable.height) / 2) }
  }
}

@Preview(widthDp = 440)
@Composable
private fun ButtonPreview() {
  InkTheme {
    Column(
      Modifier.background(InkTheme.colors.paper).padding(24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        TextAction(onClick = {}) { Text("Cancel") }
        Button(onClick = {}) { Text("Find feed") }
        Button(onClick = {}, kind = ButtonKind.Secondary) { Text("Try again") }
      }
      Button(onClick = {}, enabled = false) { Text("Finding…") }
      InlineLink(
        buildAnnotatedString {
          append("Have a list of feeds? ")
          withLink(LinkAnnotation.Clickable("import") {}) { append("Import an OPML file") }
        },
        style = InkTheme.type.label,
      )
    }
  }
}
