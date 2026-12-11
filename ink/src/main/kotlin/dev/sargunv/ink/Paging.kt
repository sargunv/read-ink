package dev.sargunv.ink

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocal
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScrollModifierNode
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.modifier.ModifierLocalModifierNode
import androidx.compose.ui.modifier.modifierLocalMapOf
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.LocalPageKeyRouter
import dev.sargunv.ink.internal.LocalWindowScrollRefresh
import dev.sargunv.ink.internal.ModifierLocalPageRows
import dev.sargunv.ink.internal.PageKeyReceiver
import dev.sargunv.ink.internal.PageKeyRouter
import dev.sargunv.ink.internal.PageMath
import dev.sargunv.ink.internal.PageRow
import dev.sargunv.ink.internal.PageRows
import dev.sargunv.ink.internal.PageSpan
import dev.sargunv.ink.internal.Partition
import dev.sargunv.ink.internal.detectPageSwipes
import kotlin.math.roundToInt
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Whether lists and readers below this point turn pages or scroll, and whether the volume keys turn
 * them. Paper pages by default (paper.md 4.18); provide one with [LocalPagingPolicy] from the app's
 * settings, once, around the whole app.
 *
 * @property paged whether content moves a page at a time: a swipe, a page key or (in a reader) a
 *   tap in an edge zone turns one page, with no scrolling, no animation and no fling, and lists
 *   show their page in a [PageFooter]. When false, content scrolls continuously and the page keys
 *   still move one screen at a time, snapped to rows the same way.
 * @property volumeKeys whether the volume keys turn pages (volume down forward, up back). When
 *   false they are left to the system and change the volume. Page Down and Page Up always turn
 *   pages.
 */
@Immutable
public class PagingPolicy(public val paged: Boolean = true, public val volumeKeys: Boolean = true) {
  override fun equals(other: Any?): Boolean =
    other is PagingPolicy && paged == other.paged && volumeKeys == other.volumeKeys

  override fun hashCode(): Int = 31 * paged.hashCode() + volumeKeys.hashCode()

  /** A copy of this policy with [paged] or [volumeKeys] changed. */
  public fun copy(
    paged: Boolean = this.paged,
    volumeKeys: Boolean = this.volumeKeys,
  ): PagingPolicy = PagingPolicy(paged, volumeKeys)

  override fun toString(): String = "PagingPolicy(paged=$paged, volumeKeys=$volumeKeys)"
}

/** The [PagingPolicy] for content below this point. By default content pages, as Paper does. */
public val LocalPagingPolicy: ProvidableCompositionLocal<PagingPolicy> = staticCompositionLocalOf {
  PagingPolicy()
}

/** Which way a page turns. */
public enum class PageDirection {
  /** To the next page: further into the list or article. */
  Forward,

  /** To the previous page. */
  Backward,
}

/**
 * Counts a window's page turns, so that [FullRefreshEveryEffect] counts each turn as a screen, as
 * Boox's Reader counts pages for its full refresh every N pages. Paged lists report their turns
 * themselves; something that turns pages on its own (a reader that pages a `WebView`) calls
 * [pageTurned] once each new page has been drawn. Read it with [LocalPageTurns].
 */
@Stable
public class PageTurns internal constructor() {
  /** How many pages have been turned in this window. */
  public var count: Int by mutableIntStateOf(0)
    private set

  /** Records one page turn, once the new page has been drawn (or is about to be, this frame). */
  public fun pageTurned() {
    count++
  }
}

/** The [PageTurns] of the current window. [InkTheme] provides it. */
public val LocalPageTurns: CompositionLocal<PageTurns>
  get() = LocalWindowPageTurns

internal val LocalWindowPageTurns = staticCompositionLocalOf { PageTurns() }

/**
 * The state of a paged list: which page it shows, how many there are, and the page turns. Create
 * one with [rememberPagedState] for a `LazyColumn` ([LazyListPagedState], applied with [paged]) or
 * for a scrolling `Column` ([ScrollPagedState], applied with [pagedVerticalScroll]), and show its
 * page in a [PageFooter].
 *
 * A page is a whole screen of whole rows (paper.md 4.18): the next page starts at the first row
 * that was not fully visible, the previous page ends at the row just above the current first row,
 * and pages are counted from the top, so turning back and forth lands on the same pages. Rows are
 * the elements marked with [rowBoundary] (Paper's rows, section headings and date dividers mark
 * themselves) and, in a lazy list, items with no such row inside. A row taller than the page is
 * shown a page at a time. The last page starts on a row too, with paper below its end: the list is
 * drawn shifted up past the end of its scroll range rather than pulling earlier rows back. Below a
 * page's last whole row the list draws nothing, so the top of the next page's first row never shows
 * at the foot of this one.
 *
 * A turn is one jump (`scrollToItem`, `scrollTo`), never an animated scroll, so the panel draws it
 * as one partial update. Every turn is counted in the window's [LocalPageTurns].
 */
@Stable
public sealed class PagedState {
  internal var policy: PagingPolicy by mutableStateOf(PagingPolicy())
  internal var turns: PageTurns? = null
  internal var navigationBars: WindowInsets = NoInsets
  internal val rows = PageRows()
  internal val turning = Mutex()

  /**
   * Whether the list turns pages ([PagingPolicy.paged] where it is): swipes turn pages instead of
   * scrolling, and [PageFooter] shows the page. Page keys turn pages either way.
   */
  public val isPaged: Boolean
    get() = policy.paged

  /**
   * The page shown, counting from 1, or null while it is not known (before the list has been
   * measured from its top to here).
   */
  public var currentPage: Int? by mutableStateOf(null)
    internal set

  /**
   * How many pages there are, or null until every row has been measured. A list whose items load as
   * it goes, or one that has not yet been measured to its end, has no count: it is never guessed.
   */
  public var pageCount: Int? by mutableStateOf(null)
    internal set

  /**
   * How many times this list's own pages have been turned (each [turnPage] that moved it), to
   * follow its turns alone: [LocalPageTurns] counts every list's in the window, such as the other
   * pane's.
   */
  public var turnCount: Int by mutableIntStateOf(0)
    private set

  /** Whether there is a page before this one. */
  public var canTurnBackward: Boolean by mutableStateOf(false)
    internal set

  /** Whether there is (or may be) a page after this one. */
  public var canTurnForward: Boolean by mutableStateOf(false)
    internal set

  /**
   * How far the list is drawn shifted up, past the end of its scroll range, so its last page starts
   * on a row. Zero except on a last page that does not fill the screen.
   */
  internal var shift: Int by mutableIntStateOf(0)

