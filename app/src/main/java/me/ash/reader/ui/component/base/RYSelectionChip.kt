package me.ash.reader.ui.component.base

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.FilterChip
import dev.sargunv.ink.legacy.FilterChipDefaults
import dev.sargunv.ink.legacy.Icon
import dev.sargunv.ink.legacy.Text

/** A filter chip; [selectedIcon] appears instantly while [selected]. */
@Composable
fun RYSelectionChip(
    content: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    shape: Shape = FilterChipDefaults.shape,
    selectedIcon: @Composable (() -> Unit)? = {
        Icon(
            modifier = Modifier.size(FilterChipDefaults.IconSize),
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
        )
    },
    onClick: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    FilterChip(
        modifier = modifier.defaultMinSize(minHeight = 36.dp),
        selected = selected,
        interactionSource = interactionSource,
        enabled = enabled,
        shape = shape,
        onClick = {
            focusManager.clearFocus()
            onClick()
        },
        label = { Text(content, modifier = Modifier.padding(horizontal = 4.dp)) },
        leadingIcon = if (selected) selectedIcon else null,
    )
}

@Preview
@Composable
private fun RYSelectionChipPreview() {
    Column {
        var selected by remember { mutableStateOf(false) }
        RYSelectionChip(content = "Test", selected = selected, onClick = { selected = !selected })
    }
}
