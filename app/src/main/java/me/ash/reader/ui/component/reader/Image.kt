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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import dev.sargunv.ink.ImageDefaults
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
 * dark theme, see [ImageDefaults.colorFilter]), square-cornered and appearing at once. Its slot is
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
    val colorFilter = remember(colors) { ImageDefaults.colorFilter(colors) }
    val clickable =
        if (onClick != null) {
            Modifier.clickable(onClick = onClick)
        } else {
            Modifier
        }
    val maxHeight = LocalImageMaxHeight.current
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
                    .fitPage(aspectRatio, maxHeight)
                    .clip(shape)
                    .then(if (isLoaded) Modifier else Modifier.background(colors.wash))
                    .then(clickable),
        )
        return
    }
    // Read Ink: turning pages, an image taller than a page is scaled to fit one, unless it is a
    // tall infographic, once its size is known.
    val intrinsic = painter.intrinsicSize
    val fitsPage =
        maxHeight != null && intrinsic.isSpecified && intrinsic.width > 0f && intrinsic.height > 0f
    Image(
        painter = painter,
        contentDescription = contentDescription,
        contentScale = when {
            fitsPage -> ContentScale.Fit
            fillMaxWidth -> ContentScale.FillWidth
            else -> ContentScale.Inside
        },
        colorFilter = colorFilter,
        modifier = modifier
            .fillMaxWidth()
            .padding(contentPadding)
            .then(
                if (fitsPage) {
                    Modifier.fitPage(
                        aspectRatio = intrinsic.width / intrinsic.height,
                        maxHeight = maxHeight,
                        naturalWidthPx = if (fillMaxWidth) null else intrinsic.width,
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(clickable),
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
 * Read Ink: while the reader turns pages (Paper 4.18), the tallest an article image is drawn, so
 * that it fits a page with its caption; null while the reader scrolls.
 */
val LocalImageMaxHeight = compositionLocalOf<Dp?> { null }

/**
 * Read Ink: sizes an image of [aspectRatio] (width over height) to the width it is given (or to
 * [naturalWidthPx], if narrower: an image that is not enlarged), or, when that makes it taller than
 * [maxHeight], scales it down to [maxHeight], centred. An image that would then be narrower than
 * 40% of the width (a tall infographic) keeps the width instead, and the reader shows it a page at
 * a time.
 */
private fun Modifier.fitPage(
    aspectRatio: Float,
    maxHeight: Dp?,
    naturalWidthPx: Float? = null,
): Modifier =
    layout { measurable, constraints ->
        val width = constraints.maxWidth
        var imageWidth =
            naturalWidthPx?.let { minOf(width, it.roundToInt().coerceAtLeast(1)) } ?: width
        var height = (imageWidth / aspectRatio).roundToInt()
        val limit = maxHeight?.roundToPx()
        if (
            limit != null && height > limit &&
            limit * aspectRatio >= TallImageWidthFraction * imageWidth
        ) {
            height = limit
            imageWidth = (limit * aspectRatio).roundToInt().coerceAtMost(width)
        }
        val placeable = measurable.measure(Constraints.fixed(imageWidth, height))
        layout(width, height) { placeable.place((width - imageWidth) / 2, 0) }
    }

/** Read Ink: an image scaled to fit a page must keep at least this fraction of its width. */
private const val TallImageWidthFraction = 0.4f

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