  /**
   * Where the page's last whole row ends, in pixels from the top of the list, or null to draw to
   * the list's bottom. Below it, the start of the next page's first row is not drawn: a page never
   * shows a cut row.
   */
  internal var pageEnd: Int? by mutableStateOf(null)

  /** The list's height in pixels, the height of a page. */
  internal var viewport: Int = 0

  /** Trailing space with no row that does not make a page of its own, in pixels. */
  internal var slack: Int = 0

  /** How far past its item a text line may reach and still be the item's, in pixels. */
  internal var lineOverhang: Int = 0

  /**
   * Turns one page in [direction], as a swipe or a page key does, and returns whether it moved. A
   * turn while another is in progress waits for it, so each key press turns one page.
   */
  public suspend fun turnPage(direction: PageDirection): Boolean =
    withContext(NonCancellable) {
      turning.withLock {
        val moved = turn(direction)
        if (moved) {
          turnCount++
          turns?.pageTurned()
        }
        refresh()
        moved
      }
    }

  internal abstract suspend fun turn(direction: PageDirection): Boolean

  /**
   * Where a turn in [direction] from a page whose top is [top] lands. Paged, that is the next or
   * previous start of the pages counted from the top ([partition]); scrolling continuously, the
   * list may be anywhere, so it moves one screen from [top], snapped to a row ([math]), as paper.md
   * 4.18 says the keys do with pages off.
   */
  internal fun target(
    direction: PageDirection,
    top: Int,
    height: Int,
    math: PageMath,
    partition: Partition,
  ): Int? =
    when {
      !isPaged ->
        when (direction) {
          PageDirection.Forward -> math.nextStart(top, height)
          PageDirection.Backward -> math.previousStart(top, height)
        }
      direction == PageDirection.Forward ->
        partition.after(top) ?: if (partition.complete) null else math.nextStart(top, height)
      else -> partition.before(top) ?: math.previousStart(top, height)
    }

  /**
   * Where the page shown ends, from what is placed now, before the list has been measured and
   * [pageEnd] is known: so the first frame of a new list already ends on a whole row. Read while
   * drawing. Null to draw to the list's bottom.
   */
  internal abstract fun provisionalPageEnd(): Int?

  /**
   * Whether the list shows other rows, or shows them elsewhere, than when [pageEnd] was set (new
   * items arrived and it has not yet been measured again), so [pageEnd] may cut one of them. Read
   * while drawing.
   */
  internal open val pageEndIsStale: Boolean
    get() = false

  /** Recomputes [currentPage], [pageCount] and the turn flags from the current layout. */
  internal abstract fun refresh()

  /** Watches the list while it is composed: settles, content changes, moves made by others. */
  internal abstract suspend fun observe()

  /**
   * Sets the page flags from [partition], for a page whose top is [top]; [next] is where the next
   * page would start if [partition] does not reach it.
   */
  internal fun publish(partition: Partition?, top: Int, mayHaveMore: Boolean, next: Int? = null) {
    canTurnBackward = top > 0
    pageEnd = if (isPaged) (partition?.after(top) ?: next)?.let { it - top } else null
    if (partition == null) {
      currentPage = null
      pageCount = null
      canTurnForward = mayHaveMore
      return
    }
    val starts = partition.starts
    val known = partition.complete || partition.after(top) != null || starts.last() == top
    currentPage = if (known) partition.pageIndex(top) + 1 else null
    pageCount = if (partition.complete) starts.size else null
    canTurnForward = if (partition.complete) partition.after(top) != null else mayHaveMore
  }
}

/**
 * Remembers a [LazyListPagedState] for [listState]. Apply it to the `LazyColumn` with [paged], and
 * show its page in a [PageFooter].
 *
 * @param countAllPages whether to measure the whole list for [PagedState.pageCount]. To count, the
 *   list composes and measures every item once, between two frames (nothing is drawn meanwhile),
 *   and again when its items change. Pass false for a list whose items load as they are reached
 *   (paging data), until its last item has loaded: measuring it all would load it all. It then
 *   measures only from its top to the page shown, so [PagedState.currentPage] is still known.
 */
@Composable
public fun rememberPagedState(
  listState: LazyListState,
  countAllPages: Boolean = true,
): LazyListPagedState {
  // Not keyed to the list state: an app may show a stand-in list while its own loads, and the
  // page saved for its list then still comes back to it.
  val saved = rememberSaveable(saver = SavedPage.Saver) { SavedPage() }
  val state = remember(listState) { LazyListPagedState(listState, saved) }
  state.Bind(countAllPages)
  return state
}

/**
 * Where a paged lazy list's page starts, saved with the screen, so the list comes back on the same
 * page: a last page drawn shifted lies past the list's scroll range, which the list's own saved
 * position cannot hold, and a list measured anew by a frame of another size (insets, a footer, an
 * image not yet loaded) may be pulled back into a page before it.
 */
internal class SavedPage {
  /** The index of the item the page starts in, or -1 if no page has been saved. */
  var index: Int = -1

  /** How far into that item the page starts, in pixels. */
  var offset: Int = 0

  /** Whether the page was the list's last. */
  var last: Boolean = false

  fun copy(): SavedPage =
    SavedPage().also {
      it.index = index
      it.offset = offset
      it.last = last
    }

  companion object {
    val Saver: Saver<SavedPage, IntArray> =
      Saver(
        save = { intArrayOf(it.index, it.offset, if (it.last) 1 else 0) },
        restore = {
          SavedPage().apply {
            index = it[0]
            offset = it[1]
            last = it[2] != 0
          }
        },
      )
  }
}

/**
 * Remembers a [ScrollPagedState] for [scrollState]. Use [pagedVerticalScroll] in place of
 * `verticalScroll` on the `Column`, and show its page in a [PageFooter].
 */
@Composable
public fun rememberPagedState(scrollState: ScrollState): ScrollPagedState {
  val state = remember(scrollState) { ScrollPagedState(scrollState) }
  state.Bind(countAllPages = true)
  return state
}

@Composable
private fun PagedState.Bind(countAllPages: Boolean) {
  // Set while composing, before the list's modifiers read them below.
  val policy = LocalPagingPolicy.current
  if (this.policy != policy) this.policy = policy
  if (this is LazyListPagedState && this.countAllPages != countAllPages) {
    this.countAllPages = countAllPages
  }
  navigationBars = WindowInsets.navigationBars
  turns = LocalPageTurns.current
  LaunchedEffect(this) { observe() }
  val scrollRefresh = LocalWindowScrollRefresh.current
  if (policy.paged && scrollRefresh != null) {
    DisposableEffect(scrollRefresh) {
      scrollRefresh.pagedContentShown()
      onDispose { scrollRefresh.pagedContentGone() }
    }
  }
}

