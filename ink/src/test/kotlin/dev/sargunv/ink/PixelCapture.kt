package dev.sargunv.ink

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.rules.ActivityScenarioRule
import dev.sargunv.ink.screenshot.Palma
import kotlin.math.roundToInt

internal typealias InkTestRule =
  AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>

/** Sets [content] in an [InkTheme] at the Palma's density, on a page exactly its width. */
internal fun InkTestRule.setInkContent(content: @Composable () -> Unit) {
  setContent {
    CompositionLocalProvider(LocalDensity provides Density(Palma.DENSITY, 1f)) {
      InkTheme {
        val width = with(LocalDensity.current) { Palma.WIDTH_PX.toDp() }
        Box(Modifier.requiredWidth(width).background(InkTheme.colors.paper)) { content() }
      }
    }
  }
}

/** The pixels of one node, read from a software drawing of the whole window. */
internal class NodePixels(
  private val bitmap: Bitmap,
  private val left: Int,
  private val top: Int,
  val width: Int,
  val height: Int,
) {
  operator fun get(x: Int, y: Int): Color = Color(bitmap.getPixel(left + x, top + y))

  fun all(): List<Int> =
    (0 until height).flatMap { y ->
      (0 until width).map { x -> bitmap.getPixel(left + x, top + y) }
    }
}

/**
 * Draws the window as it is now (without advancing the clock) and returns the pixels of the node
 * tagged [tag].
 */
internal fun InkTestRule.pixelsOf(tag: String): NodePixels {
  val bounds = onNodeWithTag(tag).fetchSemanticsNode().boundsInWindow
  val root = activity.window.decorView
  val bitmap = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
  runOnUiThread { root.draw(Canvas(bitmap)) }
  return NodePixels(
    bitmap,
    bounds.left.roundToInt(),
    bounds.top.roundToInt(),
    bounds.width.roundToInt(),
    bounds.height.roundToInt(),
  )
}
