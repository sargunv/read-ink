package me.ash.reader.ui.page.settings.accounts

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.pagedVerticalScroll
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.page.settings.accounts.addition.*

@Composable
fun AddAccountsPage(
    viewModel: AccountViewModel = hiltViewModel(),
    additionViewModel: AdditionViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToAccountDetails: (Int) -> Unit,
) {
    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(scrollState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.add_accounts),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        Column(modifier = Modifier.fillMaxSize().einkScrollCleanup(scrollState).pagedVerticalScroll(pagedState)) {
            // One row per service. Paper's rows carry no icons, so the service's name identifies
            // it; the brand marks stay in res/drawable for anywhere a mark is needed.
            SettingsRow(
                title = stringResource(R.string.local),
                onClick = { additionViewModel.showAddLocalAccountDialog() },
                description = stringResource(R.string.local_desc),
                end = SettingsRowEnd.Chevron,
                showHairline = false,
            )
            /* Feedly and Inoreader are not supported yet (upstream keeps them commented out). */
            SectionHeading(text = stringResource(R.string.self_hosted))
            SettingsRow(
                title = stringResource(R.string.fresh_rss),
                onClick = { additionViewModel.showAddFreshRSSAccountDialog() },
                description = stringResource(R.string.fresh_rss_desc),
                end = SettingsRowEnd.Chevron,
            )
            SettingsRow(
                title = stringResource(R.string.google_reader),
                onClick = { additionViewModel.showAddGoogleReaderAccountDialog() },
                description = stringResource(R.string.google_reader_desc),
                end = SettingsRowEnd.Chevron,
            )
            SettingsRow(
                title = stringResource(R.string.fever),
                onClick = { additionViewModel.showAddFeverAccountDialog() },
                description = stringResource(R.string.fever_desc),
                end = SettingsRowEnd.Chevron,
                showHairline = false,
            )
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    AddLocalAccountDialog(onBack, navigateToAccountDetails)
    AddFeverAccountDialog(onBack, navigateToAccountDetails)
    AddGoogleReaderAccountDialog(onBack, navigateToAccountDetails)
    AddFreshRSSAccountDialog(onBack, navigateToAccountDetails)
}

@Preview
@Composable
fun AddAccountsPreview() {
    AddAccountsPage(onBack = {}, navigateToAccountDetails = {})
}
