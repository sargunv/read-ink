package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.BarRule
import dev.sargunv.ink.internal.drawRule

/** Defaults for [Toolbar], [ToolbarItem] and [BottomBar]. */
public object ToolbarDefaults {
  /** The insets a bottom bar pads for: the navigation bar and horizontal cutouts. */
  public val windowInsets: WindowInsets
    @Composable
    get() = WindowInsets.systemBars.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

  /** 4 dp between a toolbar item's glyph and its label. */
  public val LabelGap: Dp = 4.dp
}

/**
 * Paper's bottom toolbar: [ToolbarItem]s, each a glyph over a word, in equal columns, 64 dp tall
 * ([InkSize.toolbar]) under a 2 px rule ([InkStroke.rulePx] in [InkColors.rule]). No dividers, no
 * cells; nothing in it animates.
 *
 * In a reader it is the bottom half of the summoned chrome ([ReaderChrome]). Toasts show above it
 * while it is on screen ([toastClearance]).
 *
 * @param modifier the [Modifier] for this toolbar.
 * @param windowInsets the insets the toolbar pads for; the paper extends under them.
 * @param content the [ToolbarItem]s, usually three to five.
 */
@Composable
public fun Toolbar(
  modifier: Modifier = Modifier,
  windowInsets: WindowInsets = ToolbarDefaults.windowInsets,
  content: @Composable RowScope.() -> Unit,
) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  Row(
    modifier
      .toastClearance()
      .fillMaxWidth()
      .background(colors.paper)
      .drawRule(BarRule.Top, stroke.rulePx, colors.rule)
      .padding(top = stroke.rule)
      .windowInsetsPadding(windowInsets)
      .pixelSnap(InkTheme.size.toolbar)
      .height(IntrinsicSize.Min),
    verticalAlignment = Alignment.CenterVertically,
    content = content,
  )
}

/**
 * An action in a [Toolbar]: [icon] over [label] (Sans 13/400, [InkType.tool]) in an equal column.
 * The whole column is the target and inverts while pressed. Disabled, the glyph and label are drawn
 * in [InkColors.ink2].
 *
 * Name the action with a verb ("Mark unread", "Next"). For a running process, let the label say so
 * and keep it regular: read aloud reads "Stop · 40%" with the `stop` glyph, the percentage changing
 * at most once per paragraph.
 *
 * @param onClick called when the item is tapped.
 * @param icon the glyph, from [InkIcons].
 * @param label the word under the glyph; it also describes the item to accessibility services.
 * @param modifier the [Modifier] for this item.
 * @param enabled whether the item responds to taps.
 * @param onLongClick called when the item is long-pressed, for a shortcut to the action's own
 *   settings (read aloud's voice settings, say); or null for none. Nothing shows that an item has
 *   one, so keep the shortcut reachable another way too.
 * @param interactionSource the source of its press interactions, or null for its own.
 */
@Composable
public fun RowScope.ToolbarItem(
  onClick: () -> Unit,
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  onLongClick: (() -> Unit)? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  ToolbarItemLayout(
    icon = icon,
    label = label,
    enabled = enabled,
    modifier =
      modifier.combinedClickable(
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        enabled = enabled,
        role = Role.Button,
        onLongClick = onLongClick,
        onClick = onClick,
      ),
  )
}

/**
 * A two-state item in a [Toolbar], such as star or full text. Paper gives "on" one signal, the
 * filled glyph: off, pass the outline glyph and a verb ("Star", `star`); on, the filled glyph and
 * the state ("Starred", `star-on`). The label stays regular in both states.
 *
 * @param on whether the item is on.
 * @param onToggle called with the new state when the item is tapped.
 * @param icon the glyph for the current state: outline when off, filled when on.
 * @param label the word for the current state: a verb when off, the state when on.
 * @param modifier the [Modifier] for this item.
 * @param enabled whether the item responds to taps.
 * @param interactionSource the source of its press interactions, or null for its own.
 */
