package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.BottomBar
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Page
import dev.sargunv.ink.ReaderChrome
import dev.sargunv.ink.ReaderFooter
import dev.sargunv.ink.Tab
import dev.sargunv.ink.Tabs
import dev.sargunv.ink.Text
import dev.sargunv.ink.Toolbar
import dev.sargunv.ink.ToolbarItem
import dev.sargunv.ink.TopBar
import dev.sargunv.ink.TopBarLabel
import dev.sargunv.ink.TopBarMasthead
import dev.sargunv.ink.darkInk
import dev.sargunv.ink.icons.InkIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Paper's bars at the BOOX Palma's size, laid out like the mockups in `design/paper2/png` that show
 * them: `06-feeds` (masthead and tabs), `07-articles` (page bar and tabs), `08-reader` (footer),
 * `12-settings` (page bar with its own rule), `16-reader-dark` (summoned chrome) and
 * `17-image-viewer` (close bar and pager). A 24 dp inset stands in for Boox's status bar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class BarsScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test
  fun feeds() =
    rule.capturePalma("paper-bars-feeds") {
      Page(
        topBar = {
          TopBar(
            title = { TopBarMasthead("Read Ink", onClick = {}, status = "Synced 10:40") },
            actions = {
              IconButton(onClick = {}, icon = InkIcons.Sync, contentDescription = "Sync")
              IconButton(onClick = {}, icon = InkIcons.Add, contentDescription = "Add")
              IconButton(onClick = {}, icon = InkIcons.Settings, contentDescription = "Settings")
            },
            windowInsets = StatusBar,
          )
        },
        tabs = { ListTabs() },
        contentWindowInsets = NoInsets,
      ) {}
    }

  @Test
  fun feedsDark() =
    rule.capturePalma("paper-bars-feeds-dark", darkInk()) {
      Page(
        topBar = {
          TopBar(
            title = { TopBarMasthead("Read Ink", onClick = {}, status = "Syncing 4 of 12 feeds") },
            actions = {
              IconButton(onClick = {}, icon = InkIcons.Sync, contentDescription = "Sync")
              IconButton(onClick = {}, icon = InkIcons.Add, contentDescription = "Add")
              IconButton(onClick = {}, icon = InkIcons.Settings, contentDescription = "Settings")
            },
            windowInsets = StatusBar,
          )
        },
        tabs = { ListTabs() },
        contentWindowInsets = NoInsets,
      ) {}
    }

  @Test
  fun articles() =
    rule.capturePalma("paper-bars-articles") {
      Page(
        topBar = {
          TopBar(
            title = "Technology",
            navigationIcon = { Back() },
            actions = {
              IconButton(onClick = {}, icon = InkIcons.Search, contentDescription = "Search")
              IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
            },
            windowInsets = StatusBar,
          )
        },
        tabs = { ListTabs() },
        contentWindowInsets = NoInsets,
      ) {}
    }

  @Test
  fun settings() =
    rule.capturePalma("paper-bars-settings") {
      Page(
        topBar = {
          TopBar(title = "Settings", navigationIcon = { Back() }, windowInsets = StatusBar)
        },
        contentWindowInsets = NoInsets,
      ) {}
    }

  @Test
  fun readerAtRest() =
    rule.capturePalma("paper-bars-reader") {
      ReaderChrome(visible = false, topBar = { ReaderBar() }, toolbar = { ReaderTools() }) {
        ReaderPage()
      }
    }

  @Test
  fun readerSummonedDark() =
    rule.capturePalma("paper-bars-reader-dark", darkInk()) {
      ReaderChrome(visible = true, topBar = { ReaderBar() }, toolbar = { ReaderTools() }) {
        ReaderPage()
      }
    }

  @Test
  fun imageViewer() =
    rule.capturePalma("paper-bars-image-viewer") {
      Page(
        topBar = {
          TopBar(
            title = {},
            navigationIcon = {
              IconButton(onClick = {}, icon = InkIcons.Close, contentDescription = "Close")
            },
            actions = {
              IconButton(onClick = {}, icon = InkIcons.Fit, contentDescription = "Actual size")
              IconButton(onClick = {}, icon = InkIcons.Download, contentDescription = "Save")
              IconButton(onClick = {}, icon = InkIcons.Share, contentDescription = "Share")
            },
            windowInsets = StatusBar,
          )
        },
        bottomBar = {
          BottomBar(
            start = {
              IconButton(onClick = {}, icon = InkIcons.ArrowLeft, contentDescription = "Previous")
            },
            status = { Text("2 of 3") },
            end = {
              IconButton(onClick = {}, icon = InkIcons.ArrowRight, contentDescription = "Next")
            },
            windowInsets = NoInsets,
          )
        },
        contentWindowInsets = NoInsets,
      ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Box(Modifier.fillMaxWidth().height(330.dp).background(InkTheme.colors.wash))
        }
      }
    }

  @Test
  fun sheet() =
    rule.capturePalma("paper-bars-sheet") {
      Column {
        Spacer(Modifier.height(24.dp))
        TopBar(
          title = { TopBarLabel("Technology") },
          navigationIcon = { Back() },
          actions = {
            IconButton(onClick = {}) { Text("Aa", style = InkTheme.type.aa) }
            IconButton(onClick = {}, icon = InkIcons.Share, contentDescription = "Share")
            IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
          },
          windowInsets = NoInsets,
        )
        Spacer(Modifier.height(24.dp))
        ReaderTools(listening = false)
        Spacer(Modifier.height(24.dp))
        TopBar(
          title = "Reading view",
          navigationIcon = { Back() },
          actions = {
            IconButton(onClick = {}, icon = InkIcons.Search, contentDescription = "Search")
            IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
          },
          windowInsets = NoInsets,
        )
        Spacer(Modifier.height(24.dp))
        TopBar(
          title = "Disabled actions",
          navigationIcon = { Back() },
          actions = {
            IconButton(
              onClick = {},
              icon = InkIcons.Search,
              contentDescription = "Search",
              enabled = false,
            )
          },
          windowInsets = NoInsets,
        )
        Spacer(Modifier.height(24.dp))
        // Pressed: each target inverts as a whole.
        TopBar(
          title = { TopBarMasthead("Masthead", onClick = {}, status = "Pressed below") },
          actions = {
            IconButton(
              onClick = {},
              icon = InkIcons.Sync,
              contentDescription = "Sync",
              interactionSource = pressed(),
            )
            IconButton(onClick = {}, interactionSource = pressed()) {
              Text("Aa", style = InkTheme.type.aa)
            }
          },
          rule = false,
          windowInsets = NoInsets,
        )
        Tabs {
          Tab(selected = true, onClick = {}, label = "Unread")
          Tab(selected = false, onClick = {}, label = "Starred", interactionSource = pressed())
          Tab(selected = false, onClick = {}, label = "All", enabled = false)
        }
        Spacer(Modifier.height(24.dp))
        Toolbar(windowInsets = NoInsets) {
          ToolbarItem(on = true, onToggle = {}, icon = InkIcons.StarOn, label = "Starred")
          ToolbarItem(
            onClick = {},
            icon = InkIcons.Unread,
            label = "Mark unread",
            interactionSource = pressed(),
          )
          ToolbarItem(onClick = {}, icon = InkIcons.ArrowRight, label = "Next", enabled = false)
        }
      }
    }

  /** An interaction source that stays pressed. */
  @Composable
  private fun pressed(): MutableInteractionSource {
    val source = remember { MutableInteractionSource() }
    LaunchedEffect(source) { source.emit(PressInteraction.Press(Offset.Zero)) }
    return source
  }

  @Composable
  private fun ListTabs() {
    Tabs {
      Tab(selected = true, onClick = {}, label = "Unread")
      Tab(selected = false, onClick = {}, label = "Starred")
      Tab(selected = false, onClick = {}, label = "All")
    }
  }

  @Composable
  private fun Back() {
    IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
  }

  @Composable
  private fun ReaderBar() {
    TopBar(
      title = { TopBarLabel("Technology") },
      navigationIcon = { Back() },
      actions = {
        IconButton(onClick = {}) { Text("Aa", style = InkTheme.type.aa) }
        IconButton(onClick = {}, icon = InkIcons.Share, contentDescription = "Share")
        IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
      },
      windowInsets = StatusBar,
    )
  }

  @Composable
  private fun ReaderTools(listening: Boolean = true) {
    Toolbar(windowInsets = NoInsets) {
      ToolbarItem(on = true, onToggle = {}, icon = InkIcons.StarOn, label = "Starred")
      ToolbarItem(onClick = {}, icon = InkIcons.Unread, label = "Mark unread")
      ToolbarItem(on = false, onToggle = {}, icon = InkIcons.Article, label = "Full text")
      if (listening) {
        ToolbarItem(onClick = {}, icon = InkIcons.Stop, label = "Stop · 40%")
      } else {
        ToolbarItem(onClick = {}, icon = InkIcons.Listen, label = "Listen")
      }
      ToolbarItem(onClick = {}, icon = InkIcons.ArrowRight, label = "Next")
    }
  }

  @Composable
  private fun ReaderPage() {
    Box(Modifier.fillMaxSize()) {
      Column(Modifier.padding(start = 24.dp, end = 24.dp, top = 96.dp)) {
        Text(
          "Ars Technica · Internet culture",
          style = InkTheme.type.meta,
          color = InkTheme.colors.ink2,
        )
        Spacer(Modifier.height(8.dp))
        Text("The long, strange afterlife of RSS", style = InkTheme.type.display)
        Spacer(Modifier.height(12.dp))
        repeat(3) {
          Text(
            "Every few years someone writes the obituary. Google Reader shut down in 2013, " +
              "browsers quietly dropped the orange icon, and social feeds promised to do the " +
              "job better. And yet the format never went away.",
            style = InkTheme.type.body,
            textAlign = TextAlign.Start,
          )
          Spacer(Modifier.height(14.dp))
        }
      }
      ReaderFooter(
        start = "7 min left in article",
        end = "12%",
        modifier = Modifier.align(Alignment.BottomCenter),
        windowInsets = NoInsets,
      )
    }
  }

  private companion object {
    val StatusBar = WindowInsets(top = 24.dp)
    val NoInsets = WindowInsets(0)
  }
}
