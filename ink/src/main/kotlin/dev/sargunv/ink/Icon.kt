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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp

/**
 * Draws the glyph [imageVector] tinted with [tint], at [size].
 *
 * Paper's glyphs are drawn on a 24-unit grid at a whole number of device pixels per unit, so their
 * strokes land on whole pixels. The default [size], [InkSize.icon], is that grid for the screen (48
 * px on a BOOX Palma); use [InkSize.iconInline] for a glyph set in a line of text. Other sizes
 * scale the glyph and may blur its strokes on the panel.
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
  val painter = rememberVectorPainter(imageVector)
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
      .paint(painter, colorFilter = colorFilter, contentScale = ContentScale.Fit)
      .then(semantics),
  )
}
