package me.ash.reader.ui.page.settings.troubleshooting

import android.content.ClipData
import android.content.Context
import android.net.Uri
import androidx.activity.compose.ManagedActivityResultLauncher
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.work.WorkInfo
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.ConfirmDialog
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import java.util.Date
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.domain.data.Log
import me.ash.reader.domain.service.SyncWorker.Companion.ONETIME_WORK_TAG
import me.ash.reader.domain.service.SyncWorker.Companion.PERIODIC_WORK_TAG
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.DateFormat
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.ext.toString

/**
 * Troubleshooting: where to report a bug, importing and exporting the app's preferences, the state
 * of background sync, and the last sync errors. Rows that open something end in a chevron; the
 * rest are status, with help in `ink2` where a row needs it.
 */
@Composable
fun TroubleshootingPage(onBack: () -> Unit, viewModel: TroubleshootingViewModel = hiltViewModel()) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val hapticFeedback = LocalHapticFeedback.current
    val uiState = viewModel.troubleshootingUiState.collectAsStateValue()
    var byteArray by remember { mutableStateOf(ByteArray(0)) }
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    val syncLogList = remember { mutableStateListOf<Log>() }

    LaunchedEffect(viewModel) { viewModel.getSyncLogs().let { syncLogList.addAll(it) } }

    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MimeType.JSON)) {
            result ->
            viewModel.exportPreferencesAsJSON(context) { byteArray ->
                result?.let { uri ->
                    context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                        outputStream.write(byteArray)
                    }
                }
            }
        }

    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
            it?.let { uri ->
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    byteArray = inputStream.readBytes()
                    viewModel.tryImport(context, byteArray)
                }
            }
        }

    val onetimeWorkerInfos =
        viewModel.workManager
            .getWorkInfosByTagFlow(ONETIME_WORK_TAG)
            .collectAsStateValue(emptyList())

    val periodicWorkerInfos =
        viewModel.workManager
            .getWorkInfosByTagFlow(PERIODIC_WORK_TAG)
            .collectAsStateValue(emptyList())

    val workerInfos = onetimeWorkerInfos + periodicWorkerInfos

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.troubleshooting),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
            state = listState,
        ) {
            item {
                SectionHeading(
                    text = stringResource(R.string.help),
                    contentPadding = SectionHeadingDefaults.FirstContentPadding,
                )
                SettingsRow(
                    title = stringResource(R.string.bug_report),
                    onClick = {
                        context.openURL(
                            resources.getString(R.string.issue_tracer_url),
                            OpenLinkPreference.AutoPreferCustomTabs,
                        )
                    },
                    description =
                        stringResource(R.string.issue_tracer_url).removePrefix("https://"),
                    end = SettingsRowEnd.Chevron,
                    showHairline = false,
                )
            }
            item {
                SectionHeading(text = stringResource(R.string.app_preferences))
                // Both open the system's file picker.
                SettingsRow(
                    title = stringResource(R.string.import_from_json),
                    onClick = { importLauncher.launch(arrayOf(MimeType.ANY)) },
                    end = SettingsRowEnd.Chevron,
                )
                SettingsRow(
                    title = stringResource(R.string.export_as_json),
                    onClick = { preferenceFileLauncher(context, exportLauncher) },
                    end = SettingsRowEnd.Chevron,
                    showHairline = false,
                )
            }
            item {
                SectionHeading(text = stringResource(R.string.read_ink_troubleshooting_background_sync))
                if (workerInfos.isEmpty()) {
                    Tips(text = stringResource(R.string.read_ink_troubleshooting_no_background_sync))
                }
            }
            itemsIndexed(workerInfos) { index, info ->
                WorkInfo(
                    tags = info.tags,
                    state = info.state,
                    nextScheduledMillis = info.nextScheduleTimeMillis,
                    showHairline = index < workerInfos.lastIndex,
                )
            }
            if (syncLogList.isNotEmpty()) {
                item {
                    SectionHeading(text = stringResource(R.string.read_ink_troubleshooting_sync_errors))
                    Tips(text = stringResource(R.string.read_ink_troubleshooting_sync_errors_help))
                }
                itemsIndexed(syncLogList) { index, log ->
                    SyncLogItem(log = log, showHairline = index < syncLogList.lastIndex)
                }
                item {
                    Box(modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)) {
                        Button(
                            onClick = {
                                viewModel.clearSyncLogs()
                                syncLogList.clear()
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.Confirm)
                            },
                            kind = ButtonKind.Secondary,
                        ) {
                            Text(stringResource(R.string.clear))
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    if (uiState.warningDialogVisible) {
        ConfirmDialog(
            onDismissRequest = { viewModel.hideWarningDialog() },
            title = stringResource(R.string.import_from_json),
            text = stringResource(R.string.invalid_json_file_warning),
            confirmLabel = stringResource(R.string.confirm),
            onConfirm = {
                viewModel.hideWarningDialog()
                viewModel.importPreferencesFromJSON(context, byteArray)
            },
            dismissLabel = stringResource(R.string.cancel),
        )
    }
}

private fun preferenceFileLauncher(
    context: Context,
    launcher: ManagedActivityResultLauncher<String, Uri?>,
) {
    launcher.launch(
        "Read-You-" +
            "${context.getCurrentVersion()}-settings-" +
            "${Date().toString(DateFormat.YYYY_MM_DD_DASH_HH_MM_SS_DASH)}.json"
    )
}

/** A background sync job and its state, as a status row: it cannot be tapped. */
@Composable
fun WorkInfo(
    tags: Set<String>,
    state: WorkInfo.State,
    nextScheduledMillis: Long,
    modifier: Modifier = Modifier,
    showHairline: Boolean = true,
) {
    val periodic = tags.contains(PERIODIC_WORK_TAG)
    val stateName = state.name.lowercase().replaceFirstChar { it.uppercase() }
    val date = remember(nextScheduledMillis) {
        Date(nextScheduledMillis).toString(DateFormat.YYYY_MM_DD_HH_MM_SS)
    }
    SettingsRow(
        title =
            stringResource(
                if (periodic) {
                    R.string.read_ink_troubleshooting_periodic_sync
                } else {
                    R.string.read_ink_troubleshooting_onetime_sync
                }
            ),
        onClick = null,
        modifier = modifier,
        description =
            if (periodic && state != WorkInfo.State.FAILED) {
                stringResource(R.string.read_ink_troubleshooting_next_sync, stateName, date)
            } else {
                stateName
            },
        showHairline = showHairline,
    )
}

/** A sync error: its file name and the first lines of its log. Tapping copies the whole log. */
@Composable
fun SyncLogItem(log: Log, modifier: Modifier = Modifier, showHairline: Boolean = true) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val excerpt = remember(log.content) {
        log.content.lineSequence().take(SYNC_LOG_EXCERPT_LINES).joinToString("\n")
    }
    SettingsRow(
        title = log.fileName,
        onClick = {
            scope.launch {
                clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(log.fileName, log.content)))
            }
        },
        modifier = modifier,
        description = excerpt,
        showHairline = showHairline,
    )
}

private const val SYNC_LOG_EXCERPT_LINES = 5
