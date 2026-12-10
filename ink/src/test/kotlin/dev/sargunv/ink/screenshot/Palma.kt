package dev.sargunv.ink.screenshot

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.captureRoboImage
import dev.sargunv.ink.InkColors
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.lightInk

/**
 * The BOOX Palma's screen, which Paper's mockups (`design/paper2/png`) are rendered at: 824x1648 px
 * at 300 ppi, density 1.875 (about 440x879 dp).
 *
 * Screenshot tests run on Robolectric with native graphics and these qualifiers (a window slightly
 * larger than the screen; [capturePalma] crops to the exact size):
 * ```
 * @RunWith(RobolectricTestRunner::class)
 * @GraphicsMode(GraphicsMode.Mode.NATIVE)
 * @Config(qualifiers = Palma.QUALIFIERS)
 * ```
 */
object Palma {
  const val WIDTH_PX: Int = 824
  const val HEIGHT_PX: Int = 1648
  const val DENSITY: Float = 1.875f
  const val QUALIFIERS: String = "w440dp-h880dp-300dpi"

  /** Where screenshots are written, relative to the `ink` module. */
  const val OUTPUT_DIR: String = "build/outputs/roborazzi"
}

/**
 * Renders [content] in an [InkTheme] on a [Palma]-sized page of [InkColors.paper], at the Palma's
 * exact density, and captures it as `ink/build/outputs/roborazzi/<name>.png` when Roborazzi records
 * (`./gradlew :ink:recordRoborazziDebug`). On a plain test run the content is still composed and
 * laid out, but nothing is written.
 */
fun ComposeContentTestRule.capturePalma(
  name: String,
  colors: InkColors = lightInk(),
  content: @Composable () -> Unit,
) {
  setContent {
    CompositionLocalProvider(LocalDensity provides Density(Palma.DENSITY, fontScale = 1f)) {
      InkTheme(colors = colors) {
        val density = LocalDensity.current
        Box(
          Modifier.requiredSize(
              with(density) { Palma.WIDTH_PX.toDp() },
              with(density) { Palma.HEIGHT_PX.toDp() },
            )
            .background(InkTheme.colors.paper)
            .testTag(PALMA_TAG),
        ) {
          content()
        }
      }
    }
  }
  onNodeWithTag(PALMA_TAG).captureRoboImage("${Palma.OUTPUT_DIR}/$name.png")
}

private const val PALMA_TAG = "palma"