/**
 * The [PagedState] of a `LazyColumn`. See [rememberPagedState].
 *
 * Rows are measured as the list draws them, and, to count every page, by measuring the items the
 * list has not drawn between two frames (see `countAllPages`).
 */
@Stable
public class LazyListPagedState
internal constructor(
  /** The list's own state. */
  public val listState: LazyListState,
  private val saved: SavedPage = SavedPage(),
) : PagedState() {
  internal var countAllPages: Boolean by mutableStateOf(true)

  /**
   * The page saved before the list left composition ([SavedPage]), to go back to once the list has
   * been measured, unless something moves it first.
   */
  private var restore: SavedPage? = saved.takeIf { it.index >= 0 }?.copy()

  /** The list's coordinates, inside the shift: rows are measured against it. */
  internal var reference: LayoutCoordinates? = null

  init {
    rows.itemAt = ::itemAt
  }

  /** The key of the item the list shows at a row's [coordinates]; see [PageRows.itemAt]. */
  private fun itemAt(coordinates: LayoutCoordinates): Any? {
    val reference = reference?.takeIf { it.isAttached } ?: return null
    val top = reference.localPositionOf(coordinates, Offset.Zero).y.roundToInt()
    val info = listState.layoutInfo
    return info.visibleItemsInfo
      .firstOrNull {
        val itemTop = it.offset - info.viewportStartOffset
        top >= itemTop && top < itemTop + it.size
      }
      ?.key
  }

  /** An item measured at [top] (content pixels), with its [rows] (content pixels too). */
  private class ItemRecord(val key: Any, val top: Int, val size: Int, val rows: List<PageRow>) {
    val bottom: Int
      get() = top + size
  }

  /** Measured items by index. Contiguous from 0 up to [measuredCount]. */
  private val records = ArrayList<ItemRecord?>()
  private var measuredTotal = -1
  private var measuredViewport = -1

  /** Where the list was after the last turn, to tell when something else moves it. */
  private var turnedTo: Pair<Int, Int>? = null

  /**
   * The item at the top of the page shown by the last turn, and how far into it the page starts, to
   * stay on that page when rows below it go: a last page drawn shifted is past the list's scroll
   * range, which the list then pulls back.
   */
  private var anchor: Pair<Any, Int>? = null

  /** The item count when the list was last observed, to tell when items come or go. */
  private var lastTotal = -1

  private val measuredCount: Int
    get() {
      var n = 0
      while (n < records.size && records[n] != null) n++
      return n
    }

  /** The content pixel at the top of the list's viewport, or null if its first item is unknown. */
  private fun scrollTop(): Int? {
    val info = listState.layoutInfo
    val first = info.visibleItemsInfo.firstOrNull() ?: return 0
    val record = records.getOrNull(first.index) ?: return null
    return record.top - (first.offset - info.viewportStartOffset)
  }

  /** Records the items the list now shows, with the list's viewport top at content pixel [top]. */
  private fun record(top: Int) {
    val info = listState.layoutInfo
    val reference = reference ?: return
    val rowRanges = rows.rangesIn(reference)
    for (item in info.visibleItemsInfo) {
      val itemTop = item.offset - info.viewportStartOffset
      val inside = rowsOf(item, itemTop, rowRanges).map { it.offset(top) }
      while (records.size <= item.index) records += null
      records[item.index] = ItemRecord(item.key, itemTop + top, item.size, inside)
    }
  }

  /**
   * The rows of [rowRanges] (in the list's pixels) that are [item]'s, shown at [itemTop], kept to
   * the item: a text's first or last line may reach a few pixels past its item (the font's
   * padding), and is the item's line all the same.
   */
  private fun rowsOf(
    item: LazyListItemInfo,
    itemTop: Int,
    rowRanges: List<PageRow>,
  ): List<PageRow> {
    val itemBottom = itemTop + item.size
    return rowRanges
      .filter {
        if (it.item != null && it.item != item.key) {
          false // Placed in another item, which has left the screen since.
        } else if (it.isLine) {
          it.top < itemBottom &&
            it.bottom > itemTop &&
            it.top >= itemTop - lineOverhang &&
            it.bottom <= itemBottom + lineOverhang
        } else {
          it.top >= itemTop && it.bottom <= itemBottom
        }
      }
      .map {
        it.copy(top = it.top.coerceAtLeast(itemTop), bottom = it.bottom.coerceAtMost(itemBottom))
      }
  }

  override fun provisionalPageEnd(): Int? {
    val reference = reference?.takeIf { it.isAttached } ?: return null
    val info = listState.layoutInfo
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return null
    val rowRanges = rows.rangesIn(reference)
    val spans = ArrayList<PageSpan>()
    for (item in visible) {
      val itemTop = item.offset - info.viewportStartOffset
      val inside = rowsOf(item, itemTop, rowRanges)
      spans += PageSpan(itemTop, itemTop + item.size, atomic = inside.isEmpty(), row = false)
      for (row in inside) spans += row.toSpan()
    }
    val last = visible.last()
    val end =
      if (last.index != info.totalItemsCount - 1) null
      else last.offset - info.viewportStartOffset + last.size + info.afterContentPadding
    val start = minOf(0, spans.minOf { it.top })
    return PageMath(spans, start, end, slack)
      .nextStart(shift, info.viewportSize.height)
      ?.minus(shift)
  }

  /** Whether the records still match what the list shows, extending them where it shows more. */
  private fun validate(): Boolean {
    val info = listState.layoutInfo
    if (info.viewportSize.height != measuredViewport) return false
    if (countAllPages && info.totalItemsCount != measuredTotal) return false
    if (records.size > info.totalItemsCount) return false
    val visible = info.visibleItemsInfo
    if (visible.isEmpty()) return info.totalItemsCount == 0
    var top: Int? = null
    for (item in visible) {
      val record = records.getOrNull(item.index) ?: continue
      if (record.key != item.key || record.size != item.size) return false
      val itemTop = item.offset - info.viewportStartOffset
      val at = record.top - itemTop
      if (top == null) top = at else if (top != at) return false
    }
    // Items shown past the measured ones extend the records, if they continue them.
    val n = measuredCount
    if (top != null && visible.any { it.index >= n }) {
      if (visible.first().index <= n) record(top)
    }
    measuredTotal = info.totalItemsCount
    return top != null
  }

  /**
   * Measures the list from its top, between two frames: down to its end when counting every page,
   * otherwise to the bottom of the page shown. The list ends where it started.
   */
  private suspend fun sweep() {
    val info = listState.layoutInfo
    records.clear()
    measuredTotal = info.totalItemsCount
    measuredViewport = info.viewportSize.height
    val height = info.viewportSize.height
    if (info.totalItemsCount == 0 || height <= 0 || reference == null) return
    val firstIndex = listState.firstVisibleItemIndex
    val firstOffset = listState.firstVisibleItemScrollOffset
    // To the top with a jump that measures and places the list at once: a small scroll that keeps
    // the same items shown would only move them, and their rows would keep their old places until
    // the next frame, so they would be recorded shifted.
    try {
      listState.scrollToItem(0, 0)
      var top = 0f
      record(0)
      var shown = listState.layoutInfo.visibleItemsInfo.map { it.index }
      while (listState.canScrollForward) {
        // Not counting every page: far enough to know the page that was shown.
        val first = if (countAllPages) null else records.getOrNull(firstIndex)
        if (first != null && measuredEnd() >= first.top + firstOffset + height) break
        val moved = listState.dispatchRawDelta(height.toFloat())
        if (moved <= 0f) break
        top += moved
        // With the same items shown, the list may only have moved them, and their rows would
        // not be placed until the next frame; they were all measured already.
        val now = listState.layoutInfo.visibleItemsInfo.map { it.index }
        if (now != shown) record(top.roundToInt())
        shown = now
      }
    } finally {
      // Back exactly where it was, in this same pass, measured and placed; even if cancelled.
      withContext(NonCancellable) { listState.scrollToItem(firstIndex, firstOffset) }
    }
  }

  private fun measuredEnd(): Int {
    val n = measuredCount
    return if (n == 0) 0 else records[n - 1]!!.bottom
  }

  /** Makes sure the records match the list and reach the page shown, measuring it if not. */
  private suspend fun ensureMeasured() {
    if (!validate() || scrollTop() == null) sweep()
    else if (countAllPages && measuredCount < listState.layoutInfo.totalItemsCount) sweep()
  }

  /** The measured content as spans, and its end if every item is measured. */
  private fun math(): PageMath {
    val n = measuredCount
    val spans = ArrayList<PageSpan>(n * 2)
    for (i in 0 until n) {
      val record = records[i]!!
      if (record.rows.isEmpty()) {
        spans += PageSpan(record.top, record.bottom, atomic = true, row = false)
      } else {
        spans += PageSpan(record.top, record.bottom, atomic = false, row = false)
        for (row in record.rows) spans += row.toSpan()
      }
    }
    val info = listState.layoutInfo
    val end =
      if (n > 0 && n == info.totalItemsCount) records[n - 1]!!.bottom + info.afterContentPadding
      else if (info.totalItemsCount == 0) 0 else null
    return PageMath(spans, start = 0, end = end, slack = slack)
  }

  override suspend fun turn(direction: PageDirection): Boolean {
    restore = null
    ensureMeasured()
    val height = listState.layoutInfo.viewportSize.height
    val top = (scrollTop() ?: return false) + shift
    val math = math()
    val partition = math.partition(height, known = measuredEnd())
    val target = target(direction, top, height, math, partition) ?: return false
    val before =
      Triple(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, shift)
    scrollTo(target)
    // Scrolling continuously, a turn at the end of the range may not move.
    return Triple(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset, shift) !=
      before
  }

  /**
   * Jumps so content pixel [target] is at the top, shifting the drawing past the list's end while
   * paged. Scrolling continuously, it stops at the end of the scroll range instead, so the list is
   * never drawn shifted while the user may drag it.
   */
  private suspend fun scrollTo(target: Int) {
    val info = listState.layoutInfo
    val n = measuredCount
    var index = 0
    while (index < n - 1 && records[index]!!.bottom <= target) index++
    val record = records.getOrNull(index)
    anchor = record?.let { it.key to target - it.top }
    val offset = if (record == null) 0 else target - record.top - info.viewportStartOffset
    listState.scrollToItem(index, offset)
    record(scrollTop() ?: 0)
    shift = if (isPaged) (target - (scrollTop() ?: target)).coerceAtLeast(0) else 0
    turnedTo = listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
  }

  /** What the list showed when [pageEnd] was last set; see [pageEndIsStale]. */
  private var publishedLayout: List<Triple<Any, Int, Int>>? = null

  private fun shownLayout(): List<Triple<Any, Int, Int>> =
    listState.layoutInfo.visibleItemsInfo.map { Triple(it.key, it.offset, it.size) }

  override val pageEndIsStale: Boolean
    get() = shownLayout() != publishedLayout

  override fun refresh() {
    publishedLayout = shownLayout()
    val top = scrollTop()
    if (top == null) {
      publish(null, 0, listState.canScrollForward)
      return
    }
    val height = listState.layoutInfo.viewportSize.height
    val math = math()
    val partition = math.partition(height, known = measuredEnd())
    val next = math.nextStart(top + shift, height)
    publish(partition, top + shift, mayHaveMore = next != null, next = next)
    save(top + shift, last = partition.complete && partition.after(top + shift) == null)
  }

  /** Saves the page starting at content pixel [top] in [saved], once it is known. */
  private fun save(top: Int, last: Boolean) {
    if (!isPaged || restore != null || listState.layoutInfo.totalItemsCount == 0) return
    val n = measuredCount
    var index = 0
    while (index < n - 1 && records[index]!!.bottom <= top) index++
    val record = records.getOrNull(index) ?: return
    saved.index = index
    saved.offset = top - record.top
    saved.last = last
  }

  override suspend fun observe() {
    snapshotFlow {
      val info = listState.layoutInfo
      Signature(
        info.totalItemsCount,
        info.viewportSize,
        info.visibleItemsInfo.map { Triple(it.index, it.key, it.size) },
        listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset,
        listState.isScrollInProgress,
        isPaged,
        countAllPages,
        rows.version,
      )
    }
      .distinctUntilChanged()
      .collectLatest { signature ->
        // Something else moved the list (the app, the user in continuous mode): drop the shift,
        // at once, so a drag does not move the list drawn shifted.
        var held: Pair<Any, Int>? = null
        if (signature.position != turnedTo && !turning.isLocked) {
          // Rows went from a last page drawn shifted, and the list pulled back into its range:
          // that page is still the one shown, not the one the list now starts on.
          if (shift > 0 && signature.total != lastTotal && !signature.scrolling) held = anchor
          shift = 0
          turnedTo = null
          anchor = null
        }
        lastTotal = signature.total
        if (signature.scrolling) return@collectLatest
        // Not cancelled by the next change halfway: measuring moves the list and puts it back.
        if (isPaged) {
          withContext(NonCancellable) {
            turning.withLock {
              ensureMeasured()
              snapToPage(held)
              refresh()
            }
          }
        }
      }
  }

  /**
   * Moves a list left between two page starts (restored from a scrolling session, or its content
   * changed above it) to the start of the page it is on, so each page always shows the same rows.
   */
  private suspend fun snapToPage(held: Pair<Any, Int>? = null) {
    val height = listState.layoutInfo.viewportSize.height
    val partition = math().partition(height, known = measuredEnd())
    val restored = restoredTop(partition)
    val heldTop =
      restored
        ?: held?.let { (key, offset) -> records.firstOrNull { it?.key == key }?.top?.plus(offset) }
    val top = heldTop ?: ((scrollTop() ?: return) + shift)
    val start = partition.settledStart(top, atEnd = heldTop == null && !listState.canScrollForward)
    // A last page drawn shifted whose list has grown (a group expanded on it) is shifted no more:
    // the list can now scroll there, and rows below the old end are composed only once it has.
    if (start != top || heldTop != null || (shift > 0 && listState.canScrollForward)) {
      scrollTo(start)
    }
  }

  /**
   * Where the page saved before the list left composition starts, now that the list has been
   * measured, or null if there is none to go back to; it is gone either way once the list has
   * items. The last page stays the last page, however the rows above it have changed.
   */
  private fun restoredTop(partition: Partition): Int? {
    val restore = restore ?: return null
    if (listState.layoutInfo.totalItemsCount == 0) return null
    this.restore = null
    if (restore.last && partition.complete) return partition.starts.last()
    val record = records.getOrNull(restore.index) ?: return null
    return record.top + restore.offset.coerceIn(0, record.size)
  }

  private data class Signature(
    val total: Int,
    val viewport: IntSize,
    val items: List<Triple<Int, Any, Int>>,
    val position: Pair<Int, Int>,
    val scrolling: Boolean,
    val paged: Boolean,
    val countAll: Boolean,
    val linesVersion: Int,
  )

  /**
   * Jumps to the page showing the item at [index], as counted from the top, so that a list reopened
   * on an item (an article list returning from its article) lands on a page edge. Does nothing if
   * that page is already shown.
   */
  public suspend fun showItem(index: Int): Unit =
    // Not cancelled halfway, as by the caller's next change: measuring moves the list and puts it
    // back.
    withContext(NonCancellable) {
      turning.withLock {
        restore = null
        listState.scrollToItem(index)
        ensureMeasured()
        val record = records.getOrNull(index) ?: return@withLock
        val height = listState.layoutInfo.viewportSize.height
        val partition = math().partition(height, known = measuredEnd())
        val start = partition.starts[partition.pageIndex(record.top)]
        val top = scrollTop() ?: return@withLock
        if (start != top) scrollTo(start)
        refresh()
      }
    }
}

