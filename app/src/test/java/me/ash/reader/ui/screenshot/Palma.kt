package me.ash.reader.ui.screenshot

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import java.io.File
import me.ash.reader.ui.theme.AppTheme

/**
 * The BOOX Palma's screen, which Paper's mockups (`design/paper2/png`) are rendered at: 824x1648 px
 * at 300 ppi, density 1.875 (about 440x879 dp).
 *
 * Screenshot tests run on Robolectric with native graphics, a plain `Application` (not the Hilt
 * one, so nothing starts in the background) and these qualifiers: a 440x880 dp window, 825x1650
 * px, since a qualifier cannot name the Palma's 439.47x878.93 dp. Captures are cropped to 824x1648
 * px; popups placed against the window's end or centre can land up to 1 px off.
 *
 * ```
 * @RunWith(RobolectricTestRunner::class)
 * @GraphicsMode(GraphicsMode.Mode.NATIVE)
 * @Config(qualifiers = Palma.QUALIFIERS, application = Application::class)
 * ```
 *
 * Render with `mise x -- ./gradlew :app:recordRoborazziGithubDebug` (add `--tests` with a class
 * name for one class); the images land in `app/build/outputs/roborazzi/`. A plain test run
 * composes and lays out every screen without writing images.
 */
object Palma {
    const val WIDTH_PX: Int = 824
    const val HEIGHT_PX: Int = 1648
    const val DENSITY: Float = 1.875f
    const val QUALIFIERS: String = "w440dp-h880dp-300dpi"

    /** Where screenshots are written, relative to the `app` module. */
    const val OUTPUT_DIR: String = "build/outputs/roborazzi"
}

/**
 * Renders [content] in the app theme ([AppTheme], with the default settings) at the Palma's
 * density, filling the window, and captures every window (popups included) as
 * `app/build/outputs/roborazzi/<name>.png` when Roborazzi records. Give the content its own page
 * background, as screens do (`RYScaffold` and ink's `Page` draw paper).
 *
 * Screens that need view models should be rendered from their stateless parts with fake data.
 */
@OptIn(ExperimentalRoborazziApi::class)
fun ComposeContentTestRule.capturePalmaScreen(
    name: String,
    dark: Boolean = false,
    beforeCapture: ComposeContentTestRule.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    setContent {
        CompositionLocalProvider(LocalDensity provides Density(Palma.DENSITY, fontScale = 1f)) {
            AppTheme(useDarkTheme = dark) { Box(Modifier.fillMaxSize()) { content() } }
        }
    }
    beforeCapture()
    waitForIdle()
    val path = "${Palma.OUTPUT_DIR}/$name.png"
    captureScreenRoboImage(path)
    cropToPalma(File(path))
}

private fun cropToPalma(file: File) {
    if (!file.exists()) return
    val image = BitmapFactory.decodeFile(file.path) ?: return
    if (image.width <= Palma.WIDTH_PX && image.height <= Palma.HEIGHT_PX) return
    val cropped =
        Bitmap.createBitmap(
            image,
            0,
            0,
            minOf(image.width, Palma.WIDTH_PX),
            minOf(image.height, Palma.HEIGHT_PX),
        )
    file.outputStream().use { cropped.compress(Bitmap.CompressFormat.PNG, 100, it) }
}
