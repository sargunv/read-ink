package dev.sargunv.ink

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight

/**
 * The typefaces bundled with ink, all under the SIL Open Font License 1.1 (shipped in the app's
 * assets under `ink/licenses/`). Pass them to [InkType] to choose an app's reading and interface
 * faces.
 *
 * Every family is a set of static instances rather than a variable font, so text renders the same
 * on every Android version, and a `WebView` can load the same files ([InkWebFonts]). A weight or
 * style that a family does not include is matched to the nearest one it does (Compose's font
 * matching), never synthesized.
 *
 * Glyphs a family lacks (scripts other than Latin, Greek and Cyrillic) fall back to the system's
 * default font.
 */
public object InkFonts {
  /**
   * Literata at its text optical size (12 pt): Regular, Italic, Medium and SemiBold. Designed for
   * long reading on screens; the default reading face, for body text, headlines and names.
   */
  public val Literata: FontFamily =
    FontFamily(
      Font(R.font.ink_literata_text_regular, FontWeight.Normal),
      Font(R.font.ink_literata_text_italic, FontWeight.Normal, FontStyle.Italic),
      Font(R.font.ink_literata_text_medium, FontWeight.Medium),
      Font(R.font.ink_literata_text_semibold, FontWeight.SemiBold),
    )

  /**
   * Literata at its display optical size (24 pt), with tighter spacing and finer detail for large
   * sizes: Regular, Medium and SemiBold. For page titles, section heads and article titles.
   */
  public val LiterataDisplay: FontFamily =
    FontFamily(
      Font(R.font.ink_literata_display_regular, FontWeight.Normal),
      Font(R.font.ink_literata_display_medium, FontWeight.Medium),
      Font(R.font.ink_literata_display_semibold, FontWeight.SemiBold),
    )

  /**
   * Source Sans 3: Regular, Italic, SemiBold and Bold. A sturdy humanist sans with tabular figures;
   * the default interface face. Bold is for a reader's "bolder text" setting.
   */
  public val SourceSans3: FontFamily =
    FontFamily(
      Font(R.font.ink_source_sans_3_regular, FontWeight.Normal),
      Font(R.font.ink_source_sans_3_italic, FontWeight.Normal, FontStyle.Italic),
      Font(R.font.ink_source_sans_3_semibold, FontWeight.SemiBold),
      Font(R.font.ink_source_sans_3_bold, FontWeight.Bold),
    )

  /** Source Serif 4: Regular, Italic and Bold. An alternative reading face. */
  public val SourceSerif4: FontFamily =
    FontFamily(
      Font(R.font.ink_source_serif_4_regular, FontWeight.Normal),
      Font(R.font.ink_source_serif_4_italic, FontWeight.Normal, FontStyle.Italic),
      Font(R.font.ink_source_serif_4_bold, FontWeight.Bold),
    )

  /**
   * Atkinson Hyperlegible Next: Regular, Italic and Bold. An alternative reading face whose letters
   * are drawn to be told apart easily by readers with low vision.
   */
  public val AtkinsonHyperlegibleNext: FontFamily =
    FontFamily(
      Font(R.font.ink_atkinson_hyperlegible_next_regular, FontWeight.Normal),
      Font(R.font.ink_atkinson_hyperlegible_next_italic, FontWeight.Normal, FontStyle.Italic),
      Font(R.font.ink_atkinson_hyperlegible_next_bold, FontWeight.Bold),
    )

  /** Source Code Pro Regular, for code in articles. */
  public val SourceCodePro: FontFamily =
    FontFamily(Font(R.font.ink_source_code_pro_regular, FontWeight.Normal))
}
