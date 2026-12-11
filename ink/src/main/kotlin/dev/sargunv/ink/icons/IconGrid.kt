package dev.sargunv.ink.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.roundToInt

/** Side of the icon grid, in units. */
internal const val IconGridUnits: Int = 24

/** Stroke width the [InkIcons] vectors are built with, in units. */
internal const val IconStrokeUnits: Float = 1.5f

/** Shift, right and down, the [InkIcons] vectors are built with, in units (3 px at 2 px/unit). */
internal const val IconShiftUnits: Float = 0.25f

/** Name of the group in every [InkIcons] vector that carries the pixel-snapping shift. */
internal const val IconSnapGroupName: String = "ink-snap"

/**
 * Device pixels per icon unit at [density] (px per dp): `max(1, round(density))`, so a unit is a
 * whole number of pixels. 2 on the Palma (1.875 px/dp), where a 24-unit glyph is 48 px (25.6 dp).
 */
internal fun iconUnitPx(density: Float): Int = max(1, density.roundToInt())

/**
 * Stroke width in whole device pixels for a grid of [unitPx] pixels per unit: 1.5 units rounded, so
 * 2 px at 1 px/unit, 3 px at 2, 5 px at 3 and 6 px at 4.
 */
internal fun iconStrokePx(unitPx: Int): Int = max(1, (IconStrokeUnits * unitPx).roundToInt())

/**
 * Returns this [InkIcons] glyph redrawn for a grid of [unitPx] device pixels per unit, with strokes
 * [strokePx] device pixels wide.
 *
 * Paths run along whole units, so a stroke's center line sits on a pixel boundary. The glyph is
 * shifted by half a pixel when [strokePx] is odd (none when even), which puts both edges of every
 * straight stroke on whole pixels: no gray fringe for the panel to dither. The vectors are built
 * for 3 px at 2 px per unit (a 1.5-unit stroke, a quarter-unit shift); for that grid, and for
 * vectors that are not [InkIcons] glyphs, this returns the receiver.
 *
 * Draw the result at exactly `24 * unitPx` pixels, at a whole-pixel position (Compose layout
 * positions are whole pixels).
 */
internal fun ImageVector.snappedTo(unitPx: Int, strokePx: Int): ImageVector {
  require(unitPx >= 1 && strokePx >= 1) { "unitPx and strokePx must be positive" }
  val snap = root.singleOrNull() as? VectorGroup ?: return this
  if (snap.name != IconSnapGroupName) return this
  val strokeUnits = strokePx.toFloat() / unitPx
  val shiftUnits = (strokePx % 2) / (2f * unitPx)
  if (strokeUnits == IconStrokeUnits && shiftUnits == snap.translationX) return this
  return ImageVector.Builder(
      name = name,
      defaultWidth = defaultWidth,
      defaultHeight = defaultHeight,
      viewportWidth = viewportWidth,
      viewportHeight = viewportHeight,
      tintColor = tintColor,
      tintBlendMode = tintBlendMode,
      autoMirror = autoMirror,
    )
    .addGroup(name = IconSnapGroupName, translationX = shiftUnits, translationY = shiftUnits)
    .apply { snap.forEach { addRestroked(it, strokeUnits) } }
    .clearGroup()
    .build()
}

private fun VectorGroup.singleOrNull(): VectorNode? = if (size == 1) get(0) else null

private fun ImageVector.Builder.addRestroked(node: VectorNode, strokeUnits: Float) {
  when (node) {
    is VectorPath ->
      addPath(
        pathData = node.pathData,
        pathFillType = node.pathFillType,
        name = node.name,
        fill = node.fill,
        fillAlpha = node.fillAlpha,
        stroke = node.stroke,
        strokeAlpha = node.strokeAlpha,
        strokeLineWidth = if (node.stroke != null) strokeUnits else node.strokeLineWidth,
        strokeLineCap = node.strokeLineCap,
        strokeLineJoin = node.strokeLineJoin,
        strokeLineMiter = node.strokeLineMiter,
        trimPathStart = node.trimPathStart,
        trimPathEnd = node.trimPathEnd,
        trimPathOffset = node.trimPathOffset,
      )
    is VectorGroup -> {
      addGroup(
        name = node.name,
        rotate = node.rotation,
        pivotX = node.pivotX,
        pivotY = node.pivotY,
        scaleX = node.scaleX,
        scaleY = node.scaleY,
        translationX = node.translationX,
        translationY = node.translationY,
        clipPathData = node.clipPathData,
      )
      node.forEach { addRestroked(it, strokeUnits) }
      clearGroup()
    }
  }
}

// Builders for the generated InkIcons.kt.

private val Ink = SolidColor(Color.Black)

/**
 * Builds a glyph on the 24-unit grid, inside the quarter-unit snapping group. An [autoMirror] glyph
 * is drawn mirrored in right-to-left layouts.
 */
internal fun inkIcon(
  name: String,
  autoMirror: Boolean = false,
  content: ImageVector.Builder.() -> Unit,
): ImageVector =
  ImageVector.Builder(
      name = name,
      defaultWidth = IconGridUnits.dp,
      defaultHeight = IconGridUnits.dp,
      viewportWidth = IconGridUnits.toFloat(),
      viewportHeight = IconGridUnits.toFloat(),
      autoMirror = autoMirror,
    )
    .addGroup(
      name = IconSnapGroupName,
      translationX = IconShiftUnits,
      translationY = IconShiftUnits,
    )
    .apply(content)
    .clearGroup()
    .build()

/** A stroked path, 1.5 units wide; [filled] also fills it, as an SVG path with both does. */
internal fun ImageVector.Builder.stroke(
  cap: StrokeCap = StrokeCap.Square,
  join: StrokeJoin = StrokeJoin.Miter,
  filled: Boolean = false,
  pathBuilder: PathBuilder.() -> Unit,
): ImageVector.Builder =
  path(
    fill = if (filled) Ink else null,
    stroke = Ink,
    strokeLineWidth = IconStrokeUnits,
    strokeLineCap = cap,
    strokeLineJoin = join,
    strokeLineMiter = 10f,
    pathBuilder = pathBuilder,
  )

/** A filled path with no stroke. */
internal fun ImageVector.Builder.fill(
  fillType: PathFillType = PathFillType.NonZero,
  pathBuilder: PathBuilder.() -> Unit,
): ImageVector.Builder = path(fill = Ink, pathFillType = fillType, pathBuilder = pathBuilder)
