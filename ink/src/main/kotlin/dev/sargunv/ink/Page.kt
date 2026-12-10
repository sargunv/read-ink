package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons

/** Defaults for [Page]. */
public object PageDefaults {
  /**
   * The insets [Page]'s content is padded by where no bar covers them: the system bars, so content
   * stays clear of the status and navigation bars on a page without a top or bottom bar.
   */
  public val contentWindowInsets: WindowInsets
    @Composable get() = WindowInsets.systemBars
}

/**
 * A screen in Paper: a [topBar], optional [tabs] under it, the [content], and an optional
 * [bottomBar], stacked on [InkColors.paper]. `InkTheme` draws no background, so give every screen a
 * `Page` (or another paper background).
 *
 * Unlike Material's `Scaffold`, the bars do not float over the content: the content is laid out
 * between them, and scrolls without the bars redrawing. There is no floating action button and
 * there are no tonal surfaces; put a page's main action in the top bar or at the end of its list.
 *
 * With [tabs], the top bar draws no rule of its own ([TopBarDefaults.rule]): the tabs carry it, so
 * the chrome has one line. The tabs slot takes any composable, so a search state can swap the
 * [Tabs] for a search field in the same slot and move nothing else.
 *
 * @param modifier the [Modifier] for this page.
 * @param topBar the [TopBar].
 * @param tabs the [Tabs] under the top bar, or a composable that takes their place (a search
 *   field), or null for none.
 * @param bottomBar the bottom bar, such as a [Toolbar] or [BottomBar].
 * @param contentWindowInsets the insets [content]'s padding includes where no bar covers them.
 * @param content the page's content, given the padding to apply (with `Modifier.padding`, or as a
 *   lazy list's `contentPadding`) to stay clear of the insets the bars do not cover.
 */
@Composable
public fun Page(
  modifier: Modifier = Modifier,
  topBar: @Composable () -> Unit = {},
  tabs: (@Composable () -> Unit)? = null,
  bottomBar: @Composable () -> Unit = {},
  contentWindowInsets: WindowInsets = PageDefaults.contentWindowInsets,
  content: @Composable (PaddingValues) -> Unit,
) {
  val top: @Composable () -> Unit =
    remember(topBar, tabs) {
      {
        Column {
          CompositionLocalProvider(LocalPageHasTabs provides (tabs != null), content = topBar)
          tabs?.invoke()
        }
      }
    }
  SubcomposeLayout(modifier.fillMaxSize().background(InkTheme.colors.paper)) { constraints ->
    val width = constraints.maxWidth
    val height = constraints.maxHeight
    val barConstraints = Constraints(minWidth = width, maxWidth = width, maxHeight = height)

    val topPlaceables = subcompose(PageSlot.Top, top).map { it.measure(barConstraints) }
    val topHeight = topPlaceables.maxOfOrNull { it.height } ?: 0
    val bottomPlaceables = subcompose(PageSlot.Bottom, bottomBar).map { it.measure(barConstraints) }
    val bottomHeight = bottomPlaceables.maxOfOrNull { it.height } ?: 0

    val contentHeight = (height - topHeight - bottomHeight).coerceAtLeast(0)
    val ltr = layoutDirection == LayoutDirection.Ltr
    val left = contentWindowInsets.getLeft(this, layoutDirection)
    val right = contentWindowInsets.getRight(this, layoutDirection)
    val padding =
      PaddingValues(
        start = (if (ltr) left else right).toDp(),
        top = (contentWindowInsets.getTop(this) - topHeight).coerceAtLeast(0).toDp(),
        end = (if (ltr) right else left).toDp(),
        bottom = (contentWindowInsets.getBottom(this) - bottomHeight).coerceAtLeast(0).toDp(),
      )
    val contentPlaceables =
      subcompose(PageSlot.Content) { content(padding) }
        .map { it.measure(Constraints.fixed(width, contentHeight)) }

    layout(width, height) {
      topPlaceables.forEach { it.place(0, 0) }
      contentPlaceables.forEach { it.place(0, topHeight) }
      bottomPlaceables.forEach { it.place(0, height - bottomHeight) }
    }
  }
}

private enum class PageSlot {
  Top,
  Content,
  Bottom,
}

@Preview(widthDp = 440, heightDp = 400)
@Composable
private fun PagePreview() {
  InkTheme {
    var chosen by remember { mutableIntStateOf(0) }
    Page(
      topBar = {
        TopBar(
          title = "Page title",
          navigationIcon = {
            IconButton(onClick = {}, icon = InkIcons.Back, contentDescription = "Back")
          },
          actions = {
            IconButton(onClick = {}, icon = InkIcons.More, contentDescription = "More options")
          },
        )
      },
      tabs = {
        Tabs {
          listOf("First", "Second", "Third").forEachIndexed { index, word ->
            Tab(selected = chosen == index, onClick = { chosen = index }, label = word)
          }
        }
      },
    ) { padding ->
      Text("Content", Modifier.padding(padding).padding(24.dp))
    }
  }
}
