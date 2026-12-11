package dev.sargunv.ink

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import dev.sargunv.ink.icons.IconGridUnits
import dev.sargunv.ink.icons.iconStrokePx
import dev.sargunv.ink.icons.snappedTo

/**
 * Draws the glyph [imageVector] tinted with [tint], at [size].
 *
 * Paper's glyphs ([dev.sargunv.ink.icons.InkIcons]) are drawn on a 24-unit grid at a whole number
 * of device pixels per unit, so their strokes land on whole pixels and the panel has no gray fringe
 * to dither. The default [size], [InkSize.icon], is that grid for the screen (48 px on a BOOX
 * Palma, with a [LocalIconStroke] of 3 px); use [InkSize.iconInline] for a glyph set in a line of
 * text. At any size that is a whole multiple of 24 px, an `InkIcons` glyph is redrawn with whole-
 * pixel strokes for that grid; other sizes scale the glyph and may blur its strokes on the panel.
 *
 * An icon draws only its glyph. A tappable glyph belongs on a 48 dp target (see [touchTarget]);
 * nothing is drawn around it.
 *
 * @param imageVector the glyph.
 * @param contentDescription text for accessibility services, or null for a decorative glyph or one
 *   whose meaning a neighboring label already gives.
 * @param modifier the [Modifier] for this icon.
 * @param tint the color, [LocalContentColor] by default; [Color.Unspecified] draws the vector's own
 *   colors.
 * @param size the glyph's width and height.
 */
@Composable
public fun Icon(
  imageVector: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  tint: Color = LocalContentColor.current,
  size: Dp = InkTheme.size.icon,
) {
  val density = LocalDensity.current
  val sizePx = with(density) { size.roundToPx() }
  val gridPx = gridUnitPx(density)
  val barStroke = LocalIconStroke.current
  val snapped =
    remember(imageVector, sizePx, gridPx, barStroke) {
      val unitPx = sizePx / IconGridUnits
      if (unitPx < 1 || sizePx % IconGridUnits != 0) {
        imageVector
      } else {
        imageVector.snappedTo(unitPx, if (unitPx == gridPx) barStroke else iconStrokePx(unitPx))
      }
    }
  Icon(rememberVectorPainter(snapped), contentDescription, modifier, tint, size)
}

/**
 * Draws [painter] tinted with [tint], at [size]: for a glyph that is not an [ImageVector], such as
 * a brand mark from a drawable. Paper's own glyphs should use the [ImageVector] overload, which
 * keeps their strokes on whole pixels.
 *
 * @param painter the glyph.
 * @param contentDescription text for accessibility services, or null for a decorative glyph.
 * @param modifier the [Modifier] for this icon.
 * @param tint the color, [LocalContentColor] by default; [Color.Unspecified] draws the painter's
 *   own colors, as a multi-colored brand mark needs.
 * @param size the glyph's width and height.
 */
@Composable
public fun Icon(
  painter: Painter,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  tint: Color = LocalContentColor.current,
  size: Dp = InkTheme.size.icon,
) {
  val colorFilter = remember(tint) { if (tint.isSpecified) ColorFilter.tint(tint) else null }
  val semantics =
    if (contentDescription != null) {
      Modifier.semantics {
        this.contentDescription = contentDescription
        role = Role.Image
      }
    } else {
      Modifier
    }
  Box(
    modifier
      .size(size)
      .paint(painter, colorFilter = colorFilter, contentScale = ContentScale.FillBounds)
      .then(semantics),
  )
}
