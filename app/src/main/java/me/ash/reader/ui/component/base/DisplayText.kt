package me.ash.reader.ui.component.base

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text
import me.ash.reader.ui.interaction.alphaIndicationClickable

/**
 * Upstream's large page heading. Paper has none: a page's title is in its top bar
 * (`RYScaffold(title = ...)`), and the home masthead is a `TopBarMasthead`. Remove calls to this
 * when porting a page; until then it draws the title in Paper's title role.
 */
@Composable
fun DisplayText(
    modifier: Modifier = Modifier,
    text: String,
    desc: String,
    onTextClick: (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .alphaIndicationClickable(enabled = onTextClick != null) { onTextClick?.invoke() }
                .padding(start = 24.dp, top = 24.dp, end = 24.dp, bottom = 16.dp)
    ) {
        Text(
            text = text,
            style = InkTheme.type.title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        RYExtensibleVisibility(visible = desc.isNotEmpty()) {
            Text(
                text = desc,
                style = InkTheme.type.source,
                color = InkTheme.colors.ink2,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
