package dev.sargunv.ink

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import dev.sargunv.ink.internal.LocalEpdSession
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The panel's night mode follows the window's theme while its activity is in front, as Boox's
 * Reader does in its night mode, and is never left on for the next app.
 */
@RunWith(RobolectricTestRunner::class)
class NightModeTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

  private val test = TestSession()

  private var dark by mutableStateOf(true)

  private fun setInkContent(content: @Composable () -> Unit = {}) {
    rule.setContent {
      CompositionLocalProvider(LocalEpdSession provides test.session) {
        InkTheme(colors = if (dark) darkInk() else lightInk()) {
          Box(Modifier.fillMaxSize()) { content() }
        }
      }
    }
    rule.waitForIdle()
  }

  @Test
  fun aDarkThemeTurnsNightModeOnAndALightOneOff() {
    setInkContent()
    assertEquals(listOf("enableNightMode"), test.epd.calls)

    dark = false
    rule.waitForIdle()
    assertEquals(listOf("enableNightMode", "disableNightMode"), test.epd.calls)

    dark = true
    rule.waitForIdle()
    assertEquals(listOf("enableNightMode", "disableNightMode", "enableNightMode"), test.epd.calls)
  }

  @Test
  fun aLightThemeLeavesNightModeAlone() {
    dark = false
    setInkContent()
    assertEquals(emptyList<String>(), test.epd.calls)
  }

  @Test
  fun nightModeIsOffWhileTheActivityIsNotInFront() {
    setInkContent()
    rule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
    assertEquals(listOf("enableNightMode", "disableNightMode"), test.epd.calls)

    rule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
    assertEquals(listOf("enableNightMode", "disableNightMode", "enableNightMode"), test.epd.calls)
  }

  @Test
  fun popupsAndNestedThemesDoNotToggleIt() {
    var expanded by mutableStateOf(false)
    setInkContent {
      // A nested theme does not install a window of its own.
      InkTheme(type = InkTheme.type.copy(boldShift = 1)) {
        Menu(expanded, onDismissRequest = { expanded = false }, MenuAnchor.BelowTabsAtEnd) {
          MenuItem("Refresh screen", onClick = {})
        }
      }
    }
    expanded = true
    rule.waitForIdle()
    expanded = false
    rule.waitForIdle()
    test.advanceBy(1_000)
    assertEquals(
      listOf("enableNightMode", "disableRegal", "enableRegal"),
      test.epd.calls,
    )
  }
}
