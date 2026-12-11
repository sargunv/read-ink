package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Specimen
import dev.sargunv.ink.Text
import kotlin.math.ceil
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingHyphenation
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.infrastructure.preference.ReadingFontsPreference
import me.ash.reader.infrastructure.preference.ReadingTextFontSizePreference
import me.ash.reader.ui.theme.ReadingTheme

/** The most lines of the reader's body at its default size the specimen paragraph's box holds. */
private const val SpecimenBodyMaxLines = 3

/** The reader's default body size, which the specimen's box is measured in. */
private val DefaultBodySize = ReadingTextFontSizePreference.default.sp

/**
 * The reading view's specimen (Paper `13-settings-reading`): a source line, a headline and a
 * paragraph set as the reader sets articles, in the chosen face, size, line spacing, alignment,
 * hyphenation and "Bold", with a hairline under it. It redraws in place as a setting
 * changes, and keeps its height while the text size, the face or "Bold" changes: the paragraph
 * shows as many whole lines as fit in a box, so a step of the text size slider or a new face
 * redraws only the specimen and the control, and the rows below stay under the finger. The box is
 * as tall as the paragraph set at the reader's default size and the chosen line spacing in the
 * face (regular or bold) that needs the most lines (at most [SpecimenBodyMaxLines]), so at that
 * size no face's paragraph is cut off, and at a small system font scale, where the short sample
 * needs fewer lines, it leaves no empty band. Only the line spacing changes its height.
 */
@Composable
fun TitleAndTextPreview(modifier: Modifier = Modifier) {
    val fontSize = LocalReadingTextFontSize.current
    val lineHeight = LocalReadingTextLineHeight.current
    val align = LocalReadingTextAlign.current
    val hyphenation = LocalReadingHyphenation.current.value

    val desc = stringResource(R.string.preview_article_desc)
    val measurer = rememberTextMeasurer()

    ReadingTheme {
        Specimen(modifier) {
            val type = InkTheme.type
            Text(
                text = stringResource(R.string.preview_feed_name),
                style = type.source,
                color = InkTheme.colors.ink2,
            )
            Text(
                text = stringResource(R.string.preview_article_title),
                modifier = Modifier.padding(top = 4.dp, bottom = 2.dp),
                style = type.head.copy(
                    fontSize = 20.sp,
                    lineHeight = 26.sp,
                ),
            )
            // The reader's body is 18/28; the size and the line spacing scale it.
            val bodyLineHeight = fontSize * (28f / 18f) * lineHeight
            val density = LocalDensity.current
            val bodyStyle = type.body.copy(
                textAlign = align.toTextAlign(),
                hyphens = if (hyphenation) Hyphens.Auto else Hyphens.None,
            )
            val defaultBodyLineHeight = (DefaultBodySize.value * (28f / 18f) * lineHeight).sp
            val defaultBody = bodyStyle.copy(
                fontSize = DefaultBodySize,
                lineHeight = defaultBodyLineHeight,
            )
            val context = LocalContext.current
            BoxWithConstraints {
                val width = constraints.maxWidth
                val boxLines = remember(desc, defaultBody, type, width, measurer) {
                    // Every face the reader offers, regular and bold, so choosing one never moves
                    // the rows below.
                    ReadingFontsPreference.values.flatMap { face ->
                        listOf(0, 1).map { boldShift ->
                            val faceBody = type.copy(
                                reading = face.asFontFamily(context),
                                boldShift = boldShift,
                            ).body
                            measurer.measure(
                                text = desc,
                                style = defaultBody.copy(
                                    fontFamily = faceBody.fontFamily,
                                    fontWeight = faceBody.fontWeight,
                                ),
                                constraints = Constraints(maxWidth = width),
                            ).lineCount
                        }
                    }.max().coerceIn(1, SpecimenBodyMaxLines)
                }
                // In whole pixels, as ink's Text sets each line: 3 lines of 23.8 dp are 3 lines of
                // 45 px on a Palma, not 133.9 px, which would leave room for only 2.
                val boxPx = density.linePx(defaultBodyLineHeight) * boxLines
                Box(modifier = Modifier.height(with(density) { boxPx.toDp() })) {
                    Text(
                        text = desc,
                        style = bodyStyle.copy(
                            fontSize = fontSize.sp,
                            lineHeight = bodyLineHeight.sp,
                        ),
                        maxLines = (boxPx / density.linePx(bodyLineHeight.sp)).coerceAtLeast(1),
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** A line height in whole pixels, rounded as ink's Text rounds it. */
private fun Density.linePx(lineHeight: TextUnit): Int =
    ceil(lineHeight.toPx() - 0.5f).toInt().coerceAtLeast(1)
