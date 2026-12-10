package me.ash.reader.ui.screenshot

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Button
import dev.sargunv.ink.ContentsGroup
import dev.sargunv.ink.ContentsRow
import dev.sargunv.ink.ContentsRowDefaults
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.icons.InkIcons
import me.ash.reader.domain.model.general.Filter
import me.ash.reader.ui.component.FilterBar
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.ChoicePage
import me.ash.reader.ui.component.base.ChoicePageOption
import me.ash.reader.ui.component.base.FeedbackIconButton
import me.ash.reader.ui.component.base.RYDialog
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RYSwitch
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.Tips
import me.ash.reader.ui.component.menu.LongPressMenuBox
import me.ash.reader.ui.page.settings.SelectableSettingGroupItem
import me.ash.reader.ui.page.settings.SettingItem
import me.ash.reader.ui.page.settings.display.EinkDisplayPage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The shared UI layer rendered at the Palma's size: the wrappers screens build on (`RYScaffold`
 * with tabs, settings rows, value menus, the long-press menu, dialogs) and the E-ink display page.
 * Compare with `design/paper2/png/` (12-settings, 06-feeds, 14-feed-actions, 04-popups).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS, application = Application::class)
class SharedLayerScreenshotTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun einkDisplayPage() = rule.capturePalmaScreen("app-eink-display") { EinkDisplayPage {} }

    @Test
    fun einkDisplayPageDark() =
        rule.capturePalmaScreen("app-eink-display-dark", dark = true) { EinkDisplayPage {} }

    @Test
    fun settingsRows() =
        rule.capturePalmaScreen("app-settings-rows") {
            RYScaffold(title = "Settings", navigationIcon = { BackIconButton(onClick = {}) }) {
                Column {
                    SectionHeading(
                        "Reading",
                        contentPadding = SectionHeadingDefaults.FirstContentPadding,
                    )
                    SelectableSettingGroupItem(
                        title = "Reading view",
                        desc = "Literata, 18 pt, left aligned",
                        onClick = {},
                    )
                    SelectableSettingGroupItem(
                        title = "Appearance",
                        desc = "Light, follows the system language",
                        showHairline = false,
                        onClick = {},
                    )
                    SectionHeading("Sync")
                    ChoiceMenuRow(
                        title = "Sync interval",
                        options =
                            listOf("Manually", "Every hour", "Once a day").map {
                                RadioDialogOption(text = it, selected = it == "Every hour")
                            },
                    )
                    var on by remember { mutableStateOf(true) }
                    SettingItem(
                        title = "Sync on start",
                        desc = "Check feeds each time Read Ink opens",
                        onClick = { on = !on },
                    ) {
                        RYSwitch(activated = on)
                    }
                    Tips(text = "A legacy tip, drawn as help text.")
                }
            }
        }

    @Test
    fun feedsWithTabsAndLongPressMenu() =
        rule.capturePalmaScreen(
            "app-feeds-long-press",
            beforeCapture = { onNodeWithText("The Verge").performTouchInput { longClick() } },
        ) {
            RYScaffold(
                title = "Read Ink",
                actions = {
                    FeedbackIconButton(imageVector = InkIcons.Sync, contentDescription = "Sync")
                    FeedbackIconButton(imageVector = InkIcons.Add, contentDescription = "Add")
                    FeedbackIconButton(
                        imageVector = InkIcons.Settings,
                        contentDescription = "Settings",
                    )
                },
                tabs = { FilterBar(filter = Filter.Unread) },
            ) {
                Column {
                    ContentsRow(name = "All unread", onClick = {}, count = 142)
                    ContentsGroup(
                        name = "Technology",
                        expanded = true,
                        onExpandedChange = {},
                        onClick = {},
                        count = 61,
                    )
                    ContentsRow(name = "Ars Technica", onClick = {}, count = 12, nested = true)
                    LongPressMenuBox(
                        anchor = ContentsRowDefaults.menuAnchor(nested = true, last = true),
                        menu = { dismiss ->
                            MenuItem("Rename…", onClick = dismiss)
                            MenuItem("Unsubscribe…", onClick = dismiss)
                            MenuDivider()
                            MenuItem("Feed settings", onClick = dismiss)
                        },
                    ) { selected, openMenu ->
                        ContentsRow(
                            name = "The Verge",
                            onClick = {},
                            count = 49,
                            nested = true,
                            last = true,
                            inverted = selected,
                            onLongClick = openMenu,
                        )
                    }
                }
            }
        }

    @Test
    fun dialog() =
        rule.capturePalmaScreen("app-dialog") {
            RYScaffold(title = "Feed settings", navigationIcon = { BackIconButton(onClick = {}) }) {
                Column(Modifier.padding(top = 8.dp)) {
                    SettingItem(title = "Address", desc = "theverge.com/rss", onClick = {})
                    SettingItem(title = "Full article text", onClick = {}) {
                        RYSwitch(activated = false)
                    }
                }
            }
            RYDialog(
                visible = true,
                title = { Text("Unsubscribe from The Verge?") },
                text = { Text("Its 49 articles are removed too.") },
                dismissButton = { TextAction(onClick = {}) { Text("Keep") } },
                confirmButton = { Button(onClick = {}) { Text("Unsubscribe") } },
            )
        }

    @Test
    fun choicePage() =
        rule.capturePalmaScreen("app-choice-page") {
            ChoicePage(
                title = "Renderer",
                onBack = {},
                options =
                    listOf(
                        ChoicePageOption(
                            "Web view",
                            "Matches the publisher's layout most closely",
                            selected = true,
                        ),
                        ChoicePageOption("Native", "Faster to open, with Read Ink's own layout"),
                    ),
            )
        }
}
