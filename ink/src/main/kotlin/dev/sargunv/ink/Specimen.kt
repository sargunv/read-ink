package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Default values for [Specimen]. */
public object SpecimenDefaults {
  /** The padding inside a specimen: the gutter at the sides, 16 dp above and 18 dp below. */
  public val ContentPadding: PaddingValues =
    PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 18.dp)

  /** How far the hairline under a specimen runs past its text on each side: 12 dp. */
  public val RuleOverhang: Dp = 12.dp
}

/**
 * A live sample at the top of a page of settings that change how something looks, such as a
 * reader's text settings (Apple Books' themes, Kobo's reading settings): [content] drawn as it will
 * look, on the page, with a hairline in [InkColors.line] under it that runs
 * [SpecimenDefaults.RuleOverhang] past the text on both sides, like a row's.
 *
 * The specimen is not boxed. Draw its content with the settings applied, for example a source line
 * in [InkType.source], a headline and a paragraph in the chosen face and size; it redraws in place
 * when a setting changes.
 *
 * @param modifier the [Modifier] for the specimen; it fills the width it is given.
 * @param contentPadding the padding around [content]; by default the gutter at the sides.
 * @param content the sample.
 */
@Composable
public fun Specimen(
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = SpecimenDefaults.ContentPadding,
  content: @Composable ColumnScope.() -> Unit,
) {
  val line = InkTheme.colors.line
  val hairlinePx = InkTheme.stroke.hairlinePx
  Column(
    modifier
      .fillMaxWidth()
      .drawBehind {
        val ltr = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Ltr
        val start =
          contentPadding.calculateStartPadding(layoutDirection) - SpecimenDefaults.RuleOverhang
        val end =
          contentPadding.calculateEndPadding(layoutDirection) - SpecimenDefaults.RuleOverhang
        val left = (if (ltr) start else end).roundToPx().coerceAtLeast(0).toFloat()
        val right = size.width - (if (ltr) end else start).roundToPx().coerceAtLeast(0)
        drawRect(
          line,
          Offset(left, size.height - hairlinePx),
          Size(right - left, hairlinePx.toFloat()),
        )
      }
      .padding(contentPadding),
    content = content,
  )
}

@Preview(widthDp = 440)
@Composable
private fun SpecimenPreview() {
  InkTheme {
    Specimen(Modifier.background(InkTheme.colors.paper)) {
      val type = InkTheme.type
      Text("Aeon Essays", color = InkTheme.colors.ink2, style = type.source)
      Text(
        "On the virtue of finishing things",
        Modifier.padding(vertical = 4.dp),
        style =
          type.head.copy(fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.SemiBold),
      )
      Text(
        "A list with an end is a kind of mercy. When the last item is read, the day is allowed " +
          "to move on.",
        style = type.body,
      )
    }
  }
}
