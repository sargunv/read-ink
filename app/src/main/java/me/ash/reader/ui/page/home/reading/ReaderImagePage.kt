package me.ash.reader.ui.page.home.reading

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.snap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.ImageDefaults
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.PageDirection
import dev.sargunv.ink.pageSwipes
import dev.sargunv.ink.pageTurnKeys
import dev.sargunv.ink.FullScreenWindow
import dev.sargunv.ink.Text
import dev.sargunv.ink.icons.InkIcons
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalSharedContent
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.ext.extractDomain
import me.ash.reader.ui.ext.showToast
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.OverzoomEffect
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.ZoomableContentLocation
import me.saket.telephoto.zoomable.ZoomableState
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable
import dev.sargunv.ink.BottomBar as InkBottomBar
import dev.sargunv.ink.TopBar as InkTopBar

/**
 * An image of the article, for the viewer.
 *
 * @param caption the caption of the figure the image is in, if any.
 */
data class ImageData(
    val imageUrl: String = "",
    val altText: String = "",
    val caption: String? = null,
)

/** Paper: the most an image is enlarged. */
private const val MaxZoomFactor = 4f

/**
 * The longest side, in pixels, an image is decoded at: enough for [MaxZoomFactor] on a phone, and
 * small enough (64 MB at most) that a huge photo neither runs out of memory nor exceeds what a
 * canvas can draw.
 */
private const val MaxDecodeSidePx = 4096

/**
 * The image viewer, as Paper draws it (4.14, `17-image-viewer`): a window of its own over the whole
 * screen, for the image is content, not a prompt. A top bar with close at the start and fit or
 * actual size, save and share at the end; the image fit to the width with its caption in italic
 * under it; and, for an article with several images, a bottom bar of previous, "2 of 3" and next.
 *
 * Double-tap and pinch zoom the image within its own rectangle, so the panel redraws only that,
 * and zooming snaps rather than animates. A single tap on the image closes the viewer, as
 * upstream's does. Read Ink: as the reader's pages turn (Paper 4.18), a swipe on an image that is
 * not zoomed in, or a volume or page key, goes to the next or previous image.
 *
 * @param imageData the image that was tapped.
 * @param images the article's images, in order, which the arrows page through; [imageData] is one
 *   of them.
 */
