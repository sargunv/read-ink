package dev.sargunv.ink

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import kotlin.math.roundToInt

/**
 * The vertical extents of the rows a window's page currently shows, registered with [rowBoundary],
 * so that a popup over the page can line its top edge up with the boundary between two rows instead
 * of cutting a row's text in half (a dialog is centred, then moved up to the nearest boundary).
 *
 * Each of ink's windows (the activity's [InkTheme], and every popup) has its own, available as
 * [LocalRowBoundaries]. Read the page's registry where a popup is called, before its window opens:
 * inside the popup, [LocalRowBoundaries] is the popup's own.
 *
 * Positions are in the window's pixel coordinates (as `boundsInWindow`), clipped to what is
 * visible: rows of a lazy list that are scrolled out of view are not registered, and a row cut by
 * the list's edge registers its visible part. Only use it on the main thread.
 */
@Stable
public class RowBoundaries {
  private val rows = mutableMapOf<Any, Pair<Int, Int>>()

  /** The registered rows as `top until bottom` pixel ranges, sorted by their top edge. */
  public val rowRanges: List<IntRange>
    get() = rows.values.sortedBy { it.first }.map { (top, bottom) -> top until bottom }

  /**
   * Moves [y] up to the top edge of the row it falls inside, or returns it unchanged if it falls on
   * a boundary between rows or outside every row. A row whose top is exactly [y] does not move it.
   */
  public fun snapUp(y: Int): Int {
    for ((top, bottom) in rows.values) {
      if (top < y && y < bottom) return top
    }
    return y
  }

  internal fun update(key: Any, top: Int, bottom: Int) {
    if (bottom > top) rows[key] = top to bottom else rows.remove(key)
  }

  internal fun remove(key: Any) {
    rows.remove(key)
  }
}

/** The [RowBoundaries] of the current window. Null outside ink's windows. */
public val LocalRowBoundaries: ProvidableCompositionLocal<RowBoundaries?> =
  staticCompositionLocalOf {
    null
  }

/**
 * Registers this row's top and bottom edges in the window's [LocalRowBoundaries] while it is
 * visible, for popup placement. Apply it to each row of a page (list rows, section headings, tabs)
 * whose text a popup's edge should not cut. It changes nothing about how the row looks.
 */
public fun Modifier.rowBoundary(): Modifier = this then RowBoundaryElement

private data object RowBoundaryElement : ModifierNodeElement<RowBoundaryNode>() {
  override fun create() = RowBoundaryNode()

  override fun update(node: RowBoundaryNode) = Unit

  override fun InspectorInfo.inspectableProperties() {
    name = "rowBoundary"
  }
}

private class RowBoundaryNode :
  Modifier.Node(), GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
  private var registry: RowBoundaries? = null

  override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
    val current = currentValueOf(LocalRowBoundaries)
    if (current !== registry) {
      registry?.remove(this)
      registry = current
    }
    val bounds = coordinates.boundsInWindow()
    current?.update(this, bounds.top.roundToInt(), bounds.bottom.roundToInt())
  }

  override fun onDetach() {
    registry?.remove(this)
    registry = null
  }
}
