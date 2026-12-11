package me.ash.reader.ui.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.ContentsRowDefaults
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text
import me.ash.reader.R
import me.ash.reader.ui.component.base.Base64Image
import me.ash.reader.ui.component.base.RYAsyncImage

/**
 * A feed's favicon as Paper draws it: grayscale, [size] square (22 dp in a contents row), no frame.
 * A feed with no icon shows its initial in Literata 500 instead. Feed icons are off by default on
 * the feeds home ([me.ash.reader.infrastructure.preference.LocalFeedsFeedIcon]) and in the article
 * list ([me.ash.reader.infrastructure.preference.LocalFlowArticleListFeedIcon]); pass this as a
 * `ContentsRow`'s `icon` or an `ArticleRow`'s `sourceIcon` when they are on.
 */
@Composable
fun FeedIcon(
    modifier: Modifier = Modifier,
    feedName: String? = "",
    iconUrl: String?,
    size: Dp = ContentsRowDefaults.IconSize,
    placeholderIcon: ImageVector? = null,
) {
    if (iconUrl.isNullOrEmpty()) {
        if (placeholderIcon == null) {
            FontIcon(modifier, size, feedName ?: "")
        } else {
            Icon(
                modifier = modifier,
                imageVector = placeholderIcon,
                contentDescription = feedName,
                size = size,
            )
        }
    }
    // e.g. image/gif;base64,R0lGODlh...
    else if ("^image/.*;base64,.*".toRegex().matches(iconUrl)) {
        Base64Image(
            modifier = modifier.size(size),
            base64Uri = iconUrl,
            onEmpty = { FontIcon(modifier, size, feedName ?: "") },
        )
    } else {
        RYAsyncImage(
            modifier = modifier.size(size),
            contentDescription = feedName ?: "",
            data = iconUrl,
            placeholder = null,
            colorFilter = Grayscale,
        )
    }
}

private val Grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

@Composable
private fun FontIcon(modifier: Modifier, size: Dp, feedName: String) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Text(
            text = feedName.ifEmpty { " " }.first().uppercase(),
            // A smaller icon (an article row's source line) takes the source line's size.
            style = if (size < ContentsRowDefaults.IconSize) InkTheme.type.source else InkTheme.type.entry,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Preview
@Composable
fun FeedIconPrev() {
    FeedIcon(feedName = stringResource(R.string.preview_feed_name), iconUrl = null)
}
