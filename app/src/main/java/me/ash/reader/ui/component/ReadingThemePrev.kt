package me.ash.reader.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text
import me.ash.reader.infrastructure.preference.LocalReadingImageHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.ReadingThemePreference

/**
 * A thumbnail of a reading theme preset: its name over gray bars that stand for the meta line,
 * a paragraph, an image and a footer, laid out as the preset sets an article. The chosen preset
 * has a 2 px ink border, the others a hairline.
 *
 * Paper's Reading view replaces the presets with a live specimen, so nothing calls this; it is
 * kept, drawn with Paper's tokens (square corners, no tonal colors), for upstream's call sites.
 */
@Composable
fun ReadingThemePrev(
    selected: ReadingThemePreference = ReadingThemePreference.MaterialYou,
    theme: ReadingThemePreference = ReadingThemePreference.MaterialYou,
    onClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val colors = InkTheme.colors
    val stroke = InkTheme.stroke
    val isSelected = selected == theme

    Column(
        modifier = Modifier
            .width(150.dp)
            .background(colors.paper)
            .border(
                width = if (isSelected) stroke.rule else stroke.hairline,
                color = if (isSelected) colors.ink else colors.line,
            )
            .clickable(onClick = onClick),
        horizontalAlignment = when (theme) {
            ReadingThemePreference.MaterialYou -> Alignment.Start
            ReadingThemePreference.Reeder -> Alignment.Start
            ReadingThemePreference.Paper -> Alignment.CenterHorizontally
            ReadingThemePreference.Custom -> LocalReadingTextAlign.current.toAlignment()
        }
    ) {
        Spacer(modifier = Modifier.height(22.dp))
        // Header
        Text(
            modifier = Modifier.padding(horizontal = 12.dp),
            text = theme.toDesc(context),
            style = InkTheme.type.label,
        )
        Spacer(modifier = Modifier.height(4.dp))
        // Metadata
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .size(width = 32.dp, height = 4.dp)
                .background(colors.ink2)
        )
        Spacer(modifier = Modifier.height(16.dp))
        // Paragraph
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(12.dp)
                .background(colors.line)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .width(114.dp)
                .height(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .background(colors.line)
            )
            Box(
                modifier = Modifier
                    .padding(start = 4.dp)
                    .weight(2f)
                    .fillMaxSize()
                    .background(colors.line)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        // Image
        Box(
            modifier = Modifier
                .padding(
                    horizontal = when (theme) {
                        ReadingThemePreference.MaterialYou -> 12.dp
                        ReadingThemePreference.Reeder -> 0.dp
                        ReadingThemePreference.Paper -> 12.dp
                        ReadingThemePreference.Custom ->
                            (LocalReadingImageHorizontalPadding.current / 2).dp
                    }
                )
                .fillMaxWidth()
                .height(46.dp)
                .background(colors.wash)
        )
        Spacer(modifier = Modifier.height(8.dp))
        // Footer
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .width(100.dp)
                .height(12.dp)
                .background(colors.line)
        )
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Preview
@Composable
private fun ReadYouPreview() {
    InkTheme {
        ReadingThemePrev(
            selected = ReadingThemePreference.MaterialYou,
            theme = ReadingThemePreference.MaterialYou,
        )
    }
}

@Preview
@Composable
private fun PaperPreview() {
    InkTheme {
        ReadingThemePrev(
            theme = ReadingThemePreference.Paper,
        )
    }
}
