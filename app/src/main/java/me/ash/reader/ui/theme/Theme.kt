package me.ash.reader.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dev.sargunv.ink.FullRefreshEffect
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.darkInkColors
import dev.sargunv.ink.lightInkColors
import me.ash.reader.infrastructure.preference.LocalBasicFonts

/**
 * The app theme: ink's monochrome e-ink theme, inverted when [useDarkTheme] is set.
 *
 * E-ink panels show only grays, so the wallpaper and custom-seed palettes and the AMOLED option of
 * upstream Read You are not applied. Their preferences are still stored, but nothing reads them.
 * The color-science code in [me.ash.reader.ui.theme.palette] is kept, mostly unused, so upstream
 * changes to it merge cleanly. The system bar icons follow [useDarkTheme] through [InkTheme].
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

    InkTheme(
        colors = if (useDarkTheme) darkInkColors() else lightInkColors(),
        typography = typography,
        shapes = Shapes,
    ) {
        // Inverting the whole screen ghosts badly without a full refresh.
        FullRefreshEffect(useDarkTheme)
        content()
    }
}
