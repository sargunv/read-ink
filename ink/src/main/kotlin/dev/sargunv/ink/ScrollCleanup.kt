package dev.sargunv.ink

import android.util.Log
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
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
import dev.sargunv.ink.internal.epd.EpdLogTag
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Cleans up the ghosting a long scroll leaves in Boox's Speed refresh mode: once the user has
 * scrolled this scrollable by more than its own size and the scrolling has stopped, it waits for
 * the panel to go idle and requests one full refresh ([InkDisplay.requestFullRefresh]).
 *
 * It only acts while the app runs in Boox's app-scope Speed mode, where every update is drawn with
 * the fast 1-bit waveform and nothing clears the ghosts a scroll leaves. In HD and the other modes
 * the system already redraws the screen cleanly after a scroll, so the modifier does nothing; on
 * devices without an Onyx panel it does nothing either.
 *
 * It is opt-in, behind a user setting ("Clean up after long scrolls", which Paper turns on by
 * default in Speed mode): apply it and pass the setting as [enabled]. Ink never applies it on its
 * own. Distance accumulates across scrolls until a clean-up, so many short scrolls that together
 * pass a screen's worth of content clean up once too. Only scrolls the user makes count, not
 * programmatic ones such as `scrollToItem`.
 *
 * Apply it to the scrollable itself (a lazy list, or the element with `verticalScroll`), so it
 * measures that element's size and sees its scrolls:
 * ```
 * LazyColumn(Modifier.cleanUpAfterLongScroll(listState, enabled = cleanUpSetting), listState) {
 *   ...
 * }
 * ```
 *
 * @param state the scrollable's state, to tell when scrolling stops.
 * @param enabled whether clean-up is on; pass the user's setting.
 */
public fun Modifier.cleanUpAfterLongScroll(
  state: ScrollableState,
  enabled: Boolean = true,
): Modifier = this then LongScrollCleanupElement(state, enabled)

/**
 * Requests one full refresh ([InkDisplay.requestFullRefresh]) every [screens] screens, for a "Full
 * refresh every N screens" setting: each time [screenKey] changes (a new article, a page turn), a
 * screen is counted, and on the [screens]th the panel flashes once after the new screen has drawn.
 * The first screen shown is not counted.
 *
 * It applies in every refresh mode, and is opt-in: pass the user's setting as [screens], where 0
 * (Paper's default) turns it off. Ink never refreshes on navigation on its own.
 *
 * @param screens how many screens between full refreshes; 0 or less for never.
 * @param screenKey a value that changes whenever a new screen is shown.
 */
@Composable
public fun FullRefreshEvery(screens: Int, screenKey: Any?) {
  val panel = rememberRefreshPanel()
  val counter = remember { ScreenCounter() }
  val every by rememberUpdatedState(screens)
  LaunchedEffect(counter, screenKey) {
    if (counter.onScreen(screenKey, every)) panel.requestFullRefresh()
  }
}

/** Counts screens for [FullRefreshEvery]. */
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
  override suspend fun isSpeedMode(): Boolean =
    display.isEink && withContext(Dispatchers.IO) { readFastModeIndex() } == AppFastModeIndex

  override suspend fun awaitUpdateFinished() = display.awaitUpdateFinished()

  override fun requestFullRefresh() = display.requestFullRefresh()
}

/**
 * `ViewUpdateHelper.getFastModeIndex()`, the panel's fast mode: 0 none (HD, Regal), 1 the
 * system-wide fast mode, 2 the app-scope one (the per-app Speed mode), 3 a transient update in
 * progress. Null where it cannot be read. Only call it on an Onyx panel ([InkDisplay.isEink]),
 * where ink has already exempted the app from the hidden API policy for this class.
 *
 * TODO: move to `InkDisplay.refreshMode` once the shared panel layer provides it.
 */
private fun readFastModeIndex(): Int? {
  val index =
    try {
      Class.forName(ViewUpdateHelperClass).getMethod("getFastModeIndex").invoke(null) as? Int
    } catch (t: Throwable) {
      Log.w(EpdLogTag, "getFastModeIndex failed", t)
      null
    }
  Log.d(EpdLogTag, "getFastModeIndex -> $index reason=scroll clean-up")
  return index
}

private const val ViewUpdateHelperClass = "android.onyx.ViewUpdateHelper"

/** [readFastModeIndex] in Boox's per-app Speed mode. */
private const val AppFastModeIndex = 2

private data class LongScrollCleanupElement(val state: ScrollableState, val enabled: Boolean) :
  ModifierNodeElement<LongScrollCleanupNode>() {
  override fun create() = LongScrollCleanupNode(state, enabled)

  override fun update(node: LongScrollCleanupNode) = node.update(state, enabled)

  override fun InspectorInfo.inspectableProperties() {
    name = "cleanUpAfterLongScroll"
    properties["state"] = state
    properties["enabled"] = enabled
  }
}

private class LongScrollCleanupNode(var state: ScrollableState, var enabled: Boolean) :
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

  fun update(state: ScrollableState, enabled: Boolean) {
    this.enabled = enabled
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
          if (panel.isSpeedMode()) panel.requestFullRefresh()
        }
    }
  }
}
