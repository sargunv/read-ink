package me.ash.reader.ui.page.settings.tips

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.ModalBottomSheet
import dev.sargunv.ink.legacy.OutlinedButton
import dev.sargunv.ink.legacy.Text
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.RYAsyncImage
import me.ash.reader.ui.ext.openURL

@Composable
fun SponsorDialog(modifier: Modifier = Modifier, onDismissRequest: () -> Unit) {
    ModalBottomSheet(modifier = modifier, onDismissRequest = onDismissRequest) {
        SponsorDialogContent()
    }
}


private fun githubAvatar(login: String): String = "https://github.com/${login}.png"

@Composable
private fun SponsorDialogContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(modifier = modifier) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 24.dp, bottom = 16.dp)
        ) {
            Text(
                text = stringResource(R.string.become_a_sponsor),
                style = InkTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.sponsor_desc),
                style = InkTheme.typography.bodyMedium,
            )
        }

        SponsorItem(
            model = githubAvatar("Ashinch"),
            name = "Ash",
            description = "Lead Developer",
        ) {
            context.openURL("https://ash7.io/sponsor/", openLink = OpenLinkPreference.default)
        }
        SponsorItem(
            model = githubAvatar("JunkFood02"),
            name = "junkfood",
            description = "Maintainer",
        ) {
            context.openURL(
                "https://github.com/sponsors/JunkFood02",
                openLink = OpenLinkPreference.default
            )
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun SponsorItem(
    modifier: Modifier = Modifier,
    model: Any?,
    name: String,
    description: String,
    onClick: () -> Unit,
) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RYAsyncImage(
            data = model,
            modifier = Modifier
                .size(64.dp)
                .aspectRatio(1f)
                .clip(CircleShape),
            contentScale = ContentScale.Crop,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 16.dp)
        ) {
            Text(name, style = InkTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                description,
                style = InkTheme.typography.bodyMedium,
                color = InkTheme.colors.onSurfaceVariant
            )
        }
        OutlinedButton(onClick = onClick) {
            Text(stringResource(R.string.sponsor))
        }
    }
}