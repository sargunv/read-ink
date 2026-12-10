package me.ash.reader.ui.page.home.feeds.subscribe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.Button
import dev.sargunv.ink.Dialog
import dev.sargunv.ink.DialogDefaults
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.Switch
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.pixelSnap
import me.ash.reader.R
import me.ash.reader.ui.component.base.RYTextField2
import me.ash.reader.ui.ext.MimeType
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.page.home.feeds.drawer.feed.GroupChoiceMenuItems

/**
 * The subscribe dialog (Paper's `10-dialog-subscribe`, Kindle's tutorial dialog): one box whose
 * content changes in place, never a second dialog on top.
 *
 * 1. A field for a site or feed address, its help line, a link to import an OPML file instead, and
 *    "Cancel" and "Find feed". While searching, the button keeps its place as a disabled
 *    "Finding…".
 * 2. The feed found: its name, its group (a value row with a menu, which ends in "New group…"),
 *    and the reading switches, then "Cancel" and "Subscribe".
 * 3. From "New group…": a field for the group's name, then "Cancel" (back to step 2) and "Create
 *    group".
 */
@Composable
fun SubscribeDialog(
    subscribeViewModel: SubscribeViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    val subscribeUiState = subscribeViewModel.subscribeUiState.collectAsStateValue()
    val subscribeState = subscribeViewModel.subscribeState.collectAsStateValue()

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) {
        it?.let { uri ->
            context.contentResolver.openInputStream(uri)?.let { inputStream ->
                subscribeViewModel.importFromInputStream(inputStream)
            }
        }
    }

    if (subscribeState is SubscribeState.Visible) {

        DisposableEffect(Unit) {
            onDispose {
                subscribeViewModel.cancelSearch()
            }
        }

        val dismiss = {
            focusManager.clearFocus()
            subscribeViewModel.hideDrawer()
        }

        SubscribeDialogBox(
            state = subscribeState,
            newGroupStep = subscribeUiState.newGroupDialogVisible,
            showImportOpml = subscribeViewModel.rssService.get().importSubscription,
            onDismissRequest = dismiss,
            onSearch = {
                focusManager.clearFocus()
                subscribeViewModel.searchFeed()
            },
            onImportOpml = {
                focusManager.clearFocus()
                launcher.launch(arrayOf(MimeType.ANY))
                subscribeViewModel.hideDrawer()
            },
            onSelectGroup = { subscribeViewModel.selectedGroup(it) },
            onNewGroup = { subscribeViewModel.showNewGroupDialog() },
            onCancelNewGroup = { subscribeViewModel.hideNewGroupDialog() },
            onCreateGroup = {
                focusManager.clearFocus()
                subscribeViewModel.inputNewGroup(it)
                subscribeViewModel.addNewGroup()
            },
            onToggleFullContent = { subscribeViewModel.toggleParseFullContentPreset() },
            onToggleBrowser = { subscribeViewModel.toggleOpenInBrowserPreset() },
            onToggleNotification = { subscribeViewModel.toggleAllowNotificationPreset() },
            onSubscribe = { name ->
                focusManager.clearFocus()
                if (name.isNotBlank()) {
                    subscribeViewModel.inputNewName(name)
                    subscribeViewModel.renameFeed()
                }
                subscribeViewModel.subscribe()
            },
        )
    }
}

/**
 * The subscribe dialog drawn from its [state]: the address step ([SubscribeState.Input]), the
 * configure step ([SubscribeState.Configure]), or, over the configure step, the [newGroupStep].
 */
