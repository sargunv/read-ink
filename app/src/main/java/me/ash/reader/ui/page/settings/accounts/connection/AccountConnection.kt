package me.ash.reader.ui.page.settings.accounts.connection

import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType

/**
 * The connection rows of a synced account (server address, username, password, client
 * certificate), each opening a text dialog or the certificate chooser. They sit in the sync page's
 * "Account" section, under the account's name, so they have no heading of their own; a local
 * account has none.
 */
@Composable
fun LazyItemScope.AccountConnection(
    account: Account,
) {
    when (account.type.id) {
        AccountType.Fever.id -> FeverConnection(account)
        AccountType.GoogleReader.id -> GoogleReaderConnection(account)
        AccountType.FreshRSS.id -> FreshRSSConnection(account)
        AccountType.Feedly.id -> {}
        AccountType.Inoreader.id -> {}
    }
}
