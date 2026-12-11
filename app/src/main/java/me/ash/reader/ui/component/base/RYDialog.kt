package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.Dialog

/**
 * Paper's dialog (ink's [Dialog]), shown while [visible]: a bordered box in a window exactly its
 * size, centred and moved up to a row boundary, with no dim and no animation; the [title] in
 * Literata 22/500, the [text] as its body, and a foot of [dismissButton] then [confirmButton],
 * aligned to the end.
 *
 * Paper's dialogs have no title icons, so [icon] is ignored. Fill the foot with ink's `TextAction`
 * for the safe choice and at most one ink `Button` (primary) named for the action ("Keep" and
 * "Unsubscribe"). In ported code, prefer ink's `ConfirmDialog`, `TextDialog` or `Dialog` directly.
 *
 * [text] may hold its own `verticalScroll` (a long license, say): it is given a bounded height so
 * it scrolls inside the dialog.
 */
@Composable
fun RYDialog(
    modifier: Modifier = Modifier,
    visible: Boolean,
    properties: DialogProperties = DialogProperties(),
    onDismissRequest: () -> Unit = {},
    @Suppress("UNUSED_PARAMETER") icon: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    confirmButton: @Composable () -> Unit,
    dismissButton: @Composable (() -> Unit)? = null,
) {
    if (!visible) return
    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp * 0.6f).dp
    Dialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        title = title,
        body = text?.let { { Box(Modifier.heightIn(max = maxBodyHeight)) { it() } } },
        actions = {
            dismissButton?.invoke()
            confirmButton()
        },
        dismissOnBackPress = properties.dismissOnBackPress,
        dismissOnClickOutside = properties.dismissOnClickOutside,
    )
}
