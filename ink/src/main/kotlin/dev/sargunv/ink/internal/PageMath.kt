package dev.sargunv.ink.internal

/**
 * A vertical extent of paged content, in pixels along the content (0 at its start), for [PageMath].
 *
 * @property top the first pixel.
 * @property bottom one past the last pixel.
 * @property atomic whether a page edge may not fall inside it: a row (`Modifier.rowBoundary`), or a
 *   lazy list item with no rows of its own. A lazy item that holds rows is not atomic: a page may
 *   end between its rows, and its own edges are still places a page may end.
 * @property row whether it is a registered row, as opposed to a lazy list item. Trailing space with
 *   no row in it does not make a page of its own ([PageMath.nextStart]).
 * @property keepWithNext whether a page may not end just after this row while a row follows it: a
 *   section heading goes to the next page with its first row rather than end a page alone.
 */
internal data class PageSpan(
  val top: Int,
  val bottom: Int,
  val atomic: Boolean,
  val row: Boolean = atomic,
  val keepWithNext: Boolean = false,
)

/**
 * The page arithmetic of Paper's paging (paper.md 4.18), on [PageSpan]s in content pixels. Pure, so
 * the snapping rules are unit tested apart from Compose.
 *
 * A *cut* is a place a page may start or end: the edge of a span, or the content's start or end,
 * that falls strictly inside no atomic span.
 */
internal class PageMath(
  private val spans: List<PageSpan>,
  /** The content's first pixel. */
  private val start: Int,
  /** One past the content's last pixel, or null while it is not known. */
  private val end: Int?,
  /** How far trailing space with no row in it may run past a page without making another. */
  private val slack: Int = 0,
) {
  /** Atomic spans merged where they overlap (but not where they only touch), by top. */
  private val blocked: List<IntRange> = run {
    val sorted = spans.filter { it.atomic && it.bottom > it.top }.sortedBy { it.top }
    val merged = mutableListOf<IntRange>()
    var top = 0
    var bottom = 0
    var open = false
    for (span in sorted) {
      if (open && span.top < bottom) {
        bottom = maxOf(bottom, span.bottom)
      } else {
        if (open) merged += top until bottom
        top = span.top
        bottom = span.bottom
        open = true
      }
    }
    if (open) merged += top until bottom
    merged
  }

  /** Every cut, ascending. */
  val cuts: IntArray = run {
    val edges = sortedSetOf(start)
    if (end != null) edges += end
    for (span in spans) {
      edges += span.top
      edges += span.bottom
    }
    edges.filter { isCut(it) && it >= start && (end == null || it <= end) }.toIntArray()
  }

  /** Whether a page may start or end at [y]: no atomic span has [y] strictly inside it. */
  fun isCut(y: Int): Boolean {
    var low = 0
    var high = blocked.size - 1
    while (low <= high) {
      val mid = (low + high) ushr 1
      val range = blocked[mid]
      when {
        y <= range.first -> high = mid - 1
        y > range.last -> low = mid + 1
        else -> return false // range.first < y <= range.last, so strictly inside.
      }
    }
    return true
  }

  /**
   * Where the page after the one starting at [top] starts, or null if that page is the last: the
   * first row that does not fit whole on a page [height] tall, which is the last cut at or above
   * the page's bottom edge. If no cut falls on the page (a row taller than the page runs through
   * it), the next page starts one [height] further down, so a tall row is shown a page at a time.
   *
   * There is no next page when the content's end is on this page, or past it by at most the slack
   * with no row reaching into that space: padding at the end of a list is not a page of its own.
   */
  fun nextStart(top: Int, height: Int): Int? {
    if (height <= 0) return null
    val bottom = top + height
    if (end != null) {
      if (end <= bottom) return null
      if (end - bottom <= slack && spans.none { it.row && it.bottom > bottom && it.top < end }) {
        return null
      }
    }
    var cut: Int? = null
    for (y in cuts) {
      if (y > bottom) break
      if (y > top) cut = y
    }
    return if (cut == null) bottom else keepWithNext(top, cut)
  }

  /**
   * [cut], moved up above any headings ([PageSpan.keepWithNext] rows) the page would otherwise end
   * on, so they start the next page with the row they introduce. Never moved to [top] or above (a
   * page of headings alone ends where it must), nor when nothing follows them.
   */
  private fun keepWithNext(top: Int, cut: Int): Int {
    if (spans.none { it.keepWithNext }) return cut
    if (spans.none { it.atomic && it.top >= cut }) return cut
    var y = cut
    while (true) {
      // The page's last row, or an atomic lazy item with no rows (which is one row): only a
      // heading there keeps with what follows it.
      val last =
        spans.filter { it.atomic && it.bottom <= y && it.bottom > top }.maxByOrNull { it.bottom }
      if (last == null || !last.keepWithNext || last.top <= top || !isCut(last.top)) return y
      // Space between the heading and the cut (padding) holds no row, so it moves with it.
      y = last.top
    }
  }

  /**
   * Where the page before the one starting at [top] starts, or null if [top] is at the content's
   * start: the page ends just above [top], so it starts at the first cut at most [height] above it.
   * If no cut falls there (a row taller than the page runs through it), it starts one [height]
   * further up, but never before the content's start.
   */
  fun previousStart(top: Int, height: Int): Int? {
    if (top <= start) return null
    if (height <= 0) return start
    for (y in cuts) {
      if (y >= top) break
      if (y >= top - height) return y
    }
    return maxOf(start, top - height)
  }

  /**
   * The starts of the pages from the content's start, each page starting where the one before it
   * ended ([nextStart]), as far as the spans are measured: up to [known] pixels (everything when
   * the end is known and [known] reaches it). A page whose bottom edge is past [known] could end at
   * a cut not yet measured, so the list stops before it.
   */
  fun partition(height: Int, known: Int? = end): Partition {
    val starts = mutableListOf(start)
    val all = end != null && (known == null || known >= end)
    var top = start
    while (starts.size < MaxPages) {
      if (!all && (known == null || top + height > known)) return Partition(starts, false)
      val next = nextStart(top, height) ?: return Partition(starts, true)
      if (next <= top) return Partition(starts, true) // Defensive: nextStart always moves on.
      starts += next
      top = next
    }
    return Partition(starts, false)
  }

  /** A bound on [partition]'s loop, against content that measures as endless. */
  private companion object {
    const val MaxPages = 100_000
  }
}

/**
 * The page starts of paged content, from its start.
 *
 * @property starts the first pixel of each page, ascending; the first is the content's start.
 * @property complete whether these are all the pages, so their count is the page count.
 */
internal class Partition(val starts: List<Int>, val complete: Boolean) {
  /**
   * The index of the page showing [top]: the last page starting at or above it (a position between
   * two page starts is on the earlier page).
   */
  fun pageIndex(top: Int): Int {
    var index = 0
    for (i in starts.indices) if (starts[i] <= top) index = i else break
    return index
  }

  /**
   * The start of the page a list left at [top] settles on: the page it is on, or, for a list
   * scrolled to its end ([atEnd]) that is past the last page's start or short of it, the last page,
   * as the end of the content is what it shows.
   */
  fun settledStart(top: Int, atEnd: Boolean): Int =
    if (atEnd && complete) starts.last() else starts[pageIndex(top)]

  /** The start of the first page after [top], or null if none is known. */
  fun after(top: Int): Int? = starts.firstOrNull { it > top }

  /** The start of the last page before [top], or null if [top] is on the first page's start. */
  fun before(top: Int): Int? = starts.lastOrNull { it < top }
}
