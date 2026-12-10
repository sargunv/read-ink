package dev.sargunv.ink.legacy.internal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * The few glyphs ink components draw themselves. Ink cannot depend on an icon library, so these are
 * drawn here as simple strokes on a 24-unit grid. Tint them with `Icon(tint = ...)`.
 */
internal object InkGlyphs {
  val Check: ImageVector by lazy {
    strokeGlyph("Check") {
      moveTo(5f, 12.5f)
      lineTo(10f, 17.5f)
      lineTo(19f, 7f)
    }
  }

  val ArrowDown: ImageVector by lazy {
    strokeGlyph("ArrowDown") {
      moveTo(12f, 4f)
      lineTo(12f, 19.5f)
      moveTo(6f, 13.5f)
      lineTo(12f, 19.5f)
      lineTo(18f, 13.5f)
    }
  }

  /** An error mark: an exclamation point in a ring. */
  val Error: ImageVector by lazy {
    strokeGlyph("Error") {
      moveTo(12f, 3.5f)
      arcTo(8.5f, 8.5f, 0f, true, true, 11.99f, 3.5f)
      moveTo(12f, 7.5f)
      lineTo(12f, 13f)
      moveTo(12f, 16.5f)
      lineTo(12f, 16.6f)
    }
  }

  /** A static "busy" glyph, used where Material would spin. */
  val Hourglass: ImageVector by lazy {
    ImageVector.Builder("Hourglass", 24.dp, 24.dp, 24f, 24f)
      .path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
      ) {
        moveTo(6f, 3f)
        lineTo(18f, 3f)
        moveTo(6f, 21f)
        lineTo(18f, 21f)
        moveTo(7.5f, 3f)
        lineTo(7.5f, 7f)
        lineTo(12f, 12f)
        lineTo(7.5f, 17f)
        lineTo(7.5f, 21f)
        moveTo(16.5f, 3f)
        lineTo(16.5f, 7f)
        lineTo(12f, 12f)
        lineTo(16.5f, 17f)
        lineTo(16.5f, 21f)
      }
      .path(fill = SolidColor(Color.Black)) {
        moveTo(9f, 20f)
        lineTo(12f, 16.5f)
        lineTo(15f, 20f)
        close()
      }
      .build()
  }

  private fun strokeGlyph(name: String, pathBuilder: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
      .path(
        stroke = SolidColor(Color.Black),
        strokeLineWidth = 2.5f,
        strokeLineCap = StrokeCap.Round,
        strokeLineJoin = StrokeJoin.Round,
        pathBuilder = pathBuilder,
      )
      .build()
}
