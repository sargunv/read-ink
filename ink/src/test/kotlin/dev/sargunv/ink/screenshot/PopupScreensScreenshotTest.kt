package dev.sargunv.ink.screenshot

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import dev.sargunv.ink.ChoiceMenuItem
import dev.sargunv.ink.ContentsRowDefaults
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
import java.io.File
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
    mainClock.advanceTimeBy(HeldPressMillis)
    waitForIdle()
    val path = "${Palma.OUTPUT_DIR}/$name.png"
    captureScreenRoboImage(path)
    cropToPalma(File(path))
  }

  /**
   * Crops a whole-screen capture to the Palma's 824x1648 px. The test window is 440x880 dp
   * (825x1650 px), since a qualifier cannot name the Palma's 439.47x878.93 dp, so popups placed
   * against the window's end or centre land up to 1 px right of or below where they land on the
   * Palma.
   */
  private fun cropToPalma(file: File) {
    if (!file.exists()) return
    val image = BitmapFactory.decodeFile(file.path) ?: return
    if (image.width <= Palma.WIDTH_PX && image.height <= Palma.HEIGHT_PX) return
    val width = minOf(image.width, Palma.WIDTH_PX)
    val height = minOf(image.height, Palma.HEIGHT_PX)
    val cropped = Bitmap.createBitmap(image, 0, 0, width, height)
    file.outputStream().use { cropped.compress(Bitmap.CompressFormat.PNG, 100, it) }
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
          Menu(expanded = true, onDismissRequest = {}, anchor = MenuAnchor.BelowValueRowAtRuleEnd) {
            intervals.forEach { ChoiceMenuItem(it, selected = it == "Every hour", onClick = {}) }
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
          Menu(expanded = true, onDismissRequest = {}, anchor = MenuAnchor.BelowTabsAtEnd) {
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
          anchor = ContentsRowDefaults.menuAnchor(nested = true),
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
