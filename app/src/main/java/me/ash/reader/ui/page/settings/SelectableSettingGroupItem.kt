/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.page.settings

import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd

/**
 * A row on the settings home that opens a page: Paper's `SettingsRow` with a chevron, the title in
 * Source Sans 17/600 and a live [desc] under it ("Literata, 18 pt, left aligned"). [icon] is
 * ignored (Paper rows have no leading icons). [selected] keeps the row inverted, for the list pane
 * of a two-pane settings layout. Pass [showHairline] false for the last row of a section.
 */
@Composable
fun SelectableSettingGroupItem(
    modifier: Modifier = Modifier,
    enable: Boolean = true,
    selected: Boolean = false,
    title: String,
    desc: String? = null,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    showHairline: Boolean = true,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    SettingsRow(
        title = title,
        onClick = {
            view.playSoundEffect(SoundEffectConstants.CLICK)
            onClick()
        },
        modifier = modifier,
        description = desc,
        end = SettingsRowEnd.Chevron,
        enabled = enable,
        showHairline = showHairline,
        inverted = selected,
    )
}
