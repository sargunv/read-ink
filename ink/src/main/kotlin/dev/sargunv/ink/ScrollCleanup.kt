package dev.sargunv.ink

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScrollModifierNode
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.LayoutAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/** When [cleanUpAfterLongScroll] cleans up after a long scroll. */
public enum class LongScrollCleanup {
  /** Never. */
  Off,

  /**
   * Only while the app runs in Boox's app-scope Speed mode ([InkRefreshMode.Speed]), where every
   * update is drawn with the fast 1-bit waveform and nothing clears the ghosts a scroll leaves.
   * Paper's default for a "Clean up after long scrolls" setting the user has not changed.
   */
  InSpeedMode,

  /**
   * In every refresh mode, for a user who turned the setting on themselves. In HD and the other
   * modes the system already redraws the screen after a scroll, so this mostly adds a flash; it
   * still clears what that redraw leaves.
   */
  Always,
}

/**
 * Cleans up the ghosting a long scroll leaves on an e-ink panel: once the user has scrolled this
 * scrollable by more than its own size and the scrolling has stopped, it waits for the panel to go
 * idle and requests one full refresh ([InkDisplay.requestFullRefresh]). [cleanup] says in which
 * refresh modes it acts; on devices without an Onyx panel it does nothing.
 *
 * It is opt-in, behind a user setting ("Clean up after long scrolls", which Paper turns on by
 * default in Speed mode only): apply it and pass the setting as [cleanup]. Ink never applies it on
 * its own. Distance accumulates across scrolls until a clean-up, so many short scrolls that
 * together pass a screen's worth of content clean up once too. Only scrolls the user makes count,
 * not programmatic ones such as `scrollToItem`.
 *
 * Apply it to the scrollable itself (a lazy list, or the element with `verticalScroll`), so it
 * measures that element's size and sees its scrolls:
 * ```
 * LazyColumn(Modifier.cleanUpAfterLongScroll(listState, cleanup = cleanUpSetting), listState) {
 *   ...
 * }
 * ```
 *
 * @param state the scrollable's state, to tell when scrolling stops.
 * @param cleanup when to clean up; pass the user's setting, or [LongScrollCleanup.InSpeedMode]
 *   while they have not changed it.
 */
public fun Modifier.cleanUpAfterLongScroll(
  state: ScrollableState,
  cleanup: LongScrollCleanup = LongScrollCleanup.InSpeedMode,
): Modifier = this then LongScrollCleanupElement(state, cleanup)

/**
 * Requests one full refresh ([InkDisplay.requestFullRefresh]) every [screens] screens, for a "Full
 * refresh every N screens" setting: each time [screenKey] changes (a new article) and each time a
 * page is turned in the window ([LocalPageTurns], which paged lists report themselves), a screen is
 * counted, and on the [screens]th the panel flashes once after the new screen has drawn, as Boox's
 * Reader flashes every N pages. The first screen shown is not counted, and a key that changes again
 * within two frames (a screen that settles on its final key a frame after it appears) counts once.
 *
 * Change [screenKey] once the new screen's content has drawn (an article after its page has loaded,
 * not when its id is known), so the flash never lands before the content does. Keep one effect for
 * the whole app, keyed on everything that makes a new screen, so every kind of screen change counts
 * toward the same [screens].
 *
 * It applies in every refresh mode, and is opt-in: pass the user's setting as [screens], where 0
 * (Paper's default) turns it off. Ink never refreshes on navigation on its own.
 *
 * @param screens how many screens between full refreshes; 0 or less for never.
 * @param screenKey a value that changes whenever a new screen is shown.
 */
@Composable
public fun FullRefreshEveryEffect(screens: Int, screenKey: Any?) {
  val panel = rememberRefreshPanel()
  val counter = remember { ScreenCounter() }
  val every by rememberUpdatedState(screens)
  // Each page turn in the window is a new screen too.
  val key = screenKey to LocalPageTurns.current.count
  LaunchedEffect(counter, key) {
    // A key that changes again before this resumes cancels it, so it counts once.
    withFrameNanos {}
    withFrameNanos {}
    if (counter.onScreen(key, every)) panel.requestFullRefresh()
  }
}

/** Counts screens for [FullRefreshEveryEffect]. */
internal class ScreenCounter {
  private var started = false
  private var lastKey: Any? = null
  private var count = 0

  /** Records that the screen [key] is shown, and returns whether to refresh now. */
  fun onScreen(key: Any?, every: Int): Boolean {
    if (!started || key == lastKey) {
      started = true
      lastKey = key
      return false
    }
    lastKey = key
    if (every <= 0) {
      count = 0
      return false
    }
    if (++count < every) return false
    count = 0
    return true
  }
}

