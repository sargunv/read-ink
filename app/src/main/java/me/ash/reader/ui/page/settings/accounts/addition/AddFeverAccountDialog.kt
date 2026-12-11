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
import me.ash.reader.domain.model.account.security.FeverSecurityKey
import me.ash.reader.ui.component.base.RYTextField2
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

@Composable
fun AddFeverAccountDialog(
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

    val feverServerUrl = rememberTextFieldState()
    val feverUsername = rememberTextFieldState()
    val feverPassword = rememberTextFieldState()
    var feverClientCertificateAlias by rememberSaveable { mutableStateOf("") }

    val canAdd = !accountUiState.isLoading &&
        feverServerUrl.text.isNotBlank() &&
        feverUsername.text.isNotEmpty() &&
        feverPassword.text.isNotEmpty()

    val onConfirm = {
        if (canAdd) {
            focusManager.clearFocus()
            val serverUrl = feverServerUrl.text.toString()
            accountViewModel.addAccount(
                Account(
                    type = AccountType.Fever,
                    name = resources.getString(R.string.fever),
                    securityKey = FeverSecurityKey(
                        serverUrl = serverUrl,
                        username = feverUsername.text.toString(),
                        password = feverPassword.text.toString(),
                        clientCertificateAlias = feverClientCertificateAlias,
                    ).toString(),
                )
            ) { account, exception ->
                if (account == null) {
                    context.showToast(exception?.message ?: "Not valid credentials")
                } else {
                    // E-ink: let the panel finish drawing before the dialog goes away.
                    scope.launch {
                        inkDisplay.awaitUpdateFinished()
                        viewModel.hideAddFeverAccountDialog()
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
        viewModel.hideAddFeverAccountDialog()
    }

    if (uiState.addFeverAccountDialogVisible) {
        // A form of several fields: each has its label above, and the button keeps its place,
        // disabled, while the account is checked.
        Dialog(
            onDismissRequest = onDismiss,
            title = { Text(text = stringResource(R.string.fever)) },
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
                    state = feverServerUrl,
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = accountUiState.isLoading,
                    label = stringResource(R.string.server_url),
                    placeholder = "https://demo.freshrss.org/api/fever.php",
                    help = stringResource(R.string.read_ink_accounts_fever_url_help),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                RYTextField2(
                    state = feverUsername,
                    modifier = Modifier.fillMaxWidth(),
                    autoFocus = false,
                    readOnly = accountUiState.isLoading,
                    label = stringResource(R.string.username),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                RYTextField2(
                    state = feverPassword,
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
                CertificateSelector(value = feverClientCertificateAlias) {
                    feverClientCertificateAlias = it
                }
            }
        }
    }
}
