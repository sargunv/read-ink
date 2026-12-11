package me.ash.reader.ui.page.home.feeds.subscribe

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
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
import dev.sargunv.ink.DialogRow
import dev.sargunv.ink.DialogRowEnd
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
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
 * 2. The feed found: its name and its group (a value row with a menu, which ends in "New
 *    group…"), then "Cancel" and "Subscribe". Its reading switches (full text, open in browser,
 *    notifications) are on the feed's settings page, as Paper puts per-feed switches (3.4).
 * 3. From "New group…": a field for the group's name, then "Cancel" (back to step 2) and "Create
 *    group". Back does the same.
 *
 * The box never resizes between steps (Paper 7): its content is as tall as the tallest step from
 * the start, so a step change redraws only the box.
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
        // Back from the new group step goes back to the feed found.
        onDismissRequest = if (creatingGroup) onCancelNewGroup else onDismissRequest,
        dismissOnClickOutside = false,
        title = {
            Text(
                text = stringResource(
                    if (creatingGroup) R.string.read_ink_feeds_new_group else R.string.subscribe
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
                        Text(stringResource(R.string.read_ink_feeds_create_group))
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
                                if (state is SubscribeState.Fetching) R.string.read_ink_feeds_finding
                                else R.string.read_ink_feeds_find_feed
                            )
                        )
                    }
                }
            }
        },
    ) {
        StepContent(reserve = { TallestStep() }) {
            when {
                creatingGroup -> {
                    RYTextField2(
                        state = newGroupState,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = stringResource(R.string.read_ink_feeds_group_name),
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
                    )
                }

                state is SubscribeState.Input -> {
                    RYTextField2(
                        state = state.linkState,
                        modifier = Modifier.fillMaxWidth(),
                        readOnly = state is SubscribeState.Fetching,
                        placeholder = stringResource(R.string.read_ink_feeds_subscribe_placeholder),
                        help = stringResource(R.string.read_ink_feeds_subscribe_help),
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
}

/**
 * Lays out [content] at least as tall as [reserve], which is measured but never drawn, so a dialog
 * whose steps change keeps one size.
 */
@Composable
private fun StepContent(
    reserve: @Composable () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shownContent = @Composable { Column(content = content) }
    Layout(contents = listOf(reserve, shownContent)) { (reserved, shown), constraints ->
        val loose = constraints.copy(minHeight = 0)
        val reservedHeight = reserved.maxOfOrNull { it.measure(loose).height } ?: 0
        val placeables = shown.map { it.measure(loose) }
        val width = placeables.maxOfOrNull { it.width } ?: constraints.minWidth
        val height = maxOf(reservedHeight, placeables.maxOfOrNull { it.height } ?: 0)
            .coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(width, height) { placeables.forEach { it.place(0, 0) } }
    }
}

/**
 * The tallest step, the feed found, with stand-in text: what [StepContent] reserves. The address
 * step with a two-line error is shorter.
 */
@Composable
private fun TallestStep() {
    Column {
        RYTextField2(
            state = remember { TextFieldState("Feed") },
            modifier = Modifier.fillMaxWidth(),
            label = stringResource(R.string.name),
            autoFocus = false,
        )
        Spacer(modifier = Modifier.height(ConfigureRowSpacing))
        DialogRow(title = stringResource(R.string.read_ink_feeds_group), onClick = {}, end = DialogRowEnd.Value("Group"))
    }
}

/** The space between the feed's name and its group. */
private val ConfigureRowSpacing = 12.dp

@Composable
private fun ImportOpmlLink(onClick: () -> Unit) {
    val link = stringResource(R.string.read_ink_feeds_import_opml_link)
    val sentence = stringResource(R.string.read_ink_feeds_import_opml_sentence, LinkPlaceholder)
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
) {
    RYTextField2(
        state = nameState,
        modifier = Modifier.fillMaxWidth(),
        label = stringResource(R.string.name),
        autoFocus = false,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
    )
    Spacer(modifier = Modifier.height(ConfigureRowSpacing))
    DialogValueRow(
        title = stringResource(R.string.read_ink_feeds_group),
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
}

/**
 * A value row inside a dialog: the setting's name, its value and a chevron-down, opening a menu of
 * values that hangs from the row's end.
 */
@Composable
private fun DialogValueRow(
    title: String,
    value: String,
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        DialogRow(
            title = title,
            onClick = { expanded = true },
            end = DialogRowEnd.Value(value),
        )
        Menu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            anchor = MenuAnchor.BelowValueRowAtEnd,
        ) {
            menu { expanded = false }
        }
    }
}


