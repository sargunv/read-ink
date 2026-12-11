package dev.sargunv.ink

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.PopupPositionProvider
import dev.sargunv.ink.internal.PopupWindow
import dev.sargunv.ink.internal.ToastWindow
import dev.sargunv.ink.internal.borderPx
import java.util.WeakHashMap
import kotlinx.coroutines.delay

/** Default values for [Toast] and [ToastHost]. */
public object ToastDefaults {
  /** 5 seconds, the shortest a toast stays: long enough to read and reach its action. */
  public const val MinDurationMillis: Long = 5_000

  /** 56 dp, a toast's smallest height. */
  public val MinHeight: Dp = 56.dp

  /** A toast's message: the interface face at 16/21, regular. */
  public val messageStyle: TextStyle
    @Composable get() = InkTheme.type.label.copy(lineHeight = 21.sp)
}

/**
 * One message for a [ToastHost], from [ToastHostState.show].
 *
 * @property message what happened ("Marked 48 articles as read").
 * @property actionLabel the text action at the toast's end ("Undo"), or null.
 * @property onAction called when the action is tapped; the toast then closes.
 * @property durationMillis how long the toast stays, at least [ToastDefaults.MinDurationMillis].
 */
public class ToastData
internal constructor(
  public val message: String,
  public val actionLabel: String?,
  public val onAction: (() -> Unit)?,
  public val durationMillis: Long,
)

/**
 * The state of a [ToastHost]: which toast it shows, if any. A plain class, so code outside
 * composition (a view model, a callback) can show a toast: keep one where both can reach it.
 *
 * One toast shows at a time. A new toast replaces the current one in place, in one update, rather
 * than waiting for it to time out. Methods may be called from any thread.
 */
@Stable
public class ToastHostState {
  /** The toast showing now, or null. */
  public var current: ToastData? by mutableStateOf(null)
    private set

  /**
   * Shows a toast with [message] and, optionally, a text action, replacing any toast showing now.
   *
   * @param message what happened.
   * @param actionLabel the action's label ("Undo"), or null for none.
   * @param durationMillis how long the toast stays; never less than
   *   [ToastDefaults.MinDurationMillis].
   * @param onAction called on the main thread when the action is tapped; the toast then closes.
   */
  public fun show(
    message: String,
    actionLabel: String? = null,
    durationMillis: Long = ToastDefaults.MinDurationMillis,
    onAction: (() -> Unit)? = null,
  ) {
    val data =
      ToastData(
        message,
        actionLabel,
        onAction,
        durationMillis.coerceAtLeast(ToastDefaults.MinDurationMillis),
      )
    onMain { current = data }
  }

  /** Closes the toast showing now, if any. */
  public fun dismiss() {
    onMain { current = null }
  }

  /** Closes [data] if it is still the toast showing, and leaves a newer one alone. */
  internal fun dismiss(data: ToastData) {
    onMain { if (current === data) current = null }
  }

  private fun onMain(action: () -> Unit) {
    if (Looper.myLooper() == Looper.getMainLooper()) action() else mainHandler.post(action)
  }

  private companion object {
    val mainHandler by lazy { Handler(Looper.getMainLooper()) }
  }
}

/**
 * Shows the toasts of [hostState]: each in its own window exactly the size of the toast,
 * [InkSpace.popupMargin] above the bottom of the space the system bars and keyboard leave, or above
 * a bottom bar ([toastClearance]) while one shows, and [InkSpace.ruleInset] from the sides, so its
 * border covers the ends of the page's hairlines. A toast appears in one update and leaves in one,
 * after its duration (longer if accessibility services ask for it), when its action is tapped, or
 * when [ToastHostState.dismiss] is called. It never takes focus or blocks the page: touches around
 * it reach the page as usual.
 *
 * A toast shows over the window in front. While a [FullScreenWindow] is open over this host (an
 * image viewer, say), the toast is drawn over that window instead, clear of its bottom bar, so a
 * message about the viewer ("Image saved") is seen there rather than hidden behind it.
 *
 * Place one `ToastHost` per screen, anywhere in its composition; it takes no space.
 *
 * @param hostState the toasts to show.
 * @param modifier the [Modifier] for each toast's border box.
 */
@Composable
public fun ToastHost(hostState: ToastHostState, modifier: Modifier = Modifier) {
  val layers = ToastLayers.of(LocalContext.current)
  val level = LocalFullScreenLevel.current
  val entry = remember(hostState, level) { ToastLayers.Host(hostState, level) }
  SideEffect { entry.modifier = modifier }
  DisposableEffect(layers, entry) {
    layers.hosts += entry
    onDispose { layers.hosts -= entry }
  }
  val data = hostState.current ?: return
  val accessibility = LocalAccessibilityManager.current
  LaunchedEffect(data, accessibility) {
    // Accessibility services may ask for more time to read a toast and reach its action.
    val duration =
      accessibility?.calculateRecommendedTimeoutMillis(
        data.durationMillis,
        containsIcons = false,
        containsText = true,
        containsControls = data.actionLabel != null,
      ) ?: data.durationMillis
    delay(duration)
    hostState.dismiss(data)
  }
  if (layers.topLevel == level) ToastWindowFor(hostState, modifier)
}

/**
 * Draws, over the [FullScreenWindow] at [level], the toast of the hosts beneath it, while it is the
 * window in front. Toasts share one place above the bottom bar, so when several hosts beneath have
 * one, only the nearest host's (the last placed at the highest level) is drawn, and the others wait
 * their turn. Call from inside that window's composition.
 */