/**
 * The [PagedState] of a `Column` with [pagedVerticalScroll]. See [rememberPagedState]. Every row of
 * a column is laid out, so its pages are always counted.
 */
@Stable
public class ScrollPagedState
internal constructor(
  /** The column's own scroll state. */
  public val scrollState: ScrollState,
) : PagedState() {
  /** The column's content, inside the scroll: rows are measured against it. */
  internal var content: LayoutCoordinates? = null

  /** Bumped when the content is measured again, to recount. */
  internal var layouts: Int by mutableIntStateOf(0)

  private var turnedTo: Int? = null

  /** [layouts] when [pageEnd] was last set; see [pageEndIsStale]. */
  private var publishedLayouts = -1

  override val pageEndIsStale: Boolean
    get() = layouts != publishedLayouts

  private fun math(): PageMath? {
    val content = content ?: return null
    if (!content.isAttached) return null
    val spans = rows.rangesIn(content).map { it.toSpan() }
    return PageMath(spans, start = 0, end = content.size.height, slack = slack)
  }

  override suspend fun turn(direction: PageDirection): Boolean {
    val math = math() ?: return false
    val top = scrollState.value + shift
    val target = target(direction, top, viewport, math, math.partition(viewport)) ?: return false
    val before = scrollState.value to shift
    scrollState.scrollTo(target.coerceAtMost(scrollState.maxValue))
    // Shifted past the end only while paged: scrolling continuously, the end of the range is it.
    shift = if (isPaged) (target - scrollState.value).coerceAtLeast(0) else 0
    turnedTo = scrollState.value
    return (scrollState.value to shift) != before
  }

  override fun provisionalPageEnd(): Int? {
    val math = math() ?: return null
    if (viewport <= 0) return null
    val top = scrollState.value + shift
    return math.nextStart(top, viewport)?.minus(top)
  }

  override fun refresh() {
    publishedLayouts = layouts
    val math = math()
    if (math == null || viewport <= 0) {
      publish(null, 0, scrollState.canScrollForward)
      return
    }
    val top = scrollState.value + shift
    val next = math.nextStart(top, viewport)
    publish(math.partition(viewport), top, mayHaveMore = next != null, next = next)
  }

  override suspend fun observe() {
    snapshotFlow {
      listOf(
        scrollState.value,
        scrollState.maxValue,
        layouts,
        scrollState.isScrollInProgress,
        if (isPaged) 1 else 0,
        rows.version,
      )
    }
      .distinctUntilChanged()
      .collectLatest {
        if (scrollState.value != turnedTo && !turning.isLocked) {
          shift = 0
          turnedTo = null
        }
        if (scrollState.isScrollInProgress) return@collectLatest
        if (isPaged) {
          withContext(NonCancellable) {
            turning.withLock {
              val math = math()
              val top = scrollState.value + shift
              if (math != null && viewport > 0) {
                val partition = math.partition(viewport)
                val start =
                  partition.settledStart(top, atEnd = scrollState.value >= scrollState.maxValue)
                if (start != top) {
                  scrollState.scrollTo(start.coerceAtMost(scrollState.maxValue))
                  shift = (start - scrollState.value).coerceAtLeast(0)
                  turnedTo = scrollState.value
                }
              }
              refresh()
            }
          }
        }
      }
  }
}

