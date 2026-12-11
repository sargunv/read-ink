package me.ash.reader.ui.screenshot

import android.app.Application
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.rometools.rome.feed.synd.SyndFeedImpl
import dev.sargunv.ink.ConfirmDialog
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import kotlinx.coroutines.Job
import me.ash.reader.domain.model.account.Account
import me.ash.reader.domain.model.account.AccountType
import me.ash.reader.domain.model.feed.Feed
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.domain.model.group.Group
import me.ash.reader.domain.model.group.GroupWithFeed
import me.ash.reader.ui.page.home.feeds.FeedsPageContent
import me.ash.reader.ui.page.home.feeds.accounts.AccountsTab
import me.ash.reader.ui.page.home.feeds.drawer.feed.GroupChoiceMenuItems
import me.ash.reader.ui.page.home.feeds.drawer.group.GroupOptionMenuItems
import me.ash.reader.ui.page.home.feeds.settings.FeedSettingsPageContent
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeDialogBox
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeState
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The feeds home and its popups and pages, from their stateless parts with the mockups' data.
 * Compare with `design/paper2/png/`: 06-feeds, 15-feeds-dark, 14-feed-actions, 10-dialog-subscribe
 * and 18-feed-settings. The group's menu and the address's menu have no mockup.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS, application = Application::class)
class FeedsHomeScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test fun feeds() = rule.capturePalmaScreen("app-feeds-home") { FeedsHome() }

    @Test
    fun feedsDark() =
        rule.capturePalmaScreen("app-feeds-home-dark", dark = true) {
            FeedsHome(status = "Syncing…")
        }

    @Test
    fun feedActions() =
        rule.capturePalmaScreen(
            "app-feeds-home-feed-actions",
            beforeCapture = { onNodeWithText("The Verge").performTouchInput { longClick() } },
        ) {
            FeedsHome(withMenus = true)
        }

    @Test
    fun groupActions() =
        rule.capturePalmaScreen(
            "app-feeds-home-group-actions",
            beforeCapture = { onNodeWithText("Technology").performTouchInput { longClick() } },
        ) {
            FeedsHome(withMenus = true)
        }

    @Test
    fun moveToGroup() =
        rule.capturePalmaScreen(
            "app-feeds-home-move-to-group",
            beforeCapture = {
                onNodeWithText("The Verge").performTouchInput { longClick() }
                waitForIdle()
                onNodeWithText("Move to group").performClick()
            },
        ) {
            FeedsHome(withMenus = true)
        }

    @Test
    fun accountMenu() =
        rule.capturePalmaScreen(
            "app-feeds-home-account-menu",
            beforeCapture = { onNodeWithText("Read Ink").performClick() },
        ) {
            FeedsHome()
        }

    @Test
    fun subscribe() =
        rule.capturePalmaScreen("app-feeds-home-subscribe") {
            FeedsHome()
            SubscribeDialogBox(
                state = SubscribeState.Idle(linkState = TextFieldState("theverge.com")),
                showImportOpml = true,
            )
        }

    @Test
    fun subscribeFinding() =
        rule.capturePalmaScreen("app-feeds-home-subscribe-finding") {
            FeedsHome()
            SubscribeDialogBox(
                state = SubscribeState.Fetching(TextFieldState("theverge.com"), Job()),
                showImportOpml = true,
            )
        }

    /** The feed found, after the address step: the box grows downward from step 1's top edge. */
    @Test
    fun subscribeConfigure() {
        var state: SubscribeState.Visible by mutableStateOf(
            SubscribeState.Idle(linkState = TextFieldState("theverge.com"))
        )
        rule.capturePalmaScreen(
            "app-feeds-home-subscribe-configure",
            beforeCapture = {
                waitForIdle()
                state =
                    SubscribeState.Configure(
                        searchedFeed = SyndFeedImpl().apply { title = "The Verge" },
                        feedLink = "https://www.theverge.com/rss/index.xml",
                        groups = Groups.map { it.group },
                        notification = true,
                        selectedGroupId = "tech",
                    )
            },
        ) {
            FeedsHome()
            SubscribeDialogBox(state = state, showImportOpml = true)
        }
    }

    @Test
    fun unsubscribe() =
        rule.capturePalmaScreen("app-feeds-home-unsubscribe") {
            FeedsHome()
            ConfirmDialog(
                onDismissRequest = {},
                title = "Unsubscribe",
                text = "Unsubscribe from \"The Verge\" and delete all archived articles in it",
                dismissLabel = "Cancel",
                confirmLabel = "Unsubscribe",
                onConfirm = {},
            )
        }

    @Test
    fun feedSettings() =
        rule.capturePalmaScreen("app-feed-settings") {
            FeedSettingsPageContent(
                feed =
                    feed("verge", "The Verge", 24, "tech")
                        .copy(url = "theverge.com/rss/index.xml", isNotification = true),
                groups = Groups.map { it.group },
                canEditAddress = true,
                canMove = true,
                canUnsubscribe = true,
            )
        }

    @Test
    fun feedAddressActions() =
        rule.capturePalmaScreen(
            "app-feed-settings-address-actions",
            beforeCapture = { onNodeWithText("Address").performTouchInput { longClick() } },
        ) {
            FeedSettingsPageContent(
                feed =
                    feed("verge", "The Verge", 24, "tech")
                        .copy(url = "theverge.com/rss/index.xml", isNotification = true),
                groups = Groups.map { it.group },
                canEditAddress = true,
                canMove = true,
                canUnsubscribe = true,
            )
        }
}

