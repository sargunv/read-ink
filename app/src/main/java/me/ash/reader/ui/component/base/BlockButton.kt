package me.ash.reader.ui.component.base

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.Text

/** A segment of a [BlockRadioButton]: outlined when unselected, inverted when [selected]. */
@Composable
fun BlockButton(
    modifier: Modifier = Modifier,
    text: String = "",
    selected: Boolean = false,
    containerColor: Color = InkTheme.colors.surface,
    selectedContainerColor: Color = InkTheme.colors.primary,
    contentColor: Color = InkTheme.colors.onSurface,
    selectedContentColor: Color = InkTheme.colors.onPrimary,
    textStyle: TextStyle = InkTheme.typography.labelLarge,
    onClick: () -> Unit = {},
) {
    val shape = InkTheme.shapes.medium
    Column(
        modifier = modifier
            .height(56.dp)
            .clip(shape)
            .background(if (selected) selectedContainerColor else containerColor)
            .border(1.dp, InkTheme.colors.outline, shape)
            // A segment of a single choice: announce it as a radio button and its selection.
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 5.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = textStyle.copy(
                textAlign = TextAlign.Center,
            ),
            color = if (selected) selectedContentColor else contentColor,
        )
    }
}
