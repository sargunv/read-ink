package dev.sargunv.ink.legacy

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.isSupported
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Runs on API 28, below the difference blend mode the press indication normally uses. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class PressIndicationLegacyApiTest {
  @get:Rule val rule = createComposeRule()

  @Test
  fun pressingAButtonWorksWithoutTheDifferenceBlendMode() {
    assertFalse(BlendMode.Difference.isSupported())
    var clicks = 0
    rule.setContent {
      InkTheme { Button(onClick = { clicks++ }, Modifier.testTag("button")) { Text("Go") } }
    }
    rule.onNodeWithTag("button").performTouchInput { down(center) }
    rule.waitForIdle()
    rule.onNodeWithTag("button").performTouchInput { up() }
    rule.waitForIdle()
    assertEquals(1, clicks)
  }
}
