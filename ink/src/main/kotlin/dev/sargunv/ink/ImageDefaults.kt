package dev.sargunv.ink

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/**
 * How Paper draws photos: in grayscale, with a little more contrast so they hold up on the panel's
 * 16 gray levels, and dimmed on a dark theme so a photo does not glare out of a black page.
 *
 * Pass the filter as an `Image`'s or `AsyncImage`'s `colorFilter`. Drawing the image in grayscale
 * up front, rather than leaving it to the panel's dithering, keeps the levels the photo actually
 * uses, and the image is the same on a color panel.
 */
public object ImageDefaults {
  /** Contrast for an article's images and an image viewer: ×1.06 about mid-gray. */
  public const val ArticleContrast: Float = 1.06f

  /** Contrast for a small thumbnail, which needs a little more to read: ×1.08 about mid-gray. */
  public const val ThumbnailContrast: Float = 1.08f

  /** Brightness of photos on a dark theme: ×0.82. On a light theme they are not dimmed. */
  public const val DarkBrightness: Float = 0.82f

  /**
   * The color filter for a photo on a page in [colors]: grayscale, then [contrast] about mid-gray,
   * then dimmed to [DarkBrightness] when the theme is dark.
   *
   * @param colors the theme's colors; [InkColors.isLight] decides the dimming.
   * @param contrast the contrast multiplier, [ArticleContrast] by default.
   */
  public fun colorFilter(colors: InkColors, contrast: Float = ArticleContrast): ColorFilter =
    ColorFilter.colorMatrix(
      imageMatrix(contrast = contrast, brightness = if (colors.isLight) 1f else DarkBrightness),
    )
}

/** Grayscale, then [contrast] about mid-gray, then a [brightness] scale. Offsets are in 0..255. */
internal fun imageMatrix(contrast: Float, brightness: Float): ColorMatrix {
  val matrix = ColorMatrix().apply { setToSaturation(0f) }
  val scale = contrast * brightness
  val offset = 128f * (1f - contrast) * brightness
  matrix *=
    ColorMatrix(
      floatArrayOf(
        scale,
        0f,
        0f,
        0f,
        offset,
        0f,
        scale,
        0f,
        0f,
        offset,
        0f,
        0f,
        scale,
        0f,
        offset,
        0f,
        0f,
        0f,
        1f,
        0f,
      ),
    )
  return matrix
}
