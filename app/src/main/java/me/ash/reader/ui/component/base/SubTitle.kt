package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text

/**
 * A section heading on a page of controls, in Paper's title role (Literata 22/400) with 30 dp above
 * and 4 dp below. Callers give the horizontal padding, as upstream's callers do.
 *
 * New code should use ink's `SectionHeading("Reading")`, which carries the gutter itself (and
 * `SectionHeadingDefaults.FirstContentPadding` for the first heading under the bar). [color] is
 * ignored: headings are ink.
 */
@Composable
fun Subtitle(
    modifier: Modifier = Modifier,
    text: String,
    @Suppress("UNUSED_PARAMETER") color: Color = Color.Unspecified,
) {
    Text(
        text = text,
        modifier =
            modifier
                .fillMaxWidth()
                .semantics { heading() }
                .padding(top = InkTheme.space.sectionAbove, bottom = InkTheme.space.sectionBelow),
        style = InkTheme.type.title,
    )
}
