package dev.sargunv.ink

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.InkGlyphs

/** Defaults for [TopAppBar] and [LargeTopAppBar]. */
public object TopAppBarDefaults {
  /** The height of the row holding the navigation icon, title and actions. */
  public val ContainerHeight: Dp = 56.dp

  /** The insets a top app bar pads for: the status bar and horizontal cutouts. */
  public val windowInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)
}

/**
 * A flat app bar at the top of a screen, with a hairline divider along its bottom edge.
 *
 * The bar never changes size or color while content scrolls: a header that animates with scrolling
 * repaints on every frame and ghosts on e-ink. For a large title, use [LargeTopAppBar], which is
 * also static.
 *
 * @param title the title, styled with `titleLarge`.
 * @param modifier the [Modifier] for this bar.
 * @param navigationIcon the leading navigation icon, usually an [IconButton].
 * @param actions trailing actions, usually [IconButton]s.
 * @param windowInsets the insets to pad for.
 * @param containerColor the background color.
 * @param contentColor the color for the title and icons.
 * @param showDivider whether to draw the bottom divider.
 */
@Composable
public fun TopAppBar(
  title: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  navigationIcon: @Composable () -> Unit = {},
  actions: @Composable RowScope.() -> Unit = {},
  windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  showDivider: Boolean = true,
) {
  Surface(modifier = modifier, color = containerColor, contentColor = contentColor) {
    Column(Modifier.windowInsetsPadding(windowInsets)) {
      TopAppBarRow(
        navigationIcon = navigationIcon,
        actions = actions,
        title = { ProvideTextStyle(InkTheme.typography.titleLarge, title) },
      )
      if (showDivider) HorizontalDivider(color = InkTheme.colors.outline)
    }
  }
}

/**
 * A [TopAppBar] with a second row holding a large `headlineMedium` title.
 *
 * Unlike Material's large bar it does not collapse as content scrolls, because a resizing header
 * repaints every frame and ghosts on e-ink. See [TopAppBar] for the parameters.
 */
@Composable
public fun LargeTopAppBar(
  title: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  navigationIcon: @Composable () -> Unit = {},
  actions: @Composable RowScope.() -> Unit = {},
  windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  showDivider: Boolean = true,
) {
  Surface(modifier = modifier, color = containerColor, contentColor = contentColor) {
    Column(Modifier.windowInsetsPadding(windowInsets)) {
      TopAppBarRow(navigationIcon = navigationIcon, actions = actions, title = {})
      Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
        Box(Modifier.semantics { heading() }) {
          ProvideTextStyle(InkTheme.typography.headlineMedium) { title() }
        }
      }
      if (showDivider) HorizontalDivider(color = InkTheme.colors.outline)
    }
  }
}

@Composable
private fun TopAppBarRow(
  navigationIcon: @Composable () -> Unit,
  actions: @Composable RowScope.() -> Unit,
  title: @Composable () -> Unit,
) {
  Row(
    Modifier.fillMaxWidth().height(TopAppBarDefaults.ContainerHeight).padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    navigationIcon()
    Box(Modifier.weight(1f).padding(horizontal = 8.dp).semantics { heading() }) { title() }
    Row(verticalAlignment = Alignment.CenterVertically, content = actions)
  }
}

@Preview
@Composable
private fun TopAppBarPreview() {
  InkTheme {
    Column {
      TopAppBar(
        title = { Text("Inbox", maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
          IconButton(onClick = {}) { Icon(InkGlyphs.ArrowDown, contentDescription = "Back") }
        },
        actions = {
          IconButton(onClick = {}) { Icon(InkGlyphs.Check, contentDescription = "Done") }
        },
      )
      LargeTopAppBar(title = { Text("Large title") })
    }
  }
}
