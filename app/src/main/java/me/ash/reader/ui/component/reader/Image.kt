package me.ash.reader.ui.component.reader

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Size
import coil.size.pxOrElse
import dev.sargunv.ink.InkColors
import dev.sargunv.ink.InkTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import me.ash.reader.ui.ext.extractDomain
import org.jsoup.helper.StringUtil
import org.jsoup.nodes.Element

@Composable
internal fun ArticleImage(
    modifier: Modifier = Modifier,
    data: Any?,
    contentDescription: String? = null,
    fillMaxWidth: Boolean,
    contentPadding: PaddingValues,
    shape: Shape,
    aspectRatio: Float? = null,
    onClick: (() -> Unit)? = null,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val maxImageSize = maxImageSize()
        ArticleImage(
            modifier = modifier,
            data = data,
            contentDescription = contentDescription,
            fillMaxWidth = fillMaxWidth,
            contentPadding = contentPadding,
            size = maxImageSize,
            shape = shape,
            aspectRatio = aspectRatio,
            onClick = onClick,
        )
    }
}

@Composable
internal fun ArticleImage(
    modifier: Modifier = Modifier,
    imageCandidates: ImageCandidates,
    contentDescription: String? = null,
    fillMaxWidth: Boolean,
    contentPadding: PaddingValues,
    shape: Shape,
    onImageClick: ((String, String) -> Unit)? = null,
) {
    BoxWithConstraints(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val maxImageSize = maxImageSize()
        val imgUrl =
            imageCandidates.getBestImageForMaxSize(
                pixelDensity = LocalDensity.current.density,
                maxSize = maxImageSize,
            )
        val onClick =
            if (onImageClick == null) null
            else {
                { onImageClick(imgUrl, contentDescription ?: "") }
            }
        ArticleImage(
            modifier = modifier,
            data = imgUrl,
            contentDescription = contentDescription,
            fillMaxWidth = fillMaxWidth,
            contentPadding = contentPadding,
            size = maxImageSize,
            shape = shape,
            aspectRatio = imageCandidates.aspectRatio,
            onClick = onClick,
        )
    }
}

/**
 * Read Ink: an article image as Paper draws it, in grayscale with its contrast raised (dimmed on a
 * dark theme, see [articleImageColorFilter]), square-cornered and appearing at once. Its slot is
 * filled with `wash` until it loads. When the article gives the image's size ([aspectRatio]) and
 * the image fills the width, the slot already has the image's shape, so loading it does not move
 * the text below.
 */
@Composable
private fun ArticleImage(
    modifier: Modifier = Modifier,
    data: Any?,
    contentDescription: String? = null,
    fillMaxWidth: Boolean,
    contentPadding: PaddingValues,
    shape: Shape,
    size: Size,
    aspectRatio: Float? = null,
    onClick: (() -> Unit)? = null,
) {
    val colors = InkTheme.colors
    val painter =
        rememberAsyncImagePainter(
            model =
                ImageRequest.Builder(LocalContext.current)
                    .apply {
                        val domain = data.toString().extractDomain()
                        if (data.toString().extractDomain() != null) {
                            addHeader("Referer", domain!!)
                        }
                        data(data = data)
                        // E-ink: images appear at once instead of fading in.
                        crossfade(false)
                        precision(Precision.INEXACT)
                        size(size)
                    }
                    .build()
        )
    val colorFilter = remember(colors) { articleImageColorFilter(colors) }
    val clickable =
        if (onClick != null) {
            Modifier.clickable(onClick = onClick)
        } else {
            Modifier
        }
    if (fillMaxWidth && aspectRatio != null) {
        val isLoaded = painter.state is AsyncImagePainter.State.Success
        Image(
            painter = painter,
            contentDescription = contentDescription,
            contentScale = ContentScale.FillWidth,
            colorFilter = colorFilter,
            modifier =
                modifier
                    .fillMaxWidth()
                    .padding(contentPadding)
                    .aspectRatio(aspectRatio)
                    .clip(shape)
                    .then(if (isLoaded) Modifier else Modifier.background(colors.wash))
                    .then(clickable),
        )
        return
    }
    Image(
        painter = painter,
        contentDescription = contentDescription,
        contentScale = if (fillMaxWidth) ContentScale.FillWidth else ContentScale.Inside,
        colorFilter = colorFilter,
        modifier = modifier.fillMaxWidth().padding(contentPadding).clip(shape).then(clickable),
    )
    when (painter.state) {
        is AsyncImagePainter.State.Error,
        is AsyncImagePainter.State.Loading -> {
            Spacer(
                modifier =
                    modifier
                        .fillMaxWidth()
                        .padding(contentPadding)
                        .aspectRatio(16 / 9f)
                        .background(colors.wash, shape)
            )
        }

        else -> {}
    }
}

/**
 * Read Ink: how Paper draws an article's images: grayscale, contrast raised by 6% about mid-gray
 * so photos hold up on the panel's 16 levels, and dimmed to 82% on a dark theme so they do not
 * glare.
 */
