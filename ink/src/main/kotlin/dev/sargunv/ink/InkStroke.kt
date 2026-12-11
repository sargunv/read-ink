package dev.sargunv.ink

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import dev.sargunv.ink.icons.iconStrokePx
import dev.sargunv.ink.icons.iconUnitPx

/**
 * The stroke widths of a Paper theme, in whole device pixels. Read them with [InkTheme.stroke].
 *
 * Strokes are written in device pixels rather than dp so that a line never straddles two pixel
 * rows, which an e-ink panel shows as a blurred gray. [forDensity] picks widths for the screen, and
 * [hairline], [rule] and [tab] give the same widths as [Dp] for layout.
 *
 * Edges that hold on their own (a popup's border, a button's outline, a switch or radio ring, a
 * text field while typing) are [rulePx] wide in [InkColors.ink]; a text field at rest has a
 * [hairlinePx] outline.
 *
 * @property hairlinePx between rows, between groups and between menu groups, in [InkColors.line].
 * @property rulePx under a top bar or the tabs, above a bottom toolbar ([InkColors.rule]), and the
 *   edges that hold on their own.
 * @property tabPx the chosen tab's underline, in [InkColors.ink].
 * @property iconPx the stroke of outline glyphs drawn at bar size (see [LocalIconStroke]).
 */
@Immutable
public class InkStroke(
  public val hairlinePx: Int,
  public val rulePx: Int,
  public val tabPx: Int,
  public val iconPx: Int,
) {
  init {
    require(hairlinePx > 0 && rulePx > 0 && tabPx > 0 && iconPx > 0) {
      "stroke widths must be positive"
    }
  }

  /** [hairlinePx] as [Dp] for the current density. */
  public val hairline: Dp
    @Composable @ReadOnlyComposable get() = with(LocalDensity.current) { hairlinePx.toDp() }

  /** [rulePx] as [Dp] for the current density. */
  public val rule: Dp
    @Composable @ReadOnlyComposable get() = with(LocalDensity.current) { rulePx.toDp() }

  /** [tabPx] as [Dp] for the current density. */
  public val tab: Dp
    @Composable @ReadOnlyComposable get() = with(LocalDensity.current) { tabPx.toDp() }

  /** Returns a copy with the given widths replaced. */
  public fun copy(
    hairlinePx: Int = this.hairlinePx,
    rulePx: Int = this.rulePx,
    tabPx: Int = this.tabPx,
    iconPx: Int = this.iconPx,
  ): InkStroke = InkStroke(hairlinePx, rulePx, tabPx, iconPx)

  override fun equals(other: Any?): Boolean =
    other is InkStroke &&
      hairlinePx == other.hairlinePx &&
      rulePx == other.rulePx &&
      tabPx == other.tabPx &&
      iconPx == other.iconPx

  override fun hashCode(): Int = ((hairlinePx * 31 + rulePx) * 31 + tabPx) * 31 + iconPx

  override fun toString(): String =
    "InkStroke(hairlinePx=$hairlinePx, rulePx=$rulePx, tabPx=$tabPx, iconPx=$iconPx)"

  public companion object {
    /**
     * Paper's strokes for a screen of [density]: with `k = max(1, round(density))` device pixels
     * per glyph grid unit, a hairline of `k / 2` px (at least 1), a rule of `k` px, a tab underline
     * of `3k` px and an icon stroke of `1.5k` px. On a 300 ppi BOOX Palma (density 1.875, `k = 2`)
     * that is 1, 2, 6 and 3 px.
     */
    public fun forDensity(density: Density): InkStroke {
      val k = gridUnitPx(density)
      return InkStroke(
        hairlinePx = maxOf(1, k / 2),
        rulePx = k,
        tabPx = 3 * k,
        iconPx = iconStrokePx(k),
      )
    }
  }
}

/**
 * The stroke, in device pixels, of the outline glyphs drawn at bar size, from [InkStroke.iconPx]:
 * 1.5 grid units, 3 px on a BOOX Palma. Icon sets read it to draw strokes that land on whole
 * pixels; [InkTheme] provides it.
 */
public val LocalIconStroke: ProvidableCompositionLocal<Int> = staticCompositionLocalOf { 3 }

/**
 * Device pixels per unit of the 24-unit glyph grid: `max(1, round(density))`. Glyphs, strokes and
 * the sizes derived from them are whole multiples of it, so they land on whole pixels.
 */
internal fun gridUnitPx(density: Density): Int = iconUnitPx(density.density)
