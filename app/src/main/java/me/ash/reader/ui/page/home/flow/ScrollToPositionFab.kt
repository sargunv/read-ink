package me.ash.reader.ui.page.home.flow

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.FloatingActionButton
import dev.sargunv.ink.legacy.Icon

@Composable
fun ScrollToLastReadFab(visible: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (visible) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.padding(bottom = 12.dp),
            shape = CircleShape,
        ) {
            Icon(Icons.Rounded.ArrowDownward, null)
        }
    }
}


@Composable
fun ScrollToTopFab(visible: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    if (visible) {
        FloatingActionButton(
            onClick = onClick,
            modifier = modifier.padding(bottom = 12.dp),
            shape = CircleShape,
        ) {
            Icon(Icons.Rounded.ArrowUpward, null)
        }
    }
}
