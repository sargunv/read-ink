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
import androidx.compose.ui.semantics.Role
import dev.sargunv.ink.legacy.Switch
import me.ash.reader.ui.page.settings.LocalInteractionSources
import me.ash.reader.ui.page.settings.ReportSettingItemState

/**
 * A switch. Inside a [me.ash.reader.ui.page.settings.SettingItem] whose actions are not separated,
 * the switch only displays its state: the row handles the click, inverts as a whole while
 * pressed, and carries the on/off state for accessibility services.
 */
@Composable
fun RYSwitch(
    modifier: Modifier = Modifier,
    activated: Boolean,
    enable: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val insidePressableRow = LocalInteractionSources.current != null
    if (insidePressableRow) ReportSettingItemState(Role.Switch, activated)
    Switch(
        modifier = modifier,
        checked = activated,
        enabled = enable,
        onCheckedChange =
            if (onClick == null || insidePressableRow) null else { _ -> onClick() },
    )
}