/**
 * Makes this `LazyColumn` paged by [state] (see [PagedState]): while [PagedState.isPaged], a swipe
 * turns one page instead of scrolling, and Page Down / Page Up (and the volume keys, where
 * [PagingPolicy.volumeKeys] allows) turn a page either way. Taps and long presses on rows work as
 * on a scrolling list. While paged it also takes the navigation bar's inset away from the list's
 * content (a [PageFooter] under the list keeps clear of it instead), so a list's trailing
 * navigation-bar spacer does not make a page of its own.
 *
 * Apply it last in the list's modifier chain, after any size or padding, so it measures rows
 * against the list itself:
 * ```
 * val paged = rememberPagedState(listState)
 * LazyColumn(Modifier.fillMaxSize().paged(paged), listState) { ... }
 * PageFooter(paged)
 * ```
 */
public fun Modifier.paged(state: LazyListPagedState): Modifier =
  this.consumeWindowInsets(if (state.isPaged) state.navigationBars else NoInsets)
    // Before the clip's layer, so it belongs to a layer the shift does not move.
    .then(PagedInputElement(state))
    .clipToBounds()
    .graphicsLayer { translationY = -state.shift.toFloat() }
    .then(PagedElement(state))
    .pageEndClip(state)

/**
 * `verticalScroll(state.scrollState)` for a `Column` paged by [state]: see [paged]. Use it in place
 * of `verticalScroll`, last in the column's modifier chain apart from padding inside the content:
 * ```
 * val paged = rememberPagedState(rememberScrollState())
 * Column(Modifier.fillMaxSize().pagedVerticalScroll(paged)) { ... }
 * PageFooter(paged)
 * ```
 */
