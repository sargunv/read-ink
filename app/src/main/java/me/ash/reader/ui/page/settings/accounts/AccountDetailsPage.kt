package me.ash.reader.ui.page.settings.accounts

import android.content.Context
import android.net.Uri
import android.text.format.DateUtils
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.ConfirmDialog
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import java.util.Date
import me.ash.reader.R
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.infrastructure.preference.KeepArchivedPreference
import me.ash.reader.infrastructure.preference.SyncBlockListPreference
import me.ash.reader.infrastructure.preference.SyncIntervalPreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.DateFormat
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.ext.showToastLong
import me.ash.reader.ui.ext.toString
import me.ash.reader.ui.page.settings.accounts.connection.AccountConnection

/**
 * An account's sync page (Paper's `11-choice-menu`): the sync interval and the archive period as
 * value rows with anchored menus, the sync conditions as switches, then the account's name and
 * connection, and its export, clear and delete actions, which open dialogs.
 */
@Composable
fun AccountDetailsPage(
    viewModel: AccountViewModel,
    onBack: () -> Unit,
    navigateToFeeds: () -> Unit,
) {
    val uiState = viewModel.accountUiState.collectAsStateValue()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val listState = rememberLazyListState()

    val selectedAccount = uiState.selectedAccount.collectAsStateValue(initial = null)

    var nameDialogVisible by remember { mutableStateOf(false) }
    var blockListValue by remember {
        mutableStateOf(
            SyncBlockListPreference.toString(
                selectedAccount?.syncBlockList ?: SyncBlockListPreference.default
            )
        )
    }
    var blockListDialogVisible by remember { mutableStateOf(false) }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.ANY)) {
            result ->
            viewModel.exportAsOPML(selectedAccount!!.id!!) { string ->
                result?.let { uri ->
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(string.toByteArray())
                    }
                }
            }
        }

    RYScaffold(
        title = selectedAccount?.name ?: "",
        navigationIcon = { BackIconButton(onClick = onBack) },
        actions = {
            TextAction(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.ContextClick)
                    navigateToFeeds()
                }
            ) {
                Text(stringResource(R.string.done))
            }
        },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState),
            state = listState,
        ) {
            item {
                SectionHeading(
                    text = stringResource(R.string.read_ink_accounts_sync),
                    contentPadding = SectionHeadingDefaults.FirstContentPadding,
                )
                ChoiceMenuRow(
                    title = stringResource(R.string.read_ink_accounts_sync_schedule),
                    description =
                        selectedAccount?.updateAt?.let {
                            stringResource(
                                R.string.read_ink_accounts_last_updated,
                                DateUtils.formatDateTime(
                                    context,
                                    it.time,
                                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or
                                        DateUtils.FORMAT_ABBREV_MONTH,
                                ),
                            )
                        },
                    value = selectedAccount?.syncInterval?.toDesc(context).orEmpty(),
                    options =
                        SyncIntervalPreference.values.map {
                            RadioDialogOption(
                                text = it.toDesc(context),
                                selected = it == selectedAccount?.syncInterval,
                            ) {
                                selectedAccount?.id?.let { accountId ->
                                    it.put(accountId, viewModel)
                                }
                            }
                        },
                )
                SettingsRow(
                    title = stringResource(R.string.sync_once_on_start),
                    onClick = {
                        selectedAccount?.id?.let {
                            (!selectedAccount.syncOnStart).put(it, viewModel)
                        }
                    },
                    end = SettingsRowEnd.Switch(selectedAccount?.syncOnStart?.value == true),
                )
                SettingsRow(
                    title = stringResource(R.string.only_on_wifi),
                    onClick = {
                        selectedAccount?.id?.let {
                            (!selectedAccount.syncOnlyOnWiFi).put(it, viewModel)
                        }
                    },
                    end = SettingsRowEnd.Switch(selectedAccount?.syncOnlyOnWiFi?.value == true),
                )
                SettingsRow(
                    title = stringResource(R.string.only_when_charging),
                    onClick = {
                        selectedAccount?.id?.let {
                            (!selectedAccount.syncOnlyWhenCharging).put(it, viewModel)
                        }
                    },
                    end =
                        SettingsRowEnd.Switch(
                            selectedAccount?.syncOnlyWhenCharging?.value == true
                        ),
                    showHairline = false,
                )
                // SettingItem(
                //     title = stringResource(R.string.block_list),
                //     onClick = { blockListDialogVisible = true },
                // ) {}
                Tips(text = stringResource(R.string.synchronous_tips))
            }
            item {
                SectionHeading(text = stringResource(R.string.read_ink_accounts_storage))
                ChoiceMenuRow(
                    title = stringResource(R.string.keep_archived_articles),
                    value = selectedAccount?.keepArchived?.toDesc(context).orEmpty(),
                    options =
                        KeepArchivedPreference.values.map {
                            RadioDialogOption(
                                text = it.toDesc(context),
                                selected = it == selectedAccount?.keepArchived,
                            ) {
                                selectedAccount?.id?.let { accountId ->
                                    it.put(accountId, viewModel)
                                }
                            }
                        },
                )
                SettingsRow(
                    title =
                        stringResource(
                            R.string.read_ink_accounts_opens_step,
                            stringResource(R.string.clear_all_articles),
                        ),
                    onClick = { viewModel.showClearDialog() },
                    showHairline = false,
                )
                Tips(text = stringResource(R.string.keep_archived_tips))
            }
            item {
                SectionHeading(text = stringResource(R.string.account))
                SettingsRow(
                    title = stringResource(R.string.name),
                    onClick = { nameDialogVisible = true },
                    description = selectedAccount?.name.orEmpty(),
                    // A synced account's connection rows follow; a local account has none.
                    showHairline = selectedAccount?.type?.id != AccountType.Local.id,
                )
            }
            if (selectedAccount != null) {
                item { AccountConnection(account = selectedAccount) }
            }
            item {
                SectionHeading(text = stringResource(R.string.advanced))
                SettingsRow(
                    title = stringResource(R.string.include_additional_info),
                    onClick = {
                        viewModel.changeExportOPMLMode(
                            if (uiState.exportOPMLMode == ExportOPMLMode.ATTACH_INFO) {
                                ExportOPMLMode.NO_ATTACH
                            } else {
                                ExportOPMLMode.ATTACH_INFO
                            }
                        )
                    },
                    description = stringResource(R.string.read_ink_accounts_opml_info_desc),
                    end =
                        SettingsRowEnd.Switch(
                            uiState.exportOPMLMode == ExportOPMLMode.ATTACH_INFO
                        ),
                )
                // Opens the system's file picker to save the file.
                SettingsRow(
                    title = stringResource(R.string.export_as_opml),
                    onClick = { subscriptionOPMLFileLauncher(context, launcher) },
                    end = SettingsRowEnd.Chevron,
                )
                SettingsRow(
                    title =
                        stringResource(
                            R.string.read_ink_accounts_opens_step,
                            stringResource(R.string.delete_account),
                        ),
                    onClick = { viewModel.showDeleteDialog() },
                    showHairline = false,
                )
            }
            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    if (nameDialogVisible) {
        val textFieldState = rememberTextFieldState(selectedAccount?.name ?: "")
        TextFieldDialog(
            title = stringResource(R.string.name),
            textFieldState = textFieldState,
            confirmText = stringResource(R.string.save),
            onDismissRequest = { nameDialogVisible = false },
            onConfirm = {
                if (textFieldState.text.isNotBlank()) {
                    selectedAccount?.id?.let {
                        viewModel.update(it) { copy(name = textFieldState.text.toString()) }
                    }
                    nameDialogVisible = false
                }
            },
        )
    }

    if (blockListDialogVisible) {
        val blockListState = rememberTextFieldState(blockListValue)
        TextFieldDialog(
            textFieldState = blockListState,
            title = stringResource(R.string.block_list),
            singleLine = false,
            onDismissRequest = { blockListDialogVisible = false },
            onConfirm = {
                blockListValue = it
                selectedAccount?.id?.let {
                    SyncBlockListPreference.put(it, viewModel, selectedAccount.syncBlockList)
                    blockListDialogVisible = false
                    context.showToast(selectedAccount.syncBlockList.toString())
                }
            },
        )
    }

    if (uiState.clearDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { viewModel.hideClearDialog() },
            title = stringResource(R.string.clear_all_articles),
            text = stringResource(R.string.clear_all_articles_tips),
            confirmLabel = stringResource(R.string.clear),
            onConfirm = {
                selectedAccount?.let {
                    viewModel.clear(it) {
                        viewModel.hideClearDialog()
                        context.showToastLong(context.getString(R.string.clear_all_articles_toast))
                    }
                }
            },
            dismissLabel = stringResource(R.string.cancel),
        )
    }

    if (uiState.deleteDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { viewModel.hideDeleteDialog() },
            title = stringResource(R.string.delete_account),
            text = stringResource(R.string.delete_account_tips),
            confirmLabel = stringResource(R.string.delete),
            onConfirm = {
                selectedAccount?.id?.let {
                    viewModel.delete(it) {
                        onBack()
                        context.showToastLong(context.getString(R.string.delete_account_toast))
                    }
                }
            },
            dismissLabel = stringResource(R.string.cancel),
        )
    }
}

private fun subscriptionOPMLFileLauncher(
    context: Context,
    launcher: ManagedActivityResultLauncher<String, Uri?>,
) {
    launcher.launch(
        "Read-You-" +
            "${context.getCurrentVersion()}-subscription-" +
            "${Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH)}.opml"
    )
}
