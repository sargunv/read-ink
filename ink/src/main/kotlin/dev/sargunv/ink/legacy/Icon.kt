package dev.sargunv.ink.legacy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.paint
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs

/** Default size of an [Icon] whose painter has no intrinsic size. */
private val DefaultIconSize = 24.dp

/**
 * Draws [imageVector] tinted with [tint].
 *
 * Icons are a strong cue on e-ink where color is unavailable: prefer filled glyphs for selected
 * states and outlined glyphs for unselected ones.
 *
 * @param imageVector the vector to draw.
 * @param contentDescription text for accessibility services, or null for decorative icons.
 * @param modifier the [Modifier] for this icon; sizes to 24 dp unless constrained.
 * @param tint the tint, [LocalContentColor] by default; [Color.Unspecified] draws untinted.
 */
@Composable
public fun Icon(
  imageVector: ImageVector,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  tint: Color = LocalContentColor.current,
) {
  Icon(rememberVectorPainter(imageVector), contentDescription, modifier, tint)
}

/**
 * Draws [painter] tinted with [tint]. See the [ImageVector] overload for the parameters.
 *
 * @param painter the painter to draw, such as a vector or bitmap resource.
 */
@Composable
public fun Icon(
  painter: Painter,
  contentDescription: String?,
  modifier: Modifier = Modifier,
  tint: Color = LocalContentColor.current,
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
      .defaultSizeFor(painter)
      .paint(painter, colorFilter = colorFilter, contentScale = ContentScale.Fit)
      .then(semantics),
  )
}

private fun Modifier.defaultSizeFor(painter: Painter): Modifier {
  val intrinsic = painter.intrinsicSize
  val hasIntrinsicSize =
    intrinsic != Size.Unspecified && intrinsic.width.isFinite() && intrinsic.height.isFinite()
  return if (!hasIntrinsicSize) {
    size(DefaultIconSize)
  } else {
    this
  }
}

@Preview
@Composable
private fun IconPreview() {
  InkTheme {
    Surface {
      Row {
        Icon(InkGlyphs.Check, contentDescription = null)
        Icon(InkGlyphs.ArrowDown, contentDescription = null)
        Icon(InkGlyphs.Hourglass, contentDescription = null)
      }
    }
  }
}