@Composable
fun SubscribeDialogBox(
    state: SubscribeState.Visible,
    newGroupStep: Boolean = false,
    showImportOpml: Boolean = false,
    onDismissRequest: () -> Unit = {},
    onSearch: () -> Unit = {},
    onImportOpml: () -> Unit = {},
    onSelectGroup: (groupId: String) -> Unit = {},
    onNewGroup: () -> Unit = {},
    onCancelNewGroup: () -> Unit = {},
    onCreateGroup: (name: String) -> Unit = {},
    onToggleFullContent: () -> Unit = {},
    onToggleBrowser: () -> Unit = {},
    onToggleNotification: () -> Unit = {},
    onSubscribe: (name: String) -> Unit = {},
) {
    val configure = state as? SubscribeState.Configure
    val creatingGroup = configure != null && newGroupStep
    // The feed's name, editable before subscribing; and a new group's name, empty each time.
    val nameState = remember(configure?.feedLink) {
        TextFieldState(configure?.searchedFeed?.title.orEmpty())
    }
    val newGroupState = remember(creatingGroup) { TextFieldState() }
    val canSearch = state is SubscribeState.Idle && state.linkState.text.isNotBlank()

    Dialog(
        onDismissRequest = onDismissRequest,
        dismissOnClickOutside = false,
        title = {
            Text(
                text = stringResource(
                    if (creatingGroup) R.string.ink_feeds_new_group else R.string.subscribe
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        actions = {
            when {
                creatingGroup -> {
                    TextAction(onClick = onCancelNewGroup) { Text(stringResource(R.string.cancel)) }
                    Button(
                        onClick = { onCreateGroup(newGroupState.text.toString()) },
                        enabled = newGroupState.text.isNotBlank(),
                    ) {
                        Text(stringResource(R.string.ink_feeds_create_group))
                    }
                }

                configure != null -> {
                    TextAction(onClick = onDismissRequest) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = { onSubscribe(nameState.text.toString()) }) {
                        Text(stringResource(R.string.subscribe))
                    }
                }

                else -> {
                    TextAction(onClick = onDismissRequest) { Text(stringResource(R.string.cancel)) }
                    Button(onClick = onSearch, enabled = canSearch) {
                        Text(
                            stringResource(
                                if (state is SubscribeState.Fetching) R.string.ink_feeds_finding
                                else R.string.ink_feeds_find_feed
                            )
                        )
                    }
                }
            }
        },
    ) {
        when {
            creatingGroup -> {
                RYTextField2(
                    state = newGroupState,
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = stringResource(R.string.ink_feeds_group_name),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    onKeyboardAction = KeyboardActionHandler {
                        if (newGroupState.text.isNotBlank()) {
                            onCreateGroup(newGroupState.text.toString())
                        }
                    },
                )
            }

            configure != null -> {
                ConfigureStep(
                    state = configure,
                    nameState = nameState,
                    onSelectGroup = onSelectGroup,
                    onNewGroup = onNewGroup,
                    onToggleFullContent = onToggleFullContent,
                    onToggleBrowser = onToggleBrowser,
                    onToggleNotification = onToggleNotification,
                )
            }

            state is SubscribeState.Input -> {
                RYTextField2(
                    state = state.linkState,
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = state is SubscribeState.Fetching,
                    placeholder = stringResource(R.string.ink_feeds_subscribe_placeholder),
                    help = stringResource(R.string.ink_feeds_subscribe_help),
                    errorMessage = (state as? SubscribeState.Idle)?.errorMessage.orEmpty(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Search,
                    ),
                    onKeyboardAction = KeyboardActionHandler { if (canSearch) onSearch() },
                )
                if (showImportOpml) {
                    Spacer(modifier = Modifier.height(DialogDefaults.LinkSpacing))
                    ImportOpmlLink(onClick = onImportOpml)
                }
            }
        }
    }
}

@Composable
private fun ImportOpmlLink(onClick: () -> Unit) {
    val link = stringResource(R.string.ink_feeds_import_opml_link)
    val sentence = stringResource(R.string.ink_feeds_import_opml_sentence, LinkPlaceholder)
    val text = remember(link, sentence) {
        buildAnnotatedString {
            val at = sentence.indexOf(LinkPlaceholder)
            append(sentence.substring(0, at))
            withLink(LinkAnnotation.Clickable(tag = "opml") { onClick() }) { append(link) }
            append(sentence.substring(at + LinkPlaceholder.length))
        }
    }
    InlineLink(text = text, style = DialogDefaults.bodyStyle)
}

/** Stands in for the link in the sentence around it, so translations can place the link. */
private const val LinkPlaceholder = "\u0000"

@Composable
private fun ColumnScope.ConfigureStep(
    state: SubscribeState.Configure,
    nameState: TextFieldState,
    onSelectGroup: (groupId: String) -> Unit,
    onNewGroup: () -> Unit,
    onToggleFullContent: () -> Unit,
    onToggleBrowser: () -> Unit,
    onToggleNotification: () -> Unit,
) {
    RYTextField2(
        state = nameState,
        modifier = Modifier.fillMaxWidth(),
        label = stringResource(R.string.name),
        autoFocus = false,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    )
    Spacer(modifier = Modifier.height(12.dp))
    DialogValueRow(
        title = stringResource(R.string.ink_feeds_group),
        value = state.groups.firstOrNull { it.id == state.selectedGroupId }?.name.orEmpty(),
    ) { dismiss ->
        GroupChoiceMenuItems(
            groups = state.groups,
            selectedGroupId = state.selectedGroupId,
            onSelect = {
                dismiss()
                onSelectGroup(it)
            },
            onNewGroup = {
                dismiss()
                onNewGroup()
            },
        )
    }
    DialogSwitchRow(
        title = stringResource(R.string.ink_feeds_full_article_text),
        checked = state.fullContent,
        onToggle = onToggleFullContent,
    )
    DialogSwitchRow(
        title = stringResource(R.string.open_in_browser),
        checked = state.browser,
        onToggle = onToggleBrowser,
    )
    DialogSwitchRow(
        title = stringResource(R.string.notifications),
        checked = state.notification,
        onToggle = onToggleNotification,
    )
}

/**
 * A value row inside a dialog: the setting's name, its value and a chevron-down, opening a menu of
 * values below it. Ink's value row runs on the page's gutter, which a dialog's padding already
 * gives, so this one spans the dialog's content and draws no hairline.
 */
@Composable
private fun DialogValueRow(
    title: String,
    value: String,
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button) { expanded = true }
                .pixelSnap(InkTheme.size.valueRow),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = title, modifier = Modifier.weight(1f), style = InkTheme.type.item)
            Text(
                text = value,
                modifier = Modifier.widthIn(max = DialogValueMaxWidth),
                style = InkTheme.type.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(imageVector = InkIcons.ChevronDown, contentDescription = null)
        }
        Menu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchor = MenuAnchor.BelowValueRowAtRuleEnd,
        ) {
            menu { expanded = false }
        }
    }
}

/** The widest a dialog value row's value gets before it is ellipsized, leaving room for its name. */
private val DialogValueMaxWidth = 180.dp

/** A switch row inside a dialog: the option's name and a switch; the whole row toggles. */
@Composable
private fun DialogSwitchRow(title: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = { onToggle() })
            .pixelSnap(InkTheme.size.valueRow),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = title, modifier = Modifier.weight(1f), style = InkTheme.type.item)
        Switch(checked = checked, onCheckedChange = null)
    }
}

