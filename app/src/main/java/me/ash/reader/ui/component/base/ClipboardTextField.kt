package me.ash.reader.ui.component.base

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction

/**
 * The field of a text dialog: a Paper text field ([RYTextField2]) that confirms with the keyboard's
 * action key. Despite the upstream name it has no paste cell; the keyboard covers paste.
 */
@Composable
fun ClipboardTextField(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    placeholder: String = "",
    help: String? = null,
    isPassword: Boolean = false,
    errorText: String = "",
    imeAction: ImeAction = ImeAction.Done,
    onConfirm: (String) -> Unit = {},
) {
    RYTextField2(
        modifier = modifier,
        readOnly = readOnly,
        state = state,
        singleLine = singleLine,
        placeholder = placeholder,
        help = help,
        isPassword = isPassword,
        errorMessage = errorText,
        onKeyboardAction =
            if (imeAction != ImeAction.Default && imeAction != ImeAction.None) {
                KeyboardActionHandler { onConfirm(state.text.toString()) }
            } else null,
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
    )
}
