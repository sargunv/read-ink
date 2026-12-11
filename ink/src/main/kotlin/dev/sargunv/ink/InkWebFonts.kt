package dev.sargunv.ink

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Resources
import androidx.annotation.FontRes
import java.io.InputStream

/**
 * The [InkFonts] files for a `WebView`, so HTML (an article in a reader) is set in exactly the
 * faces and weights the Compose UI uses.
 *
 * Serve the files from the app's own origin, for example with androidx.webkit's
 * `WebViewAssetLoader` and a path handler that answers with [open]:
 * ```
 * val loader = WebViewAssetLoader.Builder()
 *   .addPathHandler("/ink/fonts/") { path ->
 *     InkWebFonts.open(context, path)?.let { WebResourceResponse(InkWebFonts.MimeType, null, it) }
 *   }
 *   .build()
 * ```
 *
 * and put [fontFaceCss] with the same prefix (`"https://appassets.androidplatform.net/ink/fonts/"`)
 * in the page's style sheet. Then use the families by [Face.cssFamily], such as `font-family:
 * 'Literata'`.
 *
 * The files are read through their resource ids, so resource shrinking and obfuscation leave them
 * reachable. Their license, the SIL Open Font License 1.1, ships in the app's assets under
 * `ink/licenses/`.
 */
public object InkWebFonts {
  /** The MIME type to serve the files with. */
  public const val MimeType: String = "font/ttf"

  /** One bundled font file: its family's CSS name, weight, style and file name. */
  public class Face
  internal constructor(
    /** The family name to use in CSS, such as `Literata` or `Source Sans 3`. */
    public val cssFamily: String,
    /** The CSS weight, 400 to 700. */
    public val weight: Int,
    /** Whether the face is italic. */
    public val italic: Boolean,
    /** The file's name, such as `literata-text-regular.ttf`, the path [open] answers to. */
    public val fileName: String,
    @FontRes internal val resource: Int,
  )

  /** Every bundled font file. */
  public val faces: List<Face> =
    listOf(
      Face("Literata", 400, false, "literata-text-regular.ttf", R.font.ink_literata_text_regular),
      Face("Literata", 400, true, "literata-text-italic.ttf", R.font.ink_literata_text_italic),
      Face("Literata", 500, false, "literata-text-medium.ttf", R.font.ink_literata_text_medium),
      Face("Literata", 600, false, "literata-text-semibold.ttf", R.font.ink_literata_text_semibold),
      Face(
        "Literata Display",
        400,
        false,
        "literata-display-regular.ttf",
        R.font.ink_literata_display_regular,
      ),
      Face(
        "Literata Display",
        500,
        false,
        "literata-display-medium.ttf",
        R.font.ink_literata_display_medium,
      ),
      Face(
        "Literata Display",
        600,
        false,
        "literata-display-semibold.ttf",
        R.font.ink_literata_display_semibold,
      ),
      Face(
        "Source Sans 3",
        400,
        false,
        "source-sans-3-regular.ttf",
        R.font.ink_source_sans_3_regular,
      ),
      Face("Source Sans 3", 400, true, "source-sans-3-italic.ttf", R.font.ink_source_sans_3_italic),
      Face(
        "Source Sans 3",
        600,
        false,
        "source-sans-3-semibold.ttf",
        R.font.ink_source_sans_3_semibold,
      ),
      Face("Source Sans 3", 700, false, "source-sans-3-bold.ttf", R.font.ink_source_sans_3_bold),
      Face(
        "Source Serif 4",
        400,
        false,
        "source-serif-4-regular.ttf",
        R.font.ink_source_serif_4_regular,
      ),
      Face(
        "Source Serif 4",
        400,
        true,
        "source-serif-4-italic.ttf",
        R.font.ink_source_serif_4_italic,
      ),
      Face("Source Serif 4", 700, false, "source-serif-4-bold.ttf", R.font.ink_source_serif_4_bold),
      Face(
        "Atkinson Hyperlegible Next",
        400,
        false,
        "atkinson-hyperlegible-next-regular.ttf",
        R.font.ink_atkinson_hyperlegible_next_regular,
      ),
      Face(
        "Atkinson Hyperlegible Next",
        400,
        true,
        "atkinson-hyperlegible-next-italic.ttf",
        R.font.ink_atkinson_hyperlegible_next_italic,
      ),
      Face(
        "Atkinson Hyperlegible Next",
        700,
        false,
        "atkinson-hyperlegible-next-bold.ttf",
        R.font.ink_atkinson_hyperlegible_next_bold,
      ),
      Face(
        "Source Code Pro",
        400,
        false,
        "source-code-pro-regular.ttf",
        R.font.ink_source_code_pro_regular,
      ),
    )

  private val byFileName: Map<String, Face> by lazy { faces.associateBy { it.fileName } }

  /**
   * Opens the font file named by the last segment of [path] (a [Face.fileName]), or returns null
   * for any other name. The caller closes the stream (a `WebResourceResponse` does).
   */
  // A font resource is a file, which openRawResource opens as it opens a raw one; lint only knows
  // that it expects a raw id.
  @SuppressLint("ResourceType")
  public fun open(context: Context, path: String): InputStream? {
    val face = byFileName[path.substringAfterLast('/')] ?: return null
    return try {
      context.resources.openRawResource(face.resource)
    } catch (_: Resources.NotFoundException) {
      null
    }
  }

  /**
   * `@font-face` rules for every bundled file, each at [urlPrefix] plus its [Face.fileName]. The
   * rules declare every weight and style a family has, so CSS picks the same face Compose would,
   * and `font-synthesis: none` is left to the page.
   */
  public fun fontFaceCss(urlPrefix: String): String =
    faces.joinToString("\n") { face ->
      "@font-face { font-family: '${face.cssFamily}'; " +
        "src: url('$urlPrefix${face.fileName}') format('truetype'); " +
        "font-weight: ${face.weight}; font-style: ${if (face.italic) "italic" else "normal"}; " +
        "font-display: block; }"
    }
}
