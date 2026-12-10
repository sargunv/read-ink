package me.ash.reader.ui.component.base

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import dev.sargunv.ink.legacy.Badge
import dev.sargunv.ink.legacy.BadgedBox
import dev.sargunv.ink.legacy.Icon
import dev.sargunv.ink.legacy.IconButton
import dev.sargunv.ink.legacy.IconButtonDefaults
import dev.sargunv.ink.legacy.IconToggleButton
import dev.sargunv.ink.legacy.LocalContentColor

@Composable
fun FeedbackIconButton(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    contentDescription: String?,
    tint: Color = LocalContentColor.current,
    enabled: Boolean = true,
    showBadge: Boolean = false,
    checked: Boolean? = null,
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
        val onFeedbackClick = {
            if (isHaptic == true) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (isSound == true) view.playSoundEffect(SoundEffectConstants.CLICK)
            onClick()
        }
        val icon = @Composable {
            Icon(
                modifier = modifier,
                imageVector = imageVector,
                contentDescription = contentDescription,
            )
        }
        if (checked != null) {
            // A toggle shows its state as an inverted disc instead of a tint, which e-ink can't show.
            IconToggleButton(
                checked = checked,
                onCheckedChange = { onFeedbackClick() },
                enabled = enabled,
                colors = IconButtonDefaults.iconToggleButtonColors(contentColor = tint),
                content = icon,
            )
        } else {
            IconButton(
                enabled = enabled,
                colors = IconButtonDefaults.iconButtonColors(contentColor = tint),
                onClick = onFeedbackClick,
                content = icon,
            )
        }
    }
}
