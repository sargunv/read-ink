package dev.sargunv.ink

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Paper's spacing, on a 4 dp base unit. Read it with [InkTheme.space].
 *
 * Text runs on a [gutter] from both screen edges. Hairlines under rows and inverted (pressed or
 * selected) rows run [ruleOverhang] past the gutter on both sides, so a row's rule extent is
 * `gutter - ruleOverhang` from each edge (12 to 428 dp on a 440 dp screen), as on Kobo.
 */
@Immutable
public class InkSpace internal constructor() {
  /** 4 dp, the base unit. */
  public val unit: Dp = 4.dp

  /** 24 dp, the text column's margin on both sides, everywhere. */
  public val gutter: Dp = 24.dp

  /** 12 dp, how far hairlines and inverted rows run past the [gutter]. */
  public val ruleOverhang: Dp = 12.dp

  /** 12 dp ([gutter] less [ruleOverhang]), where a row's hairline and inverted block start. */
  public val ruleInset: Dp
    get() = gutter - ruleOverhang

  /** 56 dp, the start of an item nested under a group (a feed under its group's name). */
  public val nestedIndent: Dp = 56.dp

  /** 28 dp between tab labels. */
  public val tabGap: Dp = 28.dp

  /** 12 dp between the parts of a row (text, value, end control). */
  public val rowGap: Dp = 12.dp

  /** 16 dp from a dialog or toast to the screen's sides (and a toast to its bottom). */
  public val popupMargin: Dp = 16.dp

  /** 24 dp of padding inside a dialog, on every side. */
  public val dialogPadding: Dp = 24.dp

  /** 10 dp between a dialog's title and what follows. */
  public val dialogTitleGap: Dp = 10.dp

  /** 8 dp of paper inside a menu's border, above its first item and below its last. */
  public val menuPadding: Dp = 8.dp

  /** 30 dp of space above a section heading. */
  public val sectionAbove: Dp = 30.dp

  /** 4 dp of space below a section heading, and between a masthead and its status line. */
  public val sectionBelow: Dp = 4.dp

  /** 14 dp between paragraphs of article text. */
  public val paragraph: Dp = 14.dp

  override fun toString(): String = "InkSpace"
}

/**
 * Paper's component sizes. Read them with [InkTheme.size].
 *
 * Every control has a touch target of at least [target], even when nothing is drawn around it. Rows
 * are full-width, and their heights are minimums: at large font scales rows grow. Glyph sizes
 * depend on the screen density ([forDensity]) so that glyphs land on whole pixels.
 *
 * @property icon a glyph at bar, row and toolbar size: 24 grid units of `max(1, round(density))`
 *   device pixels each (48 px, 25.6 dp, on a BOOX Palma).
 * @property iconInline a glyph inline with text, such as a star in a source line or the alert mark
 *   in an error message: 24 device pixels per `round(density / 2)` (12.8 dp on a Palma).
 * @property barEdge the space between the screen edge and a bar's first or last icon target, so its
 *   glyph lands on whole pixels (8 px, 4.27 dp, on a Palma).
 */
@Immutable
public class InkSize
internal constructor(public val icon: Dp, public val iconInline: Dp, public val barEdge: Dp) {
  /** 48 dp, the smallest touch target; also an icon button's size. */
  public val target: Dp = 48.dp

  /** 56 dp, a top bar. */
  public val topBar: Dp = 56.dp

  /** 48 dp, the tabs under a top bar. */
  public val tabs: Dp = 48.dp

  /** 64 dp, a bottom toolbar of icons over words. */
  public val toolbar: Dp = 64.dp

  /** 44 dp, an item nested in a group (a feed). */
  public val nestedRow: Dp = 44.dp

  /** 52 dp, the last item nested in a group, which keeps 8 dp before the group's rule. */
  public val nestedRowLast: Dp = 52.dp

  /** 56 dp, a group row and a summary row such as "All unread". */
  public val groupRow: Dp = 56.dp

  /** 56 dp, a one-line settings row. */
  public val settingsRow: Dp = 56.dp

  /** 74 dp, a settings row with a description. */
  public val settingsRowTwoLine: Dp = 74.dp

  /** 52 dp, a row ending in a value or a switch. */
  public val valueRow: Dp = 52.dp

  /** 48 dp, one option in a list of choices on a page (a typeface). */
  public val choiceRow: Dp = 48.dp

  /** 48 dp, a menu item. */
  public val menuItem: Dp = 48.dp

  /** 46 dp, a button's height. */
  public val button: Dp = 46.dp

  /** 22 dp of padding at a button's sides. */
  public val buttonPadding: Dp = 22.dp

  /** 50 dp, a text field's height. */
  public val textField: Dp = 50.dp

  /** 46 dp, a switch's width. */
  public val switchWidth: Dp = 46.dp

  /** 26 dp, a switch's height. */
  public val switchHeight: Dp = 26.dp

  /** 22 dp, a radio button's diameter. */
  public val radio: Dp = 22.dp

  /** 18 dp, a slider knob's diameter. */
  public val sliderKnob: Dp = 18.dp

  /** 72 dp, a list thumbnail's side. */
  public val thumbnail: Dp = 72.dp

  override fun equals(other: Any?): Boolean =
    other is InkSize &&
      icon == other.icon &&
      iconInline == other.iconInline &&
      barEdge == other.barEdge

  override fun hashCode(): Int =
    (icon.hashCode() * 31 + iconInline.hashCode()) * 31 + barEdge.hashCode()

  override fun toString(): String = "InkSize(icon=$icon, iconInline=$iconInline, barEdge=$barEdge)"

  public companion object {
    /** Paper's sizes for a screen of [density]. */
    public fun forDensity(density: Density): InkSize {
      val k = gridUnitPx(density)
      val inline = maxOf(1, Math.round(density.density / 2))
      return with(density) {
        InkSize(
          icon = (24 * k).toDp(),
          iconInline = (24 * inline).toDp(),
          barEdge = (4 * k).toDp(),
        )
      }
    }
  }
}

/** Paper's fixed spacing, for code that has no composition to read [InkTheme.space] from. */
internal val InkSpaceDefaults = InkSpace()
