package dev.sargunv.ink

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Places a [Dialog] on the page behind it: centred horizontally, and vertically at the centre of
 * the space the system bars leave, then moved up to the nearest boundary between the page's rows
 * ([RowBoundaries.snapUp]), so the dialog's top border never cuts a row's text in half. The page
 * around the dialog stays as it was, and lines up with the dialog's edge. Where that boundary is
 * right under a bar's rule (the top bar's or the tabs'), the top border lies on the rule rather
 * than below it.
 *
 * The window size it is given is the space the page leaves visible, so with the keyboard up the
 * same rule applies to the space above the keyboard. A dialog taller than that space starts at its
 * top.
 *
 * Once placed, the dialog keeps its top edge while that space stays the same: a later step that
 * makes it taller extends it downward, and it moves up only as far as it must to stay within the
 * space. When the space changes (the keyboard comes or goes), it is placed afresh.
 *
 * It remembers where it last placed its dialog, so each dialog needs its own. [Dialog] creates one
 * for you, with the page's [LocalRowBoundaries] read where the dialog is called (before its window
 * opens: inside the dialog, [LocalRowBoundaries] is the dialog window's own).
 *
 * @param rowBoundaries the rows of the page behind the dialog, in the page window's pixels; null
 *   centres the dialog without snapping.
 */
public class CenteredDialogPosition(private val rowBoundaries: RowBoundaries?) :
  PopupPositionProvider, AreaPositionProvider {
  override fun calculatePosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset =
    calculatePosition(
      anchorBounds,
      IntRect(0, 0, windowSize.width, windowSize.height),
      layoutDirection,
      popupContentSize,
    )

  override fun calculatePosition(
    anchorBounds: IntRect,
    area: IntRect,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset {
    val x = area.left + maxOf(0, area.width - popupContentSize.width) / 2
    val maxTop = maxOf(area.top, area.bottom - popupContentSize.height)
    val top =
      if (area == placedArea) placedTop.coerceIn(area.top, maxTop)
      else centredTop(area, popupContentSize).coerceIn(area.top, maxTop)
    placedArea = area
    placedTop = top
    return IntOffset(x, top)
  }

  /** Where the dialog was last placed, and the space it was placed in. */
  private var placedArea: IntRect? = null
  private var placedTop = 0

  private fun centredTop(area: IntRect, popupContentSize: IntSize): Int {
    val centred = area.top + maxOf(0, area.height - popupContentSize.height) / 2
    val snapped = rowBoundaries?.snapUp(centred) ?: centred
    // Right under a bar's rule, the border goes on the rule: side by side they read as one heavy
    // line.
    return snapped - (rowBoundaries?.ruleEndingAt(snapped) ?: 0)
  }

  override fun equals(other: Any?): Boolean =
    other is CenteredDialogPosition && rowBoundaries === other.rowBoundaries

  override fun hashCode(): Int = System.identityHashCode(rowBoundaries)
}

/**
 * A popup position provider that is given the visible area of the page's window (the part system
 * bars and the keyboard leave) rather than only its bottom-right corner, so it can centre within
 * it. Ink's popup window prefers this method when a provider implements it.
 */
internal interface AreaPositionProvider {
  fun calculatePosition(
    anchorBounds: IntRect,
    area: IntRect,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset
}
