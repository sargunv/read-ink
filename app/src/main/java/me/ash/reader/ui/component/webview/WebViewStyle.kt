package me.ash.reader.ui.component.webview

import dev.sargunv.ink.InkWebFonts
import java.util.Locale

/**
 * Read Ink: the WebView renderer's style sheet, which sets an article as Paper's native reader does
 * (4.13): the same faces (served from ink's bundled files, see [FONT_URL_PREFIX]), sizes, colors,
 * hyphenation and spacing, with the publisher's colors, backgrounds, shadows and radii stripped and
 * nothing animated.
 *
 * The values that settings change are CSS custom properties on the root element ([Tokens]), set
 * when the page loads and, on every later change, by [applyScript], so a settings change restyles
 * the page in place instead of reloading it.
 */
object WebViewStyle {

    /** Where the WebView asks for ink's bundled fonts; [WebViewClient] answers from ink's files. */
    const val FONT_URL_PREFIX = "https://appassets.androidplatform.net/ink/fonts/"

    /**
     * The values Paper's article style takes from the theme and the reading settings.
     *
     * @param ink text and glyphs.
     * @param ink2 captions and other secondary text.
     * @param line hairlines.
     * @param paper the page.
     * @param wash an empty media slot.
     * @param face the reading face, as a CSS font-family list with its fallbacks.
     * @param size the body's size in CSS px (dp).
     * @param lineHeight the body's line height as a multiple of [size].
     * @param measure the widest the text column gets, in CSS px.
     * @param margin the text's margin at the sides, in CSS px.
     * @param imageMargin images' margin at the sides, in CSS px.
     * @param justify whether paragraphs are justified rather than ragged.
     * @param hyphenate whether words are hyphenated.
     * @param weightShift how much heavier than 400 the body is drawn ("Bolder text"), as a CSS
     *   weight difference that lands on a weight the face bundles.
     * @param devicePixelRatio device pixels per CSS px, so strokes land on whole device pixels.
     * @param imageBrightness the brightness images are drawn at (dimmed on a dark page).
     * @param pageHeight the height of a page in CSS px while the reader turns pages, which an image
     *   is scaled to fit; null while it scrolls.
     */
    data class Tokens(
        val ink: Int,
        val ink2: Int,
        val line: Int,
        val paper: Int,
        val wash: Int,
        val face: String,
        val size: Int,
        val lineHeight: Float,
        val measure: Int,
        val margin: Int,
        val imageMargin: Int,
        val justify: Boolean,
        val hyphenate: Boolean,
        val weightShift: Int,
        val devicePixelRatio: Float,
        val imageBrightness: Float,
        val pageHeight: Int? = null,
    )

    private fun color(argb: Int): String = String.format(Locale.ROOT, "#%06X", 0xFFFFFF and argb)

    private fun number(value: Float): String = String.format(Locale.ROOT, "%.4f", value)

    private fun Tokens.variables(): List<Pair<String, String>> =
        listOf(
            "--ink" to color(ink),
            "--ink2" to color(ink2),
            "--line" to color(line),
            "--paper" to color(paper),
            "--wash" to color(wash),
            "--face" to face,
            "--size" to "${size}px",
            "--lh" to number(lineHeight),
            "--measure" to "${measure}px",
            "--margin" to "${margin}px",
            "--img-margin" to "${imageMargin}px",
            "--justify" to if (justify) "justify" else "start",
            "--hyphens" to if (hyphenate) "auto" else "manual",
            "--weight-shift" to "$weightShift",
            "--px" to "${number(1f / devicePixelRatio)}px",
            "--img-brightness" to number(imageBrightness),
        ) + listOfNotNull(pageHeight?.let { "--ink-page-h" to "${it}px" })

    /** The root's custom properties, for the style sheet. */
    private fun Tokens.rootRule(): String =
        variables().joinToString(prefix = ":root {\n", separator = "\n", postfix = "\n}") {
            (name, value) ->
            "    $name: $value;"
        }

    /** A script that sets every custom property of [tokens] on the loaded page. */
    fun applyScript(tokens: Tokens): String =
        tokens.variables().joinToString(
            prefix = "(function(){var s=document.documentElement.style;" +
                if (tokens.pageHeight == null) "s.removeProperty('--ink-page-h');" else "",
            separator = "",
            postfix = "})();",
        ) { (name, value) ->
            "s.setProperty('$name', '${value.replace("\\", "\\\\").replace("'", "\\'")}');"
        }

    /** The whole style sheet: ink's fonts, the root's custom properties and Paper's rules. */
    fun get(tokens: Tokens): String =
        InkWebFonts.fontFaceCss(FONT_URL_PREFIX) + "\n" + tokens.rootRule() + "\n" + RULES

