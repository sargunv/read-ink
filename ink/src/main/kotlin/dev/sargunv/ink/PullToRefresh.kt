package dev.sargunv.ink

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.InkGlyphs

/** Defaults for [PullToRefreshBox]. */
public object PullToRefreshDefaults {
  /** How far content must be pulled past its top before releasing triggers a refresh. */
  public val Threshold: Dp = 80.dp

  /**
   * The default indicator: a small bordered disc at the top showing an arrow while a release would
   * refresh, and an hourglass while refreshing. It is drawn in place, never moved by the pull.
   */
  @Composable
  public fun Indicator(isArmed: Boolean, isRefreshing: Boolean, modifier: Modifier = Modifier) {
    if (!isArmed && !isRefreshing) return
    IndicatorContainer(modifier.padding(top = 16.dp)) {
      if (isRefreshing) {
        LoadingIndicator(Modifier.size(32.dp))
      } else {
        Icon(InkGlyphs.ArrowDown, contentDescription = null, Modifier.size(24.dp))
      }
    }
  }

  /**
   * An indicator for a pull gesture the app tracks itself, when [PullToRefreshBox] does not fit:
   * the same bordered disc, holding a ring that fills in coarse steps as [progress] goes from 0 to
   * 1 (a release past 1 would refresh), and an hourglass while refreshing. It is hidden while
   * [progress] is 0 and nothing is refreshing, and like the default indicator it never moves with
   * the pull.
   *
   * @param progress how far the pull has gone towards the threshold, read as state; values above 1
   *   show a full ring.
   * @param isRefreshing whether a refresh is in progress.
   * @param modifier the [Modifier] for this indicator, typically to place it.
   */
  @Composable
  public fun Indicator(
    progress: () -> Float,
    isRefreshing: Boolean,
    modifier: Modifier = Modifier,
  ) {
    val currentProgress by rememberUpdatedState(progress)
    val isPulling by remember { derivedStateOf { currentProgress() > 0f } }
    if (!isPulling && !isRefreshing) return
    IndicatorContainer(modifier.padding(top = 16.dp)) {
      if (isRefreshing) {
        LoadingIndicator(Modifier.size(32.dp))
      } else {
        CircularProgressIndicator(
          progress = { currentProgress().coerceIn(0f, 1f) },
          modifier = Modifier.size(28.dp),
          strokeWidth = 3.dp,
        )
      }
    }
  }

  /**
   * The container of the default indicators: a 40 dp disc with a 1 dp outline that centers
   * [content]. Use it to build an indicator for a pull gesture the app tracks itself, so it matches
   * the default ones; place it with [modifier]. Change [containerColor] (for example to
   * [InkColors.primary]) to show a state such as "release to load" by inversion.
   *
   * @param modifier the [Modifier] for this container, typically to place it.
   * @param containerColor the disc color; content uses the matching content color.
   * @param content the glyph to show, at most about 32 dp.
   */
  @Composable
  public fun IndicatorContainer(
    modifier: Modifier = Modifier,
    containerColor: Color = InkTheme.colors.surface,
    content: @Composable () -> Unit,
  ) {
    Surface(
      modifier = modifier.size(40.dp),
      shape = CircleShape,
      color = containerColor,
      border = BorderStroke(1.dp, InkTheme.colors.outline),
    ) {
      Box(contentAlignment = Alignment.Center) { content() }
    }
  }
}