@Composable
public fun RowScope.ToolbarItem(
  on: Boolean,
  onToggle: (Boolean) -> Unit,
  icon: ImageVector,
  label: String,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  interactionSource: MutableInteractionSource? = null,
) {
  ToolbarItemLayout(
    icon = icon,
    label = label,
    enabled = enabled,
    modifier =
      modifier.toggleable(
        value = on,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        enabled = enabled,
        role = Role.Switch,
        onValueChange = onToggle,
      ),
  )
}

@Composable
private fun RowScope.ToolbarItemLayout(
  icon: ImageVector,
  label: String,
  enabled: Boolean,
  modifier: Modifier,
) {
  val colors = InkTheme.colors
  val color = if (enabled) colors.ink else colors.ink2
  Column(
    modifier.weight(1f).fillMaxHeight(),
    verticalArrangement = Arrangement.Center,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Icon(imageVector = icon, contentDescription = null, tint = color)
    Spacer(Modifier.height(ToolbarDefaults.LabelGap))
    val style = InkTheme.type.tool
    Text(
      text = label,
      color = color,
      style = style,
      maxLines = 1,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * A bottom bar of icons around a status, as Kindle's image viewer and page turner: 56 dp
 * ([InkSize.topBar]) under a 2 px rule, with [start] and [end] [IconButton]s [InkSize.barEdge] from
 * the screen edges and a [status] ("2 of 3") centered on the screen in Sans 16 with tabular
 * figures.
 *
 * The status is a status, not a control: put actions in [start] and [end] (previous, next) or in
 * the [TopBar]. Toasts show above it while it is on screen ([toastClearance]).
 *
 * @param modifier the [Modifier] for this bar.
 * @param start the [IconButton]s at the start, such as a previous arrow.
 * @param status the centered status, usually a [Text]; drawn in [InkType.label].
 * @param end the [IconButton]s at the end, such as a next arrow.
 * @param windowInsets the insets the bar pads for; the paper extends under them.
 */
@Composable
public fun BottomBar(
  modifier: Modifier = Modifier,
  start: @Composable RowScope.() -> Unit = {},
  status: @Composable () -> Unit = {},
  end: @Composable RowScope.() -> Unit = {},
  windowInsets: WindowInsets = ToolbarDefaults.windowInsets,
) {
  Box(modifier.toastClearance(), contentAlignment = Alignment.Center) {
    BarLayout(
      modifier = Modifier,
      height = InkTheme.size.topBar,
      rule = BarRule.Top,
      windowInsets = windowInsets,
    ) {
      start()
      Spacer(Modifier.weight(1f))
      end()
    }
    Box(
      Modifier.matchParentSize()
        .padding(top = InkTheme.stroke.rule)
        .windowInsetsPadding(windowInsets),
      contentAlignment = Alignment.Center,
    ) {
      ProvideTextStyle(InkTheme.type.label, status)
    }
  }
}

@Preview(widthDp = 440)
@Composable
private fun ToolbarPreview() {
  InkTheme {
    Column(Modifier.background(InkTheme.colors.paper)) {
      var starred by remember { mutableStateOf(true) }
      Toolbar {
        ToolbarItem(
          on = starred,
          onToggle = { starred = it },
          icon = if (starred) InkIcons.StarOn else InkIcons.Star,
          label = if (starred) "Starred" else "Star",
        )
        ToolbarItem(onClick = {}, icon = InkIcons.Unread, label = "Mark unread")
        ToolbarItem(onClick = {}, icon = InkIcons.Stop, label = "Stop · 40%")
        ToolbarItem(onClick = {}, icon = InkIcons.ArrowRight, label = "Next", enabled = false)
      }
      Spacer(Modifier.height(12.dp))
      BottomBar(
        start = {
          IconButton(onClick = {}, icon = InkIcons.ArrowLeft, contentDescription = "Previous")
        },
        status = { Text("2 of 3") },
        end = { IconButton(onClick = {}, icon = InkIcons.ArrowRight, contentDescription = "Next") },
      )
    }
  }
}
