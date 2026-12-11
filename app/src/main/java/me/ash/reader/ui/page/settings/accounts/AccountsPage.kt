package me.ash.reader.ui.page.settings.accounts

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.collectAsStateValue

@Composable
fun AccountsPage(
    viewModel: AccountViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToAddAccount: () -> Unit,
    navigateToAccountDetails: (Int) -> Unit,
) {
    val context = LocalContext.current
    val accounts = viewModel.accounts.collectAsStateValue(initial = emptyList())
    val feedCounts = viewModel.feedCounts.collectAsStateValue(initial = emptyMap())
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.accounts),
        navigationIcon = { BackIconButton(onClick = onBack) },
        actions = {
            FeedbackIconButton(
                imageVector = InkIcons.Add,
                contentDescription = stringResource(R.string.add_accounts),
                onClick = navigateToAddAccount,
            )
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
            state = listState,
        ) {
            itemsIndexed(accounts, key = { _, account -> account.id ?: 0 }) { index, account ->
                val feedCount = account.id?.let { feedCounts[it] }
                SettingsRow(
                    title = account.name,
                    onClick = { account.id?.let(navigateToAccountDetails) },
                    description =
                        if (feedCount == null) {
                            account.type.toDesc(context)
                        } else {
                            stringResource(
                                R.string.read_ink_accounts_account_summary,
                                account.type.toDesc(context),
                                pluralStringResource(
                                    R.plurals.read_ink_accounts_feed_count,
                                    feedCount,
                                    feedCount,
                                ),
                            )
                        },
                    end = SettingsRowEnd.Chevron,
                    showHairline = index < accounts.lastIndex,
                )
            }
            item { Tips(text = stringResource(R.string.accounts_tips)) }
            item { Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}

@Preview
@Composable
fun AccountsPreview() {
    AccountsPage(
        onBack = {},
        navigateToAddAccount = {},
        navigateToAccountDetails = {}
    )
}
