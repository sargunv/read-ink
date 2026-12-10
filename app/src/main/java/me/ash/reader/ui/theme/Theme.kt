package me.ash.reader.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InkType
import dev.sargunv.ink.LocalPopupPolicy
import dev.sargunv.ink.PopupPolicy
import dev.sargunv.ink.darkInk
import dev.sargunv.ink.lightInk
import dev.sargunv.ink.legacy.darkInkColors
import dev.sargunv.ink.legacy.lightInkColors
import me.ash.reader.infrastructure.preference.LocalBasicFonts
import me.ash.reader.infrastructure.preference.LocalEinkFlashPopups
import me.ash.reader.infrastructure.preference.LocalReadingFonts
import me.ash.reader.infrastructure.preference.LocalReadingTextBold
import dev.sargunv.ink.legacy.InkTheme as LegacyInkTheme

/**
 * The app theme: Paper ([InkTheme]), inverted when [useDarkTheme] is set.
 *
 * Paper's interface uses its own families (Literata for what you read, Source Sans 3 for what you
 * operate, see [AppInkType]); the basic fonts preference is still stored but no longer drives them.
 * The reading face only changes article text, through [ReadingTheme].
 *
 * While screens move to Paper, the legacy ink theme ([dev.sargunv.ink.legacy.InkTheme]) is
 * provided around it with the same light or dark colors, so a screen that still uses legacy
 * components renders as before. Paper's theme is the inner one, so its press feedback and popup
 * policy apply everywhere.
 *
 * E-ink panels show only grays, so the wallpaper and custom-seed palettes and the AMOLED option of
 * upstream Read You are not applied. Their preferences are still stored, but nothing reads them.
 * The color-science code in [me.ash.reader.ui.theme.palette] is kept, mostly unused, so upstream
 * changes to it merge cleanly. The system bar icons follow [useDarkTheme] through [InkTheme].
 *
 * The "Flash new popups once" experiment ([LocalEinkFlashPopups]) is passed to ink as its
 * [PopupPolicy].
 */
@Composable
fun AppTheme(
    useDarkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val basicFonts = LocalBasicFonts.current
    val typography =
        remember(basicFonts) { basicFonts.asTypography(context).applyTextDirection() }
    val flashPopups = LocalEinkFlashPopups.current.value
    val popupPolicy = remember(flashPopups) { PopupPolicy(flashOnShow = flashPopups) }

    LegacyInkTheme(
        colors = if (useDarkTheme) darkInkColors() else lightInkColors(),
        typography = typography,
        shapes = Shapes,
    ) {
        InkTheme(
            colors = if (useDarkTheme) darkInk() else lightInk(),
            type = AppInkType,
        ) {
            CompositionLocalProvider(LocalPopupPolicy provides popupPolicy, content = content)
        }
    }
}

/**
 * Article text in the reader's chosen face ([LocalReadingFonts]) and, with "Bolder text"
 * ([LocalReadingTextBold]), one weight step heavier.
 *
 * Wrap only the article (its head and body, or the reading view's specimen) in it: the bars, the
 * footer and the rest of the interface keep Paper's faces and weights. Read the faces inside with
 * `InkTheme.type.body`, `.dek`, `.display` and so on.
 */
@Composable
fun ReadingTheme(content: @Composable () -> Unit) {
    val context = LocalContext.current
    val fonts = LocalReadingFonts.current
    val bolder = LocalReadingTextBold.current.value
    val type = InkTheme.type
    val readingType =
        remember(type, fonts, bolder) {
            type.copy(
                reading = fonts.asFontFamily(context),
                readingDisplay = fonts.asDisplayFontFamily(context),
                boldShift = if (bolder) 1 else 0,
            )
        }
    InkTheme(type = readingType, content = content)
}
