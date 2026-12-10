package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.TextDialog
import me.ash.reader.R

// Paper's text dialog (ink's TextDialog): the title, the field with its placeholder and help, an
// optional link line, and a foot with a text action ("Cancel") and a primary button named for the
// action ("Rename", "Find feed"). The dialog has no title icon, so `icon` is ignored, and it always
// closes on back and outside taps, so `properties` is ignored. While the action runs, pass
// `inProgressLabel` ("Finding…"): the button keeps its place, disabled.

@Deprecated("Use overload with TextFieldState instead")
@Composable
fun TextFieldDialog(
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") properties: DialogProperties = DialogProperties(),
    visible: Boolean,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    title: String = "",
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    value: String = "",
    placeholder: String = "",
    help: String? = null,
    isPassword: Boolean = false,
    errorText: String = "",
    dismissText: String = stringResource(R.string.cancel),
    confirmText: String = stringResource(R.string.confirm),
    inProgressLabel: String? = null,
    onValueChange: (String) -> Unit = {},
    onDismissRequest: () -> Unit = {},
    onConfirm: (String) -> Unit = {},
    imeAction: ImeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
) {
    if (!visible) return
    val textFieldState = rememberTextFieldState(value)

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text }.collect { onValueChange(it.toString()) }
    }

    InkTextFieldDialog(
        textFieldState = textFieldState,
        modifier = modifier,
        readOnly = readOnly,
        singleLine = singleLine,
        title = title,
        placeholder = placeholder,
        help = help,
        isPassword = isPassword,
        errorText = errorText,
        dismissText = dismissText,
        confirmText = confirmText,
        confirmEnabled = value.isNotBlank(),
        inProgressLabel = inProgressLabel,
        onDismissRequest = onDismissRequest,
        onConfirm = { onConfirm(value) },
        imeAction = imeAction,
    )
}

/** A Paper text dialog for [textFieldState], shown while [visible]. */
@Composable
fun TextFieldDialog(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") properties: DialogProperties = DialogProperties(),
    visible: Boolean = false,
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    title: String = "",
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    placeholder: String = "",
    help: String? = null,
    isPassword: Boolean = false,
    errorText: String = "",
    dismissText: String = stringResource(R.string.cancel),
    confirmText: String = stringResource(R.string.confirm),
    inProgressLabel: String? = null,
    link: (@Composable () -> Unit)? = null,
    onDismissRequest: () -> Unit = {},
    onConfirm: (String) -> Unit = {},
    imeAction: ImeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
) {
    if (!visible) return
    InkTextFieldDialog(
        textFieldState = textFieldState,
        modifier = modifier,
        readOnly = readOnly,
        singleLine = singleLine,
        title = title,
        placeholder = placeholder,
        help = help,
        isPassword = isPassword,
        errorText = errorText,
        dismissText = dismissText,
        confirmText = confirmText,
        confirmEnabled = textFieldState.text.isNotBlank(),
        inProgressLabel = inProgressLabel,
        link = link,
        onDismissRequest = onDismissRequest,
        onConfirm = { onConfirm(textFieldState.text.toString()) },
        imeAction = imeAction,
    )
}

/** A Paper text dialog for [textFieldState], shown while it is in composition. */
@Composable
fun TextFieldDialog(
    textFieldState: TextFieldState,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") properties: DialogProperties = DialogProperties(),
    readOnly: Boolean = false,
    singleLine: Boolean = true,
    title: String = "",
    @Suppress("UNUSED_PARAMETER") icon: ImageVector? = null,
    placeholder: String = "",
    help: String? = null,
    isPassword: Boolean = false,
    errorText: String = "",
    dismissText: String = stringResource(R.string.cancel),
    confirmText: String = stringResource(R.string.confirm),
    inProgressLabel: String? = null,
    link: (@Composable () -> Unit)? = null,
    onDismissRequest: () -> Unit = {},
    onConfirm: (String) -> Unit = {},
    imeAction: ImeAction = if (singleLine) ImeAction.Done else ImeAction.Default,
) {
    InkTextFieldDialog(
        textFieldState = textFieldState,
        modifier = modifier,
        readOnly = readOnly,
        singleLine = singleLine,
        title = title,
        placeholder = placeholder,
        help = help,
        isPassword = isPassword,
        errorText = errorText,
        dismissText = dismissText,
        confirmText = confirmText,
        confirmEnabled = textFieldState.text.isNotBlank(),
        inProgressLabel = inProgressLabel,
        link = link,
        onDismissRequest = onDismissRequest,
        onConfirm = { onConfirm(textFieldState.text.toString()) },
        imeAction = imeAction,
    )
}

@Composable
private fun InkTextFieldDialog(
    textFieldState: TextFieldState,
    modifier: Modifier,
    readOnly: Boolean,
    singleLine: Boolean,
    title: String,
    placeholder: String,
    help: String?,
    isPassword: Boolean,
    errorText: String,
    dismissText: String,
    confirmText: String,
    confirmEnabled: Boolean,
    inProgressLabel: String?,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    imeAction: ImeAction,
    link: (@Composable () -> Unit)? = null,
) {
    val focusManager = LocalFocusManager.current
    TextDialog(
        onDismissRequest = onDismissRequest,
        title = title,
        confirmLabel = confirmText,
        onConfirm = {
            focusManager.clearFocus()
            onConfirm()
        },
        dismissLabel = dismissText,
        modifier = modifier,
        confirmEnabled = confirmEnabled,
        inProgressLabel = inProgressLabel,
        link = link,
    ) {
        ClipboardTextField(
            state = textFieldState,
            modifier = Modifier.fillMaxWidth(),
            readOnly = readOnly,
            singleLine = singleLine,
            placeholder = placeholder,
            help = help,
            isPassword = isPassword,
            errorText = errorText,
            imeAction = imeAction,
            onConfirm = {
                if (confirmEnabled && inProgressLabel == null) {
                    focusManager.clearFocus()
                    onConfirm()
                }
            },
        )
    }
}
