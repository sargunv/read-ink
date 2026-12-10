package dev.sargunv.ink

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Places a [Dialog] on the page behind it: centred horizontally, and vertically at the centre of
 * the page, then moved up to the nearest boundary between the page's rows ([RowBoundaries.snapUp]),
 * so the dialog's top border never cuts a row's text in half. The page around the dialog stays as
 * it was, and lines up with the dialog's edge.
 *
 * The window size it is given is the space the page leaves visible, so with the keyboard up the
 * same rule applies to the space above the keyboard. A dialog taller than that space starts at its
 * top.
 *
 * [Dialog] creates one for you, with the page's [LocalRowBoundaries] read where the dialog is
 * called (before its window opens: inside the dialog, [LocalRowBoundaries] is the dialog window's
 * own).
 *
 * @param rowBoundaries the rows of the page behind the dialog, in the page window's pixels; null
 *   centres the dialog without snapping.
 */
public class CenteredDialogPosition(private val rowBoundaries: RowBoundaries?) :
  PopupPositionProvider {
  override fun calculatePosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset {
    val x = (windowSize.width - popupContentSize.width) / 2
    val maxTop = maxOf(0, windowSize.height - popupContentSize.height)
    val centred = (windowSize.height - popupContentSize.height).coerceAtLeast(0) / 2
    val top = rowBoundaries?.snapUp(centred) ?: centred
    return IntOffset(maxOf(0, x), top.coerceIn(0, maxTop))
  }

  override fun equals(other: Any?): Boolean =
    other is CenteredDialogPosition && rowBoundaries === other.rowBoundaries

  override fun hashCode(): Int = System.identityHashCode(rowBoundaries)
}
