/*
 * Feeder: Android RSS reader app
 * https://gitlab.com/spacecowboy/Feeder
 *
 * Copyright (C) 2022  Jonas Kalderstam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package me.ash.reader.ui.component.reader

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.InkTheme
import me.ash.reader.infrastructure.preference.LocalReadingHyphenation
import me.ash.reader.infrastructure.preference.LocalReadingImageHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingTextLetterSpacing
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.infrastructure.preference.ReadingTextAlignPreference

val MediumContentWidth = 600.dp
val ExpandedContentWidth = 768.dp

val LocalTextContentWidth = compositionLocalOf { MediumContentWidth }
val LocalImageContentWidth = compositionLocalOf { MediumContentWidth }

/**
 * Read Ink: Paper's article styles. Article text is drawn inside `ReadingTheme`, so
 * [InkTheme.type]'s reading face is the chosen typeface, one step heavier with "Bolder text".
 *
 * Paper sets the body at 18/28 (the size setting scales both, 12 to 26 sp), ragged right unless
 * "Justify text" is on, hyphenated unless "Hyphenation" is off, in `ink` on `paper`. Publisher
 * styling (colors, rounded images, centered or uppercase headings) is not applied.
 */
const val BodyLineHeightRatio = 28f / 18f

/** Paper's pull quote: 21/28 italic. */
private const val PullQuoteSize = 21

/** Paper's subhead: 21/28, 600. */
private const val SubheadSize = 21
private const val SubheadLineHeight = 28

@Stable
@Composable
@ReadOnlyComposable
fun imageHorizontalPadding(): Int = LocalReadingImageHorizontalPadding.current

/** Images have square corners in Paper; the rounded corners preference is no longer applied. */
@Stable
@Composable
@ReadOnlyComposable
fun imageShape(): Shape = RectangleShape

@Stable @Composable @ReadOnlyComposable fun onSurfaceColor(): Color = InkTheme.colors.ink

@Stable @Composable @ReadOnlyComposable fun onSurfaceVariantColor(): Color = InkTheme.colors.ink2

@Stable
@Composable
@ReadOnlyComposable
fun textHorizontalPadding(): Int = LocalReadingTextHorizontalPadding.current

/** Body text is full black (white in the dark theme): gray text loses contrast on e-ink. */
@Stable @Composable @ReadOnlyComposable fun bodyForeground(): Color = onSurfaceColor()

/** Paper's paragraph alignment: ragged (start) unless "Justify text" is on. */
@Stable
@Composable
@ReadOnlyComposable
fun bodyTextAlign(): TextAlign =
    if (LocalReadingTextAlign.current == ReadingTextAlignPreference.Justify) TextAlign.Justify
    else TextAlign.Start

@Stable
@Composable
@ReadOnlyComposable
fun bodyStyle(): TextStyle {
    val size = LocalReadingTextFontSize.current
    return InkTheme.type.body.merge(
        fontSize = size.sp,
        lineHeight = (size * BodyLineHeightRatio * LocalReadingTextLineHeight.current).sp,
        letterSpacing = LocalReadingTextLetterSpacing.current.sp,
        color = bodyForeground(),
        textAlign = bodyTextAlign(),
        hyphens = if (LocalReadingHyphenation.current.value) Hyphens.Auto else Hyphens.None,
    )
}

/** Subheads h1 to h3: Literata 21/28, 600, never hyphenated. */
@Stable
@Composable
@ReadOnlyComposable
private fun subheadStyle(): TextStyle =
    InkTheme.type.head.merge(
        fontSize = SubheadSize.sp,
        lineHeight = SubheadLineHeight.sp,
        color = onSurfaceColor(),
        textAlign = TextAlign.Start,
    )

/** Minor subheads h4 to h6: the body's size and line, 600. */
@Stable
@Composable
@ReadOnlyComposable
private fun minorSubheadStyle(): TextStyle =
    bodyStyle().merge(fontWeight = InkTheme.type.head.fontWeight, hyphens = Hyphens.None)

@Stable @Composable @ReadOnlyComposable fun h1Style(): TextStyle = subheadStyle()

@Stable @Composable @ReadOnlyComposable fun h2Style(): TextStyle = subheadStyle()

@Stable @Composable @ReadOnlyComposable fun h3Style(): TextStyle = subheadStyle()

@Stable @Composable @ReadOnlyComposable fun h4Style(): TextStyle = minorSubheadStyle()

@Stable @Composable @ReadOnlyComposable fun h5Style(): TextStyle = minorSubheadStyle()

@Stable @Composable @ReadOnlyComposable fun h6Style(): TextStyle = minorSubheadStyle()

/** Image captions: Sans italic 14/19 in `ink2`, aligned with the text. */
@Stable
@Composable
@ReadOnlyComposable
fun captionStyle(): TextStyle = InkTheme.type.caption.merge(color = onSurfaceVariantColor())

/** A quotation: the body in italic. */
@Stable
@Composable
@ReadOnlyComposable
fun quoteStyle(): TextStyle = bodyStyle().merge(fontStyle = FontStyle.Italic)

/** A pull quote: italic 21/28, unhyphenated. */
@Stable
@Composable
@ReadOnlyComposable
fun pullQuoteStyle(): TextStyle =
    bodyStyle()
        .merge(
            fontSize = PullQuoteSize.sp,
            lineHeight = (PullQuoteSize * 28f / 21f * LocalReadingTextLineHeight.current).sp,
            fontStyle = FontStyle.Italic,
            hyphens = Hyphens.None,
            textAlign = TextAlign.Start,
        )

/**
 * Links keep the text's color. Paper underlines them 2 px thick, 3 dp below the baseline, which
 * ink's `InlineLink` draws; this underline is for text drawn without it.
 */
@Stable
@Composable
@ReadOnlyComposable
fun linkTextStyle(): TextStyle =
    TextStyle(color = onSurfaceColor(), textDecoration = TextDecoration.Underline)

/** A pressed link inverts. */
@Stable
@Composable
@ReadOnlyComposable
fun textLinkStyles(): TextLinkStyles {
    val colors = InkTheme.colors
    return TextLinkStyles(pressedStyle = SpanStyle(color = colors.paper, background = colors.ink))
}

/** Code blocks: Source Code Pro 15, unboxed. */
@Stable
@Composable
fun codeBlockStyle(): TextStyle = InkTheme.type.codeText.merge(color = bodyForeground())

/** Code is not boxed in Paper, so its background is the page's. */
@Stable @Composable fun codeBlockBackground(): Color = InkTheme.colors.paper

/** Bold text inside a paragraph: a span style only, so it does not break the paragraph. */
@Stable
@Composable
fun boldStyle(): TextStyle = TextStyle(fontWeight = FontWeight.SemiBold, color = onSurfaceColor())

/** Inline code: Source Code Pro at the body's size less a sixth, so it sits with the text. */
@Stable
@Composable
fun codeInlineStyle(): TextStyle =
    TextStyle(
        fontFamily = InkTheme.type.code,
        fontSize = (LocalReadingTextFontSize.current * 15f / 18f).sp,
        color = bodyForeground(),
    )
