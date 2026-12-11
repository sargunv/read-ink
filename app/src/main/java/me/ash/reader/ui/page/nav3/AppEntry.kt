package me.ash.reader.ui.page.nav3

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import dev.sargunv.ink.InkTheme
import me.ash.reader.ui.component.base.EinkFullRefreshEveryEffect
import me.ash.reader.ui.page.adaptive.ArticleListReaderPage
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.home.feeds.FeedsPage
import me.ash.reader.ui.page.home.feeds.settings.FeedSettingsPage
import me.ash.reader.ui.page.home.feeds.settings.GroupSettingsPage
import me.ash.reader.ui.page.home.feeds.subscribe.SubscribeViewModel
import me.ash.reader.ui.page.nav3.key.Route
import me.ash.reader.ui.page.settings.SettingsPage
import me.ash.reader.ui.page.settings.accounts.AccountDetailsPage
import me.ash.reader.ui.page.settings.accounts.AccountViewModel
import me.ash.reader.ui.page.settings.accounts.AccountsPage
import me.ash.reader.ui.page.settings.accounts.AddAccountsPage
import me.ash.reader.ui.page.settings.color.ColorAndStylePage
import me.ash.reader.ui.page.settings.color.DarkThemePage
import me.ash.reader.ui.page.settings.color.feeds.FeedsPageStylePage
import me.ash.reader.ui.page.settings.color.flow.FlowPageStylePage
import me.ash.reader.ui.page.settings.color.reading.BoldCharactersPage
import me.ash.reader.ui.page.settings.color.reading.ReadingImagePage
import me.ash.reader.ui.page.settings.color.reading.ReadingStylePage
import me.ash.reader.ui.page.settings.color.reading.ReadingTextPage
import me.ash.reader.ui.page.settings.color.reading.ReadingVideoPage
import me.ash.reader.ui.page.settings.display.EinkDisplayPage
import me.ash.reader.ui.page.settings.interaction.InteractionPage
import me.ash.reader.ui.page.settings.languages.LanguagesPage
import me.ash.reader.ui.page.settings.tips.LicenseListPage
import me.ash.reader.ui.page.settings.tips.TipsAndSupportPage
import me.ash.reader.ui.page.settings.troubleshooting.TroubleshootingPage
import me.ash.reader.ui.page.startup.StartupPage

/**
 * Screens switch at once, with no slide or fade (including predictive back). Like Boox's own apps,
 * a switch is an ordinary partial update with no full refresh; ghosting is left to the user's
 * E-ink settings and to the opt-in "Full refresh every N screens" ([EinkFullRefreshEveryEffect]),
 * which counts the screens on the back stack together with what a screen shows inside itself (the
 * article list, or each article once drawn), in one count.
 */
private val NoTransition =
    ContentTransform(EnterTransition.None, ExitTransition.None, sizeTransform = null)

