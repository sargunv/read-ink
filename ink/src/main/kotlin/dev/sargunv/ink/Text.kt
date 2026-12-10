package dev.sargunv.ink

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow

/**
 * Displays text in the current theme.
 *
 * The color is taken from [color], then [style], then [LocalContentColor], and the style defaults
 * to [LocalTextStyle]. Pick a role from [InkTheme.type] for [style], and de-emphasize with
 * [InkColors.ink2] rather than alpha, which an e-ink panel draws as dithered gray.
 *
 * @param text the text to display.
 * @param modifier the [Modifier] for this text.
 * @param color the text color; [Color.Unspecified] uses the style's color or [LocalContentColor].
 * @param style the base style, [LocalTextStyle] by default.
 * @param fontWeight overrides the style's weight, as for an unread or chosen state.
 * @param textAlign overrides the style's alignment.
 * @param overflow how to handle text that does not fit.
 * @param softWrap whether to break lines at soft line breaks.
 * @param maxLines the maximum number of lines.
 * @param minLines the minimum number of lines to reserve space for.
 * @param onTextLayout called with the layout result when the text is laid out.
 */
@Composable
public fun Text(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  style: TextStyle = LocalTextStyle.current,
  fontWeight: FontWeight? = null,
  textAlign: TextAlign? = null,
  overflow: TextOverflow = TextOverflow.Clip,
  softWrap: Boolean = true,
  maxLines: Int = Int.MAX_VALUE,
  minLines: Int = 1,
  onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
  BasicText(
    text = text,
    modifier = modifier,
    style = resolveStyle(style, color, fontWeight, textAlign),
    onTextLayout = onTextLayout,
    overflow = overflow,
    softWrap = softWrap,
    maxLines = maxLines,
    minLines = minLines,
  )
}

/**
 * Displays styled text in the current theme. See the [String] overload for the parameters.
 *
 * @param inlineContent composables to substitute for placeholders in [text], such as an inline
 *   glyph sized [InkSize.iconInline].
 */
@Composable
public fun Text(
  text: AnnotatedString,
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  style: TextStyle = LocalTextStyle.current,
  fontWeight: FontWeight? = null,
  textAlign: TextAlign? = null,
  overflow: TextOverflow = TextOverflow.Clip,
  softWrap: Boolean = true,
  maxLines: Int = Int.MAX_VALUE,
  minLines: Int = 1,
  inlineContent: Map<String, InlineTextContent> = emptyMap(),
  onTextLayout: ((TextLayoutResult) -> Unit)? = null,
) {
  BasicText(
    text = text,
    modifier = modifier,
    style = resolveStyle(style, color, fontWeight, textAlign),
    onTextLayout = onTextLayout,
    overflow = overflow,
    softWrap = softWrap,
    maxLines = maxLines,
    minLines = minLines,
    inlineContent = inlineContent,
  )
}

@Composable
private fun resolveStyle(
  style: TextStyle,
  color: Color,
  fontWeight: FontWeight?,
  textAlign: TextAlign?,
): TextStyle =
  style.merge(
    color = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } },
    fontWeight = fontWeight,
    textAlign = textAlign ?: TextAlign.Unspecified,
  )
