package me.ash.reader.ui.page.home.feeds.accounts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import me.ash.reader.R
import me.ash.reader.domain.model.account.Account

/**
 * The account menu that the home masthead ("Read Ink ⌄") opens: the accounts, with a check on the
 * current one, then "Account settings" and "Manage accounts…". Choosing another account switches
 * to it. Menus carry no icons, so the account types' icons are gone.
 *
 * Call it from the tabs slot under the masthead: the menu hangs from the tabs' rule at the rule
 * extent's start, mirroring the overflow menu at the end.
 */
@Composable
fun AccountsTab(
    modifier: Modifier = Modifier,
    visible: Boolean = false,
    currentAccountId: Int?,
    accounts: List<Account>,
    onAccountSwitch: (Account) -> Unit = {},
    onClickSettings: () -> Unit = {},
    onClickManage: () -> Unit = {},
    onDismissRequest: () -> Unit = {},
) {
    Menu(
        expanded = visible,
        onDismissRequest = onDismissRequest,
        anchor = MenuAnchor.BelowRowAtBlockStart(
            blockStart = InkTheme.space.ruleInset,
            // Overlap the tabs' rule, so the menu's top border sits on it.
            blockBottom = InkTheme.stroke.rule,
        ),
        modifier = modifier,
    ) {
        accounts.forEach { account ->
            val selected = account.id == currentAccountId
            ChoiceMenuItem(
                text = account.name,
                selected = selected,
                onClick = { if (selected) onDismissRequest() else onAccountSwitch(account) },
            )
        }
        MenuDivider()
        if (currentAccountId != null) {
            MenuItem(
                text = stringResource(R.string.ink_feeds_account_settings),
                onClick = onClickSettings,
            )
        }
        MenuItem(
            text = stringResource(R.string.ink_feeds_manage_accounts),
            onClick = onClickManage,
        )
    }
}
