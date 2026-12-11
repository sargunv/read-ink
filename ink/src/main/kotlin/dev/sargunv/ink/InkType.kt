package dev.sargunv.ink

import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontListFontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontSynthesis
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

/**
 * The type roles of a Paper theme. Read them with [InkTheme.type].
 *
 * Two families split the work: a reading face for what people read (titles, headlines, names,
 * article text) and an interface face for what they operate (rows, menus, buttons, meta). Weight
 * carries one thing at a time: reading roles are regular except unread headlines ([head]), group
 * names ([group]) and the article title ([display]). Nothing is lighter than 400, and interface
 * text has no letter-spacing and no capitals.
 *
 * Roles carry no color. Draw [meta], [source] and [caption] in [InkColors.ink2]; everything else in
 * [InkColors.ink]. Counts and times use tabular lining figures, so they line up: [label], [meta],
 * [source] and [tool], the roles that carry them, have [TabularFigures] built in; add it to another
 * role's `fontFeatureSettings` where needed.
 *
 * Line heights are distributed evenly above and below the text, with no font padding, as in CSS, so
 * a row's height is exactly its text's line heights plus its padding. No role ever synthesizes a
 * weight or an italic the family lacks.
 *
 * Light and dark themes use the same type: same weights, so text breaks into the same lines.
 *
 * @param reading the reading face at its text size: [head], [group], [entry], [body], [dek].
 * @param readingDisplay the reading face at display sizes: [title] and [display]. Pass the same
 *   family as [reading] for a face without optical sizes.
 * @param interfaceFace the interface face: [rowTitle], [item], [label], [action], [divider],
 *   [meta], [source], [tool], [caption] and [aa].
 * @param code the monospace face for [code].
 * @param boldShift how many weight steps heavier every role is drawn, for a reader's "bolder text"
 *   setting; 0 everywhere else. A step is the next heavier weight the role's family includes (with
 *   [InkFonts], regular Literata becomes Medium and regular Source Serif becomes Bold); a role
 *   already at its family's heaviest weight stays there. Weight changes reflow text, so apply it
 *   only to the content that asks for it, with a nested [InkTheme].
 */
