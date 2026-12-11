package me.ash.reader.ui.page.settings.accounts.addition

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.TextDialog
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.ui.component.base.RYTextField2
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.settings.accounts.AccountViewModel

@Composable
fun AddLocalAccountDialog(
    onBack: () -> Unit,
    onNavigateToAccountDetails: (Int) -> Unit,
    viewModel: AdditionViewModel = hiltViewModel(),
    accountViewModel: AccountViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val uiState = viewModel.additionUiState.collectAsStateValue()
    val accountUiState = accountViewModel.accountUiState.collectAsStateValue()
    val scope = rememberCoroutineScope()
    val inkDisplay = LocalInkDisplay.current

    val nameState = rememberTextFieldState()

    val onConfirm = {
        if (!accountUiState.isLoading && nameState.text.isNotBlank()) {
            focusManager.clearFocus()
            accountViewModel.addAccount(
                Account(type = AccountType.Local, name = nameState.text.toString())
            ) { account, exception ->
                if (account == null) {
                    context.showToast(exception?.message ?: "Not valid credentials")
                } else {
                    // E-ink: let the panel finish drawing before the dialog goes away.
                    scope.launch {
                        inkDisplay.awaitUpdateFinished()
                        viewModel.hideAddLocalAccountDialog()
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
        viewModel.hideAddLocalAccountDialog()
    }

    if (uiState.addLocalAccountDialogVisible) {
        // One field: the title says what the dialog is for, so the field has no label of its own;
        // its placeholder and help line carry it.
        TextDialog(
            onDismissRequest = onDismiss,
            title = stringResource(R.string.local),
            confirmLabel = stringResource(R.string.add),
            onConfirm = onConfirm,
            dismissLabel = stringResource(R.string.cancel),
            confirmEnabled = nameState.text.isNotBlank(),
            inProgressLabel =
                if (accountUiState.isLoading) stringResource(R.string.read_ink_accounts_adding) else null,
        ) {
            RYTextField2(
                state = nameState,
                modifier = Modifier.fillMaxWidth(),
                readOnly = accountUiState.isLoading,
                placeholder = stringResource(R.string.name),
                help = stringResource(R.string.read_ink_accounts_local_name_help),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { onConfirm() },
            )
        }
    }
}
