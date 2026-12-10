package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text

/**
 * A note on a page, in Paper's help style: Source Sans 15 in `ink2` on the gutter, with no icon and
 * no box.
 */
@Composable
fun Tips(
    modifier: Modifier = Modifier,
    text: String,
) {
    Text(
        text = text,
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        style = InkTheme.type.meta,
        color = InkTheme.colors.ink2,
    )
}