@Immutable
public class InkType(
  public val reading: FontFamily = InkFonts.Literata,
  public val readingDisplay: FontFamily = InkFonts.LiterataDisplay,
  public val interfaceFace: FontFamily = InkFonts.SourceSans3,
  public val code: FontFamily = InkFonts.SourceCodePro,
  public val boldShift: Int = 0,
) {
  init {
    require(boldShift >= 0) { "boldShift must not be negative" }
  }

  // Reading roles.

  /**
   * 22/28, 400, display face. Page titles in the top bar and section headings on pages of controls.
   * Mastheads and dialog titles take weight 500 ([FontWeight.Medium]).
   */
  public val title: TextStyle = role(readingDisplay, 22, 28.0, FontWeight.Normal)

  /** 18/23.5, 600. An unread article headline in a list. Read headlines use [headRead]. */
  public val head: TextStyle = role(reading, 18, 23.5, FontWeight.SemiBold)

  /** 18/23.5, 400. A read article headline: the same as [head] but regular. */
  public val headRead: TextStyle = role(reading, 18, 23.5, FontWeight.Normal)

  /** 18/24, 500. Group names and summary rows such as "All unread". */
  public val group: TextStyle = role(reading, 18, 24.0, FontWeight.Medium)

  /** 17/22, 400. Item names in a list (feeds, typeface choices). */
  public val entry: TextStyle = role(reading, 17, 22.0, FontWeight.Normal)

  /**
   * 18/28, 400. Article text, hyphenated and set as paragraphs. A reader's text size setting
   * changes `fontSize` and `lineHeight` in proportion.
   */
  public val body: TextStyle =
    role(reading, 18, 28.0, FontWeight.Normal)
      .copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph)

  /** Italic 17/26, 400. An article's standfirst, one step under [body]. */
  public val dek: TextStyle =
    role(reading, 17, 26.0, FontWeight.Normal, FontStyle.Italic)
      .copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph)

  /** 30/36, 600, display face, slightly tightened. The article title in a reader, nothing else. */
  public val display: TextStyle =
    role(readingDisplay, 30, 36.0, FontWeight.SemiBold).copy(letterSpacing = (-0.006).em)

  // Interface roles.

  /** 17/22, 600. Settings row titles. */
  public val rowTitle: TextStyle = role(interfaceFace, 17, 22.0, FontWeight.SemiBold)

  /** 17/22, 400. Menu items, values in text fields, and the reader bar's back label. */
  public val item: TextStyle = role(interfaceFace, 17, 22.0, FontWeight.Normal)

  /** 16/20, 400. Tabs (the chosen tab takes 600) and values at a row's end. */
  public val label: TextStyle =
    role(interfaceFace, 16, 20.0, FontWeight.Normal).copy(fontFeatureSettings = TabularFigures)

  /** 16/20, 600. Button labels and text actions ("Cancel", "Undo"). */
  public val action: TextStyle = role(interfaceFace, 16, 20.0, FontWeight.SemiBold)

  /** 15/20, 600. Date dividers ("Today") in lists. */
  public val divider: TextStyle = role(interfaceFace, 15, 20.0, FontWeight.SemiBold)

  /**
   * 15/20, 400, drawn in [InkColors.ink2]. Descriptions, counts and help text. Two-line article
   * summaries use a 21 sp line height.
   */
  public val meta: TextStyle =
    role(interfaceFace, 15, 20.0, FontWeight.Normal).copy(fontFeatureSettings = TabularFigures)

  /**
   * 14/18, 400, drawn in [InkColors.ink2]. The source and age over a headline; bar status lines.
   */
  public val source: TextStyle =
    role(interfaceFace, 14, 18.0, FontWeight.Normal).copy(fontFeatureSettings = TabularFigures)

  /** 13/16, 400. Toolbar labels under a glyph, always regular; the smallest size Paper uses. */
  public val tool: TextStyle =
    role(interfaceFace, 13, 16.0, FontWeight.Normal).copy(fontFeatureSettings = TabularFigures)

  /** Italic 14/19, 400, drawn in [InkColors.ink2]. Image captions. */
  public val caption: TextStyle = role(interfaceFace, 14, 19.0, FontWeight.Normal, FontStyle.Italic)

  /** 22/22, 400. "Aa" in a reader's top bar, set as type at the height of the glyphs beside it. */
  public val aa: TextStyle = role(interfaceFace, 22, 22.0, FontWeight.Normal)

  /** 15/22, 400, monospace. Code in articles. */
  public val codeText: TextStyle = role(code, 15, 22.0, FontWeight.Normal)

  /** Returns a copy with the given families or [boldShift] replaced. */
  public fun copy(
    reading: FontFamily = this.reading,
    readingDisplay: FontFamily = this.readingDisplay,
    interfaceFace: FontFamily = this.interfaceFace,
    code: FontFamily = this.code,
    boldShift: Int = this.boldShift,
  ): InkType = InkType(reading, readingDisplay, interfaceFace, code, boldShift)

  private fun role(
    family: FontFamily,
    size: Int,
    lineHeight: Double,
    weight: FontWeight,
    style: FontStyle = FontStyle.Normal,
  ): TextStyle =
    TextStyle(
      fontFamily = family,
      fontSize = size.sp,
      lineHeight = lineHeight.sp,
      fontWeight = shifted(family, weight, style),
      fontStyle = style,
      fontSynthesis = FontSynthesis.None,
      letterSpacing = 0.sp,
      platformStyle = NoFontPadding,
      lineHeightStyle = EvenLeading,
    )

  private fun shifted(family: FontFamily, weight: FontWeight, style: FontStyle): FontWeight {
    if (boldShift == 0) return weight
    val fonts = (family as? FontListFontFamily)?.fonts ?: return weight
    val weights =
      (fonts.filter { it.style == style }.ifEmpty { fonts })
        .map { it.weight.weight }
        .filter { it > weight.weight }
        .distinct()
        .sorted()
    if (weights.isEmpty()) return weight
    return FontWeight(weights[minOf(boldShift, weights.size) - 1])
  }

  override fun equals(other: Any?): Boolean =
    other is InkType &&
      reading == other.reading &&
      readingDisplay == other.readingDisplay &&
      interfaceFace == other.interfaceFace &&
      code == other.code &&
      boldShift == other.boldShift

  override fun hashCode(): Int {
    var result = reading.hashCode()
    result = 31 * result + readingDisplay.hashCode()
    result = 31 * result + interfaceFace.hashCode()
    result = 31 * result + code.hashCode()
    result = 31 * result + boldShift
    return result
  }

  override fun toString(): String =
    "InkType(reading=$reading, readingDisplay=$readingDisplay, interfaceFace=$interfaceFace, " +
      "code=$code, boldShift=$boldShift)"

  public companion object {
    /** `fontFeatureSettings` for tabular lining figures, for counts and times that line up. */
    public const val TabularFigures: String = "tnum, lnum"
  }
}

private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)

private val EvenLeading =
  LineHeightStyle(alignment = LineHeightStyle.Alignment.Center, trim = LineHeightStyle.Trim.None)
