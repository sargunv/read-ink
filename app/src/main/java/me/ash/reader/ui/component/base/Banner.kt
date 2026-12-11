/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.component.base

import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import me.ash.reader.ui.page.settings.SettingItem

/**
 * Upstream's prominent card. Paper boxes no content, so a banner is an ordinary row: a title, an
 * optional description and [action], and the whole row as the target (for example the settings
 * page's "Update available" row, or the feeds home's "All unread" row before it moves to
 * `ContentsRow`). [icon], [backgroundColor] and [contentColor] are ignored.
 */
@Composable
fun Banner(
    modifier: Modifier = Modifier,
    title: String,
    desc: String? = null,
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    action: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    BannerRow(modifier, title, desc, action, onClick)
}

/** See the other overload: a row; [contentColor], [backgroundColor] and [icon] are ignored. */
@Composable
fun Banner(
    modifier: Modifier = Modifier,
    title: String,
    desc: String? = null,
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") contentColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") icon: (@Composable () -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    onClick: () -> Unit = {},
) {
    BannerRow(modifier, title, desc, action, onClick)
}

@Composable
private fun BannerRow(
    modifier: Modifier,
    title: String,
    desc: String?,
    action: (@Composable () -> Unit)?,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    SettingItem(
        modifier = modifier,
        title = title,
        desc = desc,
        separatedActions = true,
        onClick = {
            view.playSoundEffect(SoundEffectConstants.CLICK)
            onClick()
        },
        action = action,
    )
}
