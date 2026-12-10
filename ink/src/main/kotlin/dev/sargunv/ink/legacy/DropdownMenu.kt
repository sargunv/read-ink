package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.legacy.internal.InkGlyphs

/** Defaults for [DropdownMenu] and [DropdownMenuItem]. */
public object MenuDefaults {
  /** Padding inside a [DropdownMenuItem]. */
  public val DropdownMenuItemContentPadding: PaddingValues = PaddingValues(horizontal = 12.dp)

  /** The default menu shape. */
  public val shape: Shape
    @Composable get() = InkTheme.shapes.small

  /** The default menu border, which stands in for the menu's shadow. */
  @Composable public fun border(): BorderStroke = BorderStroke(1.dp, InkTheme.colors.outline)
}

/**
 * A menu in its own popup window, anchored to the layout that contains this call.
 *
 * The menu is a card with a 1 dp border. It appears and disappears instantly, with no scale or
 * fade, and REGAL is off while it is open, as with Onyx's own dialogs.
 *
 * @param expanded whether the menu is showing.
 * @param onDismissRequest called when the user taps outside the menu or presses back.
 * @param modifier the [Modifier] for the menu's content column.
 * @param offset an offset from the default position below the anchor.
 * @param shape the menu card shape.
 * @param containerColor the menu background.
 * @param border the menu border.
 * @param properties popup window options.
 * @param content the menu items, usually [DropdownMenuItem]s.
 */
@Composable
public fun DropdownMenu(
  expanded: Boolean,
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  offset: DpOffset = DpOffset(0.dp, 0.dp),
  shape: Shape = MenuDefaults.shape,
  containerColor: Color = InkTheme.colors.surface,
  border: BorderStroke? = MenuDefaults.border(),
  properties: PopupProperties = PopupProperties(focusable = true),
  content: @Composable ColumnScope.() -> Unit,
) {
  val density = LocalDensity.current
  val positionProvider = remember(offset, density) { DropdownMenuPositionProvider(offset, density) }
  DropdownMenu(
    expanded = expanded,
    onDismissRequest = onDismissRequest,
    popupPositionProvider = positionProvider,
    modifier = modifier,
    shape = shape,
    containerColor = containerColor,
    border = border,
    properties = properties,
    content = content,
  )
}

/**
 * A [DropdownMenu] placed by a custom [popupPositionProvider], for menus anchored somewhere other
 * than below their parent, such as at a touch point.
 */
@Composable
public fun DropdownMenu(
  expanded: Boolean,
  onDismissRequest: () -> Unit,
  popupPositionProvider: PopupPositionProvider,
  modifier: Modifier = Modifier,
  shape: Shape = MenuDefaults.shape,
  containerColor: Color = InkTheme.colors.surface,
  border: BorderStroke? = MenuDefaults.border(),
  properties: PopupProperties = PopupProperties(focusable = true),
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!expanded) return
  Popup(
    onDismissRequest = onDismissRequest,
    popupPositionProvider = popupPositionProvider,
    properties = properties,
  ) {
    InkWindow(transientKind = "menu") {
      Surface(shape = shape, color = containerColor, border = border) {
        Column(
          modifier
            .padding(vertical = 4.dp)
            .width(IntrinsicSize.Max)
            .verticalScroll(rememberScrollState()),
          content = content,
        )
      }
    }
  }
}

/**
 * An item in a [DropdownMenu]. While pressed it inverts, instantly.
 *
 * @param text the item label, styled with `labelLarge`.
 * @param onClick called when the item is clicked.
 * @param modifier the [Modifier] for this item.
 * @param leadingIcon an icon before the label.
 * @param trailingIcon an icon or text after the label.
 * @param enabled whether the item responds to input; disabled items are gray.
 * @param contentPadding padding around the item's content.
 * @param interactionSource an optional source of the item's interactions, for observing them.
 */
@Composable
public fun DropdownMenuItem(
  text: @Composable () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  enabled: Boolean = true,
  contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
  interactionSource: MutableInteractionSource? = null,
) {
  val contentColor = if (enabled) InkTheme.colors.onSurface else InkTheme.colors.disabled
  Row(
    modifier
      .clickable(
        enabled = enabled,
        onClick = onClick,
        role = Role.Button,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
      )
      .fillMaxWidth()
      .sizeIn(minWidth = 112.dp, maxWidth = 280.dp, minHeight = 48.dp)
      .padding(contentPadding),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    CompositionLocalProvider(LocalContentColor provides contentColor) {
      ProvideTextStyle(InkTheme.typography.labelLarge) {
        if (leadingIcon != null) {
          Box(Modifier.padding(end = 12.dp)) { leadingIcon() }
        }
        Box(Modifier.weight(1f)) { text() }
        if (trailingIcon != null) {
          Box(Modifier.padding(start = 12.dp)) { trailingIcon() }
        }
      }
    }
  }
}

/**
 * Places a menu below its anchor, aligned to the anchor's start edge, flipping above the anchor or
 * to the other edge when it would not fit in the window, and keeping a margin from the window's
 * edges.
 */
internal class DropdownMenuPositionProvider(
  private val offset: DpOffset,
  private val density: Density,
) : PopupPositionProvider {
  override fun calculatePosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset {
    val margin = with(density) { 8.dp.roundToPx() }
    val dx = with(density) { offset.x.roundToPx() }
    val dy = with(density) { offset.y.roundToPx() }
    val ltr = layoutDirection == LayoutDirection.Ltr

    val startAligned =
      if (ltr) anchorBounds.left + dx else anchorBounds.right - popupContentSize.width - dx
    val endAligned =
      if (ltr) anchorBounds.right - popupContentSize.width + dx else anchorBounds.left - dx
    val fits = { x: Int -> x >= margin && x + popupContentSize.width <= windowSize.width - margin }
    val x =
      (if (fits(startAligned)) startAligned else if (fits(endAligned)) endAligned else startAligned)
        .coerceInWindow(popupContentSize.width, windowSize.width, margin)

    val below = anchorBounds.bottom + dy
    val above = anchorBounds.top - popupContentSize.height - dy
    val y =
      (if (below + popupContentSize.height <= windowSize.height - margin || above < margin) below
        else above)
        .coerceInWindow(popupContentSize.height, windowSize.height, margin)

    return IntOffset(x, y)
  }

  /** Keeps a menu of [size] at least [margin] from both window edges, or centered if too big. */
  private fun Int.coerceInWindow(size: Int, windowSize: Int, margin: Int): Int {
    val max = windowSize - size - margin
    return if (max < margin) maxOf(0, (windowSize - size) / 2) else coerceIn(margin, max)
  }
}

@Preview
@Composable
private fun DropdownMenuContentPreview() {
  // Popup windows do not render in previews, so this shows the menu card on its own.
  InkTheme {
    Surface(
      modifier = Modifier.padding(16.dp),
      shape = MenuDefaults.shape,
      border = MenuDefaults.border(),
    ) {
      Column(Modifier.padding(vertical = 4.dp).width(IntrinsicSize.Max)) {
        DropdownMenuItem(
          text = { Text("Mark as read") },
          onClick = {},
          leadingIcon = { Icon(InkGlyphs.Check, contentDescription = null) },
        )
        DropdownMenuItem(text = { Text("Disabled") }, onClick = {}, enabled = false)
      }
    }
  }
}
