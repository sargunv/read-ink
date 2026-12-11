package me.ash.reader.ui.page.settings.accounts.addition

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.Button
import dev.sargunv.ink.Dialog
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.account.security.GoogleReaderSecurityKey
import me.ash.reader.ui.component.base.RYTextField2
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

@Composable
fun AddGoogleReaderAccountDialog(
    onBack: () -> Unit,
    onNavigateToAccountDetails: (Int) -> Unit,
    viewModel: AdditionViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val focusManager = LocalFocusManager.current
    val uiState = viewModel.additionUiState.collectAsStateValue()
    val accountUiState = accountViewModel.accountUiState.collectAsStateValue()
    val scope = rememberCoroutineScope()
    val inkDisplay = LocalInkDisplay.current

    val googleReaderServerUrl = rememberTextFieldState()
    val googleReaderUsername = rememberTextFieldState()
    val googleReaderPassword = rememberTextFieldState()
    var googleReaderClientCertificateAlias by rememberSaveable { mutableStateOf("") }

    val canAdd = !accountUiState.isLoading &&
        googleReaderServerUrl.text.isNotBlank() &&
        googleReaderUsername.text.isNotEmpty() &&
        googleReaderPassword.text.isNotEmpty()

    val onConfirm = {
        if (canAdd) {
            focusManager.clearFocus()
            var serverUrl = googleReaderServerUrl.text.toString()
            if (!serverUrl.endsWith("/")) {
                serverUrl += "/"
            }
            accountViewModel.addAccount(
                Account(
                    type = AccountType.GoogleReader,
                    name = resources.getString(R.string.google_reader),
                    securityKey = GoogleReaderSecurityKey(
                        serverUrl = serverUrl,
                        username = googleReaderUsername.text.toString(),
                        password = googleReaderPassword.text.toString(),
                        clientCertificateAlias = googleReaderClientCertificateAlias.takeIf {
                            it.isNotEmpty()
                        },
                    ).toString(),
                )
            ) { account, exception ->
                if (account == null) {
                    context.showToast(exception?.message ?: "Not valid credentials")
                } else {
                    // E-ink: let the panel finish drawing before the dialog goes away.
                    scope.launch {
                        inkDisplay.awaitUpdateFinished()
                        viewModel.hideAddGoogleReaderAccountDialog()
                        onBack()
                        onNavigateToAccountDetails(account.id!!)
                    }
                }
            }
        }
    }

    val onDismiss = {
        focusManager.clearFocus()
        accountViewModel.cancelAdd()
        viewModel.hideAddGoogleReaderAccountDialog()
    }

    if (uiState.addGoogleReaderAccountDialogVisible) {
        // A form of several fields: each has its label above, and the button keeps its place,
        // disabled, while the account is checked.
        Dialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.google_reader)) },
            actions = {
                TextAction(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                Button(onClick = onConfirm, enabled = canAdd) {
                    Text(
                        stringResource(
                            if (accountUiState.isLoading) R.string.loading
                            else R.string.add
                        )
                    )
                }
            },
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                RYTextField2(
                    state = googleReaderServerUrl,
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = accountUiState.isLoading,
                    label = stringResource(R.string.server_url),
                    placeholder = "https://demo.freshrss.org/api/greader.php",
                    help = stringResource(R.string.read_ink_accounts_google_reader_url_help),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                RYTextField2(
                    state = googleReaderUsername,
                    modifier = Modifier.fillMaxWidth(),
                    autoFocus = false,
                    readOnly = accountUiState.isLoading,
                    label = stringResource(R.string.username),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                RYTextField2(
                    state = googleReaderPassword,
                    modifier = Modifier.fillMaxWidth(),
                    autoFocus = false,
                    readOnly = accountUiState.isLoading,
                    isPassword = true,
                    label = stringResource(R.string.password),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Done,
                    ),
                    onKeyboardAction = { onConfirm() },
                )
                CertificateSelector(value = googleReaderClientCertificateAlias) {
                    googleReaderClientCertificateAlias = it
                }
            }
        }
    }
}