@Composable
private fun FeedsHome(status: String? = "Synced 10:40", withMenus: Boolean = false) {
    var expanded by remember { mutableStateOf(setOf("tech", "long")) }
    var accountMenu by remember { mutableStateOf(false) }
    FeedsPageContent(
        masthead = "Read Ink",
        status = status,
        filter = Filter.Unread,
        importantCount = 142,
        groupWithFeedList = Groups,
        isExpanded = { it.id in expanded },
        listState = rememberLazyListState(),
        showSubscribe = true,
        isAccountMenuOpen = accountMenu,
        onMastheadClick = { accountMenu = true },
        onGroupExpandedChange = { group, open ->
            expanded = if (open) expanded + group.id else expanded - group.id
        },
        accountMenu = {
            AccountsTab(
                visible = accountMenu,
                currentAccountId = 1,
                accounts =
                    listOf(
                        Account(id = 1, name = "Read Ink", type = AccountType.Local),
                        Account(id = 2, name = "FreshRSS", type = AccountType.FreshRSS),
                    ),
                onDismissRequest = { accountMenu = false },
            )
        },
        feedMenu =
            if (withMenus) {
                { _, dismiss ->
                    var moving by remember { mutableStateOf(false) }
                    if (moving) {
                        GroupChoiceMenuItems(
                            groups = Groups.map { it.group },
                            selectedGroupId = "tech",
                            onSelect = { dismiss() },
                            onNewGroup = dismiss,
                        )
                    } else {
                        MenuItem("Rename", onClick = dismiss)
                        MenuItem("Move to group", onClick = { moving = true })
                        MenuItem("Change URL", onClick = dismiss)
                        MenuItem("Clear articles", onClick = dismiss)
                        MenuItem("Unsubscribe", onClick = dismiss)
                        MenuDivider()
                        MenuItem("Options", onClick = dismiss)
                    }
                }
            } else {
                null
            },
        groupMenu =
            if (withMenus) {
                { _, dismiss ->
                    GroupOptionMenuItems(
                        canRename = true,
                        canDelete = true,
                        dismiss = dismiss,
                        onRename = {},
                        onClear = {},
                        onDelete = {},
                        onOpenSettings = {},
                        anyGroupExpanded = expanded.isNotEmpty(),
                        onSetAllExpanded = {},
                    )
                }
            } else {
                null
            },
    )
}

private fun feed(id: String, name: String, count: Int, groupId: String) =
    Feed(
        id = id,
        name = name,
        url = "https://example.com/$id",
        groupId = groupId,
        accountId = 1,
        important = count,
    )

private fun group(id: String, name: String, vararg feeds: Feed) =
    GroupWithFeed(Group(id = id, name = name, accountId = 1), feeds.toMutableList())

private val Groups =
    listOf(
        group(
            "tech",
            "Technology",
            feed("verge", "The Verge", 24, "tech"),
            feed("ars", "Ars Technica", 18, "tech"),
            feed("hn", "Hacker News: Front Page", 12, "tech"),
            feed("strat", "Stratechery", 4, "tech"),
            feed("404", "404 Media", 3, "tech"),
        ),
        group(
            "long",
            "Long reads",
            feed("atlantic", "The Atlantic", 21, "long"),
            feed("aeon", "Aeon Essays", 9, "long"),
            feed("marg", "The Marginalian", 11, "long"),
            feed("lr", "Longreads", 6, "long"),
        ),
        group("design", "Design", feed("d1", "Dezeen", 22, "design")),
        group("kitchen", "Kitchen", feed("k1", "Serious Eats", 12, "kitchen")),
    )
