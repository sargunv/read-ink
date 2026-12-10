package me.ash.reader.ui.component.webview

import me.ash.reader.ui.component.reader.getVideo
import org.jsoup.Jsoup
import org.jsoup.nodes.Element

object WebViewHtml {

    /**
     * The page, formatted with, in order: the article's language (Read Ink: for hyphenation), the
     * style sheet, the article's address (for its relative links), the article, and the script.
     */
    const val HTML: String = """
<!DOCTYPE html>
<html dir="auto" lang="%s">
<head>
    <meta name="viewport" content="initial-scale=1, minimum-scale=1, maximum-scale=1, user-scalable=no, width=device-width, viewport-fit=cover" />
    <meta content="text/html; charset=utf-8" http-equiv="content-type"/>
    <style type="text/css">
        %s
    </style>
    <base href="%s" />
</head>
<body>
<main>
    <article>
        %s
    </article>
</main>
<script>
%s
</script>
</body>
</html>
"""

    /** Paper's `play` glyph, for a video's slot. */
    private const val PLAY_GLYPH =
        """<svg viewBox="0 0 24 24" aria-hidden="true"><path transform="translate(0.25 0.25)" d="M7 5 V19 L19 12 Z" fill="currentColor"/></svg>"""

    /**
     * Read Ink: [content] as the WebView renderer shows it: each video and embedded frame becomes
     * a link to it, which the style sheet draws as a 16:9 slot with the play glyph, so nothing
     * plays or loads inside the page.
     */
    fun prepare(content: String, baseUrl: String?): String =
        runCatching {
                val body = Jsoup.parseBodyFragment(content, baseUrl.orEmpty()).body()
                for (element in body.select("iframe, video, embed, object")) {
                    val src = element.mediaSource()
                    if (src.isNullOrBlank()) {
                        element.remove()
                        continue
                    }
                    val link = getVideo(src)?.link ?: src
                    element.replaceWith(
                        Element("a")
                            .addClass("ink-video")
                            .attr("href", link)
                            .attr("aria-label", "Video")
                            .append(PLAY_GLYPH)
                    )
                }
                body.html()
            }
            .getOrDefault(content)

    private fun Element.mediaSource(): String? =
        sequenceOf(
                absUrl("src"),
                absUrl("data"),
                selectFirst("source")?.absUrl("src"),
                attr("src"),
            )
            .firstOrNull { !it.isNullOrBlank() }
}