@Composable
fun ReaderImageViewer(
    imageData: ImageData,
    onDownloadImage: (String) -> Unit,
    onDismissRequest: () -> Unit = {},
    images: List<ImageData> = listOf(imageData),
) {
    FullScreenWindow(onDismissRequest = onDismissRequest) {
        val context = LocalContext.current
        val resources = LocalResources.current
        val sharedContent = LocalSharedContent.current
        val gallery = remember(images, imageData) { images.ifEmpty { listOf(imageData) } }
        var index by
            rememberSaveable(gallery) {
                mutableIntStateOf(gallery.indexOf(imageData).coerceAtLeast(0))
            }
        val image = gallery[index.coerceIn(0, gallery.lastIndex)]
        var actualSize by remember(index) { mutableStateOf(false) }
        // Whether the image is zoomed in, when a swipe pans it rather than turning to another.
        var zoomed by remember(index) { mutableStateOf(false) }
        val turn: (PageDirection) -> Unit = { direction ->
            index = when (direction) {
                PageDirection.Forward -> index + 1
                PageDirection.Backward -> index - 1
            }.coerceIn(0, gallery.lastIndex)
        }

        val launcher =
            rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission(),
                onResult = { result ->
                    if (result) {
                        onDownloadImage(image.imageUrl)
                    } else {
                        context.showToast(resources.getString(R.string.permission_denied))
                    }
                },
            )

        Column(modifier = Modifier.fillMaxSize().pageTurnKeys(onTurn = turn)) {
            InkTopBar(
                title = {},
                navigationIcon = {
                    FeedbackIconButton(
                        imageVector = InkIcons.Close,
                        contentDescription = stringResource(R.string.close),
                        onClick = onDismissRequest,
                    )
                },
                actions = {
                    FeedbackIconButton(
                        imageVector = InkIcons.Fit,
                        contentDescription =
                            stringResource(
                                if (actualSize) R.string.read_ink_image_fit
                                else R.string.read_ink_image_actual_size
                            ),
                        onClick = { actualSize = !actualSize },
                    )
                    FeedbackIconButton(
                        imageVector = InkIcons.Download,
                        contentDescription = stringResource(R.string.save),
                    ) {
                        val isStoragePermissionGranted =
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.WRITE_EXTERNAL_STORAGE,
                            ) == PackageManager.PERMISSION_GRANTED

                        if (Build.VERSION.SDK_INT > 28 || isStoragePermissionGranted) {
                            onDownloadImage(image.imageUrl)
                        } else {
                            launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        }
                    }
                    FeedbackIconButton(
                        imageVector = InkIcons.Share,
                        contentDescription = stringResource(R.string.share),
                    ) {
                        sharedContent.share(
                            context,
                            image.altText.takeIf { it.isNotBlank() },
                            image.imageUrl,
                        )
                    }
                },
            )

            Column(
                modifier =
                    Modifier.weight(1f)
                        .fillMaxWidth()
                        .pageSwipes(enabled = gallery.size > 1 && !actualSize && !zoomed, onTurn = turn),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
            ) {
                key(index) {
                    ViewerImage(
                        image = image,
                        actualSize = actualSize,
                        onTap = onDismissRequest,
                        onZoomedChange = { zoomed = it },
                    )
                }
            }

            if (gallery.size > 1) {
                InkBottomBar(
                    start = {
                        IconButton(
                            onClick = { index-- },
                            icon = InkIcons.ArrowLeft,
                            contentDescription = stringResource(R.string.read_ink_image_previous),
                            enabled = index > 0,
                        )
                    },
                    status = {
                        Text(stringResource(R.string.read_ink_image_position, index + 1, gallery.size))
                    },
                    end = {
                        IconButton(
                            onClick = { index++ },
                            icon = InkIcons.ArrowRight,
                            contentDescription = stringResource(R.string.read_ink_image_next),
                            enabled = index < gallery.lastIndex,
                        )
                    },
                )
            }
        }
    }
}

/**
 * One image of the viewer, fit to the width (or to the height, for a tall one) with its caption
 * under it. Double-tap and pinch zoom stay inside the image's rectangle; at [actualSize] the image
 * takes the whole space between the bars and its caption, shown at one image pixel per screen
 * pixel, to be panned there.
 */
