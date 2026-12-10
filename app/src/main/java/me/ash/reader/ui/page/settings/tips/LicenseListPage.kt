package me.ash.reader.ui.page.settings.tips

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Star
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.util.withContext as withAndroidContext
import dev.sargunv.ink.legacy.HorizontalDivider
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.Surface
import dev.sargunv.ink.legacy.Text
import dev.sargunv.ink.legacy.TextButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.ext.openURL

@Composable
fun LicenseListPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val libraries by produceState(emptyList<Library>()) {
        value = withContext(Dispatchers.IO) {
            Libs.Builder().withAndroidContext(context).build().libraries
        }
    }
    var selectedLibrary by remember { mutableStateOf<Library?>(null) }

    RYScaffold(
        containerColor = InkTheme.colors.background,
        navigationIcon = {
            FeedbackIconButton(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                tint = InkTheme.colors.onSurface,
                onClick = onBack
            )
        },
        actions = {
            FeedbackIconButton(
                modifier = Modifier.size(20.dp),
                imageVector = Icons.Rounded.Star,
                contentDescription = stringResource(R.string.open_source_licenses),
                tint = InkTheme.colors.onSurface
            ) {
                context.openURL(
                    url = context.getString(R.string.github_link) + "/blob/main/LICENSE",
                    openLink = OpenLinkPreference.AutoPreferCustomTabs,
                )
            }
        },
        content = {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = WindowInsets(0, 0, 0, 24)
                    .add(WindowInsets.navigationBars)
                    .asPaddingValues(),
            ) {
                items(libraries, key = { it.uniqueId }) { library ->
                    LibraryItem(library) {
                        if (library.licenses.any { !it.licenseContent.isNullOrBlank() }) {
                            selectedLibrary = library
                        } else {
                            library.website?.let {
                                context.openURL(it, OpenLinkPreference.AutoPreferCustomTabs)
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        },
    )

    LicenseDialog(library = selectedLibrary, onDismissRequest = { selectedLibrary = null })
}

@Composable
private fun LibraryItem(library: Library, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                modifier = Modifier.weight(1f),
                text = library.name,
                style = InkTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            library.artifactVersion?.let {
                Text(
                    modifier = Modifier.padding(start = 8.dp),
                    text = it,
                    style = InkTheme.typography.bodyMedium,
                    color = InkTheme.colors.onSurfaceVariant,
                )
            }
        }
        val author = library.developers.mapNotNull { it.name }.joinToString(", ")
            .ifBlank { library.organization?.name.orEmpty() }
        if (author.isNotBlank()) {
            Text(
                text = author,
                style = InkTheme.typography.bodyMedium,
                color = InkTheme.colors.onSurfaceVariant,
            )
        }
        if (library.licenses.isNotEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                library.licenses.forEach { license ->
                    Surface(
                        shape = InkTheme.shapes.small,
                        border = BorderStroke(1.dp, InkTheme.colors.outline),
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            text = license.name,
                            style = InkTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LicenseDialog(library: Library?, onDismissRequest: () -> Unit) {
    RYDialog(
        modifier = Modifier.padding(vertical = 48.dp),
        visible = library != null,
        onDismissRequest = onDismissRequest,
        title = { Text(text = library?.name.orEmpty()) },
        text = {
            SelectionContainer {
                Text(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    text = library?.licenses
                        ?.mapNotNull { it.licenseContent?.takeIf(String::isNotBlank) }
                        ?.joinToString("\n\n")
                        .orEmpty(),
                    style = InkTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(R.string.close))
            }
        },
    )
}
