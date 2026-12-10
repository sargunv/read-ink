package me.ash.reader.ui.theme.palette

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.ui.graphics.Color
import dev.sargunv.ink.legacy.InkColors
import dev.sargunv.ink.legacy.InkTheme

/** This color in the dark theme, or [lightColor] in the light theme. */
@Composable
@ReadOnlyComposable
infix fun Color.onLight(lightColor: Color): Color =
    if (!InkTheme.colors.isDark) lightColor else this

/** This color in the light theme, or [darkColor] in the dark theme. */
@Composable
@ReadOnlyComposable
infix fun Color.onDark(darkColor: Color): Color =
    if (InkTheme.colors.isDark) darkColor else this

/**
 * When [isAlways] is set and the theme is dark, the color this theme role has in the light theme.
 * Ink's dark theme is its light theme inverted, so that is the role's paired color.
 */
@Stable
@Composable
@ReadOnlyComposable
infix fun Color.alwaysLight(isAlways: Boolean): Color {
    val colors = InkTheme.colors
    return if (isAlways && colors.isDark) colors.pairOf(this) else this
}

/**
 * When [isAlways] is set and the theme is light, the color this theme role has in the dark theme.
 * Ink's dark theme is its light theme inverted, so that is the role's paired color.
 */
@Stable
@Composable
@ReadOnlyComposable
infix fun Color.alwaysDark(isAlways: Boolean): Color {
    val colors = InkTheme.colors
    return if (isAlways && !colors.isDark) colors.pairOf(this) else this
}

private fun InkColors.pairOf(color: Color): Color =
    when (color) {
        primary -> onPrimary
        background -> onBackground
        error -> onError
        surface -> onSurface
        surfaceVariant -> onSurfaceVariant
        inverseSurface -> inverseOnSurface
        onPrimary -> primary
        onBackground -> background
        onError -> error
        onSurface -> surface
        onSurfaceVariant -> surfaceVariant
        inverseOnSurface -> inverseSurface
        else -> Color.Unspecified
    }

fun String.checkColorHex(): String? {
    var s = this.trim()
    if (s.length > 6) {
        s = s.substring(s.length - 6)
    }
    return "[0-9a-fA-F]{6}".toRegex().find(s)?.value
}

@Stable
fun String.safeHexToColor(): Color =
    try {
        Color(java.lang.Long.parseLong(this, 16))
    } catch (e: Exception) {
        Color.Transparent
    }