@Composable
private fun ColumnScope.ViewerImage(
    image: ImageData,
    actualSize: Boolean,
    onTap: () -> Unit,
    onZoomedChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    val colors = InkTheme.colors
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current.density
    // Decoded no larger than the screen at the most zoom ("actual size" never needs more), and
    // never enlarged.
    val decodeSize =
        remember(configuration, density) {
            fun side(dp: Int) =
                (dp * density * MaxZoomFactor).toInt().coerceIn(1, MaxDecodeSidePx)
            coil.size.Size(side(configuration.screenWidthDp), side(configuration.screenHeightDp))
        }
    val zoomableState =
        rememberZoomableState(
            zoomSpec = ZoomSpec(maxZoomFactor = MaxZoomFactor, overzoomEffect = OverzoomEffect.Disabled)
        )
    val painter =
        rememberAsyncImagePainter(
            ImageRequest.Builder(context)
                .addHeader("Referer", image.imageUrl.extractDomain() ?: "")
                .data(data = image.imageUrl)
                // E-ink: the image appears at once; and at its own size (up to what the most zoom
                // shows), for "actual size".
                .crossfade(false)
                .size(decodeSize)
                .precision(coil.size.Precision.INEXACT)
                .build()
        )
    val colorFilter = remember(colors) { ImageDefaults.colorFilter(colors) }
    val intrinsic = painter.intrinsicSize
    val aspectRatio =
        if (intrinsic.isSpecified && intrinsic.width > 0f && intrinsic.height > 0f) {
            intrinsic.width / intrinsic.height
        } else {
            4f / 3f
        }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    val currentOnZoomedChange by rememberUpdatedState(onZoomedChange)
    LaunchedEffect(zoomableState) {
        snapshotFlow { (zoomableState.zoomFraction ?: 0f) > 0.01f }
            .collect { currentOnZoomedChange(it) }
    }

    // At fit, the image is scaled to fit its box, enlarging a small one. At actual size it is
    // drawn inside its box, so a small image shows unscaled, and a large one, scaled down to fit,
    // is zoomed back to one image pixel per screen pixel. The zoomable is told the same placement
    // the image is drawn with, so it pans over the image's real bounds.
    LaunchedEffect(actualSize, intrinsic, boxSize) {
        if (!intrinsic.isSpecified) return@LaunchedEffect
        zoomableState.setContentLocation(
            if (actualSize) ZoomableContentLocation.scaledInsideAndCenterAligned(intrinsic)
            else ZoomableContentLocation.scaledToFitAndCenterAligned(intrinsic)
        )
        if (actualSize && boxSize.width > 0 && boxSize.height > 0) {
            // The inverse of the scale that fits it, for an image larger than its box.
            val fitScale =
                minOf(boxSize.width / intrinsic.width, boxSize.height / intrinsic.height)
            val factor = (1f / fitScale).coerceIn(1f, MaxZoomFactor)
            zoomableState.zoomTo(
                zoomFactor = factor,
                centroid = Offset(boxSize.width / 2f, boxSize.height / 2f),
                animationSpec = snap(),
            )
        } else if (!actualSize) {
            zoomableState.resetZoom(animationSpec = snap())
        }
    }

    Box(
        modifier =
            (if (actualSize) Modifier.weight(1f).fillMaxWidth()
            else Modifier.weight(1f, fill = false).fillMaxWidth().aspectRatio(aspectRatio))
                .onSizeChanged { boxSize = it }
                .then(
                    if (painter.state is AsyncImagePainter.State.Success) Modifier
                    else Modifier.background(colors.wash)
                ),
    ) {
        Image(
            painter = painter,
            contentDescription = image.altText,
            modifier =
                Modifier.fillMaxSize()
                    .zoomable(
                        state = zoomableState,
                        clipToBounds = true,
                        onClick = { onTap() },
                        onDoubleClick = SnapDoubleClickToZoom,
                    ),
            alignment = Alignment.Center,
            contentScale = if (actualSize) ContentScale.Inside else ContentScale.Fit,
            colorFilter = colorFilter,
        )
    }
    val caption = image.caption ?: image.altText.takeIf { it.isNotBlank() }
    if (caption != null) {
        Text(
            text = caption,
            // Space below too: at actual size, or for a tall image, the image's box fills the
            // space down to the caption, which would otherwise sit on the screen's bottom edge.
            modifier =
                Modifier.fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, top = 14.dp, bottom = 24.dp),
            style = InkTheme.type.caption.merge(CaptionStyle),
            color = colors.ink,
        )
    }
}

/** Paper's viewer caption: Sans italic 15/21. */
private val CaptionStyle = TextStyle(fontSize = 15.sp, lineHeight = 21.sp)

/** Double-tap zooms in to twice the size, or back out, at once rather than animating. */
private object SnapDoubleClickToZoom : DoubleClickToZoomListener {
    override suspend fun onDoubleClick(state: ZoomableState, centroid: Offset) {
        val fraction = state.zoomFraction ?: return
        if (fraction > 0.01f) {
            state.resetZoom(animationSpec = snap())
        } else {
            state.zoomTo(zoomFactor = 2f, centroid = centroid, animationSpec = snap())
        }
    }
}
