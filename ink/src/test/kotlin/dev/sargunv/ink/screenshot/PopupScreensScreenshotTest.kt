package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.InkColors
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Menu
import dev.sargunv.ink.MenuAnchor
import dev.sargunv.ink.MenuDivider
import dev.sargunv.ink.MenuItem
import dev.sargunv.ink.MenuItemEnd
import dev.sargunv.ink.MenuLabel
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.TextDialog
import dev.sargunv.ink.TextField
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.lightInk
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Popups in their own windows over a page, captured as the whole screen (every window), like
 * `design/paper2/png/09-menu.png`, `10-dialog-subscribe.png`, `11-choice-menu.png` and
 * `14-feed-actions.png`. The pages behind are built from the real bars and rows too (only Boox's
 * status bar is a stand-in).
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
@OptIn(ExperimentalRoborazziApi::class)
class PopupScreensScreenshotTest {
  @get:Rule val rule = createComposeRule()

  private fun ComposeContentTestRule.captureScreen(
    name: String,
    colors: InkColors = lightInk(),
    content: @Composable () -> Unit,
  ) {
    setContent {
      CompositionLocalProvider(LocalDensity provides Density(Palma.DENSITY, fontScale = 1f)) {
        InkTheme(colors = colors) {
          Box(Modifier.fillMaxSize().background(InkTheme.colors.paper)) { content() }
        }
      }
    }
    waitForIdle()
    captureScreenRoboImage("${Palma.OUTPUT_DIR}/$name.png")
  }

  @Test
  fun choiceMenu() =
    rule.captureScreen("paper-screen-choice-menu") {
      Column {
        StatusBarStandIn()
        TopBar(title = "Sync", navigationIcon = { Back() }, windowInsets = NoInsets)
        val intervals =
          listOf(
            "Manually",
            "Every 30 minutes",
            "Every hour",
            "Every 3 hours",
            "Every 6 hours",
            "Once a day",
          )
        Box {
          SettingsRow(
            "Sync interval",
            onClick = {},
            end = SettingsRowEnd.Value("Every hour"),
            minHeight = 56.dp,
          )
          Menu(
            expanded = true,
            onDismissRequest = {},
            anchor = MenuAnchor.BelowValueRowAtRuleEnd,
            modifier = Modifier.width(240.dp),
          ) {
            intervals.forEach {
              MenuItem(it, onClick = {}, end = if (it == "Every hour") MenuItemEnd.Check else null)
            }
          }
        }
        SettingsRow(
          "Sync on start",
          onClick = {},
          description = "Check feeds each time the app opens",
          minHeight = 74.dp,
          end = SettingsRowEnd.Switch(true),
        )
        SettingsRow(
          "Only on Wi-Fi",
          onClick = {},
          end = SettingsRowEnd.Switch(true),
          minHeight = 56.dp,
        )
        SettingsRow(
          "Only while charging",
          onClick = {},
          end = SettingsRowEnd.Switch(false),
          minHeight = 56.dp,
        )
        SectionHeading("Storage")
        SettingsRow(
          "Keep read articles",
          onClick = {},
          end = SettingsRowEnd.Value("1 month"),
          minHeight = 56.dp,
        )
        SettingsRow(
          "Download images",
          onClick = {},
          end = SettingsRowEnd.Value("On Wi-Fi"),
          minHeight = 56.dp,
        )
        SettingsRow(
          "Clear cached pages",
          onClick = {},
          description = "48 MB of full-text pages and images",
          end = SettingsRowEnd.Chevron,
          showHairline = false,
        )
      }
    }

  @Test
  fun overflowMenu() =
    rule.captureScreen("paper-screen-overflow-menu") {
      Column {
        StatusBarStandIn()
        // The menu hangs from the tabs' rule: it is called from the column that ends there.
        Column {
          TopBar(
            title = "Technology",
            navigationIcon = { Back() },
            actions = {
              IconButton(onClick = {}, icon = InkIcons.Search, contentDescription = "Search")
              IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
            },
            rule = false,
            windowInsets = NoInsets,
          )
          ListTabs()
          // The mockup sets this menu 256 dp wide by hand; by default it fits its longest item.
          Menu(
            expanded = true,
            onDismissRequest = {},
            anchor = MenuAnchor.BelowTabsAtEnd,
            modifier = Modifier.width(256.dp),
          ) {
            MenuLabel("Mark as read")
            MenuItem("All", onClick = {}, end = MenuItemEnd.Count(61))
            MenuItem(
              "Older than a day",
              onClick = {},
              end = MenuItemEnd.Count(48),
              interactionSource = pressed(),
            )
            MenuItem("Older than a week", onClick = {}, end = MenuItemEnd.Count(12))
            MenuDivider()
            MenuItem("Newest first", onClick = {}, end = MenuItemEnd.Check)
            MenuItem("Oldest first", onClick = {})
            MenuDivider()
            MenuItem("Group options…", onClick = {})
            MenuItem("Refresh screen", onClick = {})
          }
        }
        ArticleList()
      }
    }

  @Test
  fun feedActions() =
    rule.captureScreen("paper-screen-feed-actions") {
      FeedsHome(pressed = "The Verge") {
        Menu(
          expanded = true,
          onDismissRequest = {},
          anchor = MenuAnchor.BelowRowAtBlockStart(blockStart = 44.dp),
        ) {
          listOf("Rename…", "Move to group…", "Edit address…", "Clear articles…", "Unsubscribe…")
            .forEach { MenuItem(it, onClick = {}) }
          MenuDivider()
          MenuItem("Feed settings", onClick = {})
        }
      }
    }

  @Test
  fun subscribeDialog() =
    rule.captureScreen("paper-screen-subscribe") {
      FeedsHome()
      TextDialog(
        onDismissRequest = {},
        title = "Subscribe",
        confirmLabel = "Find feed",
        onConfirm = {},
        dismissLabel = "Cancel",
        help = "A site or feed address. The app finds the feed for you.",
        link = {
          InlineLink(
            buildAnnotatedString {
              append("Have a list of feeds? ")
              withLink(LinkAnnotation.Clickable("import") {}) { append("Import an OPML file") }
            },
          )
        },
      ) {
        val focus = remember { FocusRequester() }
        TextField(
          remember { TextFieldState("theverge.com").apply { edit { placeCursorAtEnd() } } },
          Modifier.focusRequester(focus),
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
      }
    }

  @Composable
  private fun Back() {
    IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
  }
}
