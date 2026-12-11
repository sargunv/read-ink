package me.ash.reader.ui.page.home.feeds

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import me.ash.reader.R
import me.ash.reader.ui.component.base.Tips

/**
 * The reading options of a feed, or of every feed in a group, as switch rows on its settings page
 * (Paper's `18-feed-settings`): Parse full content, Open in browser and Notifications. Each row
 * toggles in place. Parse full content and Open in browser exclude each other; the callers' view
 * models turn one off when the other goes on.
 *
 * Upstream showed these as chips in a bottom sheet with the group chips and the clear and
 * unsubscribe actions; Paper puts switches on a page and actions in the long-press menu.
 *
 * @param forGroup note first, as upstream's group options did, that the options apply to every
 *   feed in the group.
 * @param showLastHairline whether the last row draws its hairline; leave it off before a section
 *   heading or the end of the page.
 */
@Composable
fun FeedOptionView(
    modifier: Modifier = Modifier,
    selectedAllowNotificationPreset: Boolean = false,
    selectedParseFullContentPreset: Boolean = false,
    selectedOpenInBrowserPreset: Boolean = false,
    forGroup: Boolean = false,
    showLastHairline: Boolean = false,
    allowNotificationPresetOnClick: () -> Unit = {},
    parseFullContentPresetOnClick: () -> Unit = {},
    openInBrowserPresetOnClick: () -> Unit = {},
) {
    Column(modifier = modifier) {
        if (forGroup) Tips(text = stringResource(R.string.group_option_tips))
        SettingsRow(
            title = stringResource(R.string.parse_full_content),
            description = stringResource(R.string.parse_full_content_desc),
            end = SettingsRowEnd.Switch(selectedParseFullContentPreset),
            onClick = parseFullContentPresetOnClick,
        )
        SettingsRow(
            title = stringResource(R.string.open_in_browser),
            description = stringResource(R.string.open_in_browser_desc),
            end = SettingsRowEnd.Switch(selectedOpenInBrowserPreset),
            onClick = openInBrowserPresetOnClick,
        )
        SettingsRow(
            title = stringResource(R.string.notifications),
            description = stringResource(R.string.notifications_desc),
            end = SettingsRowEnd.Switch(selectedAllowNotificationPreset),
            onClick = allowNotificationPresetOnClick,
            showHairline = showLastHairline,
        )
    }
}
