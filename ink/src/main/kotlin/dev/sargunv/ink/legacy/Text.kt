package dev.sargunv.ink.legacy

import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.TextUnit

/**
 * Displays text in the current theme.
 *
 * The color is taken from [color], then [style], then [LocalContentColor], and the style defaults
 * to [LocalTextStyle]. On e-ink, prefer solid theme colors such as [InkColors.onSurfaceVariant] for
 * de-emphasis over alpha, which renders as dithered gray.
 *
 * @param text the text to display.
 * @param modifier the [Modifier] for this text.
 * @param color the text color; [Color.Unspecified] uses the style's color or [LocalContentColor].
 * @param fontSize overrides the style's font size.
 * @param fontStyle overrides the style's font style.
 * @param fontWeight overrides the style's font weight.
 * @param fontFamily overrides the style's font family.
 * @param letterSpacing overrides the style's letter spacing.
 * @param textDecoration overrides the style's decoration, such as underline.
 * @param textAlign overrides the style's alignment.
 * @param lineHeight overrides the style's line height.
 * @param overflow how to handle text that does not fit.
 * @param softWrap whether to break lines at soft line breaks.
 * @param maxLines the maximum number of lines.
 * @param minLines the minimum number of lines to reserve space for.
 * @param onTextLayout called with the layout result when the text is laid out.
 * @param style the base style, [LocalTextStyle] by default.
 */
@Composable
public fun Text(
  text: String,
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  fontSize: TextUnit = TextUnit.Unspecified,
  fontStyle: FontStyle? = null,
  fontWeight: FontWeight? = null,
  fontFamily: FontFamily? = null,
  letterSpacing: TextUnit = TextUnit.Unspecified,
  textDecoration: TextDecoration? = null,
  textAlign: TextAlign? = null,
  lineHeight: TextUnit = TextUnit.Unspecified,
  overflow: TextOverflow = TextOverflow.Clip,
  softWrap: Boolean = true,
  maxLines: Int = Int.MAX_VALUE,
  minLines: Int = 1,
  onTextLayout: ((TextLayoutResult) -> Unit)? = null,
  style: TextStyle = LocalTextStyle.current,
) {
  BasicText(
    text = text,
    modifier = modifier,
    style =
      mergeStyle(
        style,
        color,
        fontSize,
        fontStyle,
        fontWeight,
        fontFamily,
        letterSpacing,
        textDecoration,
        textAlign,
        lineHeight,
      ),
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
 * @param inlineContent composables to substitute for placeholders in [text].
 */
@Composable
public fun Text(
  text: AnnotatedString,
  modifier: Modifier = Modifier,
  color: Color = Color.Unspecified,
  fontSize: TextUnit = TextUnit.Unspecified,
  fontStyle: FontStyle? = null,
  fontWeight: FontWeight? = null,
  fontFamily: FontFamily? = null,
  letterSpacing: TextUnit = TextUnit.Unspecified,
  textDecoration: TextDecoration? = null,
  textAlign: TextAlign? = null,
  lineHeight: TextUnit = TextUnit.Unspecified,
  overflow: TextOverflow = TextOverflow.Clip,
  softWrap: Boolean = true,
  maxLines: Int = Int.MAX_VALUE,
  minLines: Int = 1,
  inlineContent: Map<String, InlineTextContent> = emptyMap(),
  onTextLayout: ((TextLayoutResult) -> Unit)? = null,
  style: TextStyle = LocalTextStyle.current,
) {
  BasicText(
    text = text,
    modifier = modifier,
    style =
      mergeStyle(
        style,
        color,
        fontSize,
        fontStyle,
        fontWeight,
        fontFamily,
        letterSpacing,
        textDecoration,
        textAlign,
        lineHeight,
      ),
    onTextLayout = onTextLayout,
    overflow = overflow,
    softWrap = softWrap,
    maxLines = maxLines,
    minLines = minLines,
    inlineContent = inlineContent,
  )
}

@Composable
private fun mergeStyle(
  style: TextStyle,
  color: Color,
  fontSize: TextUnit,
  fontStyle: FontStyle?,
  fontWeight: FontWeight?,
  fontFamily: FontFamily?,
  letterSpacing: TextUnit,
  textDecoration: TextDecoration?,
  textAlign: TextAlign?,
  lineHeight: TextUnit,
): TextStyle =
  style.merge(
    color = color.takeOrElse { style.color.takeOrElse { LocalContentColor.current } },
    fontSize = fontSize,
    fontWeight = fontWeight,
    textAlign = textAlign ?: TextAlign.Unspecified,
    lineHeight = lineHeight,
    fontFamily = fontFamily,
    textDecoration = textDecoration,
    fontStyle = fontStyle,
    letterSpacing = letterSpacing,
  )

@Preview
@Composable
private fun TextPreview() {
  InkTheme {
    Surface {
      androidx.compose.foundation.layout.Column {
        Text("Display small", style = InkTheme.typography.displaySmall)
        Text("Title large", style = InkTheme.typography.titleLarge)
        Text("Body large, the default style")
        Text("Secondary text", color = InkTheme.colors.onSurfaceVariant)
        Text("Label medium", style = InkTheme.typography.labelMedium)
      }
    }
  }
}
