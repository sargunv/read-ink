package me.ash.reader.ui.component.menu

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.PopupProperties
import dev.sargunv.ink.legacy.DropdownMenu

/**
 * A legacy dropdown menu centered horizontally on [offset] within its anchor, below the anchor when
 * it fits and above it otherwise. It does not animate.
 *
 * Paper's long-press menu hangs from the pressed row's inverted block instead: use
 * [LongPressMenuBox] (with ink's `MenuItem`s) in ported screens. This goes with the legacy
 * components.
 *
 * @param expanded whether the menu is expanded or not
 * @param onDismissRequest called when the user requests to dismiss the menu, such as by tapping
 * outside the menu's bounds
 * @param modifier [Modifier] to be applied to the menu's content
 * @param offset the horizontal position in the anchor to center the menu on
 * @param properties [PopupProperties] for further customization of this popup's behavior
 * @param content the content of this dropdown menu, typically a [dev.sargunv.ink.legacy.DropdownMenuItem]
 */
@Composable
fun AnimatedDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    offset: IntOffset = IntOffset.Zero,
    properties: PopupProperties = PopupProperties(focusable = true),
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    val popupPositionProvider =
        remember(density, offset) { AnchorEndPopupPositionProvider(density, offset) }

    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        popupPositionProvider = popupPositionProvider,
        modifier = modifier,
        properties = properties,
        content = content,
    )
}
