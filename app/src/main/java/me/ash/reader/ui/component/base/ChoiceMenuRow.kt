package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd

/**
 * A settings row that ends in its current [value] and a chevron-down, and opens an anchored menu of
 * values (Paper's value row, Kobo's dropdown): the menu hangs from the row's rule end, overlapping
 * its bottom by 6 dp, with a check on the current value. This replaces upstream's radio choice
 * dialog: pass the same [RadioDialogOption]s; choosing one calls its `onClick` and closes the menu.
 *
 * ```
 * ChoiceMenuRow(
 *     title = stringResource(R.string.sync_interval),
 *     options = SyncIntervalPreference.values.map {
 *         RadioDialogOption(text = it.toDesc(context), selected = it == syncInterval) {
 *             it.put(context, scope)
 *         }
 *     },
 * )
 * ```
 *
 * For a menu with more than plain choices ("New group…" under a list of groups), use
 * [ValueMenuRow]. For options that each need a line of explanation, use [ChoicePage]. A choice
 * between two values is a switch, not a menu ("Justify text", not "Alignment: Left").
 *
 * @param title the setting's name.
 * @param options the values, one of them selected.
 * @param value the text at the row's end; by default the selected option's text.
 * @param description a line under the title, if the value needs explaining.
 * @param enabled whether the row can be tapped; a disabled row says why in [disabledReason].
 * @param showHairline whether to draw the hairline under the row (false for a section's last row).
 */
@Composable
fun ChoiceMenuRow(
    title: String,
    options: List<RadioDialogOption>,
    modifier: Modifier = Modifier,
    value: String = options.firstOrNull { it.selected }?.text.orEmpty(),
    description: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    showHairline: Boolean = true,
) {
    ValueMenuRow(
        title = title,
        value = value,
        modifier = modifier,
        description = description,
        enabled = enabled,
        disabledReason = disabledReason,
        showHairline = showHairline,
    ) { dismiss ->
        options.forEach { option ->
            ChoiceMenuItem(
                text = option.text,
                selected = option.selected,
                onClick = {
                    dismiss()
                    option.onClick()
                },
            )
        }
    }
}

/**
 * A settings row that ends in its current [value] and a chevron-down, and opens [menu] anchored
 * below it at the row's rule end ([MenuAnchor.BelowValueRowAtRuleEnd]). Fill the menu with ink's
 * `ChoiceMenuItem`s (a check on the current value), and `MenuDivider` and `MenuItem`s for anything
 * else ("New group…"); call `dismiss` in each item's `onClick`. See [ChoiceMenuRow] for plain
 * choices.
 */
@Composable
fun ValueMenuRow(
    title: String,
    value: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    enabled: Boolean = true,
    disabledReason: String? = null,
    showHairline: Boolean = true,
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val dismiss = { expanded = false }
    Box(modifier) {
        SettingsRow(
            title = title,
            onClick = { expanded = true },
            description = description,
            end = SettingsRowEnd.Value(value),
            enabled = enabled,
            disabledReason = disabledReason,
            showHairline = showHairline,
        )
        Menu(
            expanded = expanded,
            onDismissRequest = dismiss,
            anchor = MenuAnchor.BelowValueRowAtRuleEnd,
        ) {
            menu(dismiss)
        }
    }
}
