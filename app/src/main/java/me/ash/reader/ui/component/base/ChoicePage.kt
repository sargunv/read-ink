package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState

/** One option of a [ChoicePage]: its [title], the line that explains it, and what choosing does. */
@Immutable
data class ChoicePageOption(
    val title: String,
    val description: String? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit = {},
)

/**
 * A page of options that each need a line of explanation (Kindle's sub-page of choices, such as the
 * article renderer): a back arrow and [title] in the top bar, an optional [note] in `ink2`, then
 * one row per option with its description and a radio at the end, with no hairlines between them.
 * Choosing an option calls its `onClick`; the page stays open, so the reader sees the radio move.
 *
 * Use it only where options need explaining. Plain values belong in an anchored menu
 * ([ChoiceMenuRow]), and a list of named choices on a page with a check at the end (the typeface
 * list) is `SettingsRow(end = SettingsRowEnd.Check(selected), showHairline = false)` rows.
 */
@Composable
fun ChoicePage(
    title: String,
    onBack: () -> Unit,
    options: List<ChoicePageOption>,
    modifier: Modifier = Modifier,
    note: String? = null,
) {
    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)
    RYScaffold(
        modifier = modifier,
        pagedState = pagedState,
        title = title,
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().einkScrollCleanup(listState).paged(pagedState),
            state = listState,
        ) {
            if (note != null) item { Tips(text = note) }
            items(options) { option ->
                SettingsRow(
                    title = option.title,
                    onClick = option.onClick,
                    description = option.description,
                    end = SettingsRowEnd.Radio(option.selected),
                    showHairline = false,
                )
            }
            item { Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars)) }
        }
    }
}
