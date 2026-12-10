package me.ash.reader.ui.page.home.feeds

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRowDefaults
import me.ash.reader.domain.model.group.Group
import me.ash.reader.ui.component.menu.LongPressMenuBox

/**
 * A group in the feeds home's contents (Paper's foldable group, Reeder's sources): a chevron at the
 * start on its own target that folds and unfolds it ([onExpanded]), the name that opens it
 * ([groupOnClick]), and its [count]. A folded group, or one with no feeds to show, closes itself
 * with a hairline ([showHairline]); otherwise its last feed does.
 *
 * A long-press keeps the row inverted and hangs [menu] from it ([onLongClick] runs first, to select
 * the group for the menu's actions). Without a [menu] the row has no long-press.
 */
@Composable
fun GroupItem(
    group: Group,
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
    count: Int = 0,
    hasFeeds: Boolean = true,
    showHairline: Boolean = !isExpanded || !hasFeeds,
    onExpanded: () -> Unit = {},
    onLongClick: () -> Unit = {},
    groupOnClick: () -> Unit = {},
    menu: (@Composable ColumnScope.(dismiss: () -> Unit) -> Unit)? = null,
) {
    if (menu == null) {
        ContentsGroup(
            name = group.name,
            expanded = isExpanded,
            onExpandedChange = { onExpanded() },
            onClick = groupOnClick,
            modifier = modifier,
            count = count,
            showHairline = showHairline,
        )
        return
    }
    LongPressMenuBox(
        modifier = modifier,
        anchor = ContentsRowDefaults.menuAnchor(),
        menu = menu,
    ) { selected, openMenu ->
        ContentsGroup(
            name = group.name,
            expanded = isExpanded,
            onExpandedChange = { onExpanded() },
            onClick = groupOnClick,
            count = count,
            showHairline = showHairline,
            inverted = selected,
            onLongClick = {
                onLongClick()
                openMenu()
            },
        )
    }
}