/**
 * A container that refreshes when its scrollable content is pulled down past the top and released.
 *
 * Unlike a Material pull-to-refresh, the content does not follow the finger and the indicator does
 * not grow or spin: both would repaint the panel on every frame. Instead, nothing changes until the
 * pull passes [PullToRefreshDefaults.Threshold], at which point a static indicator appears once;
 * releasing then calls [onRefresh], and the indicator stays (as a static glyph) while
 * [isRefreshing]. Pulling back above the threshold before releasing cancels.
 *
 * Pull gestures are hard to discover and slow on e-ink, so also offer an explicit refresh action.
 *
 * @param isRefreshing whether a refresh is in progress.
 * @param onRefresh called when the user releases a pull past the threshold.
 * @param modifier the [Modifier] for this box.
 * @param enabled whether pulling triggers a refresh.
 * @param contentAlignment the alignment of [content] in the box.
 * @param indicator the indicator, given whether a release would refresh and whether a refresh is
 *   running. Defaults to [PullToRefreshDefaults.Indicator].
 * @param content the scrollable content.
 */
@Composable
public fun PullToRefreshBox(
  isRefreshing: Boolean,
  onRefresh: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  contentAlignment: Alignment = Alignment.TopStart,
  indicator: @Composable BoxScope.(isArmed: Boolean, isRefreshing: Boolean) -> Unit =
    { isArmed, refreshing ->
      PullToRefreshDefaults.Indicator(isArmed, refreshing, Modifier.align(Alignment.TopCenter))
    },
  content: @Composable BoxScope.() -> Unit,
) {
  val thresholdPx = with(LocalDensity.current) { PullToRefreshDefaults.Threshold.toPx() }
  val currentOnRefresh by rememberUpdatedState(onRefresh)
  val canPull by rememberUpdatedState(enabled && !isRefreshing)
  // The pull is consumed scroll to the window's motion tracking, but nothing moves: keep it from
  // switching the panel to fast mode.
  val motion = (LocalWindowInkDisplay.current as? WindowInkDisplay)?.motion
  val currentMotion by rememberUpdatedState(motion)
  val connection =
    remember(thresholdPx) {
      PullConnection(
        thresholdPx,
        canPull = { canPull },
        onRefresh = { currentOnRefresh() },
        onPull = { currentMotion?.discount(it) },
      )
    }
  Box(modifier.nestedScroll(connection), contentAlignment = contentAlignment) {
    content()
    indicator(connection.isArmed, isRefreshing)
  }
}

private class PullConnection(
  private val thresholdPx: Float,
  private val canPull: () -> Boolean,
  private val onRefresh: () -> Unit,
  private val onPull: (Float) -> Unit,
) : NestedScrollConnection {
  private var pulled = 0f
  var isArmed by mutableStateOf(false)
    private set

  override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
    // Scrolling back up while pulled first undoes the pull.
    if (source != NestedScrollSource.UserInput || pulled <= 0f || available.y >= 0f) {
      return Offset.Zero
    }
    val consumed = maxOf(available.y, -pulled)
    updatePulled(pulled + consumed)
    return Offset(0f, consumed)
  }

  override fun onPostScroll(
    consumed: Offset,
    available: Offset,
    source: NestedScrollSource,
  ): Offset {
    // Downward drag the content could not use: it is at its top, so this is a pull.
    if (source != NestedScrollSource.UserInput || available.y <= 0f || !canPull()) {
      return Offset.Zero
    }
    updatePulled(pulled + available.y)
    onPull(available.y)
    return Offset(0f, available.y)
  }

  override suspend fun onPreFling(available: Velocity): Velocity {
    val refresh = isArmed && canPull()
    val wasPulling = pulled > 0f
    updatePulled(0f)
    if (refresh) onRefresh()
    // Swallow the release fling of a pull so the content does not jump.
    return if (wasPulling) available else Velocity.Zero
  }

  private fun updatePulled(value: Float) {
    pulled = value
    val armed = value >= thresholdPx
    if (armed != isArmed) isArmed = armed
  }
}

@Preview
@Composable
private fun PullToRefreshIndicatorPreview() {
  InkTheme {
    Surface {
      Box(Modifier.size(120.dp)) {
        PullToRefreshDefaults.Indicator(
          isArmed = true,
          isRefreshing = false,
          Modifier.align(Alignment.TopCenter),
        )
      }
    }
  }
}
