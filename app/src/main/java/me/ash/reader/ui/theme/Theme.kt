package me.ash.reader.ui.theme

import android.os.Build
import android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.darkInkColors
import dev.sargunv.ink.lightInkColors
import me.ash.reader.infrastructure.preference.LocalBasicFonts

/**
 * The app theme: ink's monochrome e-ink theme, inverted when [useDarkTheme] is set.
 *
 * E-ink panels show only grays, so the wallpaper and custom-seed palettes and the AMOLED option of
 * upstream Read You are not applied. Their preferences are still stored, but nothing reads them.
 */
@Composable
fun AppTheme(
    useDarkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    val view = LocalView.current

    LaunchedEffect(useDarkTheme) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            if (useDarkTheme) {
                view.windowInsetsController?.setSystemBarsAppearance(
                    0,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            } else {
                view.windowInsetsController?.setSystemBarsAppearance(
                    APPEARANCE_LIGHT_STATUS_BARS,
                    APPEARANCE_LIGHT_STATUS_BARS,
                )
            }
        }
    }

    val context = LocalContext.current
    val basicFonts = LocalBasicFonts.current
    val typography =
        remember(basicFonts) { basicFonts.asTypography(context).applyTextDirection() }

    InkTheme(
        colors = if (useDarkTheme) darkInkColors() else lightInkColors(),
        typography = typography,
        shapes = Shapes,
        content = content,
    )
}
