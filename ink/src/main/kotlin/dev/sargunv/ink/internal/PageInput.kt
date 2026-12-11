package dev.sargunv.ink.internal

import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.modifier.modifierLocalOf
import androidx.compose.ui.unit.LayoutDirection
import dev.sargunv.ink.PageDirection
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * The rows ([dev.sargunv.ink.rowBoundary]) and lines ([dev.sargunv.ink.pageLines]) inside one paged
 * list, which pages start and end on. Each registers while it is placed; positions are read only
 * when a page is turned or counted.
 */
internal class PageRows {
  private class Entry(
    val keepWithNext: Boolean,
    val coordinates: () -> LayoutCoordinates?,
    /** For a block of lines: their extents in the block's own pixels. Null for a single row. */
    val lines: (() -> List<IntRange>?)? = null,
  )

  private val rows = LinkedHashMap<Any, Entry>()

  /**
   * Bumped when a block's lines change without its layout changing (a `WebView`'s text, measured
   * after it has drawn), so the paged list counts its pages again.
   */
  var version: Int by mutableIntStateOf(0)
    private set

  /** Registers a row; a [keepWithNext] row (a heading) never ends a page if a row follows it. */
  fun add(key: Any, keepWithNext: Boolean, coordinates: () -> LayoutCoordinates?) {
    rows[key] = Entry(keepWithNext, coordinates)
  }

  /**
   * Registers a block of lines, each a row of its own: [lines] gives their extents (`top until
   * bottom`) in the pixels of the block that [coordinates] places, or null while they are unknown.
   */
  fun addLines(key: Any, coordinates: () -> LayoutCoordinates?, lines: () -> List<IntRange>?) {
    rows[key] = Entry(keepWithNext = false, coordinates, lines)
  }

  /** Records that a block's lines changed; see [version]. */
  fun linesChanged() {
    version++
  }

  fun remove(key: Any) {
    rows.remove(key)
  }

  /** The rows' extents in [reference]'s pixels, unsorted. */
  fun rangesIn(reference: LayoutCoordinates): List<PageRow> {
    if (!reference.isAttached) return emptyList()
    val ranges = ArrayList<PageRow>(rows.size)
    for (entry in rows.values) {
      val row = entry.coordinates() ?: continue
      val top = reference.localPositionOf(row, Offset.Zero).y.roundToInt()
      val lines = entry.lines
      if (lines == null) {
        val bottom = top + row.size.height
        if (bottom > top) ranges += PageRow(top, bottom, entry.keepWithNext)
      } else {
        for (line in lines() ?: continue) {
          if (line.last >= line.first) {
            ranges += PageRow(top + line.first, top + line.last + 1, false, isLine = true)
          }
        }
      }
    }
    return ranges
  }
}

/**
 * A row's extent, from [top] to one past [bottom], whether it keeps with the next row, and whether
 * it is a line of a block of lines ([PageRows.addLines]) rather than a row of its own.
 */
internal data class PageRow(
  val top: Int,
  val bottom: Int,
  val keepWithNext: Boolean,
  val isLine: Boolean = false,
) {
  fun offset(by: Int) = copy(top = top + by, bottom = bottom + by)

  fun toSpan() = PageSpan(top, bottom, atomic = true, keepWithNext = keepWithNext)
}

/** The [PageRows] of the paged list around a row; null outside one. */
internal val ModifierLocalPageRows = modifierLocalOf<PageRows?> { null }

/** Something that turns pages when a page key is pressed: a paged list, or a reader. */
internal interface PageKeyReceiver {
  /** Whether it takes keys at all now. */
  val acceptsKeys: Boolean

  /** Whether the volume keys turn its pages ("Turn pages with volume keys"). */
  val acceptsVolumeKeys: Boolean

  /** Turns a page. */
  fun onPageKey(direction: PageDirection)
}

/**
 * Routes a window's page keys (Page Down and Page Up, and the volume keys where allowed) to the
 * page in front: the [PageKeyReceiver] attached or touched last. It sees them before the focused
 * element does (unless that is a text field) and before the system treats a volume key as a volume
 * change.
 */
internal class PageKeyRouter {
  private val receivers = ArrayList<PageKeyReceiver>()

  fun add(receiver: PageKeyReceiver) {
    receivers.remove(receiver)
    receivers += receiver
  }

  fun remove(receiver: PageKeyReceiver) {
    receivers.remove(receiver)
  }

  /** Brings [receiver] to the front, so keys go to it: the user touched it. */
  fun touched(receiver: PageKeyReceiver) {
    if (receivers.lastOrNull() !== receiver && receivers.remove(receiver)) receivers += receiver
  }