public fun Modifier.pagedVerticalScroll(state: ScrollPagedState): Modifier =
  this.consumeWindowInsets(if (state.isPaged) state.navigationBars else NoInsets)
    // Before the clip's layer, so it belongs to a layer the shift does not move.
    .then(PagedInputElement(state))
    .clipToBounds()
    .graphicsLayer { translationY = -state.shift.toFloat() }
    .then(PagedElement(state))
    .pageEndClip(state)
    .verticalScroll(state.scrollState)
    .then(PagedContentElement(state))

private val NoInsets = WindowInsets(0, 0, 0, 0)

/**
 * Clips the list below its page's last whole row ([PagedState.pageEnd]), for touches as well as
 * drawing: the start of the next page's first row is neither drawn at the foot of this one nor
 * tapped there, as it looks like empty paper. It goes inside the paged node, which still sees a
 * swipe that starts there, and inside the shift, so its edge is [PagedState.shift] further down.
 * Until the page has been measured, only drawing is clipped ([ProvisionalPageEndNode]): for that
 * frame or so a tap below the last whole row still reaches the row there.
 */
private fun Modifier.pageEndClip(state: PagedState): Modifier = graphicsLayer {
  val end = state.pageEnd
  if (end != null && state.isPaged && end < size.height && !state.pageEndIsStale) {
    clip = true
    shape = PageEndShape(state.shift + end)
  } else {
    clip = false
  }
}
  .then(ProvisionalPageEndElement(state))

private class ProvisionalPageEndElement(val state: PagedState) :
  ModifierNodeElement<ProvisionalPageEndNode>() {
  override fun create() = ProvisionalPageEndNode(state)

  override fun update(node: ProvisionalPageEndNode) {
    node.state = state
  }

  override fun equals(other: Any?): Boolean =
    other is ProvisionalPageEndElement && other.state === state

  override fun hashCode(): Int = System.identityHashCode(state)

  override fun InspectorInfo.inspectableProperties() {
    name = "provisionalPageEnd"
  }
}

/**
 * Until the list has been measured ([PagedState.pageEnd] not yet known, or set for rows the list no
 * longer shows), draws it only down to the last whole row placed ([PagedState.provisionalPageEnd]),
 * so the first frame of new rows never shows a cut one: measuring takes a moment, and on e-ink a
 * frame with a cut row is a panel update of its own.
 */
private class ProvisionalPageEndNode(var state: PagedState) : Modifier.Node(), DrawModifierNode {
  override fun ContentDrawScope.draw() {
    val state = state
    val end =
      if (state.isPaged && (state.pageEnd == null || state.pageEndIsStale)) {
        state.provisionalPageEnd()
      } else {
        null
      }
    if (end != null && state.shift + end < size.height) {
      clipRect(bottom = (state.shift + end).toFloat()) { this@draw.drawContent() }
    } else {
      drawContent()
    }
  }
}

/** Everything above [bottom], in pixels. */
private class PageEndShape(private val bottom: Int) : Shape {
  override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
    Outline.Rectangle(Rect(0f, 0f, size.width, bottom.toFloat()))

  override fun equals(other: Any?): Boolean = other is PageEndShape && other.bottom == bottom

  override fun hashCode(): Int = bottom
}

/**
 * Sends this window's page keys to [onTurn] while this element is the page in front: Page Down and
 * Page Up always, and the volume keys (down forward, up back) where [PagingPolicy.volumeKeys]
 * allows, in place of a volume change. The page in front is the one attached or touched last, so in
 * two panes the keys go to the pane last touched. A held key turns one page. Use it on content that
 * turns its own pages, such as a reader; paged lists ([paged]) have it built in.
 *
 * Keys reach it before the focused element, except that a focused text field keeps Page Down and
 * Page Up, and only in ink's windows.
 *
 * @param enabled whether it takes keys now.
 * @param onTurn turns a page; called on the main thread.
 */
public fun Modifier.pageTurnKeys(
  enabled: Boolean = true,
  onTurn: (PageDirection) -> Unit,
): Modifier = this then PageTurnKeysElement(enabled, onTurn)

/**
 * Turns a page for each swipe on this element, as a paged list does: up or left (right in
 * right-to-left layouts) for the next page, down or right for the previous one, one page per
 * gesture however long or fast. Once a pointer moves past the touch slop its events are consumed,
 * so nothing below scrolls or is clicked; taps and long presses are left alone, and so is a gesture
 * with a second finger down before the swipe starts (a pinch to zoom). A mouse wheel turns a page
 * per notch. Use it on content that turns its own pages, such as a reader.
 *
 * @param enabled whether swipes turn pages now; when false, events pass through untouched.
 * @param onTurn turns a page; called on the main thread.
 */
