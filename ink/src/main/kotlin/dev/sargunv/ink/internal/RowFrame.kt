package dev.sargunv.ink.internal

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InvertedScope
import dev.sargunv.ink.invertedBlock
import dev.sargunv.ink.pixelSnap
import dev.sargunv.ink.rowBoundary
import kotlin.math.roundToInt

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
  onBlockPlaced: ((IntRect) -> Unit)?,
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
      .blockPlacement(onBlockPlaced, blockStart, ruleInset, blockBottom)
      .rowHairline(visible = hairline && !shown, start = hairlineStart, end = ruleInset)
      .invertedBlock(shown, start = blockStart, end = ruleInset, bottom = blockBottom)
      .then(clickable),
    propagateMinConstraints = true,
  ) {
    InvertedScope(shown, content)
  }
}

@Composable
private fun Modifier.blockPlacement(
  onBlockPlaced: ((IntRect) -> Unit)?,
  start: Dp,
  end: Dp,
  bottom: Dp,
): Modifier {
  if (onBlockPlaced == null) return this
  val density = LocalDensity.current
  val ltr = LocalLayoutDirection.current == LayoutDirection.Ltr
  var last by remember { mutableStateOf<IntRect?>(null) }
  return onGloballyPositioned { coordinates ->
    val origin = coordinates.positionInWindow()
    val startPx = with(density) { start.roundToPx() }
    val endPx = with(density) { end.roundToPx() }
    val left = origin.x.roundToInt() + if (ltr) startPx else endPx
    val right = origin.x.roundToInt() + coordinates.size.width - if (ltr) endPx else startPx
    val top = origin.y.roundToInt()
    val blockBottom = top + coordinates.size.height - with(density) { bottom.roundToPx() }
    val rect = IntRect(left, top, right, blockBottom)
    if (rect != last) {
      last = rect
      onBlockPlaced(rect)
    }
  }
}
