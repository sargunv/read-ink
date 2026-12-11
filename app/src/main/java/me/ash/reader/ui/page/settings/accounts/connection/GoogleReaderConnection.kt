package me.ash.reader.ui.page.settings.accounts.connection

import android.app.Activity
import android.security.KeyChain
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.security.GoogleReaderSecurityKey
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.ext.mask
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

@Composable
fun LazyItemScope.GoogleReaderConnection(
    account: Account,
    viewModel: AccountViewModel = hiltViewModel(),
) {
    val context = LocalContext.current

    val securityKey by remember {
        derivedStateOf { GoogleReaderSecurityKey(account.securityKey) }
    }

    var passwordMask by remember { mutableStateOf(securityKey.password?.mask()) }

    var serverUrlDialogVisible by remember { mutableStateOf(false) }
    var usernameDialogVisible by remember { mutableStateOf(false) }
    var passwordDialogVisible by remember { mutableStateOf(false) }

    LaunchedEffect(securityKey.password) { passwordMask = securityKey.password?.mask() }

    SettingsRow(
        title = stringResource(R.string.server_url),
        onClick = { serverUrlDialogVisible = true },
        description = securityKey.serverUrl.orEmpty(),
        end = SettingsRowEnd.Chevron,
    )
    SettingsRow(
        title = stringResource(R.string.username),
        onClick = { usernameDialogVisible = true },
        description = securityKey.username.orEmpty(),
        end = SettingsRowEnd.Chevron,
    )
    SettingsRow(
        title = stringResource(R.string.password),
        onClick = { passwordDialogVisible = true },
        description = passwordMask,
        end = SettingsRowEnd.Chevron,
    )
    // Opens Android's certificate chooser. The last row of the sync page's "Account" section.
    SettingsRow(
        title = stringResource(R.string.client_certificate),
        onClick = {
            KeyChain.choosePrivateKeyAlias(
                context as Activity,
                { alias ->
                    securityKey.clientCertificateAlias = alias
                    save(account, viewModel, securityKey)
                },
                null,
                null,
                null,
                null,
            )
        },
        description = securityKey.clientCertificateAlias,
        end = SettingsRowEnd.Chevron,
        showHairline = false,
    )

    if (serverUrlDialogVisible) {
        val serverUrlState = rememberTextFieldState(securityKey.serverUrl.orEmpty())
        TextFieldDialog(
            textFieldState = serverUrlState,
            title = stringResource(R.string.server_url),
            placeholder = "https://demo.freshrss.org/api/greader.php",
            confirmText = stringResource(R.string.save),
            onDismissRequest = { serverUrlDialogVisible = false },
            onConfirm = {
                securityKey.serverUrl = it
                save(account, viewModel, securityKey)
                serverUrlDialogVisible = false
            },
        )
    }

    if (usernameDialogVisible) {
        val usernameState = rememberTextFieldState(securityKey.username.orEmpty())
        TextFieldDialog(
            textFieldState = usernameState,
            title = stringResource(R.string.username),
            confirmText = stringResource(R.string.save),
            onDismissRequest = { usernameDialogVisible = false },
            onConfirm = {
                securityKey.username = it
                save(account, viewModel, securityKey)
                usernameDialogVisible = false
            },
        )
    }

    if (passwordDialogVisible) {
        val passwordState = rememberTextFieldState(securityKey.password.orEmpty())
        TextFieldDialog(
            textFieldState = passwordState,
            title = stringResource(R.string.password),
            isPassword = true,
            confirmText = stringResource(R.string.save),
            onDismissRequest = { passwordDialogVisible = false },
            onConfirm = {
                securityKey.password = it
                save(account, viewModel, securityKey)
                passwordDialogVisible = false
            },
        )
    }
}

private fun save(
    account: Account,
    viewModel: AccountViewModel,
    securityKey: GoogleReaderSecurityKey,
) {
    account.id?.let { viewModel.update(it) { copy(securityKey = securityKey.toString()) } }
}
