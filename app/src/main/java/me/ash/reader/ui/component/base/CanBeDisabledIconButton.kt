package me.ash.reader.ui.component.base

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Icon
import dev.sargunv.ink.IconButton

/**
 * A Paper icon button that can be disabled (drawn in `ink2`). Pass an `InkIcons` glyph as
 * [imageVector], or draw your own [icon]. Paper glyphs are drawn at the screen's icon grid, so
 * [size] and [tint] are ignored. In the reader's toolbar, prefer ink's `ToolbarItem`, which puts a
 * word under the glyph.
 */
@Composable
fun CanBeDisabledIconButton(
    modifier: Modifier = Modifier,
    disabled: Boolean,
    imageVector: ImageVector? = null,
    icon: @Composable () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") size: Dp = 24.dp,
    contentDescription: String?,
    @Suppress("UNUSED_PARAMETER") tint: Color = Color.Unspecified,
    onClick: () -> Unit = {},
) {
    IconButton(modifier = modifier, enabled = !disabled, onClick = onClick) {
        if (imageVector != null) {
            Icon(imageVector = imageVector, contentDescription = contentDescription)
        } else {
            icon()
        }
    }
}