/**
 * Accumulates scroll distance for [cleanUpAfterLongScroll], and tells when it exceeds the
 * scrollable's size along either axis.
 */
internal class LongScrollTracker {
  /** The scrollable's size, in px. */
  var viewport: IntSize = IntSize.Zero

  private var dx = 0f
  private var dy = 0f

  /** Adds a scroll the scrollable consumed. */
  fun add(consumed: Offset) {
    dx += abs(consumed.x)
    dy += abs(consumed.y)
  }

  /** Whether the scrolls since the last [reset] add up to more than the viewport. */
  val isLong: Boolean
    get() =
      (viewport.height > 0 && dy > viewport.height) || (viewport.width > 0 && dx > viewport.width)

  fun reset() {
    dx = 0f
    dy = 0f
  }
}

/** The panel calls the refresh helpers make. Tests provide a fake through [LocalRefreshPanel]. */
internal interface RefreshPanel {
  /** Whether the app is in Boox's app-scope Speed mode. */
  suspend fun isSpeedMode(): Boolean

  /** Suspends until the panel finishes the update in progress. */
  suspend fun awaitUpdateFinished()

  /** Requests one full refresh once the current content has drawn. */
  fun requestFullRefresh()
}

/** Overrides the [RefreshPanel] the refresh helpers use; null uses [LocalInkDisplay]. */
internal val LocalRefreshPanel = staticCompositionLocalOf<RefreshPanel?> { null }

@Composable
private fun rememberRefreshPanel(): RefreshPanel {
  val override = LocalRefreshPanel.current
  val display = LocalInkDisplay.current
  return override ?: remember(display) { DisplayRefreshPanel(display) }
}

/** The [RefreshPanel] of a window's [InkDisplay]. */
private class DisplayRefreshPanel(private val display: InkDisplay) : RefreshPanel {
  override suspend fun isSpeedMode(): Boolean = display.refreshMode() == InkRefreshMode.Speed

  override suspend fun awaitUpdateFinished() = display.awaitUpdateFinished()

  override fun requestFullRefresh() = display.requestFullRefresh()
}

private data class LongScrollCleanupElement(
  val state: ScrollableState,
  val cleanup: LongScrollCleanup,
) : ModifierNodeElement<LongScrollCleanupNode>() {
  override fun create() = LongScrollCleanupNode(state, cleanup)

  override fun update(node: LongScrollCleanupNode) = node.update(state, cleanup)

  override fun InspectorInfo.inspectableProperties() {
    name = "cleanUpAfterLongScroll"
    properties["state"] = state
    properties["cleanup"] = cleanup
  }
}

private class LongScrollCleanupNode(var state: ScrollableState, var cleanup: LongScrollCleanup) :
  DelegatingNode(),
  NestedScrollConnection,
  LayoutAwareModifierNode,
  CompositionLocalConsumerModifierNode {
  private val tracker = LongScrollTracker()
  private var watcher: Job? = null

  init {
    delegate(nestedScrollModifierNode(this, null))
  }

  override fun onAttach() = watch()

  override fun onDetach() {
    watcher = null
    tracker.reset()
  }

  private val enabled: Boolean
    get() = cleanup != LongScrollCleanup.Off

  fun update(state: ScrollableState, cleanup: LongScrollCleanup) {
    this.cleanup = cleanup
    if (!enabled) tracker.reset()
    if (state !== this.state) {
      this.state = state
      tracker.reset()
      watch()
    }
  }

  override fun onRemeasured(size: IntSize) {
    tracker.viewport = size
  }

  override fun onPostScroll(
    consumed: Offset,
    available: Offset,
    source: NestedScrollSource,
  ): Offset {
    if (enabled) tracker.add(consumed)
    return Offset.Zero
  }

  private fun watch() {
    watcher?.cancel()
    if (!isAttached) return
    watcher = coroutineScope.launch {
      snapshotFlow { state.isScrollInProgress }
        .collectLatest { scrolling ->
          if (scrolling || !enabled || !tracker.isLong) return@collectLatest
          val panel =
            currentValueOf(LocalRefreshPanel)
              ?: DisplayRefreshPanel(currentValueOf(LocalInkDisplay))
          // Let the panel finish drawing the scroll's last frames; a new scroll cancels this.
          panel.awaitUpdateFinished()
          tracker.reset()
          if (cleanup == LongScrollCleanup.Always || panel.isSpeedMode()) panel.requestFullRefresh()
        }
    }
  }
}