public fun Modifier.pageSwipes(enabled: Boolean = true, onTurn: (PageDirection) -> Unit): Modifier =
  this then PageSwipesElement(enabled, onTurn)

/**
 * Marks the lines inside this element as rows of the paged list or column around it ([paged],
 * [pagedVerticalScroll]), so a page may end between two of them but never through one: for running
 * text that is not a Paper text component (a `WebView`'s article, a text laid out by hand). Paper's
 * [InlineLink] marks its own lines. Outside a paged list it does nothing.
 *
 * Each line is `top until bottom` in this element's pixels, from its top edge. The element itself
 * is not a row: between its lines, and above or below them, pages end only where a line or another
 * row does. Pass the lines again when they move without the element changing size (the page
 * restyled in place), so the list counts its pages again; null while they are not yet known.
 *
 * @param lines the lines' extents, in this element's pixels, or null while unknown.
 */
public fun Modifier.pageLines(lines: List<IntRange>?): Modifier = this then PageLinesElement(lines)

/**
 * [pageLines] with lines read only when a page is turned or counted, from a text layout the element
 * keeps (a text node that has just been measured), so laying it out again costs nothing extra.
 */
internal fun Modifier.pageLinesOf(lines: () -> List<IntRange>?): Modifier =
  this then PageLinesProviderElement(lines)

/**
 * 24 dp: trailing space at the end of a list, with no row in it, that does not make a page of its
 * own (the padding after an article list's last row, say).
 */
private val EndSlack: Dp = 24.dp

/**
 * 8 dp: how far a text line may reach past its lazy item (the font's padding) and still be the
 * item's line.
 */
private val LineOverhang: Dp = 8.dp

private class PagedElement(val state: PagedState) : ModifierNodeElement<PagedNode>() {
  override fun create() = PagedNode(state)

  override fun update(node: PagedNode) = node.update(state)

  override fun equals(other: Any?): Boolean = other is PagedElement && other.state === state

  override fun hashCode(): Int = System.identityHashCode(state)

  override fun InspectorInfo.inspectableProperties() {
    name = "paged"
    properties["state"] = state
  }
}

/**
 * The paged list's node inside its shift: provides its [PageRows] to the rows inside, and measures
 * the list.
 */
private class PagedNode(var state: PagedState) :
  Modifier.Node(),
  LayoutAwareModifierNode,
  ModifierLocalModifierNode,
  CompositionLocalConsumerModifierNode {
  override var providedValues = modifierLocalMapOf(ModifierLocalPageRows to state.rows)

  fun update(state: PagedState) {
    if (state === this.state) return
    this.state = state
    providedValues = modifierLocalMapOf(ModifierLocalPageRows to state.rows)
    provide(ModifierLocalPageRows, state.rows)
  }

  override fun onPlaced(coordinates: LayoutCoordinates) {
    val state = state
    if (state is LazyListPagedState) state.reference = coordinates
    with(currentValueOf(LocalDensity)) {
      state.slack = EndSlack.roundToPx()
      state.lineOverhang = LineOverhang.roundToPx()
    }
  }

  override fun onRemeasured(size: IntSize) {
    state.viewport = size.height
  }
}

private class PagedInputElement(val state: PagedState) : ModifierNodeElement<PagedInputNode>() {
  override fun create() = PagedInputNode(state)

  override fun update(node: PagedInputNode) {
    node.state = state
  }

  override fun equals(other: Any?): Boolean = other is PagedInputElement && other.state === state

  override fun hashCode(): Int = System.identityHashCode(state)

  override fun InspectorInfo.inspectableProperties() {
    name = "pagedInput"
    properties["state"] = state
  }
}

/**
 * The paged list's node outside its shift, over the list's whole bounds: turns pages on swipes and
 * page keys. Outside, so a swipe that starts on the paper below a last page drawn shifted up still
 * turns back.
 *
 * While paged it also takes every drag and fling the list's own scrolling would make, as their
 * nested-scroll parent: a drag that [detectPageSwipes] leaves alone (one that starts after a long
 * hold, or under two fingers at once) does not scroll the list either. Turns jump with
 * `scrollToItem` and `scrollTo`, which do not go through nested scrolling.
 */
private class PagedInputNode(var state: PagedState) :
  DelegatingNode(), CompositionLocalConsumerModifierNode, ObserverModifierNode, PageKeyReceiver {
  private var router: PageKeyRouter? = null

  private val holdStill =
    object : NestedScrollConnection {
      override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
        if (state.isPaged && source == NestedScrollSource.UserInput) {
          available.copy(x = 0f)
        } else {
          Offset.Zero
        }

      override suspend fun onPreFling(available: Velocity): Velocity =
        if (state.isPaged) available.copy(x = 0f) else Velocity.Zero
    }

  init {
    delegate(nestedScrollModifierNode(holdStill, null))
    delegate(
      SuspendingPointerInputModifierNode {
        detectPageSwipes(
          enabled = { state.isPaged },
          absorbMultiTouch = true,
          touchSlop = { currentValueOf(LocalViewConfiguration).touchSlop },
          longPressMillis = { currentValueOf(LocalViewConfiguration).longPressTimeoutMillis },
          layoutDirection = { currentValueOf(LocalLayoutDirection) },
          onPress = { router?.touched(this@PagedInputNode) },
          onTurn = ::onPageKey,
        )
      },
    )
  }

  override fun onAttach() = followRouter()

  override fun onObservedReadsChanged() = followRouter()

  /** Registers with the window's [PageKeyRouter], again if it changes while attached. */
  private fun followRouter() = observeReads {
    val next = currentValueOf(LocalPageKeyRouter)
    if (next !== router) {
      router?.remove(this)
      router = next
      next?.add(this)
    }
  }

  override fun onDetach() {
    router?.remove(this)
    router = null
  }

  override val acceptsKeys: Boolean
    get() = isAttached

  override val acceptsVolumeKeys: Boolean
    get() = isAttached && currentValueOf(LocalPagingPolicy).volumeKeys

  override fun onPageKey(direction: PageDirection) {
    if (!isAttached) return
    coroutineScope.launch { state.turnPage(direction) }
  }
}

private class PagedContentElement(val state: ScrollPagedState) :
  ModifierNodeElement<PagedContentNode>() {
  override fun create() = PagedContentNode(state)

  override fun update(node: PagedContentNode) {
    node.state = state
  }

  override fun equals(other: Any?): Boolean = other is PagedContentElement && other.state === state

  override fun hashCode(): Int = System.identityHashCode(state)

  override fun InspectorInfo.inspectableProperties() {
    name = "pagedContent"
  }
}

