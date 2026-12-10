package me.ash.reader.ui.page.home.reading

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.view.HapticFeedbackConstantsCompat
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import dev.sargunv.ink.BasicAlertDialog
import dev.sargunv.ink.DropdownMenu
import dev.sargunv.ink.DropdownMenuItem
import dev.sargunv.ink.Icon
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.IconButtonDefaults
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.Text
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import me.ash.reader.R
import me.ash.reader.ui.ext.extractDomain
import me.ash.reader.ui.ext.showToast
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.ZoomableContentLocation
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable

data class ImageData(val imageUrl: String = "", val altText: String = "")

@Composable
fun ReaderImageViewer(
    imageData: ImageData,
    onDownloadImage: (String) -> Unit,
    onDismissRequest: () -> Unit = {},
) {
    // Closing the viewer uncovers the whole article, so flash the screen behind it.
    val parentInkDisplay = LocalInkDisplay.current
    DisposableEffect(parentInkDisplay) { onDispose { parentInkDisplay.requestFullRefresh() } }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(modifier = Modifier.fillMaxSize().background(InkTheme.colors.background)) {
            val view = LocalView.current
            val context = LocalContext.current
            val inkDisplay = LocalInkDisplay.current

            val zoomableState = rememberZoomableState(zoomSpec = ZoomSpec(maxZoomFactor = 4f))

            val painter =
                rememberAsyncImagePainter(
                    ImageRequest.Builder(LocalContext.current)
                        .addHeader("Referer", imageData.imageUrl.extractDomain() ?: "")
                        .data(data = imageData.imageUrl)
                        .build()
                )

            var expanded by remember { mutableStateOf(false) }

            LaunchedEffect(painter.intrinsicSize) {
                zoomableState.setContentLocation(
                    ZoomableContentLocation.scaledInsideAndCenterAligned(painter.intrinsicSize)
                )
            }

            val isImageLoaded = painter.state is AsyncImagePainter.State.Success

            // A large image is a big content change on e-ink: flash once it has been drawn.
            LaunchedEffect(isImageLoaded) {
                if (isImageLoaded) {
                    withFrameNanos {}
                    withFrameNanos {}
                    inkDisplay.requestFullRefresh()
                }
            }

            // Pinch, pan and double-tap zoom are not Compose scrolls, so report them to ink to get
            // fast mode while the image moves and a flash once it rests.
            LaunchedEffect(isImageLoaded) {
                if (!isImageLoaded) return@LaunchedEffect
                var previous: Rect? = null
                snapshotFlow { zoomableState.transformedContentBounds }
                    .collectLatest { bounds ->
                        previous?.let {
                            val delta =
                                abs(bounds.left - it.left) +
                                    abs(bounds.top - it.top) +
                                    abs(bounds.width - it.width)
                            if (delta > 0f) inkDisplay.reportMotion(delta)
                        }
                        previous = bounds
                        delay(300L)
                        inkDisplay.reportMotionEnded()
                    }
            }

            Image(
                painter = painter,
                contentDescription = imageData.altText,
                modifier =
                    Modifier.zoomable(
                            state = zoomableState,
                            clipToBounds = true,
                            onClick = { onDismissRequest() },
                            onLongClick = { expanded = true },
                        )
                        .fillMaxSize(),
                alignment = Alignment.Center,
                contentScale = ContentScale.Inside,
            )

            val launcher =
                rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { result ->
                        if (result) {
                            onDownloadImage(imageData.imageUrl)
                        } else {
                            context.showToast(context.getString(R.string.permission_denied))
                        }
                    },
                )

            Row(
                modifier = Modifier.fillMaxWidth().safeDrawingPadding().align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OverlayIconButton(
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstantsCompat.KEYBOARD_TAP)
                        onDismissRequest()
                    },
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(id = R.string.close),
                    modifier = Modifier.padding(4.dp),
                )

                Spacer(Modifier.weight(1f))

                Box(modifier = Modifier.wrapContentSize(Alignment.TopEnd)) {
                    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        DropdownMenuItem(
                            text = { Text(text = stringResource(id = R.string.save)) },
                            onClick = {
                                val isStoragePermissionGranted =
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                                    ) == PackageManager.PERMISSION_GRANTED

                                if (Build.VERSION.SDK_INT > 28 || isStoragePermissionGranted) {
                                    onDownloadImage(imageData.imageUrl)
                                } else {
                                    launcher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                                }
                                expanded = false
                            },
                        )
                    }
                    OverlayIconButton(
                        onClick = { expanded = true },
                        imageVector = Icons.Outlined.MoreHoriz,
                        contentDescription = stringResource(id = R.string.more),
                        modifier = Modifier.padding(4.dp),
                    )
                }
            }
        }
    }
}

/** An icon button that stays legible over any image: an outlined disc in the surface color. */
@Composable
private fun OverlayIconButton(
    onClick: () -> Unit,
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = InkTheme.colors.surface,
                contentColor = InkTheme.colors.onSurface,
            ),
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().border(1.dp, InkTheme.colors.outline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(imageVector = imageVector, contentDescription = contentDescription)
        }
    }
}
