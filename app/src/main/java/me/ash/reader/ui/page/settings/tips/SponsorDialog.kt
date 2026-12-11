package me.ash.reader.ui.page.settings.tips

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Dialog
import dev.sargunv.ink.DialogDefaults
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.ext.openURL

/**
 * Upstream's sponsor sheet as a Paper dialog: why to sponsor, then a link to each developer's
 * sponsor page, and "Close". There are no avatars: photos of people are noise on a grayscale panel,
 * and a name says who it is.
 */
@Composable
fun SponsorDialog(modifier: Modifier = Modifier, onDismissRequest: () -> Unit) {
    Dialog(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.become_a_sponsor)) },
        body = { Text(text = stringResource(R.string.sponsor_desc)) },
        actions = {
            TextAction(onClick = onDismissRequest) { Text(stringResource(R.string.close)) }
        },
    ) {
        SponsorDialogContent()
    }
}

@Composable
private fun SponsorDialogContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        SponsorItem(
            name = stringResource(R.string.read_ink_about_sponsor_ash),
            url = "https://ash7.io/sponsor/",
        )
        SponsorItem(
            name = stringResource(R.string.read_ink_about_sponsor_junkfood),
            url = "https://github.com/sponsors/JunkFood02",
        )
    }
}

@Composable
private fun SponsorItem(
    modifier: Modifier = Modifier,
    name: String,
    url: String,
) {
    val context = LocalContext.current
    InlineLink(
        modifier = modifier,
        text = buildAnnotatedString {
            withLink(
                LinkAnnotation.Clickable(name) {
                    context.openURL(url, openLink = OpenLinkPreference.default)
                }
            ) {
                append(name)
            }
        },
        style = DialogDefaults.bodyStyle,
    )
}
