package dev.sargunv.ink

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider

/**
 * Where a [Menu] hangs from the layout it is called from (its anchor). Paper anchors a menu so it
 * reads as dropping from its trigger, and so its 2 px border lines up with the edges already on the
 * page. Every anchor mirrors in right-to-left layouts: a menu that hangs at the end on the right
 * hangs at the end on the left.
 *
 * If a menu does not fit below its anchor it hangs above it instead, where the anchor allows, and
 * otherwise sits as low as it fits. A menu taller than the screen scrolls.
 */
@Immutable
public sealed interface MenuAnchor {
  /**
   * An overflow menu, called from a layout whose bottom edge is the bottom of the tabs (or of a top
   * bar without tabs), such as a `Column` holding the top bar and the tabs. The menu's top border
   * sits on the tabs' 2 px rule, overlapping it, and its end edge is [InkSize.barEdge] (8 device px
   * on a BOOX Palma) from the screen's end, the same as the bar's last glyph target.
   */
  public data object BelowTabsAtEnd : MenuAnchor

  /**
   * A masthead's menu (an account menu, say), called from the [TopBarMasthead], which stays
   * inverted while the menu is open (its `menu` slot does this). The menu hangs from the bottom of
   * the masthead's inverted block, over the tabs, its start edge on the block's start edge, so the
   * two read as one shape, as a long-press menu does with its row.
   */
  public data object BelowMasthead : MenuAnchor

  /**
   * A menu of values, called from a settings row that ends in a value and a chevron. The menu's end
   * edge is on the row's rule end ([InkSpace.ruleInset] in from the row's end) and it overlaps the
   * row's bottom by [ValueRowOverlap], so it reads as dropping from the value.
   */
  public data object BelowValueRowAtRuleEnd : MenuAnchor

  /**
   * A menu of values, called from a [DialogRow] that ends in a value and a chevron. A dialog row
   * has no rule overhang, so the menu's end edge is on the row's own end edge (the dialog's content
   * edge, where its fields and primary button end), and it overlaps the row's bottom by
   * [ValueRowOverlap].
   */
  public data object BelowValueRowAtEnd : MenuAnchor

  /**
   * A long-press menu, called from the row that was long-pressed, which stays inverted while the
   * menu is open. The menu hangs from the bottom of the row's inverted block, its start edge on the
   * block's start edge, so the two read as one shape.
   *
   * @property blockStart how far the row's inverted block starts from the row's start edge, as
   *   given to [invertedBlock]: [InkSpace.ruleInset] for most rows, the indent less the rule
   *   overhang for a nested row.
   * @property blockBottom how far the block ends above the row's bottom edge, as given to
   *   [invertedBlock].
   */
  public data class BelowRowAtBlockStart(
    val blockStart: Dp = InkSpaceDefaults.ruleInset,
    val blockBottom: Dp = 0.dp,
  ) : MenuAnchor

  public companion object {
    /** How far a [BelowValueRowAtRuleEnd] menu overlaps the bottom of its row: 6 dp. */
    public val ValueRowOverlap: Dp = 6.dp
  }
}

/**
 * Places a [Menu] at its [anchor], as a [PopupPositionProvider] whose anchor bounds are the anchor
 * layout's bounds in the window. All offsets are rounded to whole device pixels for [density], so
 * the menu's border lands on pixels.
 *
 * [Menu] creates one for you; use this directly only to place a menu-like popup of your own the
 * same way.
 *
 * @param anchor where the menu hangs.
 * @param density the screen density, for converting Paper's dp offsets to pixels.
 * @param stroke the theme's strokes: the overflow menu overlaps the tabs' rule by
 *   [InkStroke.rulePx] and a long-press menu that flips above its row clears the block's
 *   [InkStroke.hairlinePx] reach above the row.
 */
public class AnchoredMenuPosition(
  public val anchor: MenuAnchor,
  private val density: Density,
  private val stroke: InkStroke = InkStroke.forDensity(density),
) : PopupPositionProvider {
  override fun calculatePosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    layoutDirection: LayoutDirection,
    popupContentSize: IntSize,
  ): IntOffset {
    val ltr = layoutDirection == LayoutDirection.Ltr
    val width = popupContentSize.width
    val height = popupContentSize.height
    val x: Int
    val below: Int
    val above: Int?
    with(density) {
      when (anchor) {
        MenuAnchor.BelowTabsAtEnd -> {
          val edge = 4 * gridUnitPx(this@AnchoredMenuPosition.density)
          x = if (ltr) windowSize.width - edge - width else edge
          below = anchorBounds.bottom - stroke.rulePx
          above = null
        }
        MenuAnchor.BelowMasthead -> {
          x = if (ltr) anchorBounds.left else anchorBounds.right - width
          below = anchorBounds.bottom
          above = null
        }
        MenuAnchor.BelowValueRowAtRuleEnd -> {
          val inset = InkSpaceDefaults.ruleInset.roundToPx()
          val overlap = MenuAnchor.ValueRowOverlap.roundToPx()
          x = if (ltr) anchorBounds.right - inset - width else anchorBounds.left + inset
          below = anchorBounds.bottom - overlap
          above = anchorBounds.top + overlap - height
        }
        MenuAnchor.BelowValueRowAtEnd -> {
          val overlap = MenuAnchor.ValueRowOverlap.roundToPx()
          x = if (ltr) anchorBounds.right - width else anchorBounds.left
          below = anchorBounds.bottom - overlap
          above = anchorBounds.top + overlap - height
        }
        is MenuAnchor.BelowRowAtBlockStart -> {
          val start = anchor.blockStart.roundToPx()
          x = if (ltr) anchorBounds.left + start else anchorBounds.right - start - width
          below = anchorBounds.bottom - anchor.blockBottom.roundToPx()
          // Above the row, the menu's bottom border meets the top of the block, which reaches one
          // hairline over the row above.
          above = anchorBounds.top - stroke.hairlinePx - height
        }
      }
    }
    val y =
      when {
        below + height <= windowSize.height -> below
        above != null && above >= 0 -> above
        else -> maxOf(0, windowSize.height - height)
      }
    return IntOffset(x.coerceIn(0, maxOf(0, windowSize.width - width)), y)
  }

  override fun equals(other: Any?): Boolean =
    other is AnchoredMenuPosition &&
      anchor == other.anchor &&
      density == other.density &&
      stroke == other.stroke

  override fun hashCode(): Int =
    (anchor.hashCode() * 31 + density.hashCode()) * 31 + stroke.hashCode()
}
