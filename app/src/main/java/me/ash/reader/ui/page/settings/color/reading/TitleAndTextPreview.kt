package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Specimen
import dev.sargunv.ink.Text
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingHyphenation
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.ui.theme.ReadingTheme

/** The specimen paragraph's fixed height: four lines of the reader's default 18/28 body. */
private val SpecimenBodyHeight = 112.dp

/**
 * The reading view's specimen (Paper `13-settings-reading`): a source line, a headline and a
 * paragraph set as the reader sets articles, in the chosen face, size, line spacing, alignment,
 * hyphenation and "Bolder text", with a hairline under it. It redraws in place as a setting
 * changes, and keeps its height: the paragraph shows as many whole lines as fit in a fixed box, so
 * a step of the text size slider redraws only the specimen and the slider, not the page below.
 */
@Composable
fun TitleAndTextPreview(modifier: Modifier = Modifier) {
    val fontSize = LocalReadingTextFontSize.current
    val lineHeight = LocalReadingTextLineHeight.current
    val align = LocalReadingTextAlign.current
    val hyphenation = LocalReadingHyphenation.current.value

    ReadingTheme {
        Specimen(modifier) {
            val type = InkTheme.type
            Text(
                text = stringResource(R.string.read_ink_settings_specimen_source),
                style = type.source,
                color = InkTheme.colors.ink2,
            )
            Text(
                text = stringResource(R.string.read_ink_settings_specimen_title),
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                style = type.head.copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                ),
            )
            // The reader's body is 18/28; the size and the line spacing scale it.
            val bodyLineHeight = fontSize * (28f / 18f) * lineHeight
            val lineHeightDp = with(LocalDensity.current) { bodyLineHeight.sp.toDp() }
            Box(modifier = Modifier.height(SpecimenBodyHeight)) {
                Text(
                    text = stringResource(R.string.read_ink_settings_specimen_body),
                    style = type.body.copy(
                        fontSize = fontSize.sp,
                        lineHeight = bodyLineHeight.sp,
                        textAlign = align.toTextAlign(),
                        hyphens = if (hyphenation) Hyphens.Auto else Hyphens.None,
                    ),
                    maxLines = (SpecimenBodyHeight / lineHeightDp).toInt().coerceAtLeast(1),
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
