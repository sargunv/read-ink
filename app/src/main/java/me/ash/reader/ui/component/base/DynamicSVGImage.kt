package me.ash.reader.ui.component.base

import android.graphics.drawable.PictureDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.IntSize
import coil.compose.rememberAsyncImagePainter
import com.caverock.androidsvg.SVG
import dev.sargunv.ink.legacy.InkTheme
import me.ash.reader.ui.svg.parseDynamicColor

/** An SVG illustration recolored to the gray levels of the current theme. */
@Composable
fun DynamicSVGImage(
    modifier: Modifier = Modifier,
    svgImageString: String,
    contentDescription: String,
) {
    val useDarkTheme = InkTheme.colors.isDark
    var size by remember { mutableStateOf(IntSize.Zero) }
    val pic by
        remember(useDarkTheme, size) {
            mutableStateOf(
                PictureDrawable(
                    SVG.getFromString(svgImageString.parseDynamicColor(useDarkTheme))
                        .renderToPicture(size.width, size.height)
                )
            )
        }

    Row(
        modifier =
            modifier.aspectRatio(1.38f).onGloballyPositioned {
                if (it.size != IntSize.Zero) {
                    size = it.size
                }
            }
    ) {
        Image(contentDescription = contentDescription, painter = rememberAsyncImagePainter(pic))
    }
}
