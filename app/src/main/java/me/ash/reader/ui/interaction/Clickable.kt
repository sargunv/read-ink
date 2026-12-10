package me.ash.reader.ui.interaction

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role

/**
 * A clickable with the theme's press feedback. Upstream faded the element while pressed; on e-ink a
 * fade is a smear of partial refreshes, so this keeps the name but uses ink's instant inversion.
 */
@Composable
fun Modifier.alphaIndicationClickable(
    enabled: Boolean = true,
    onClickLabel: String? = null,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier =
    clickable(
        enabled = enabled,
        onClickLabel = onClickLabel,
        role = role,
        indication = LocalIndication.current,
        interactionSource = interactionSource,
        onClick = onClick,
    )

/** A selectable with the theme's press feedback; see [alphaIndicationClickable]. */
@Composable
fun Modifier.alphaIndicationSelectable(
    selected: Boolean,
    enabled: Boolean = true,
    role: Role? = null,
    interactionSource: MutableInteractionSource? = null,
    onClick: () -> Unit,
): Modifier =
    selectable(
        selected = selected,
        enabled = enabled,
        role = role,
        indication = LocalIndication.current,
        interactionSource = interactionSource,
        onClick = onClick,
    )
