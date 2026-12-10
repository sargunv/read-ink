package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.ModalBottomSheet
import dev.sargunv.ink.legacy.SheetState
import dev.sargunv.ink.legacy.rememberModalBottomSheetState

/**
 * A legacy bottom sheet shown while [drawerState] is visible, above [content].
 *
 * Paper has no sheets: options for one thing are a long-press menu
 * ([me.ash.reader.ui.component.menu.LongPressMenuBox]) and, for anything with switches, a page
 * (the feed and group settings pages). Do not use it in ported screens; it goes with the legacy
 * components.
 */
@Composable
fun BottomDrawer(
    modifier: Modifier = Modifier,
    drawerState: SheetState = rememberModalBottomSheetState(),
    sheetContent: @Composable ColumnScope.() -> Unit = {},
    content: @Composable () -> Unit = {},
) {
    content()
    ModalBottomSheet(
        modifier = modifier,
        onDismissRequest = {},
        sheetState = drawerState,
    ) {
        Column(modifier = Modifier.padding(horizontal = 28.dp)) {
            Spacer(modifier = Modifier.height(28.dp))
            sheetContent()
            Spacer(modifier = Modifier.height(28.dp))
        }
    }
}
