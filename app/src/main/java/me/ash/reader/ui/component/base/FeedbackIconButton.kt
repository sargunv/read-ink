package me.ash.reader.ui.component.base

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import dev.sargunv.ink.Badge
import dev.sargunv.ink.BadgedBox
import dev.sargunv.ink.Icon
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.IconButtonDefaults
import dev.sargunv.ink.LocalContentColor

@Composable
fun FeedbackIconButton(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
    showBadge: Boolean = false,
    isHaptic: Boolean? = true,
    isSound: Boolean? = true,
    onClick: () -> Unit = {},
) {
    val view = LocalView.current

    BadgedBox(
        badge = {
            if (showBadge) {
                Badge()
            }
        }
    ) {
        IconButton(
            enabled = enabled,
            colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
            onClick = {
                if (isHaptic == true) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                if (isSound == true) view.playSoundEffect(SoundEffectConstants.CLICK)
                onClick()
            },
        ) {
            Icon(
                modifier = modifier,
                imageVector = imageVector,
                contentDescription = contentDescription,
            )
        }
    }
}
