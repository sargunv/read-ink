package me.ash.reader.ui.component.menu

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor

/**
 * A row with a long-press action menu (Kindle's long-press on a book, reMarkable's selected file):
 * while the menu is open the row stays inverted, and the menu hangs from the bottom of the row's
 * inverted block at [anchor], its start edge on the block's start edge, so the two read as one
 * shape. This replaces upstream's bottom sheets ([me.ash.reader.ui.component.base.BottomDrawer])
 * and the article row's dropdown ([AnimatedDropdownMenu]).
 *
 * [row] gets whether it is `selected` (pass it as the row's `inverted`) and `openMenu` (pass it as
 * the row's `onLongClick`). [menu] gets `dismiss`; call it in each item's `onClick` before acting.
 * Menus have no icons; an item that opens another step ends in "…", and a `MenuDivider` sets the
 * page link ("Feed settings") apart.
 *
 * ```
 * LongPressMenuBox(
 *     anchor = ContentsRowDefaults.menuAnchor(nested = true, last = isLast),
 *     menu = { dismiss ->
 *         MenuItem(stringResource(R.string.rename_ellipsis), onClick = { dismiss(); rename() })
 *         MenuDivider()
 *         MenuItem(stringResource(R.string.feed_settings), onClick = { dismiss(); openSettings() })
 *     },
 * ) { selected, openMenu ->
 *     ContentsRow(name, onClick, nested = true, last = isLast, inverted = selected, onLongClick = openMenu)
 * }
 * ```
 *
 * Use `ContentsRowDefaults.menuAnchor(nested, last)` for feeds and groups, and the default
 * `MenuAnchor.BelowRowAtBlockStart()` for article and settings rows.
 *
 * @param anchor where the menu hangs from the row.
 * @param modifier the [Modifier] for the box around the row.
 * @param menu the menu's items.
 * @param row the row.
 */
@Composable
fun LongPressMenuBox(
    modifier: Modifier = Modifier,
    anchor: MenuAnchor = MenuAnchor.BelowRowAtBlockStart(),
    menu: @Composable ColumnScope.(dismiss: () -> Unit) -> Unit,
    row: @Composable (selected: Boolean, openMenu: () -> Unit) -> Unit,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val dismiss = { expanded = false }
    Box(modifier) {
        row(expanded) { expanded = true }
        Menu(expanded = expanded, onDismissRequest = dismiss, anchor = anchor) { menu(dismiss) }
    }
}
