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
 * A bottom sheet shown while [drawerState] is visible, above [content]. Open and close it with
 * [SheetState.show] and [SheetState.hide]. It appears at full height instantly and closes when the
 * user taps outside of it or presses back.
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
