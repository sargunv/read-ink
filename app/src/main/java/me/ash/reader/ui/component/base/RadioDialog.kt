package me.ash.reader.ui.component.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.Dialog
import dev.sargunv.ink.Text

/**
 * Upstream's radio choice dialog, kept so upstream changes that call it still compile; Read Ink
 * itself no longer calls it. Paper has no choice dialog: a value row opens an anchored menu of its
 * values with a check on the current one ([ChoiceMenuRow], which takes the same
 * [RadioDialogOption]s), or a [ChoicePage] where every option needs a line of explanation. Should
 * a merge bring a call back, this shows the options as checked choices in a Paper dialog; replace
 * it with one of those.
 */
@Composable
fun RadioDialog(
    modifier: Modifier = Modifier,
    visible: Boolean = false,
    title: String = "",
    description: String? = null,
    options: List<RadioDialogOption> = emptyList(),
    onDismissRequest: () -> Unit = {},
) {
    if (!visible) return
    Dialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        title = { Text(text = title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        body = description?.let { { Text(text = it) } },
    ) {
        options.forEach { option ->
            ChoiceMenuItem(
                text = option.text,
                selected = option.selected,
                onClick = {
                    option.onClick()
                    onDismissRequest()
                },
            )
        }
    }
}

/**
 * One option of a choice: its [text], whether it is [selected], and what choosing it does. Used by
 * [ChoiceMenuRow] (and the legacy [RadioDialog]). [style] is ignored: menu items are set in
 * Paper's item role.
 */
@Immutable
data class RadioDialogOption(
    val text: String = "",
    val style: TextStyle? = null,
    val selected: Boolean = false,
    val onClick: () -> Unit = {},
)
