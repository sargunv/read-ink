package dev.sargunv.ink

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/**
 * A heading over a group of rows on a page of controls ("Reading", "Feeds"), as on reMarkable's
 * settings pages: the reading face at 22/28, regular ([InkType.title]), in sentence case, with more
 * space above (30 dp) than below (4 dp) and no rule. Whitespace and the change of face set it off.
 *
 * Short surfaces (a menu, a dialog) have no headings. In a list of articles, where the serif is the
 * content, use a [DateDivider] instead.
 *
 * The heading registers its row boundary ([rowBoundary]), so a dialog's top edge never cuts it.
 *
 * @param text the heading, in sentence case.
 * @param modifier the [Modifier] for the heading.
 * @param contentPadding the space around the text; [SectionHeadingDefaults.ContentPadding], or
 *   [SectionHeadingDefaults.FirstContentPadding] right under a top bar.
 */
@Composable
public fun SectionHeading(
  text: String,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = SectionHeadingDefaults.ContentPadding,
) {
  Text(
    text,
    modifier =
      modifier
        .fillMaxWidth()
        .rowBoundary(keepWithNext = true)
        .semantics { heading() }
        .padding(contentPadding),
    style = InkTheme.type.title,
  )
}

/** Default values for [SectionHeading]. */
public object SectionHeadingDefaults {
  /** 30 dp above, 4 dp below, and the 24 dp gutter at the sides. */
  public val ContentPadding: PaddingValues =
    PaddingValues(start = 24.dp, top = 30.dp, end = 24.dp, bottom = 4.dp)

  /**
   * For the first heading right under a top bar: the same 30 dp above as any other heading, which
   * Paper's mockups keep under the bar too.
   */
  public val FirstContentPadding: PaddingValues = ContentPadding
}

/**
 * A divider between days in a list of articles ("Today", "Yesterday"): interface 15/600
 * ([InkType.divider]), sentence case. A serif heading there would read as another headline.
 *
 * The rows that follow bring their own top padding, so the divider has none below.
 *
 * @param text the day, in sentence case.
 * @param modifier the [Modifier] for the divider.
 * @param contentPadding the space around the text; [DateDividerDefaults.ContentPadding], or
 *   [DateDividerDefaults.FirstContentPadding] at the top of a list.
 */
@Composable
public fun DateDivider(
  text: String,
  modifier: Modifier = Modifier,
  contentPadding: PaddingValues = DateDividerDefaults.ContentPadding,
) {
  Text(
    text,
    modifier =
      modifier
        .fillMaxWidth()
        .rowBoundary(keepWithNext = true)
        .semantics { heading() }
        .padding(contentPadding),
    style = InkTheme.type.divider,
  )
}

/** Default values for [DateDivider]. */
public object DateDividerDefaults {
  /** 20 dp above, nothing below, and the 24 dp gutter at the sides. */
  public val ContentPadding: PaddingValues =
    PaddingValues(start = 24.dp, top = 20.dp, end = 24.dp, bottom = 0.dp)

  /** 16 dp above, for the divider at the top of a list. */
  public val FirstContentPadding: PaddingValues =
    PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 0.dp)
}

@Preview(widthDp = 440)
@Composable
private fun SectionHeadingPreview() {
  InkTheme {
    Column {
      SectionHeading("Reading", contentPadding = SectionHeadingDefaults.FirstContentPadding)
      SectionHeading("Feeds")
      DateDivider("Today")
    }
  }
}
