package dev.sargunv.ink

import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.modifier.ModifierLocalModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import dev.sargunv.ink.internal.ModifierLocalPageRows
import dev.sargunv.ink.internal.PageRows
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

  /** The thickness in pixels of the rule along the bottom of each row that ends in one. */
  private val bottomRules = mutableMapOf<Any, Int>()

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

  /**
   * The thickness in pixels of the rule (a bar's or the tabs' 2 px line) that ends a visible row
   * right above [y], or 0 if no row ending in a rule has its bottom at [y]. A dialog whose top
   * lands there moves up by this much, so its top border lies on the rule instead of doubling it.
   */
  internal fun ruleEndingAt(y: Int): Int {
    var widest = 0
    for ((key, rulePx) in bottomRules) {
      val row = rows[key]?.invoke() ?: continue
      if (row.last + 1 == y) widest = maxOf(widest, rulePx)
    }
    return widest
  }

  /** The visible rows as `top until bottom` pixel ranges, sorted by their top edge. */
  internal val rowRanges: List<IntRange>
    get() = rows.values.mapNotNull { it() }.sortedBy { it.first }

  /** Registers a row whose current range [range] computes, null while it is not visible. */
  internal fun register(key: Any, bottomRulePx: Int = 0, range: () -> IntRange?) {
    rows[key] = range
    if (bottomRulePx > 0) bottomRules[key] = bottomRulePx else bottomRules.remove(key)
  }

  /** Registers a fixed row, for tests. */
  internal fun update(key: Any, top: Int, bottom: Int, bottomRulePx: Int = 0) {
    val range = top until bottom
    if (bottom > top) register(key, bottomRulePx) { range } else remove(key)
  }

  internal fun remove(key: Any) {
    rows.remove(key)
    bottomRules.remove(key)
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
 *
 * Inside a paged list ([paged], [pagedVerticalScroll]) it is also a row a page never cuts: pages
 * start and end on the edges of these rows. Paper's rows, section headings and date dividers apply
 * it themselves; apply it to an app's own row-like elements in a paged list.
 */
public fun Modifier.rowBoundary(): Modifier = rowBoundary(keepWithNext = false)

/**
 * [rowBoundary] for a heading: with [keepWithNext], a page may not end just after this row while a
 * row follows it, so the heading starts the next page with the row it introduces rather than end a
 * page alone, as a book keeps a heading with its text. Paper's [SectionHeading] and [DateDivider]
 * do this themselves; use it on an app's own headings in a paged list.
 *
 * @param keepWithNext whether a page may not end just after this row while a row follows it.
 */
public fun Modifier.rowBoundary(keepWithNext: Boolean): Modifier =
  this then RowBoundaryElement(0, keepWithNext)

/**
 * [rowBoundary] for a bar whose last [bottomRulePx] pixels are its rule (the top bar, the tabs): a
 * dialog snapped to the boundary below it puts its top border on the rule.
 */
internal fun Modifier.rowBoundary(bottomRulePx: Int, keepWithNext: Boolean = false): Modifier =
  this then RowBoundaryElement(bottomRulePx, keepWithNext)

private data class RowBoundaryElement(val bottomRulePx: Int, val keepWithNext: Boolean) :
  ModifierNodeElement<RowBoundaryNode>() {
  override fun create() = RowBoundaryNode(bottomRulePx, keepWithNext)

  override fun update(node: RowBoundaryNode) {
    if (node.keepWithNext != keepWithNext) {
      node.keepWithNext = keepWithNext
      node.reregisterRow()
    }
    if (node.bottomRulePx != bottomRulePx) {
      node.bottomRulePx = bottomRulePx
      node.reregister()
    }
  }

  override fun InspectorInfo.inspectableProperties() {
    name = "rowBoundary"
    properties["bottomRulePx"] = bottomRulePx
    properties["keepWithNext"] = keepWithNext
  }
}

private class RowBoundaryNode(var bottomRulePx: Int, var keepWithNext: Boolean) :
  Modifier.Node(),
  LayoutAwareModifierNode,
  CompositionLocalConsumerModifierNode,
  ModifierLocalModifierNode {
  private var registry: RowBoundaries? = null

  /** The paged list this row is in, if any. */
  private var pageRows: PageRows? = null

  /** Set once the row has been placed: a measured but unplaced row has no position yet. */
  private var coordinates: LayoutCoordinates? = null

  override fun onPlaced(coordinates: LayoutCoordinates) {
    if (this.coordinates == null) {
      this.coordinates = coordinates
      registry = currentValueOf(LocalRowBoundaries)
      registry?.register(this, bottomRulePx, ::visibleRange)
    }
    // Read again each time: the paged list around may have been given a new paged state.
    val current = ModifierLocalPageRows.current
    if (current !== pageRows) {
      pageRows?.remove(this)
      pageRows = current
      current?.add(this, keepWithNext, ::placedCoordinates)
    } else {
      current?.placed(this)
    }
  }

  private fun placedCoordinates(): LayoutCoordinates? {
    val layout = coordinates ?: return null
    return if (isAttached && layout.isAttached) layout else null
  }

  fun reregister() {
    registry?.register(this, bottomRulePx, ::visibleRange)
  }

  fun reregisterRow() {
    pageRows?.add(this, keepWithNext, ::placedCoordinates)
  }

  private fun visibleRange(): IntRange? {
    val layout = coordinates ?: return null
    if (!isAttached || !layout.isAttached) return null
    val bounds = layout.boundsInWindow()
    val top = bounds.top.roundToInt()
    val bottom = bounds.bottom.roundToInt()
    return if (bottom > top) top until bottom else null
  }

  override fun onDetach() = unregister()

  /**
   * A lazy list's item that leaves the screen may be kept for reuse: deactivated, still attached
   * and never placed again until it is reused, so its coordinates keep their last place. It is
   * reset then, and must not count as a row where it last was.
   */
  override fun onReset() = unregister()

  private fun unregister() {
    registry?.remove(this)
    registry = null
    pageRows?.remove(this)
    pageRows = null
    coordinates = null
  }
}