/** Inside the scroll: the column's content, which a scroll moves as a whole. */
private class PagedContentNode(var state: ScrollPagedState) :
  Modifier.Node(), LayoutAwareModifierNode {
  override fun onPlaced(coordinates: LayoutCoordinates) {
    state.content = coordinates
  }

  override fun onRemeasured(size: IntSize) {
    state.layouts++
  }
}

private class PageTurnKeysElement(val enabled: Boolean, val onTurn: (PageDirection) -> Unit) :
  ModifierNodeElement<PageTurnKeysNode>() {
  override fun create() = PageTurnKeysNode(enabled, onTurn)

  override fun update(node: PageTurnKeysNode) {
    node.enabled = enabled
    node.onTurn = onTurn
  }

  override fun equals(other: Any?): Boolean =
    other is PageTurnKeysElement && other.enabled == enabled && other.onTurn === onTurn

  override fun hashCode(): Int = 31 * enabled.hashCode() + onTurn.hashCode()

  override fun InspectorInfo.inspectableProperties() {
    name = "pageTurnKeys"
    properties["enabled"] = enabled
  }
}

private class PageTurnKeysNode(var enabled: Boolean, var onTurn: (PageDirection) -> Unit) :
  DelegatingNode(), CompositionLocalConsumerModifierNode, ObserverModifierNode, PageKeyReceiver {
  private var router: PageKeyRouter? = null

  init {
    delegate(
      SuspendingPointerInputModifierNode {
        detectPageSwipes(
          enabled = { false },
          absorbMultiTouch = false,
          touchSlop = { 0f },
          longPressMillis = { 0L },
          layoutDirection = { currentValueOf(LocalLayoutDirection) },
          onPress = { router?.touched(this@PageTurnKeysNode) },
          onTurn = {},
        )
      },
    )
  }

  override fun onAttach() = followRouter()

  override fun onObservedReadsChanged() = followRouter()

  /** Registers with the window's [PageKeyRouter], again if it changes while attached. */
  private fun followRouter() = observeReads {
    val next = currentValueOf(LocalPageKeyRouter)
    if (next !== router) {
      router?.remove(this)
      router = next
      next?.add(this)
    }
  }

  override fun onDetach() {
    router?.remove(this)
    router = null
  }

  override val acceptsKeys: Boolean
    get() = isAttached && enabled

  override val acceptsVolumeKeys: Boolean
    get() = acceptsKeys && currentValueOf(LocalPagingPolicy).volumeKeys

  override fun onPageKey(direction: PageDirection) {
    if (acceptsKeys) onTurn(direction)
  }
}

private class PageSwipesElement(val enabled: Boolean, val onTurn: (PageDirection) -> Unit) :
  ModifierNodeElement<PageSwipesNode>() {
  override fun create() = PageSwipesNode(enabled, onTurn)

  override fun update(node: PageSwipesNode) {
    node.enabled = enabled
    node.onTurn = onTurn
  }

  override fun equals(other: Any?): Boolean =
    other is PageSwipesElement && other.enabled == enabled && other.onTurn === onTurn

  override fun hashCode(): Int = 31 * enabled.hashCode() + onTurn.hashCode()

  override fun InspectorInfo.inspectableProperties() {
    name = "pageSwipes"
    properties["enabled"] = enabled
  }
}

private class PageSwipesNode(var enabled: Boolean, var onTurn: (PageDirection) -> Unit) :
  DelegatingNode(), CompositionLocalConsumerModifierNode {
  init {
    delegate(
      SuspendingPointerInputModifierNode {
        detectPageSwipes(
          enabled = { enabled },
          absorbMultiTouch = false,
          touchSlop = { currentValueOf(LocalViewConfiguration).touchSlop },
          longPressMillis = { currentValueOf(LocalViewConfiguration).longPressTimeoutMillis },
          layoutDirection = { currentValueOf(LocalLayoutDirection) },
          onPress = {},
          onTurn = { onTurn(it) },
        )
      },
    )
  }
}

private class PageLinesElement(val lines: List<IntRange>?) : ModifierNodeElement<PageLinesNode>() {
  override fun create() = PageLinesNode { lines }.also { it.lines = lines }

  override fun update(node: PageLinesNode) {
    if (node.lines != lines) {
      node.lines = lines
      node.provider = { lines }
      node.linesChanged()
    }
  }

  override fun equals(other: Any?): Boolean = other is PageLinesElement && other.lines == lines

  override fun hashCode(): Int = lines.hashCode()

  override fun InspectorInfo.inspectableProperties() {
    name = "pageLines"
    properties["lines"] = lines
  }
}

private class PageLinesProviderElement(val provider: () -> List<IntRange>?) :
  ModifierNodeElement<PageLinesNode>() {
  override fun create() = PageLinesNode(provider)

  override fun update(node: PageLinesNode) {
    node.provider = provider
  }

  override fun equals(other: Any?): Boolean =
    other is PageLinesProviderElement && other.provider === provider

  override fun hashCode(): Int = System.identityHashCode(provider)

  override fun InspectorInfo.inspectableProperties() {
    name = "pageLinesOf"
  }
}

/** Registers an element's lines with the paged list around it once it has been placed. */
private class PageLinesNode(var provider: () -> List<IntRange>?) :
  Modifier.Node(), LayoutAwareModifierNode, ModifierLocalModifierNode {
  /** The lines last passed to [pageLines], to tell when they change. */
  var lines: List<IntRange>? = null
  private var pageRows: PageRows? = null
  private var coordinates: LayoutCoordinates? = null

  override fun onPlaced(coordinates: LayoutCoordinates) {
    this.coordinates = coordinates
    // Read again each time: the list around may have been given a new paged state.
    val current = ModifierLocalPageRows.current
    if (current !== pageRows) {
      pageRows?.remove(this)
      pageRows = current
      current?.addLines(this, ::placedCoordinates) { provider() }
    } else {
      current?.placed(this)
    }
  }

  private fun placedCoordinates(): LayoutCoordinates? {
    val layout = coordinates ?: return null
    return if (isAttached && layout.isAttached) layout else null
  }

  fun linesChanged() {
    pageRows?.linesChanged()
  }

  override fun onDetach() = unregister()

  /**
   * Kept for reuse by a lazy list, unplaced: no longer lines where it last was (see rowBoundary).
   */
  override fun onReset() = unregister()

  private fun unregister() {
    pageRows?.remove(this)
    pageRows = null
    coordinates = null
  }
}