@Composable
fun AppEntry(backStack: NavBackStack<NavKey>) {
    val subscribeViewModel = hiltViewModel<SubscribeViewModel>()

    val onBack: () -> Unit = {
        if (backStack.size == 1) backStack[0] = Route.Feeds else backStack.removeLastOrNull()
    }

    // After a feed or group is deleted from its settings page, an article list opened on it
    // would show a name and articles that no longer exist: go back past it too.
    val onDeletedFromSettings: () -> Unit = {
        backStack.removeLastOrNull()
        while (backStack.size > 1 && backStack.last() is Route.Reading) backStack.removeLastOrNull()
    }

    // What each entry shows inside itself, for the full refresh count; kept per entry, so coming
    // back to an entry is one screen change, not two.
    val screenDetails = remember { mutableStateMapOf<NavKey, Any?>() }
    LaunchedEffect(backStack.size) { screenDetails.keys.retainAll(backStack.toSet()) }
    val top = backStack.lastOrNull()
    EinkFullRefreshEveryEffect(screenKey = top to top?.let { screenDetails[it] })

    NavDisplay(
        modifier = Modifier.fillMaxSize().background(InkTheme.colors.paper),
        backStack = backStack,
        entryDecorators =
            listOf(
                rememberSaveableStateHolderNavEntryDecorator(),
                rememberViewModelStoreNavEntryDecorator(),
            ),
        transitionSpec = { NoTransition },
        popTransitionSpec = { NoTransition },
        predictivePopTransitionSpec = { NoTransition },
        onBack = { backStack.removeLastOrNull() },
        entryProvider = { key ->
            when (key) {
                Route.Feeds -> {
                    NavEntry(key) {
                        FeedsPage(
                            subscribeViewModel = subscribeViewModel,
                            navigateToSettings = { backStack.add(Route.Settings) },
                            navigationToFlow = { backStack.add(Route.Reading(null)) },
                            navigateToAccountList = { backStack.add(Route.Accounts) },
                            navigateToAccountDetail = {
                                backStack.add(Route.AccountDetails(it))
                            },
                            navigateToFeedSettings = { backStack.add(Route.FeedSettings(it)) },
                            navigateToGroupSettings = { backStack.add(Route.GroupSettings(it)) },
                        )
                    }
                }
                is Route.FeedSettings ->
                    NavEntry(key) {
                        FeedSettingsPage(
                            feedId = key.feedId,
                            onBack = onBack,
                            onDeleted = onDeletedFromSettings,
                        )
                    }
                is Route.GroupSettings ->
                    NavEntry(key) {
                        GroupSettingsPage(
                            groupId = key.groupId,
                            onBack = onBack,
                            onDeleted = onDeletedFromSettings,
                        )
                    }
                is Route.Reading -> {
                    val route = key
                    NavEntry(key) {
                        val key = rememberSaveable(saver = Route.Reading.Saver) { key }

                        val viewModel = hiltViewModel<ArticleListReaderViewModel>()

                        ArticleListReaderPage(
                            initialArticleId = key.articleId,
                            viewModel = viewModel,
                            onBack = onBack,
                            onNavigateToStylePage = { backStack.add(Route.ReadingPageStyle) },
                            navigateToFeedSettings = { backStack.add(Route.FeedSettings(it)) },
                            navigateToGroupSettings = { backStack.add(Route.GroupSettings(it)) },
                            onScreenChange = { screenDetails[route] = it },
                        )
                    }
                }
                //                    is Route.Reading -> {
                //                        NavEntry(key) {
                //                            val articleId = key.articleId
                //
                //                            val readingViewModel: ReadingViewModel =
                //                                hiltViewModel<
                //                                    ReadingViewModel,
                //                                    ReadingViewModel.ReadingViewModelFactory,
                //                                > { factory ->
                //                                    factory.create(articleId.toString(), null)
                //                                }
                //
                //                            ReadingPage(
                //                                readingViewModel = readingViewModel,
                //                                onBack = onBack,
                //                                onNavigateToStylePage = {
                // backStack.add(Route.ReadingPageStyle) },
                //                            )
                //                        }
                //                    }
                Route.Startup -> {
                    NavEntry(key) {
                        StartupPage(onNavigateToFeeds = { backStack.add(Route.Feeds) })
                    }
                }
                Route.Settings ->
                    NavEntry(key) {
                        SettingsPage(
                            onBack = onBack,
                            navigateToAccounts = { backStack.add(Route.Accounts) },
                            navigateToColorAndStyle = { backStack.add(Route.ColorAndStyle) },
                            navigateToInteraction = { backStack.add(Route.Interaction) },
                            navigateToLanguages = { backStack.add(Route.Languages) },
                            navigateToTroubleshooting = {
                                backStack.add(Route.Troubleshooting)
                            },
                            navigateToTipsAndSupport = { backStack.add(Route.TipsAndSupport) },
                            navigateToEinkDisplay = { backStack.add(Route.EinkDisplay) },
                            navigateToReadingPageStyle = { backStack.add(Route.ReadingPageStyle) },
                            navigateToFlowPageStyle = { backStack.add(Route.FlowPageStyle) },
                        )
                    }
                Route.EinkDisplay -> NavEntry(key) { EinkDisplayPage(onBack = onBack) }
                Route.Accounts ->
                    NavEntry(key) {
                        AccountsPage(
                            onBack = onBack,
                            navigateToAddAccount = { backStack.add(Route.AddAccounts) },
                            navigateToAccountDetails = {
                                backStack.add(Route.AccountDetails(it))
                            },
                        )
                    }
                is Route.AccountDetails ->
                    NavEntry(key) {
                        AccountDetailsPage(
                            viewModel =
                                hiltViewModel<AccountViewModel>().also {
                                    it.initData(key.accountId)
                                },
                            onBack = onBack,
                            navigateToFeeds = { backStack.add(Route.Feeds) },
                        )
                    }
                Route.AddAccounts ->
                    NavEntry(key) {
                        AddAccountsPage(
                            onBack = onBack,
                            navigateToAccountDetails = {
                                backStack.add(Route.AccountDetails(it))
                            },
                        )
                    }
                Route.ColorAndStyle ->
                    NavEntry(key) {
                        ColorAndStylePage(
                            onBack = onBack,
                            navigateToDarkTheme = { backStack.add(Route.DarkTheme) },
                            navigateToFeedsPageStyle = { backStack.add(Route.FeedsPageStyle) },
                            navigateToFlowPageStyle = { backStack.add(Route.FlowPageStyle) },
                            navigateToReadingPageStyle = {
                                backStack.add(Route.ReadingPageStyle)
                            },
                            navigateToLanguages = { backStack.add(Route.Languages) },
                        )
                    }
                Route.DarkTheme -> NavEntry(key) { DarkThemePage(onBack = onBack) }
                Route.FeedsPageStyle -> NavEntry(key) { FeedsPageStylePage(onBack = onBack) }
                Route.FlowPageStyle -> NavEntry(key) { FlowPageStylePage(onBack = onBack) }
                Route.ReadingPageStyle ->
                    NavEntry(key) {
                        ReadingStylePage(
                            onBack = onBack,
                            navigateToReadingBoldCharacters = {
                                backStack.add(Route.ReadingBoldCharacters)
                            },
                            navigateToReadingPageText = {
                                backStack.add(Route.ReadingPageText)
                            },
                            navigateToReadingPageImage = {
                                backStack.add(Route.ReadingPageImage)
                            },
                            navigateToReadingPageVideo = {
                                backStack.add(Route.ReadingPageVideo)
                            },
                        )
                    }
                Route.ReadingBoldCharacters ->
                    NavEntry(key) { BoldCharactersPage(onBack = onBack) }
                // Read Ink: the Title page is gone; a back stack saved on it opens the Text page,
                // which holds what is left of the reading view's type settings.
                Route.ReadingPageTitle,
                Route.ReadingPageText -> NavEntry(key) { ReadingTextPage(onBack = onBack) }
                Route.ReadingPageImage -> NavEntry(key) { ReadingImagePage(onBack = onBack) }
                Route.ReadingPageVideo -> NavEntry(key) { ReadingVideoPage(onBack = onBack) }
                Route.Interaction -> NavEntry(key) { InteractionPage(onBack = onBack) }
                Route.Languages -> NavEntry(key) { LanguagesPage(onBack = onBack) }
                Route.Troubleshooting -> NavEntry(key) { TroubleshootingPage(onBack = onBack) }
                Route.TipsAndSupport ->
                    NavEntry(key) {
                        TipsAndSupportPage(
                            onBack = onBack,
                            navigateToLicenseList = { backStack.add(Route.LicenseList) },
                        )
                    }
                Route.LicenseList -> NavEntry(key) { LicenseListPage(onBack = onBack) }
                else -> NavEntry(key) { throw Exception("Unknown destination") }
            }
        },
    )
}
