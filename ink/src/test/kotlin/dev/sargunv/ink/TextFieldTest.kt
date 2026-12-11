package dev.sargunv.ink

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import dev.sargunv.ink.screenshot.Palma
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class TextFieldTest {
  @get:Rule val rule: InkTestRule = createAndroidComposeRule<ComponentActivity>()

  private val field = hasSetTextAction()

  @Test
  fun placeholderShowsOnlyWhileEmpty() {
    val state = TextFieldState()
    rule.setInkContent { TextField(state, placeholder = "Site or feed address") }
    rule.onNodeWithText("Site or feed address").assertExists()
    state.edit { append("theverge.com") }
    rule.waitForIdle()
    rule.onNodeWithText("Site or feed address").assertDoesNotExist()
  }

  @Test
  fun errorReplacesHelpAndIsAnnounced() {
    rule.setInkContent {
      TextField(
        remember { TextFieldState("theverge") },
        help = "A site or feed address",
        error = "No feed found here",
      )
    }
    rule.onNodeWithText("No feed found here").assertExists()
    rule.onNodeWithText("A site or feed address").assertDoesNotExist()
    rule
      .onNode(field)
      .assert(SemanticsMatcher.expectValue(SemanticsProperties.Error, "No feed found here"))
  }

  @Test
  fun focusRequesterInTheModifierReachesTheEditableText() {
    val focus = FocusRequester()
    rule.setInkContent {
      TextField(remember { TextFieldState() }, Modifier.focusRequester(focus), label = "Server")
      LaunchedEffect(Unit) { focus.requestFocus() }
    }
    rule.onNode(field).assertIsFocused()
  }

  @Test
  fun outlineIsOnePixelAtRestAndTwoWhileFocused() {
    rule.setInkContent { TextField(remember { TextFieldState() }, Modifier.testTag("field")) }
    fun secondPixelColumn(): Color {
      val map = rule.pixelsOf("field")
      return map[1, map.height / 2]
    }
    assertEquals(Color.White, secondPixelColumn())
    rule.onNode(field).requestFocus()
    assertEquals(Color.Black, secondPixelColumn())
  }

  @Test
  fun cursorIsDrawnAndNeverBlinks() {
    val state = TextFieldState("theverge.com")
    rule.setInkContent { TextField(state, Modifier.testTag("field")) }
    fun capture(): IntArray {
      return rule.pixelsOf("field").all().toIntArray()
    }
    rule.onNode(field).requestFocus()
    rule.waitForIdle()
    rule.mainClock.autoAdvance = false
    rule.mainClock.advanceTimeByFrame()
    val first = capture()
    // A blinking cursor would have hidden and shown itself several times by now.
    for (step in 1..6) {
      rule.mainClock.advanceTimeBy(250)
      assertArrayEquals("frame $step differs", first, capture())
    }
    // And there is a cursor: placing it elsewhere changes the drawing.
    state.edit { placeCursorBeforeCharAt(0) }
    rule.mainClock.advanceTimeByFrame()
    assertNotEquals(first.toList(), capture().toList())
  }

  @Test
  fun secureFieldRevealsWithShowAndHidesWithHide() {
    rule.setInkContent {
      SecureTextField(remember { TextFieldState("hunter2") }, Modifier.testTag("field"))
    }
    rule.onNode(field).assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
    val hidden = rule.pixelsOf("field").all()
    rule.onNodeWithText("Show").performClick()
    rule.mainClock.advanceTimeBy(200)
    rule.onNodeWithText("Hide").assertExists()
    assertNotEquals(hidden, rule.pixelsOf("field").all())
    rule.onNodeWithText("Hide").performClick()
    rule.mainClock.advanceTimeBy(200)
    rule.onNodeWithText("Show").assertExists()
    assertEquals(hidden, rule.pixelsOf("field").all())
  }
}
