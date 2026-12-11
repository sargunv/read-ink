package dev.sargunv.ink

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/**
 * The inks of a Paper theme: black, one gray for text, one gray for lines, the page, and a wash for
 * empty image slots. Read them with [InkTheme.colors].
 *
 * Every default value sits on one of an e-ink panel's 16 gray levels, so the panel's high-quality
 * (HD) mode draws them without dithering. In a 1-bit fast mode (Boox "Speed", the A2 waveform)
 * [ink2] thresholds to black and [line] to white, so hairlines drop out and whitespace alone
 * carries the structure; design screens so that no meaning depends on a hairline.
 *
 * Dark themes are a straight inversion with the same type weights, so text breaks into the same
 * lines in both (see [darkInk]).
 *
 * @property ink text, glyphs, fills, the chosen tab's underline, popup borders and button outlines.
 * @property ink2 secondary text: sources, timestamps, summaries, descriptions, counts, help text,
 *   captions and status lines; also disabled text and controls.
 * @property line hairlines between rows and groups, menu separators and the slider track.
 * @property rule the rule under a top bar and above a bottom toolbar.
 * @property paper the page, the inside of popups, and text knocked out of an ink fill.
 * @property wash an image slot before its image loads.
 */
@Immutable
public class InkColors(
  public val ink: Color,
  public val ink2: Color,
  public val line: Color,
  public val rule: Color,
  public val paper: Color,
  public val wash: Color,
) {
  /** Whether [paper] is light, so this is a light (black on white) theme. */
  public val isLight: Boolean
    get() = paper.luminance() > 0.5f

  /**
   * These colors as drawn inside an inverted element, such as a pressed row or button: [paper]
   * becomes [ink], and everything drawn on it ([ink], [ink2], [line] and [rule]) becomes [paper],
   * so gray text inside a pressed element reads as cleanly as black. [wash] is unchanged.
   *
   * See [InvertedScope].
   */
  public fun inverted(): InkColors =
    InkColors(ink = paper, ink2 = paper, line = paper, rule = paper, paper = ink, wash = wash)

  /** Returns a copy with the given inks replaced. */
  public fun copy(
    ink: Color = this.ink,
    ink2: Color = this.ink2,
    line: Color = this.line,
    rule: Color = this.rule,
    paper: Color = this.paper,
    wash: Color = this.wash,
  ): InkColors = InkColors(ink, ink2, line, rule, paper, wash)

  override fun equals(other: Any?): Boolean =
    other is InkColors &&
      ink == other.ink &&
      ink2 == other.ink2 &&
      line == other.line &&
      rule == other.rule &&
      paper == other.paper &&
      wash == other.wash

  override fun hashCode(): Int {
    var result = ink.hashCode()
    result = 31 * result + ink2.hashCode()
    result = 31 * result + line.hashCode()
    result = 31 * result + rule.hashCode()
    result = 31 * result + paper.hashCode()
    result = 31 * result + wash.hashCode()
    return result
  }

  override fun toString(): String =
    "InkColors(ink=$ink, ink2=$ink2, line=$line, rule=$rule, paper=$paper, wash=$wash)"
}

/**
 * Black on white: `ink` #000, `ink2` #666 (panel level 6), `line` #888 (level 8), a black `rule`,
 * `paper` #FFF and `wash` #EEE.
 */
public fun lightInk(
  ink: Color = Color(0xFF000000),
  ink2: Color = Color(0xFF666666),
  line: Color = Color(0xFF888888),
  rule: Color = Color(0xFF000000),
  paper: Color = Color(0xFFFFFFFF),
  wash: Color = Color(0xFFEEEEEE),
): InkColors = InkColors(ink, ink2, line, rule, paper, wash)

/**
 * White on black, a straight inversion of [lightInk]: `ink` #FFF, `ink2` #AAA, `paper` #000 and
 * `wash` #222. Row hairlines drop to a dim #555 so white lines do not ladder down the page, and the
 * bar rule dims to #BBB, still clearly brighter than the hairlines.
 *
 * Pick it from the system's `uiMode` or the user's choice; a Boox device has no dark mode of its
 * own that inverts the app. While it shows, [InkTheme] switches the panel to its night-mode
 * waveform.
 */
public fun darkInk(
  ink: Color = Color(0xFFFFFFFF),
  ink2: Color = Color(0xFFAAAAAA),
  line: Color = Color(0xFF555555),
  rule: Color = Color(0xFFBBBBBB),
  paper: Color = Color(0xFF000000),
  wash: Color = Color(0xFF222222),
): InkColors = InkColors(ink, ink2, line, rule, paper, wash)
