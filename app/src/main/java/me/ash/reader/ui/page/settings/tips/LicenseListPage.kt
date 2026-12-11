package me.ash.reader.ui.page.settings.tips

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withContext as withAndroidContext
import dev.sargunv.ink.Dialog
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LoadingLine
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.openURL

/**
 * The open source libraries Read Ink is built with, one row each (name and version; authors and
 * licenses under it). A row opens the library's license text in a dialog, or its website when the
 * license text is not bundled. Read Ink's own license is a row on the About page.
 */
@Composable
fun LicenseListPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val libraries by produceState<List<Library>?>(null) {
        value = withContext(Dispatchers.IO) {
            Libs.Builder().withAndroidContext(context).build().libraries
        }
    }
    var selectedLibrary by remember { mutableStateOf<Library?>(null) }
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.open_source_licenses),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
            state = listState,
        ) {
            val list = libraries
            if (list == null) {
                item { LoadingLine(text = stringResource(R.string.loading)) }
            } else {
                itemsIndexed(list, key = { _, it -> it.uniqueId }) { index, library ->
                    LibraryItem(library, showHairline = index < list.lastIndex) {
                        if (library.licenses.any { !it.licenseContent.isNullOrBlank() }) {
                            selectedLibrary = library
                        } else {
                            library.website?.let {
                                context.openURL(it, OpenLinkPreference.AutoPreferCustomTabs)
                            }
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    selectedLibrary?.let {
        LicenseDialog(library = it, onDismissRequest = { selectedLibrary = null })
    }
}

@Composable
private fun LibraryItem(library: Library, showHairline: Boolean, onClick: () -> Unit) {
    val author = library.developers.mapNotNull { it.name }.joinToString(", ")
        .ifBlank { library.organization?.name.orEmpty() }
    val details = listOfNotNull(
        library.artifactVersion,
        author.ifBlank { null },
        library.licenses.joinToString(", ") { it.name }.ifBlank { null },
    )
    SettingsRow(
        title = library.name,
        onClick = onClick,
        description = details.joinToString(" · ").ifBlank { null },
        end = SettingsRowEnd.Chevron,
        showHairline = showHairline,
    )
}

/**
 * A library's license text. Ink's dialog scrolls a body taller than the screen between its title
 * and its foot, so the text has no scroll of its own.
 */
@Composable
private fun LicenseDialog(library: Library, onDismissRequest: () -> Unit) {
    Dialog(
        onDismissRequest = onDismissRequest,
        title = { Text(text = library.name) },
        body = {
            SelectionContainer {
                Text(
                    text = library.licenses
                        .mapNotNull { it.licenseContent?.takeIf(String::isNotBlank) }
                        .joinToString("\n\n"),
                    style = InkTheme.type.meta,
                )
            }
        },
        actions = {
            TextAction(onClick = onDismissRequest) { Text(text = stringResource(R.string.close)) }
        },
    )
}
