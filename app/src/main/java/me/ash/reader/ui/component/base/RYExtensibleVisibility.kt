package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** Shows [content] while [visible]. It appears and disappears instantly, as e-ink requires. */
@Composable
fun RYExtensibleVisibility(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    if (visible) {
        Box(modifier = modifier) { content() }
    }
}