    private const val RULES =
        """
/* Nothing moves on e-ink. */
*, *::before, *::after {
    animation: none !important;
    transition: none !important;
    scroll-behavior: auto !important;
}

html {
    -webkit-text-size-adjust: 100%;
    font-synthesis: none;
}

body {
    margin: 0;
    padding: 0;
    background: transparent;
    color: var(--ink);
}

article {
    max-width: var(--measure);
    margin: 0 auto;
    padding: 0 var(--margin);
    box-sizing: border-box;
    font-family: var(--face) !important;
    font-size: var(--size) !important;
    line-height: var(--lh) !important;
    font-weight: calc(400 + var(--weight-shift)) !important;
    color: var(--ink) !important;
    text-align: var(--justify);
    hyphens: var(--hyphens);
    -webkit-hyphens: var(--hyphens);
    overflow-wrap: break-word;
}

/* The publisher's colors, backgrounds, shadows, radii and faces go: the page is ink on paper. */
article * {
    color: inherit !important;
    background-color: transparent !important;
    background-image: none !important;
    border-color: var(--line) !important;
    border-radius: 0 !important;
    box-shadow: none !important;
    text-shadow: none !important;
    font-family: inherit !important;
    line-height: inherit;
    letter-spacing: normal !important;
    max-width: 100%;
}

::selection {
    background-color: var(--ink) !important;
    color: var(--paper) !important;
}

/* Paragraphs: 14 px between them, no indents. */
p {
    margin: 0 0 14px !important;
    text-indent: 0 !important;
    text-align: var(--justify) !important;
}

strong, b {
    font-weight: calc(600 + var(--weight-shift)) !important;
}

/* Links keep the text's color, underlined 2 device px thick, 3 px under the baseline. */
a {
    -webkit-tap-highlight-color: transparent;
    text-decoration: underline !important;
    text-decoration-thickness: calc(2 * var(--px)) !important;
    text-underline-offset: 3px !important;
    font-weight: inherit !important;
}
a:active {
    background-color: var(--ink) !important;
    color: var(--paper) !important;
}

/* Subheads: 21/28, 600, never hyphenated or uppercase. */
h1, h2, h3 {
    font-size: 21px !important;
    line-height: 28px !important;
}
h4, h5, h6 {
    font-size: var(--size) !important;
    line-height: var(--lh) !important;
}
h1, h2, h3, h4, h5, h6 {
    font-weight: calc(600 + var(--weight-shift)) !important;
    text-transform: none !important;
    text-align: start !important;
    hyphens: manual !important;
    -webkit-hyphens: manual !important;
    margin: 28px 0 14px !important;
}

/* Quotations: italic with a 4 device px start bar; pull quotes at 21/28. */
blockquote {
    margin: 0 0 14px !important;
    padding: 0 0 0 16px !important;
    border: 0 !important;
    border-inline-start: calc(4 * var(--px)) solid var(--ink) !important;
    font-style: italic !important;
}
blockquote p:last-child {
    margin-bottom: 0 !important;
}
blockquote[class*="pull"], aside[class*="pull"], .pullquote {
    font-size: 21px !important;
    line-height: 28px !important;
    font-style: italic !important;
    hyphens: manual !important;
    -webkit-hyphens: manual !important;
}

/* Images: grayscale, contrast raised by 6%, dimmed on a dark page, never wider than the page. */
img, picture, svg, canvas {
    max-width: 100% !important;
    height: auto !important;
}
img {
    display: block;
    margin: 6px 0 18px !important;
    filter: grayscale(1) contrast(1.06) brightness(var(--img-brightness)) !important;
}
p > img {
    margin: 6px 0 !important;
}
/*
 * Turning pages, an image taller than a page is scaled down to fit one with its caption, unless it
 * is a tall infographic (WebViewScript's inkFitImage). --ink-page-h is unset while scrolling, which
 * leaves max-height at none.
 */
img {
    max-height: calc(var(--ink-page-h) - ${WebViewScript.IMAGE_CAPTION_ROOM_PX}px) !important;
    object-fit: contain;
}
img.ink-tall {
    max-height: none !important;
}
figure {
    margin: 6px 0 18px !important;
    padding: 0 !important;
}
figure img {
    margin: 0 !important;
}

/* Captions: Sans italic 14/19 in ink2, 8 px under the image. */
figcaption, caption, img + small {
    display: block;
    margin: 8px 0 0 !important;
    font-family: 'Source Sans 3', 'Noto Sans', sans-serif !important;
    font-size: 14px !important;
    line-height: 19px !important;
    font-style: italic !important;
    font-weight: 400 !important;
    color: var(--ink2) !important;
    text-align: start !important;
}

/* A video: a 16:9 slot in wash with the play glyph, which opens it. */
.ink-video {
    display: flex !important;
    align-items: center;
    justify-content: center;
    width: 100%;
    aspect-ratio: 16 / 9;
    margin: 6px 0 18px !important;
    background-color: var(--wash) !important;
    text-decoration: none !important;
    color: var(--ink) !important;
}
.ink-video svg {
    width: 48px;
    height: 48px;
}

/* Lists. */
ul, ol {
    margin: 0 0 14px !important;
    padding-inline-start: 1.5em !important;
}
li {
    margin: 0 0 6px !important;
}

/* Code: Source Code Pro 15, unboxed; blocks scroll sideways. */
pre, code, kbd, samp, tt {
    font-family: 'Source Code Pro', 'Noto Sans Mono', monospace !important;
    font-size: 15px !important;
    border: 0 !important;
    padding: 0 !important;
    hyphens: manual !important;
    -webkit-hyphens: manual !important;
}
code {
    font-size: 0.85em !important;
}
pre {
    margin: 0 0 14px !important;
    line-height: 22px !important;
    overflow-x: auto !important;
    white-space: pre !important;
    text-align: start !important;
}
pre code {
    font-size: 15px !important;
}

/* Tables: hairlines between rows, nothing else. */
table {
    display: block;
    overflow-x: auto;
    border-collapse: collapse !important;
    margin: 0 0 14px !important;
    font-size: 15px !important;
    line-height: 20px !important;
}
th, td {
    border: 0 !important;
    border-bottom: var(--px) solid var(--line) !important;
    padding: 6px 12px 6px 0 !important;
    text-align: start !important;
    vertical-align: top;
}

hr {
    border: 0 !important;
    height: var(--px) !important;
    background-color: var(--line) !important;
    margin: 18px 0 !important;
}

/* Bionic reading ("bold characters"). */
[br-mode=on] br-bold [fixation-strength] {
    display: inline;
    font-weight: calc(600 + var(--weight-shift));
}
"""
}
