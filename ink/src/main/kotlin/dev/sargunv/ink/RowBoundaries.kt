package dev.sargunv.ink

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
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
 * Rows are measured only when asked ([snapUp]), so registering costs nothing while a list scrolls.
 * Positions are in the window's pixel coordinates (as `boundsInWindow`), clipped to what is
 * visible: a row scrolled out of view, or not yet placed (a lazy list's prefetched item), counts as
 * no row, and a row cut by the list's edge counts as its visible part. Only use it on the main
 * thread.
 */
@Stable
public class RowBoundaries {
  private val rows = mutableMapOf<Any, () -> IntRange?>()

  /**
   * Moves [y] up to the top edge of the row it falls inside, or returns it unchanged if it falls on
   * a boundary between rows or outside every row. A row whose top is exactly [y] does not move it.
   * Where rows overlap (a row inside a section that is registered too), the innermost wins: the one
   * whose top is closest above [y].
   */
  public fun snapUp(y: Int): Int {
    var best: Int? = null
    for (range in rows.values) {
      val row = range() ?: continue
      if (row.first < y && y <= row.last && (best == null || row.first > best)) best = row.first
    }
    return best ?: y
  }

  /** The visible rows as `top until bottom` pixel ranges, sorted by their top edge. */
  internal val rowRanges: List<IntRange>
    get() = rows.values.mapNotNull { it() }.sortedBy { it.first }

  /** Registers a row whose current range [range] computes, null while it is not visible. */
  internal fun register(key: Any, range: () -> IntRange?) {
    rows[key] = range
  }

  /** Registers a fixed row, for tests. */
  internal fun update(key: Any, top: Int, bottom: Int) {
    val range = top until bottom
    if (bottom > top) register(key) { range } else remove(key)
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
 * whose text a popup's edge should not cut. It changes nothing about how the row looks, and does no
 * work while the page scrolls: the row is measured only when a popup asks.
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
  Modifier.Node(), LayoutAwareModifierNode, CompositionLocalConsumerModifierNode {
  private var registry: RowBoundaries? = null

  /** Set once the row has been placed: a measured but unplaced row has no position yet. */
  private var coordinates: LayoutCoordinates? = null

  override fun onPlaced(coordinates: LayoutCoordinates) {
    if (this.coordinates == null) {
      this.coordinates = coordinates
      registry = currentValueOf(LocalRowBoundaries)
      registry?.register(this, ::visibleRange)
    }
  }

  private fun visibleRange(): IntRange? {
    val layout = coordinates ?: return null
    if (!isAttached || !layout.isAttached) return null
    val bounds = layout.boundsInWindow()
    val top = bounds.top.roundToInt()
    val bottom = bounds.bottom.roundToInt()
    return if (bottom > top) top until bottom else null
  }

  override fun onDetach() {
    registry?.remove(this)
    registry = null
    coordinates = null
  }
}
