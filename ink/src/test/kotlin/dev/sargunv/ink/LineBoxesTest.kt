package dev.sargunv.ink

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.internal.withPixelLineHeight
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LineBoxesTest {
  @get:Rule val rule = createComposeRule()

  private val palma = Density(1.875f, fontScale = 1f)

  private fun setPalmaContent(content: @androidx.compose.runtime.Composable () -> Unit) {
    rule.setContent {
      CompositionLocalProvider(LocalDensity provides palma) { InkTheme(content = content) }
    }
  }

  private fun heightOf(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().size.height

  @Test
  fun lineHeightsSnapToTheNearestWholePixel() {
    fun px(lineHeightSp: Float): Float =
      with(palma) {
        TextStyle(lineHeight = lineHeightSp.sp).withPixelLineHeight(palma).lineHeight.toPx()
      }
    // 23.5 sp is 44.06 px, 21 sp 39.375, 18 sp 33.75; 28 sp is 52.5, a half that rounds down.
    assertEquals(44, kotlin.math.ceil(px(23.5f)).toInt())
    assertEquals(39, kotlin.math.ceil(px(21f)).toInt())
    assertEquals(34, kotlin.math.ceil(px(18f)).toInt())
    assertEquals(52, kotlin.math.ceil(px(28f)).toInt())
    // Already whole: untouched.
    assertEquals(30f, px(16f), 0f)
  }

  @Test
  fun eachLineIsOneLineBox() {
    var layout: TextLayoutResult? = null
    setPalmaContent {
      Text(
        "One two three four five six seven eight nine ten eleven twelve",
        Modifier.width(120.dp).testTag("text"),
        style = InkTheme.type.title,
        onTextLayout = { layout = it },
      )
    }
    val lines = checkNotNull(layout).lineCount
    // 28 sp is 52 px a line, and Literata's taller face overflows instead of growing the box.
    assertEquals(lines * 52, heightOf("text"))
  }

  @Test
  fun anEmLineHeightIsResolvedAgainstTheFontSize() {
    setPalmaContent {
      Text(
        "Hello",
        Modifier.testTag("text"),
        style = InkTheme.type.item.copy(lineHeight = 2.em),
      )
    }
    // Twice 17 sp is 63.75 px, rounded up to 64.
    assertEquals(64, heightOf("text"))
  }

  @Test
  fun aParentThatForcesExtraHeightGetsTheTextAtTheTop() {
    val baselines = mutableMapOf<String, Int>()
    setPalmaContent {
      androidx.compose.foundation.layout.Column {
        BaselineProbe("free", baselines) { Text("Hello", style = InkTheme.type.title) }
        BaselineProbe("forced", baselines) {
          Text("Hello", Modifier.height(100.dp).testTag("forced"), style = InkTheme.type.title)
        }
      }
    }
    rule.waitForIdle()
    // 100 dp is 188 px, all of it the text's; the line box stays at the top.
    assertEquals(188, heightOf("forced"))
    assertEquals(baselines.getValue("free"), baselines.getValue("forced"))
  }

  @androidx.compose.runtime.Composable
  private fun BaselineProbe(
    key: String,
    into: MutableMap<String, Int>,
    content: @androidx.compose.runtime.Composable () -> Unit,
  ) {
    androidx.compose.ui.layout.Layout(content) { measurables, constraints ->
      val placeable = measurables.single().measure(constraints)
      into[key] = placeable[androidx.compose.ui.layout.FirstBaseline]
      layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }
  }
}
