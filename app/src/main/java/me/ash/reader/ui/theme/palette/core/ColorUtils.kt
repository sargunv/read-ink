/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 */

package me.ash.reader.ui.theme.palette.core

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import me.ash.reader.ui.theme.palette.colorspace.rgb.Rgb
import me.ash.reader.ui.theme.palette.colorspace.rgb.RgbColorSpace

fun Rgb.toColor(): Color = if (!r.isNaN() && !g.isNaN() && !b.isNaN())
    Color(
        red = r.toFloat(),
        green = g.toFloat(),
        blue = b.toFloat(),
        colorSpace = when (colorSpace) {
            RgbColorSpace.Srgb -> ColorSpaces.Srgb
            RgbColorSpace.DisplayP3 -> ColorSpaces.DisplayP3
            RgbColorSpace.BT2020 -> ColorSpaces.Bt2020
            else -> ColorSpaces.Srgb
        }
    ) else Color.Black

@Composable
fun Color.toRgb(): Rgb {
    val color = convert(
        when (LocalRgbColorSpace.current) {
            RgbColorSpace.Srgb -> ColorSpaces.Srgb
            RgbColorSpace.DisplayP3 -> ColorSpaces.DisplayP3
            RgbColorSpace.BT2020 -> ColorSpaces.Bt2020
            else -> ColorSpaces.Srgb
        }
    )
    return Rgb(
        r = color.red.toDouble(),
        g = color.green.toDouble(),
        b = color.blue.toDouble(),
        colorSpace = LocalRgbColorSpace.current
    )
}

