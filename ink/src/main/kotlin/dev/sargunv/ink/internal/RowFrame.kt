package dev.sargunv.ink.internal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InvertedScope
import dev.sargunv.ink.invertedBlock
import dev.sargunv.ink.pixelSnap
import dev.sargunv.ink.rowBoundary

// The frame every Paper row shares: pixel-snapped height, a registered row boundary, the hairline
// at its bottom, the inverted block within the rule extent, and the press handling that drives it.

/**
 * Lays out [content] as one of Paper's full-width rows. [content] gets the row's minimum height
 * (center it vertically) and is drawn in an [InvertedScope] while the row is pressed or [inverted].
 */
@Composable
internal fun RowFrame(
  modifier: Modifier,
  minHeight: Dp,
  onClick: (() -> Unit)?,
  onLongClick: (() -> Unit)?,
  enabled: Boolean,
  inverted: Boolean,
  role: Role?,
  blockStart: Dp,
  hairline: Boolean,
  hairlineStart: Dp,
  interactionSource: MutableInteractionSource?,
  blockBottom: Dp = 0.dp,
  content: @Composable () -> Unit,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val pressed by source.collectIsHeldPressedAsState()
  val shown = inverted || (pressed && enabled && onClick != null)
  val ruleInset = InkTheme.space.ruleInset
  val clickable =
    if (onClick != null) {
      Modifier.combinedClickable(
        interactionSource = source,
        // The row draws its own pressed state; the theme's would invert it a second time.
        indication = null,
        enabled = enabled,
        role = role,
        onLongClick = onLongClick,
        onClick = onClick,
      )
    } else {
      Modifier
    }
  Box(
    modifier
      .fillMaxWidth()
      .pixelSnap(minHeight)
      .rowBoundary()
      .rowHairline(visible = hairline && !shown, start = hairlineStart, end = ruleInset)
      .invertedBlock(shown, start = blockStart, end = ruleInset, bottom = blockBottom)
      .then(clickable),
    propagateMinConstraints = true,
  ) {
    InvertedScope(shown, content)
  }
}
