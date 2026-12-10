/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.component.base

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.sargunv.ink.Switch
import me.ash.reader.ui.page.settings.LocalInteractionSources

/**
 * A switch. Inside a [me.ash.reader.ui.page.settings.SettingItem] whose actions are not separated,
 * the switch only displays its state: the row handles the click and inverts as a whole while
 * pressed.
 */
@Composable
fun RYSwitch(
    modifier: Modifier = Modifier,
    activated: Boolean,
    enable: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val insidePressableRow = LocalInteractionSources.current != null
    Switch(
        modifier = modifier,
        checked = activated,
        enabled = enable,
        onCheckedChange =
            if (onClick == null || insidePressableRow) null else { _ -> onClick() },
    )
}