@Composable
internal fun ToastsOfHostsBeneath(level: Int) {
  val layers = ToastLayers.of(LocalContext.current)
  DisposableEffect(layers, level) {
    layers.windows += level
    onDispose { layers.windows -= level }
  }
  if (layers.topLevel != level) return
  val host =
    layers.hosts
      .filter { it.level < level && it.state.current != null }
      .sortedBy { it.level }
      .lastOrNull() ?: return
  key(host) { ToastWindowFor(host.state, host.modifier) }
}

/** The toast of [hostState], if any, in a window over the window this is composed in. */
@Composable
private fun ToastWindowFor(hostState: ToastHostState, modifier: Modifier) {
  val data = hostState.current ?: return
  val density = LocalDensity.current
  val margin = InkTheme.space.popupMargin
  val view = LocalView.current
  val clearances = remember(view) { ToastClearances.of(view) }
  val clearanceTop = clearances.top
  val position =
    remember(density, margin, clearanceTop, view) {
      val clearTop = clearanceTop?.let { top ->
        val origin = IntArray(2).also { view.rootView.getLocationOnScreen(it) }
        top - origin[1]
      }
      BottomToastPosition(density, margin, clearTop)
    }
  PopupWindow(
    positionProvider = position,
    properties = ToastWindow,
    onDismissRequest = null,
    flashOnShow = LocalPopupPolicy.current.flashOnShow,
  ) {
    Toast(
      message = data.message,
      modifier = modifier,
      actionLabel = data.actionLabel,
      onAction = {
        data.onAction?.invoke()
        hostState.dismiss(data)
      },
    )
  }
}

/**
 * How many [FullScreenWindow]s enclose this point: 0 in an activity's own window. A toast shows
 * over the window with the highest level open.
 */
internal val LocalFullScreenLevel = staticCompositionLocalOf { 0 }

/** Per activity: the [ToastHost]s composed in its windows and the [FullScreenWindow]s open. */
internal class ToastLayers {
  class Host(val state: ToastHostState, val level: Int) {
    var modifier: Modifier by mutableStateOf(Modifier)
  }

  val hosts = mutableStateListOf<Host>()

  /** The levels of the open full-screen windows. */
  val windows = mutableStateListOf<Int>()

  /** The level of the window in front: the highest open full-screen window, else 0. */
  val topLevel: Int
    get() = windows.maxOrNull() ?: 0

  companion object {
    private val byActivity = WeakHashMap<Context, ToastLayers>()

    /** The layers of the activity [context] belongs to (or of [context] itself, outside one). */
    fun of(context: Context): ToastLayers {
      check(Looper.myLooper() == Looper.getMainLooper()) { "ToastLayers is main-thread only" }
      return byActivity.getOrPut(context.findActivity() ?: context) { ToastLayers() }
    }

    private tailrec fun Context.findActivity(): Activity? =
      when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
      }
  }
}

/**
 * A toast drawn in place: a bordered strip with a [message] in [ToastDefaults.messageStyle] and an
 * optional text action at its end. It is as wide as its space less [InkSpace.ruleInset] on each
 * side (at most [DialogDefaults.MaxWidth]), as a dialog is, so its border covers the ends of the
 * page's hairlines and none pokes out past it; and at least [ToastDefaults.MinHeight] tall.
 * [ToastHost] shows these in their own windows; use this directly only for a custom host.
 *
 * @param message what happened.
 * @param modifier the [Modifier] for the toast's border box.
 * @param actionLabel the action's label ("Undo"), or null for none.
 * @param onAction called when the action is tapped.
 */
@Composable
public fun Toast(
  message: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: () -> Unit = {},
) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  Row(
    modifier
      .popupWidth(InkTheme.space.ruleInset, DialogDefaults.MaxWidth)
      .borderPx(stroke.rulePx, colors.ink, colors.paper)
      .padding(stroke.rule)
      .pixelSnap(ToastDefaults.MinHeight - stroke.rule * 2)
      .padding(start = 20.dp, top = 4.dp, end = 8.dp, bottom = 4.dp)
      .semantics { liveRegion = LiveRegionMode.Polite },
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(message, Modifier.weight(1f), style = ToastDefaults.messageStyle)
    if (actionLabel != null) {
      TextAction(onClick = onAction) { Text(actionLabel) }
    }
  }
}

/**
 * Places a toast [margin] above the bottom of the visible space, or above [clearTop] (a bottom
 * bar's top edge in the window's pixels) when that is higher, centred between its sides.
 */
internal class BottomToastPosition(
  private val density: Density,
  private val margin: Dp,
  private val clearTop: Int? = null,
) : PopupPositionProvider {
  override fun calculatePosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset {
    val marginPx = with(density) { margin.roundToPx() }
    val bottom = minOf(windowSize.height, clearTop ?: Int.MAX_VALUE)
    return IntOffset(
      maxOf(0, (windowSize.width - popupContentSize.width) / 2),
      maxOf(0, bottom - marginPx - popupContentSize.height),
    )
  }
}

@Preview(widthDp = 440)
@Composable
private fun ToastPreview() {
  InkTheme {
    Box(Modifier.background(InkTheme.colors.paper).padding(vertical = 16.dp)) {
      Toast("Marked 48 articles as read", actionLabel = "Undo")
    }
  }
}
