package me.ash.reader.ui.component.base

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.icons.InkIcons
import me.ash.reader.R

/**
 * A glyph on a 48 dp target with nothing drawn around it (Paper's top bar icon), which inverts while
 * pressed, plus upstream's click sound and haptic tick.
 *
 * Pass a Paper glyph from [InkIcons] as [imageVector]. Paper icons are always drawn in ink, so
 * [tint] is ignored, and a disabled button is drawn in `ink2`. There are no badges, so [showBadge]
 * is ignored. A [checked] state is only announced to accessibility services: Paper shows "on" by a
 * filled glyph (pass `InkIcons.StarOn` instead of `InkIcons.Star`, for example), or with a
 * `ToolbarItem(on = ...)` in a toolbar.
 */
@Composable
fun FeedbackIconButton(
    modifier: Modifier = Modifier,
    imageVector: ImageVector,
    contentDescription: String?,
    @Suppress("UNUSED_PARAMETER") tint: Color = Color.Unspecified,
    enabled: Boolean = true,
    @Suppress("UNUSED_PARAMETER") showBadge: Boolean = false,
    checked: Boolean? = null,
    isHaptic: Boolean? = true,
    isSound: Boolean? = true,
    onClick: () -> Unit = {},
) {
    val view = LocalView.current
    IconButton(
        onClick = {
            if (isHaptic == true) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
            if (isSound == true) view.playSoundEffect(SoundEffectConstants.CLICK)
            onClick()
        },
        icon = imageVector,
        contentDescription = contentDescription,
        modifier =
            if (checked != null) {
                modifier.semantics { toggleableState = ToggleableState(checked) }
            } else {
                modifier
            },
        enabled = enabled,
    )
}

/** The back arrow at the start of a page's top bar ("←"), which mirrors in right-to-left layouts. */
@Composable
fun BackIconButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    FeedbackIconButton(
        modifier = modifier,
        imageVector = InkIcons.Back,
        contentDescription = stringResource(R.string.back),
        onClick = onClick,
    )
}
