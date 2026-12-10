/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.page.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.legacy.Icon
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.RadioButton
import dev.sargunv.ink.legacy.Surface
import dev.sargunv.ink.legacy.Text
import dev.sargunv.ink.legacy.VerticalDivider

/**
 * The press source of the enclosing [SettingItem] when its action is not separated, so the action
 * knows the row handles clicks. [me.ash.reader.ui.component.base.RYSwitch] then only displays its
 * state, because the row inverts as a whole while pressed.
 */
val LocalInteractionSources = compositionLocalOf<MutableInteractionSource?> { null }

/**
 * The state a display-only action shows inside a [SettingItem] whose row handles the click, such as
 * [me.ash.reader.ui.component.base.RYSwitch] or [SettingItemRadioButton]. The row is the node
 * accessibility services focus, and Android does not lift a child's checked state onto it, so the
 * action reports its state here and the row exposes it.
 */
@Stable
class SettingItemActionState {
    /** The role of the display-only action, [Role.Switch] or [Role.RadioButton], or null. */
    var role: Role? by mutableStateOf(null)
    var checked: Boolean by mutableStateOf(false)
}

val LocalSettingItemActionState = compositionLocalOf<SettingItemActionState?> { null }

/** Reports [checked] as the state of the enclosing [SettingItem] row, while in composition. */
@Composable
fun ReportSettingItemState(role: Role, checked: Boolean) {
    val state = LocalSettingItemActionState.current ?: return
    SideEffect {
        state.role = role
        state.checked = checked
    }
    DisposableEffect(state) { onDispose { state.role = null } }
}

/** A radio button that only displays [selected], for a [SettingItem] whose row selects it. */
@Composable
fun SettingItemRadioButton(selected: Boolean, modifier: Modifier = Modifier) {
    ReportSettingItemState(Role.RadioButton, selected)
    RadioButton(selected = selected, onClick = null, modifier = modifier)
}

@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    title: String,
    desc: String? = null,
    icon: ImageVector? = null,
    iconPainter: Painter? = null,
    separatedActions: Boolean = false,
    onClick: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val actionState = remember { SettingItemActionState() }
    val actionRole = actionState.role
    val actionChecked = actionState.checked
    val colors = InkTheme.colors
    // E-ink: a disabled row is drawn in the disabled gray rather than faded with alpha.
    val titleColor = if (enabled) colors.onSurface else colors.disabled
    val secondaryColor = if (enabled) colors.onSurfaceVariant else colors.disabled

    Surface(
        modifier = modifier
            .clickable(enabled = enabled, interactionSource = interactionSource) { onClick() }
            .semantics {
                when (actionRole) {
                    Role.Switch -> {
                        role = Role.Switch
                        toggleableState = ToggleableState(actionChecked)
                    }
                    Role.RadioButton -> {
                        role = Role.RadioButton
                        selected = actionChecked
                    }
                    else -> {}
                }
            },
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp, 16.dp, 16.dp, 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    modifier = Modifier.padding(end = 24.dp),
                    imageVector = icon,
                    contentDescription = title,
                    tint = secondaryColor,
                )
            } else {
                iconPainter?.let {
                    Icon(
                        modifier = Modifier
                            .padding(end = 24.dp)
                            .size(24.dp),
                        painter = it,
                        contentDescription = title,
                        tint = secondaryColor,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    maxLines = if (desc == null) 2 else 1,
                    color = titleColor,
                    style = InkTheme.typography.titleLarge.copy(fontSize = 20.sp)
                )
                desc?.let {
                    Text(
                        text = it,
                        color = secondaryColor,
                        maxLines = 1,
                        style = InkTheme.typography.bodyMedium,
                    )
                }
            }
            action?.let {
                if (separatedActions) {
                    VerticalDivider(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .height(32.dp),
                    )
                }
                CompositionLocalProvider(
                    LocalInteractionSources provides if (separatedActions) null else interactionSource,
                    LocalSettingItemActionState provides if (separatedActions) null else actionState,
                ) {
                    Box(Modifier.padding(start = 16.dp)) {
                        it()
                    }
                }
            }
        }
    }
}