  /** Handles [event] if it is a page key a receiver takes, and returns whether it did. */
  fun onKeyEvent(event: KeyEvent): Boolean {
    val (direction, volume) = pageKeyOf(event.keyCode) ?: return false
    val receiver = receivers.lastOrNull { it.acceptsKeys } ?: return false
    // The page in front decides: one that leaves the volume keys alone (a reader reading aloud)
    // leaves them to the system, not to a page behind it.
    if (volume && !receiver.acceptsVolumeKeys) return false
    // One page per press: a held key's repeats are taken but turn nothing.
    if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
      receiver.onPageKey(direction)
    }
    return true
  }

  companion object {
    /** The page direction of a key code, and whether it is a volume key; null for other keys. */
    fun pageKeyOf(keyCode: Int): Pair<PageDirection, Boolean>? =
      when (keyCode) {
        KeyEvent.KEYCODE_PAGE_DOWN -> PageDirection.Forward to false
        KeyEvent.KEYCODE_PAGE_UP -> PageDirection.Backward to false
        KeyEvent.KEYCODE_VOLUME_DOWN -> PageDirection.Forward to true
        KeyEvent.KEYCODE_VOLUME_UP -> PageDirection.Backward to true
        else -> null
      }
  }
}

/** The [PageKeyRouter] of the current window; null outside ink's windows. */
internal val LocalPageKeyRouter = staticCompositionLocalOf<PageKeyRouter?> { null }

/**
 * Turns a page for each swipe on this element, without letting it scroll: one page per gesture,
 * forward for a swipe up or toward the start edge (left in left-to-right layouts, right in
 * right-to-left ones), back for a swipe down or toward the end edge. Events are read in the initial
 * pass and consumed once the pointer has moved past [touchSlop], so the scrollable underneath never
 * starts a drag or a fling and a row the swipe started on is not clicked. Before that nothing is
 * consumed, so taps and long presses reach the rows; a pointer held past [longPressMillis] before
 * it moves is a long press, not a swipe. A mouse wheel turns a page per notch.
 *
 * @param onPress called on each first touch, before anything else sees it.
 */
internal suspend fun PointerInputScope.detectPageSwipes(
  enabled: () -> Boolean,
  touchSlop: () -> Float,
  longPressMillis: () -> Long,
  layoutDirection: () -> LayoutDirection,
  onPress: () -> Unit,
  onTurn: (PageDirection) -> Unit,
) {
  awaitPointerEventScope {
    while (true) {
      val event = awaitPointerEvent(PointerEventPass.Initial)
      if (event.type == PointerEventType.Press) onPress()
      if (!enabled()) continue
      when (event.type) {
        PointerEventType.Scroll -> {
          val dy = event.changes.fold(0f) { sum, change -> sum + change.scrollDelta.y }
          if (dy != 0f && event.changes.none { it.isConsumed }) {
            event.changes.forEach { it.consume() }
            onTurn(if (dy > 0) PageDirection.Forward else PageDirection.Backward)
          }
        }
        PointerEventType.Press -> {
          val down = event.changes.firstOrNull { it.pressed } ?: continue
          if (event.changes.count { it.pressed } != 1) continue
          var swiping = false
          var delta = Offset.Zero
          while (true) {
            val next = awaitPointerEvent(PointerEventPass.Initial)
            val change = next.changes.firstOrNull { it.id == down.id } ?: break
            delta = change.position - down.position
            if (!swiping) {
              // A swipe a paged element around this one already took (a reader's page around its
              // paged column) is not turned twice.
              if (change.isConsumed) break
              val held = change.uptimeMillis - down.uptimeMillis
              if (held > longPressMillis()) break // A long press: leave it to the row.
              if (delta.getDistance() > touchSlop()) swiping = true
            }
            if (swiping) next.changes.forEach { it.consume() }
            if (change.changedToUpIgnoreConsumed() || !change.pressed) {
              if (swiping) {
                swipeDirection(delta, layoutDirection())?.let(onTurn)
              }
              break
            }
          }
        }
        else -> {}
      }
    }
  }
}

/**
 * The page direction of a swipe that moved by [delta]: along its longer axis, forward for up, or
 * for left in a left-to-right layout (right in right-to-left); null for no movement.
 */
internal fun swipeDirection(delta: Offset, layoutDirection: LayoutDirection): PageDirection? {
  if (delta == Offset.Zero) return null
  return if (abs(delta.y) >= abs(delta.x)) {
    if (delta.y < 0) PageDirection.Forward else PageDirection.Backward
  } else {
    val towardEnd = if (layoutDirection == LayoutDirection.Ltr) delta.x < 0 else delta.x > 0
    if (towardEnd) PageDirection.Forward else PageDirection.Backward
  }
}
