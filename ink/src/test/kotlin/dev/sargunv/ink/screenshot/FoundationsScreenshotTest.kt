package dev.sargunv.ink.screenshot

import androidx.compose.foundation.layout.width
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import dev.sargunv.ink.InkTheme
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Checks that the bundled faces render instead of a fallback. The type specimen itself, laid out
 * like `design/paper2/png/01-foundations.png`, is in [GalleryScreenshotTest].
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = Palma.QUALIFIERS)
class FoundationsScreenshotTest {
  @get:Rule val rule = createComposeRule()

  @Test
  fun bundledFontsRenderInsteadOfAFallback() {
    val widths = mutableMapOf<String, Int>()
    rule.capturePalma("paper-fonts-probe") {
      val measurer = rememberTextMeasurer()
      val type = InkTheme.type
      fun width(style: TextStyle) = measurer.measure("Afterlife of RSS", style).size.width
      widths["literata"] = width(type.entry)
      widths["literataDisplay"] = width(type.entry.copy(fontFamily = type.readingDisplay))
      widths["serif"] = width(type.entry.copy(fontFamily = FontFamily.Serif))
      widths["sans"] = width(type.item)
      widths["default"] = width(type.item.copy(fontFamily = FontFamily.Default))
    }
    rule.waitForIdle()
    // A font that failed to load falls back to the system face, which measures differently.
    assertNotEquals("Literata fell back to the system serif", widths["serif"], widths["literata"])
    assertNotEquals("Source Sans 3 fell back to the default", widths["default"], widths["sans"])
    // Two optical sizes of one family: the display cut is set tighter than the text cut.
    assertNotEquals(
      "Literata display is the text cut",
      widths["literata"],
      widths["literataDisplay"],
    )
  }
}
