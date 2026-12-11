package me.ash.reader.ui.component

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.res.stringResource
import me.ash.reader.R
import me.ash.reader.ui.component.base.TextFieldDialog

/** Paper's text dialog for a feed's address: "Edit address", the field, "Cancel" and "Save". */
@Composable
fun ChangeUrlDialog(
    visible: Boolean = false,
    value: String = "",
    onValueChange: (String) -> Unit = {},
    onDismissRequest: () -> Unit = {},
    onConfirm: (String) -> Unit = {},
) {
    if (visible) {
        val textFieldState = rememberTextFieldState(value)
        LaunchedEffect(textFieldState) {
            snapshotFlow { textFieldState.text }.collect { onValueChange(it.toString()) }
        }
        TextFieldDialog(
            textFieldState = textFieldState,
            title = stringResource(R.string.read_ink_feeds_edit_address),
            placeholder = stringResource(R.string.feed_url_placeholder),
            confirmText = stringResource(R.string.read_ink_feeds_save),
            onDismissRequest = onDismissRequest,
            onConfirm = onConfirm,
        )
    }
}