internal fun articleImageColorFilter(colors: InkColors): ColorFilter {
    val contrast = 1.06f
    val brightness = if (colors.isLight) 1f else 0.82f
    val scale = contrast * brightness
    val offset = 128f * (1f - contrast) * brightness
    val matrix = ColorMatrix().apply { setToSaturation(0f) }
    matrix *=
        ColorMatrix(
            floatArrayOf(
                scale, 0f, 0f, 0f, offset,
                0f, scale, 0f, 0f, offset,
                0f, 0f, scale, 0f, offset,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    return ColorFilter.colorMatrix(matrix)
}

@Composable
private fun BoxWithConstraintsScope.maxImageSize() =
    with(LocalDensity.current) {
        val maxWidthPx = maxWidth.toPx().roundToInt()

        Size(
            width = maxWidth.toPx().roundToInt().coerceAtLeast(1),
            height = maxHeight.toPx().roundToInt().coerceAtLeast(1).coerceAtMost(10 * maxWidthPx),
        )
    }

/** Gets the url to the image in the <img> tag - could be from srcset or from src */
internal fun getImageSource(baseUrl: String, element: Element) =
    ImageCandidates(
        baseUrl = baseUrl,
        srcSet = element.attr("srcset") ?: "",
        absSrc = element.attr("abs:src") ?: "",
        width = element.attr("width").toFloatOrNull(),
        height = element.attr("height").toFloatOrNull(),
    )

/**
 * The sources of an `<img>`, and (Read Ink) its size when the article gives one, so its slot can
 * take the image's shape before it loads.
 */
internal class ImageCandidates(
    val baseUrl: String,
    val srcSet: String,
    val absSrc: String,
    val width: Float? = null,
    val height: Float? = null,
) {

    val hasImage: Boolean = srcSet.isNotBlank() || absSrc.isNotBlank()

    /** The image's width over its height, when the article gives a usable size. */
    val aspectRatio: Float? =
        if (width != null && height != null && width > 1f && height > 1f) width / height else null

    /** Whether [url], an image the reader showed, is one of these sources. */
    fun matches(url: String): Boolean =
        url == absSrc ||
            srcSet.splitToSequence(",").any { candidate ->
                val src = candidate.trim().split(SpaceRegex).firstOrNull().orEmpty()
                src.isNotEmpty() && StringUtil.resolve(baseUrl, src) == url
            }

    /** Might throw if hasImage returns false */
    fun getBestImageForMaxSize(maxSize: Size, pixelDensity: Float): String {
        val setCandidate =
            srcSet
                .splitToSequence(", ")
                .map { it.trim() }
                .map { it.split(SpaceRegex).take(2).map { x -> x.trim() } }
                .fold(100f to "") { acc, candidate ->
                    val candidateSize =
                        if (candidate.size == 1) {
                            // Assume it corresponds to 1x pixel density
                            1.0f / pixelDensity
                        } else {
                            val descriptor = candidate.last()
                            when {
                                descriptor.endsWith("w", ignoreCase = true) -> {
                                    (descriptor.substringBefore("w").toFloatOrNull() ?: return@fold acc) /
                                        maxSize.width.pxOrElse { 1 }
                                }

                                descriptor.endsWith("x", ignoreCase = true) -> {
                                    (descriptor.substringBefore("x").toFloatOrNull() ?: return@fold acc) / pixelDensity
                                }

                                else -> {
                                    return@fold acc
                                }
                            }
                        }

                    if (abs(candidateSize - 1.0f) < abs(acc.first - 1.0f)) {
                        candidateSize to candidate.first()
                    } else {
                        acc
                    }
                }
                .second

        return StringUtil.resolve(baseUrl, setCandidate.takeIf { it.isNotBlank() } ?: absSrc)
    }
}

/**
 * Read Ink: an image of an article, for the image viewer's "2 of 3": its sources, alternative
 * text and caption.
 */
internal class ArticleImageData(
    val candidates: ImageCandidates,
    val altText: String,
    val caption: String?,
)

/**
 * Read Ink: the images of an article's [html], in order, with the caption of the `<figure>` each
 * sits in, for the image viewer to page through.
 */
internal fun articleImages(html: String, baseUrl: String): List<ArticleImageData> =
    runCatching {
            org.jsoup.Jsoup.parse(html, baseUrl).select("img").mapNotNull { element ->
                val candidates = getImageSource(baseUrl, element)
                if (!candidates.hasImage) return@mapNotNull null
                val caption =
                    element
                        .parents()
                        .firstOrNull { it.tagName() == "figure" }
                        ?.selectFirst("figcaption")
                        ?.text()
                        ?.takeIf { it.isNotBlank() }
                ArticleImageData(candidates, element.attr("alt"), caption)
            }
        }
        .getOrDefault(emptyList())

private val SpaceRegex = Regex("\\s+")
