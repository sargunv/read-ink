package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.Text

@Composable
fun StickyHeader(
    dateString: String,
    isShowFeedIcon: Boolean,
    @Suppress("UNUSED_PARAMETER") articleListTonalElevation: Int,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(InkTheme.colors.background),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            modifier = Modifier
                .padding(
                    start = if (isShowFeedIcon) 54.dp else 24.dp,
                )
                .padding(top = 8.dp, bottom = 4.dp),
            text = dateString,
            color = InkTheme.colors.primary,
            style = InkTheme.typography.labelLarge,
        )
    }
}
