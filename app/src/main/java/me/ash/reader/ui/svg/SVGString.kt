package me.ash.reader.ui.svg

import kotlin.math.roundToInt

object SVGString

/**
 * Recolors the fills of an illustration to gray levels an e-ink panel shows without dithering.
 *
 * Fills written as tonal palette references (such as `p40` or `nv90`, a palette and a tone from 0
 * to 100) become a gray of that tone; literal `#RRGGBB` fills become a gray of their luminance. In
 * the dark theme every gray is inverted.
 */
fun String.parseDynamicColor(isDarkTheme: Boolean): String =
    replace("fill=\"(.+?)\"".toRegex()) {
        val value = it.groupValues[1]
        val lightness =
            if (value.startsWith("#")) {
                value.removePrefix("#").toIntOrNull(16)?.let(::luminanceOf)
            } else {
                value.dropWhile { c -> !c.isDigit() }.toIntOrNull()?.let { tone -> tone / 100f }
            } ?: return@replace it.value
        val level = panelGray(if (isDarkTheme) 1f - lightness else lightness)
        "fill=\"${String.format("#%02X%02X%02X", level, level, level)}\""
    }

private fun luminanceOf(rgb: Int): Float {
    val r = (rgb shr 16) and 0xFF
    val g = (rgb shr 8) and 0xFF
    val b = rgb and 0xFF
    return (0.299f * r + 0.587f * g + 0.114f * b) / 255f
}

/** The nearest of the 16 gray levels of a Boox panel, as an 8-bit value. */
private fun panelGray(lightness: Float): Int =
    (lightness.coerceIn(0f, 1f) * 15).roundToInt() * 17
