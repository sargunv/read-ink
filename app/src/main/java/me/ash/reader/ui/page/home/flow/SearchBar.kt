package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Rule
import dev.sargunv.ink.SearchField
import dev.sargunv.ink.pixelSnap
import dev.sargunv.ink.rowBoundary
import kotlinx.coroutines.flow.drop

/**
 * Search in the article list, in the tabs' slot under the top bar so that opening it moves nothing
 * else (Paper's search): a search field on the gutter, as tall as the tabs and on the same 2 px
 * rule. There is no close button inside it; the page's top bar shows "Done" instead.
 *
 * The field takes focus when it appears, and [onValueChange] is called as the query changes.
 *
 * @param value the query to start with.
 */
@Composable
fun SearchBar(
    value: String,
    placeholder: String = "",
    focusRequester: FocusRequester = remember { FocusRequester() },
    onValueChange: (String) -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val state = rememberTextFieldState(value)

    LaunchedEffect(state) {
        snapshotFlow { state.text.toString() }.drop(1).collect { onValueChange(it) }
    }
    LaunchedEffect(focusRequester) { focusRequester.requestFocus() }

    // The tabs' box: their height, rounded up to whole pixels, over their rule.
    Column(Modifier.fillMaxWidth().background(InkTheme.colors.paper).rowBoundary()) {
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .pixelSnap(InkTheme.size.tabs)
                    .padding(horizontal = InkTheme.space.gutter),
            contentAlignment = Alignment.CenterStart,
        ) {
            SearchField(
                state = state,
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                placeholder = placeholder,
                onKeyboardAction = { focusManager.clearFocus() },
            )
        }
        Rule()
    }
}
