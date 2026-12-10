package me.ash.reader.ui.page.home.feeds.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.ash.reader.R
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold

/**
 * A group's settings page: the feed settings' switches for every feed in the group, replacing
 * upstream's group configuration dialogs. Opened from the group's long-press menu and the article
 * list's "Group options…" through `Route.GroupSettings(groupId)`.
 *
 * Placeholder with the agreed signature, so navigation is wired; the feeds-home port fills it in.
 */
@Composable
fun GroupSettingsPage(groupId: String, onBack: () -> Unit) {
    RYScaffold(
        title = stringResource(R.string.ink_group_settings),
        navigationIcon = { BackIconButton(onClick = onBack) },
    )
}
