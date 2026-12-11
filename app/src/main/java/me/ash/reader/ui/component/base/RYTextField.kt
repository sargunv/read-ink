package me.ash.reader.ui.component.base

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import dev.sargunv.ink.SecureTextField
import dev.sargunv.ink.TextField
import kotlinx.coroutines.delay

// Paper's text field (ink's TextField): a 1 px ink outline at rest, 2 px while typing or in error, a
// steady cursor, and nothing inside but the text: no clear, paste or visibility cells (the keyboard
// covers paste and clear; a password field has a "Show" text action after it). Help goes under the
// field in ink2; an error replaces it with a 600 message led by the alert glyph.
//
// Upstream's names are kept. In ported code, ink's TextField, SecureTextField and SearchField can
// also be used directly with a TextFieldState.

@Deprecated("Use overloads with text field state instead")
@Composable
fun RYOutlineTextField(
    modifier: Modifier = Modifier,
    requestFocus: Boolean = true,
    readOnly: Boolean = false,
    value: String,
    label: String = "",
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    placeholder: String = "",
    errorMessage: String = "",
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val state = rememberTextFieldState(value)
    LaunchedEffect(state) { snapshotFlow { state.text }.collect { onValueChange(it.toString()) } }

    RYOutlinedTextField2(
        state = state,
        modifier = modifier,
        readOnly = readOnly,
        label = label,
        singleLine = singleLine,
        isPassword = isPassword,
        placeholder = placeholder,
        errorMessage = errorMessage,
        autoFocus = requestFocus,
        keyboardOptions = keyboardOptions.withDefaultImeAction(ImeAction.Next),
    )
}

@Deprecated("Use overloads with state instead")
@Composable
fun RYTextField2(
    value: String,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    label: String = "",
    singleLine: Boolean = true,
    onValueChange: (String) -> Unit,
    isPassword: Boolean = false,
    placeholder: String = "",
    errorMessage: String = "",
    autoFocus: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val state = rememberTextFieldState(value)
    LaunchedEffect(state) { snapshotFlow { state.text }.collect { onValueChange(it.toString()) } }

    RYTextField2(
        state = state,
        modifier = modifier,
        readOnly = readOnly,
        label = label,
        singleLine = singleLine,
        isPassword = isPassword,
        placeholder = placeholder,
        errorMessage = errorMessage,
        autoFocus = autoFocus,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
    )
}

/**
 * A Paper text field for [state].
 *
 * @param label a label above the field (Source Sans 15/600), for a form with several fields; leave
 *   it empty in a dialog whose title already says what the field is for.
 * @param placeholder the `ink2` text shown while the field is empty ("Site or feed address").
 * @param help a line under the field in `ink2`.
 * @param errorMessage when not empty, the field is in error: a 2 px outline and this message under
 *   it, in place of [help].
 * @param isPassword hides the text, with a "Show" text action after the field.
 * @param autoFocus focuses the field (and opens the keyboard) when it appears.
 */
@Composable
fun RYTextField2(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    label: String = "",
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    placeholder: String = "",
    help: String? = null,
    errorMessage: String = "",
    autoFocus: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val focusRequester = remember { FocusRequester() }

    if (autoFocus) {
        LaunchedEffect(Unit) {
            delay(100) // Let the field attach before asking for focus.
            focusRequester.requestFocus()
        }
    }

    val keyboardOptions = keyboardOptions.withDefaultImeAction(ImeAction.Next)
    if (isPassword) {
        SecureTextField(
            state = state,
            modifier = modifier.focusRequester(focusRequester),
            enabled = enabled,
            readOnly = readOnly,
            placeholder = placeholder.ifEmpty { null },
            label = label.ifEmpty { null },
            help = help,
            error = errorMessage.ifEmpty { null },
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
        )
    } else {
        TextField(
            state = state,
            modifier = modifier.focusRequester(focusRequester),
            enabled = enabled,
            readOnly = readOnly,
            placeholder = placeholder.ifEmpty { null },
            label = label.ifEmpty { null },
            help = help,
            error = errorMessage.ifEmpty { null },
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits =
                if (singleLine) TextFieldLineLimits.SingleLine else TextFieldLineLimits.MultiLine(),
        )
    }
}

/**
 * The same Paper text field as [RYTextField2] (Paper has one field style; upstream's outlined and
 * filled fields both become it).
 */
@Composable
fun RYOutlinedTextField2(
    state: TextFieldState,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    enabled: Boolean = true,
    label: String = "",
    singleLine: Boolean = true,
    isPassword: Boolean = false,
    placeholder: String = "",
    help: String? = null,
    errorMessage: String = "",
    autoFocus: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    RYTextField2(
        state = state,
        modifier = modifier,
        readOnly = readOnly,
        enabled = enabled,
        label = label,
        singleLine = singleLine,
        isPassword = isPassword,
        placeholder = placeholder,
        help = help,
        errorMessage = errorMessage,
        autoFocus = autoFocus,
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
    )
}

private fun KeyboardOptions.withDefaultImeAction(imeAction: ImeAction): KeyboardOptions =
    if (this.imeAction == ImeAction.Unspecified) copy(imeAction = imeAction) else this
