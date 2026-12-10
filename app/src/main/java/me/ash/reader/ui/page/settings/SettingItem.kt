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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Radio
import dev.sargunv.ink.Text
import dev.sargunv.ink.pixelSnap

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

/** A radio that only displays [selected], for a [SettingItem] whose row selects it. */
@Composable
fun SettingItemRadioButton(selected: Boolean, modifier: Modifier = Modifier) {
    ReportSettingItemState(Role.RadioButton, selected)
    Radio(selected = selected, onClick = null, modifier = modifier)
}

/**
 * A settings row in Paper's style with any [action] at its end: the title in Source Sans 17/600, the
 * [desc] under it in `ink2`, and a hairline under the row (12 dp past the gutter on both sides);
 * the whole row (within the rule extent) inverts while pressed. [icon] and [iconPainter] are
 * ignored: Paper's rows have no leading icons.
 *
 * Prefer ink's `SettingsRow(title, onClick, description = ..., end = SettingsRowEnd.Switch(on))`
 * in ported pages: it has the exact heights and ends (chevron, value, switch, check, radio) and a
 * disabled reason. For a value with a menu, use [me.ash.reader.ui.component.base.ChoiceMenuRow].
 * This row stays for actions SettingsRow has no end for.
 *
 * @param showHairline whether to draw the hairline under the row; pass false for the last row of a
 *   section and between the options of one choice.
 */
@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    title: String,
    desc: String? = null,
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    @Suppress("UNUSED_PARAMETER") iconPainter: Painter? = null,
    separatedActions: Boolean = false,
    showHairline: Boolean = true,
    onClick: () -> Unit,
    action: (@Composable () -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val actionState = remember { SettingItemActionState() }
    val actionRole = actionState.role
    val actionChecked = actionState.checked
    val colors = InkTheme.colors
    val sizes = InkTheme.size
    val space = InkTheme.space
    // The text sits on the gutter: the gutter less the rule overhang, in whole pixels, so the two
    // roundings don't add up to a pixel more than other rows.
    val inset = with(LocalDensity.current) {
        (space.gutter.roundToPx() - space.ruleOverhang.roundToPx()).toDp()
    }

    val line = colors.line
    val hairlinePx = InkTheme.stroke.hairlinePx
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = space.ruleOverhang)
            .drawBehind {
                if (showHairline) {
                    drawRect(
                        color = line,
                        topLeft = Offset(0f, size.height - hairlinePx),
                        size = Size(size.width, hairlinePx.toFloat()),
                    )
                }
            }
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
            }
            .pixelSnap(if (desc == null) sizes.settingsRow else sizes.settingsRowTwoLine)
            .padding(start = inset, end = inset, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                maxLines = if (desc == null) 2 else 1,
                overflow = TextOverflow.Ellipsis,
                color = if (enabled) colors.ink else colors.ink2,
                style = InkTheme.type.rowTitle,
            )
            desc?.let {
                Text(
                    text = it,
                    modifier = Modifier.padding(top = 2.dp),
                    color = colors.ink2,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = InkTheme.type.meta,
                )
            }
        }
        action?.let {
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
