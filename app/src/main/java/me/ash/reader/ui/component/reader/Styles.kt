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

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.LocalTextStyle
import me.ash.reader.infrastructure.preference.*

val MediumContentWidth = 600.dp
val ExpandedContentWidth = 768.dp

val LocalTextContentWidth = compositionLocalOf { MediumContentWidth }
val LocalImageContentWidth = compositionLocalOf { MediumContentWidth }

@Stable
@Composable
@ReadOnlyComposable
fun imageHorizontalPadding(): Int = LocalReadingImageHorizontalPadding.current

@Stable
@Composable
@ReadOnlyComposable
fun imageShape(): RoundedCornerShape =
    RoundedCornerShape(LocalReadingImageRoundedCorners.current.dp)

@Stable
@Composable
@ReadOnlyComposable
fun onSurfaceColor(): Color = InkTheme.colors.onSurface

@Stable
@Composable
@ReadOnlyComposable
fun onSurfaceVariantColor(): Color = InkTheme.colors.onSurfaceVariant

@Stable
@Composable
@ReadOnlyComposable
fun textHorizontalPadding(): Int = LocalReadingTextHorizontalPadding.current

/** Body text is full black (white in the dark theme): gray text loses contrast on e-ink. */
@Stable @Composable @ReadOnlyComposable fun bodyForeground(): Color = onSurfaceColor()

@Stable
@Composable
@ReadOnlyComposable
fun bodyStyle(): TextStyle =
    LocalTextStyle.current.merge(
        fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
        fontWeight =
            if (LocalReadingTextBold.current.value) FontWeight.SemiBold else FontWeight.Normal,
        fontSize = LocalReadingTextFontSize.current.sp,
        letterSpacing = LocalReadingTextLetterSpacing.current.sp,
        color = bodyForeground(),
        textAlign = LocalReadingTextAlign.current.toTextAlign(),
    )

@Stable
@Composable
@ReadOnlyComposable
fun h1Style(): TextStyle =
    InkTheme.typography.headlineMedium.merge(
        fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
        fontWeight =
            if (LocalReadingSubheadBold.current.value) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = 0.sp,
        color = onSurfaceColor(),
        textAlign = LocalReadingSubheadAlign.current.toTextAlign(),
    )

@Stable
@Composable
@ReadOnlyComposable
fun h2Style(): TextStyle =
    InkTheme.typography.headlineMedium.merge(
        fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
        fontWeight =
            if (LocalReadingSubheadBold.current.value) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = 0.sp,
        color = onSurfaceColor(),
        textAlign = LocalReadingSubheadAlign.current.toTextAlign(),
    )

@Stable
@Composable
@ReadOnlyComposable
fun h3Style(): TextStyle =
    InkTheme.typography.headlineSmall.merge(
        fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
        fontWeight =
            if (LocalReadingSubheadBold.current.value) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = 0.sp,
        color = onSurfaceColor(),
        textAlign = LocalReadingSubheadAlign.current.toTextAlign(),
    )

@Stable
@Composable
@ReadOnlyComposable
fun h4Style(): TextStyle =
    InkTheme.typography.titleLarge.merge(
        fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
        fontWeight =
            if (LocalReadingSubheadBold.current.value) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = 0.sp,
        color = onSurfaceColor(),
        textAlign = LocalReadingSubheadAlign.current.toTextAlign(),
    )

@Stable
@Composable
@ReadOnlyComposable
fun h5Style(): TextStyle =
    InkTheme.typography.titleLarge.merge(
        fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
        fontWeight =
            if (LocalReadingSubheadBold.current.value) FontWeight.SemiBold else FontWeight.Normal,
        letterSpacing = 0.sp,
        color = onSurfaceColor(),
        textAlign = LocalReadingSubheadAlign.current.toTextAlign(),
    )

@Stable
@Composable
@ReadOnlyComposable
fun h6Style(): TextStyle =
    InkTheme.typography.titleLarge.merge(
        TextStyle(
            fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
            fontWeight =
                if (LocalReadingSubheadBold.current.value) FontWeight.SemiBold
                else FontWeight.Normal,
            letterSpacing = 0.sp,
            color = onSurfaceColor(),
            textAlign = LocalReadingSubheadAlign.current.toTextAlign(),
        )
    )

@Stable
@Composable
@ReadOnlyComposable
fun captionStyle(): TextStyle =
    LocalTextStyle.current.merge(
        InkTheme.typography.bodySmall.merge(
            TextStyle(
                fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
                color = onSurfaceVariantColor(),
                textAlign = TextAlign.Center,
            )
        )
    )

@Stable
@Composable
@ReadOnlyComposable
fun linkTextStyle(): TextStyle =
    LocalTextStyle.current.merge(
        TextStyle(
            fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
            fontSize = LocalReadingTextFontSize.current.sp,
            color = InkTheme.colors.primary,
            textDecoration = TextDecoration.Underline,
        )
    )

@Stable
@Composable
@ReadOnlyComposable
fun textLinkStyles(): TextLinkStyles {
    val color = InkTheme.colors.primary
    val baseStyle =
        LocalTextStyle.current
            .merge(
                fontFamily = LocalReadingFonts.current.asFontFamily(LocalContext.current),
                color = color,
                fontSize = LocalReadingTextFontSize.current.sp,
                textDecoration = TextDecoration.Underline,
            )
            .toSpanStyle()
    return TextLinkStyles(
        style = baseStyle,
        pressedStyle = baseStyle.copy(color = InkTheme.colors.onPrimary, background = color),
    )
}

@Stable
@Composable
fun codeBlockStyle(): TextStyle =
    InkTheme.typography.titleSmall.merge(
        SpanStyle(color = bodyForeground(), fontFamily = FontFamily.Monospace)
    )

@Stable
@Composable
fun codeBlockBackground(): Color = InkTheme.colors.surfaceVariant

@Stable
@Composable
fun boldStyle(): TextStyle =
    bodyStyle().merge(SpanStyle(fontWeight = FontWeight.SemiBold, color = onSurfaceColor()))

@Stable
@Composable
fun codeInlineStyle(): TextStyle =
    InkTheme.typography.titleSmall.merge(
        color = bodyForeground(),
        fontFamily = FontFamily.Monospace,
    )
