package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.Icon
import dev.sargunv.ink.legacy.IconButton
import dev.sargunv.ink.legacy.IconButtonDefaults
import dev.sargunv.ink.legacy.LocalContentColor

@Composable
fun CanBeDisabledIconButton(
    modifier: Modifier = Modifier,
    disabled: Boolean,
    imageVector: ImageVector? = null,
    icon: @Composable () -> Unit = {},
    size: Dp = 24.dp,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    onClick: () -> Unit = {},
) {
    IconButton(
        modifier = modifier,
        enabled = !disabled,
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
    ) {
        if (imageVector != null) {
            Icon(
                modifier = Modifier.size(size),
                imageVector = imageVector,
                contentDescription = contentDescription,
            )
        } else {
            icon()
        }
    }
}
