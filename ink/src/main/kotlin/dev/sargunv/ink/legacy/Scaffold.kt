package dev.sargunv.ink.legacy

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.internal.InkGlyphs
import kotlin.math.max

/** Where [Scaffold] places its floating action button. */
@Immutable
@JvmInline
public value class FabPosition private constructor(private val value: Int) {
  public companion object {
    /** At the start edge, above the bottom bar. */
    public val Start: FabPosition = FabPosition(0)

    /** Centered horizontally, above the bottom bar. */
    public val Center: FabPosition = FabPosition(1)

    /** At the end edge, above the bottom bar. */
    public val End: FabPosition = FabPosition(2)
  }

  override fun toString(): String =
    when (this) {
      Start -> "FabPosition.Start"
      Center -> "FabPosition.Center"
      else -> "FabPosition.End"
    }
}

/** Defaults for [Scaffold]. */
public object ScaffoldDefaults {
  /** Insets the content is padded by, where the bars do not already cover them. */
  public val contentWindowInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars

  /** The margin between the floating action button and the edges it is placed against. */
  public val FabSpacing: Dp = 16.dp
}

/**
 * The basic screen layout: a [topBar], a [bottomBar], an optional [floatingActionButton], and
 * [content] between them.
 *
 * [content] fills the whole screen and receives the padding it needs to stay clear of the bars and
 * system insets, so lists can scroll under translucent system bars. Apply it with
 * `Modifier.padding(it)` or as a lazy list's `contentPadding`.
 *
 * The scaffold sets the [containerColor] and [contentColor] for the screen. Nothing animates: bars
 * and the floating action button appear and disappear instantly.
 *
 * @param modifier the [Modifier] for this scaffold.
 * @param topBar the top app bar, usually a [TopAppBar].
 * @param bottomBar the bottom bar, usually a [NavigationBar].
 * @param floatingActionButton the floating action button, if any.
 * @param floatingActionButtonPosition where to place [floatingActionButton].
 * @param containerColor the screen background.
 * @param contentColor the color for content on the screen.
 * @param contentWindowInsets the window insets the content padding includes.
 * @param content the screen content, given the padding to apply.
 */
@Composable
public fun Scaffold(
  modifier: Modifier = Modifier,
  topBar: @Composable () -> Unit = {},
  bottomBar: @Composable () -> Unit = {},
  floatingActionButton: @Composable () -> Unit = {},
  floatingActionButtonPosition: FabPosition = FabPosition.End,
  containerColor: Color = InkTheme.colors.background,
  contentColor: Color = contentColorFor(containerColor),
  contentWindowInsets: WindowInsets = ScaffoldDefaults.contentWindowInsets,
  content: @Composable (PaddingValues) -> Unit,
) {
  Surface(modifier = modifier, color = containerColor, contentColor = contentColor) {
    ScaffoldLayout(
      topBar = topBar,
      bottomBar = bottomBar,
      fab = floatingActionButton,
      fabPosition = floatingActionButtonPosition,
      insets = contentWindowInsets,
      content = content,
    )
  }
}

private enum class ScaffoldSlot {
  TopBar,
  BottomBar,
  Fab,
  Content,
}

@Composable
private fun ScaffoldLayout(
  topBar: @Composable () -> Unit,
  bottomBar: @Composable () -> Unit,
  fab: @Composable () -> Unit,
  fabPosition: FabPosition,
  insets: WindowInsets,
  content: @Composable (PaddingValues) -> Unit,
) {
  SubcomposeLayout { constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val loose = constraints.copy(minWidth = 0, minHeight = 0)

    val topBars = subcompose(ScaffoldSlot.TopBar, topBar).map { it.measure(loose) }
    val topBarHeight = topBars.maxOfOrNull { it.height } ?: 0

    val bottomBars = subcompose(ScaffoldSlot.BottomBar, bottomBar).map { it.measure(loose) }
    val bottomBarHeight = bottomBars.maxOfOrNull { it.height } ?: 0

    val fabs = subcompose(ScaffoldSlot.Fab, fab).map { it.measure(loose) }
    val fabWidth = fabs.maxOfOrNull { it.width } ?: 0
    val fabHeight = fabs.maxOfOrNull { it.height } ?: 0

    val insetTop = insets.getTop(this)
    val insetBottom = insets.getBottom(this)
    val insetLeft = insets.getLeft(this, layoutDirection)
    val insetRight = insets.getRight(this, layoutDirection)

    val contentPadding =
      PaddingValues(
        top = max(topBarHeight, insetTop).toDp(),
        bottom = max(bottomBarHeight, insetBottom).toDp(),
        start = (if (layoutDirection == LayoutDirection.Ltr) insetLeft else insetRight).toDp(),
        end = (if (layoutDirection == LayoutDirection.Ltr) insetRight else insetLeft).toDp(),
      )
    val contents =
      subcompose(ScaffoldSlot.Content) { content(contentPadding) }
        .map { it.measure(Constraints.fixed(width, height)) }

    val fabSpacing = ScaffoldDefaults.FabSpacing.roundToPx()
    val fabX =
      when (fabPosition) {
        FabPosition.Center -> (width - fabWidth) / 2
        FabPosition.Start ->
          if (layoutDirection == LayoutDirection.Ltr) insetLeft + fabSpacing
          else width - insetRight - fabSpacing - fabWidth
        else ->
          if (layoutDirection == LayoutDirection.Ltr) width - insetRight - fabSpacing - fabWidth
          else insetLeft + fabSpacing
      }
    val fabY = height - max(bottomBarHeight, insetBottom) - fabSpacing - fabHeight

    layout(width, height) {
      contents.forEach { it.place(0, 0) }
      topBars.forEach { it.place(0, 0) }
      bottomBars.forEach { it.place(0, height - bottomBarHeight) }
      fabs.forEach { it.place(fabX, fabY) }
    }
  }
}

@Preview
@Composable
private fun ScaffoldPreview() {
  InkTheme {
    Scaffold(
      topBar = { TopAppBar(title = { Text("Title") }) },
      floatingActionButton = {
        FloatingActionButton(onClick = {}) { Icon(InkGlyphs.Check, contentDescription = null) }
      },
    ) { padding ->
      Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
        Text("Content")
      }
    }
  }
}
