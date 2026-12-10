package me.ash.reader.ui.page.home.feeds.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import me.ash.reader.R
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold

/**
 * A feed's settings page (Paper's `18-feed-settings`), opened from the feed's long-press menu and
 * the article list's "Feed options…" through `Route.FeedSettings(feedId)`.
 *
 * Placeholder with the agreed signature, so navigation is wired; the feeds-home port fills it in.
 */
@Composable
fun FeedSettingsPage(feedId: String, onBack: () -> Unit) {
    RYScaffold(
        title = stringResource(R.string.ink_feed_settings),
        navigationIcon = { BackIconButton(onClick = onBack) },
    )
}
