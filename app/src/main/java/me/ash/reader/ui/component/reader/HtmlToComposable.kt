/*
 * Feeder: Android RSS reader app
 * https://gitlab.com/spacecowboy/Feeder
 *
 * Copyright (C) 2022  Jonas Kalderstam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package me.ash.reader.ui.component.reader

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.BaselineShift
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Text
import dev.sargunv.ink.icons.InkIcons
import java.io.InputStream
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingImageMaximize
import me.ash.reader.ui.ext.requiresBidi
import me.ash.reader.ui.theme.applyTextDirection
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode

fun LazyListScope.htmlFormattedText(
    inputStream: InputStream,
    subheadUpperCase: Boolean = false,
    baseUrl: String,
    @DrawableRes imagePlaceholder: Int,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
    onLinkClick: (String) -> Unit,
) {
    Jsoup.parse(inputStream, null, baseUrl)?.body()?.let { body ->
        formatBody(
            element = body,
            subheadUpperCase = subheadUpperCase,
            imagePlaceholder = imagePlaceholder,
            onImageClick = onImageClick,
            onLinkClick = onLinkClick,
            baseUrl = baseUrl,
        )
    }
}

/** Read Ink: Paper's space between paragraphs. */
private val ParagraphSpacing = 14.dp

/** Read Ink: the extra space above a subhead. */
private val HeadingSpacing = 14.dp

/** Read Ink: the space above a figure (with the paragraph's own, 20 dp). */
private val FigureTopSpacing = 6.dp

/** Read Ink: the space below a figure. */
private val FigureBottomSpacing = 18.dp

/** Read Ink: the space between a figure's image and its caption. */
private val CaptionSpacing = 8.dp

/** Read Ink: the space between a quotation's start bar and its text. */
private val QuoteIndent = 16.dp

/** Read Ink: the width of a quotation's start bar, in device pixels. */
private const val QuoteBarPx = 4f

/**
 * Read Ink: [this] with each link calling [onLinkClick] and Paper's pressed style, and without the
 * whitespace a paragraph's markup leaves at its ends.
 */
@Suppress("UNCHECKED_CAST")
@Composable
private fun AnnotatedString.forReader(onLinkClick: (String) -> Unit): AnnotatedString {
    val textLinkStyles = textLinkStyles()
    val linked =
        mapAnnotations {
            when (it.item) {
                is LinkAnnotation.Url -> {
                    val link = (it.item as LinkAnnotation.Url)
                    val newLink =
                        link.copy(
                            styles = textLinkStyles,
                            linkInteractionListener = { onLinkClick(link.url) },
                        )
                    (it as AnnotatedString.Range<LinkAnnotation.Url>).copy(item = newLink)
                }

                else -> it
            }
        }
    val start = linked.text.indexOfFirst { !it.isWhitespace() && it.code != 160 }
    if (start < 0) return AnnotatedString("")
    val end = linked.text.indexOfLast { !it.isWhitespace() && it.code != 160 } + 1
    return if (start == 0 && end == linked.length) linked else linked.subSequence(start, end)
}

private fun LazyListScope.formatBody(
    element: Element,
    subheadUpperCase: Boolean = false,
    @DrawableRes imagePlaceholder: Int,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
    onLinkClick: (String) -> Unit,
    baseUrl: String,
) {
    val composer = TextComposer { paragraphBuilder ->
        if (!paragraphBuilder.hasContent) return@TextComposer
        val isHeading = paragraphBuilder.isHeading
        item {
            val paragraph = paragraphBuilder.toAnnotatedString().forReader(onLinkClick)
            val requiresBidi = paragraph.toString().requiresBidi()
            val textStyle = bodyStyle().applyTextDirection(requiresBidi = requiresBidi)
            val contentWidth = LocalTextContentWidth.current

            // Read Ink: links are underlined 2 px thick, 3 dp under the baseline, by InlineLink.
            InlineLink(
                text = paragraph,
                style = textStyle,
                modifier =
                    Modifier.width(contentWidth)
                        .padding(horizontal = textHorizontalPadding().dp)
                        .padding(
                            top = if (isHeading) HeadingSpacing else 0.dp,
                            bottom = ParagraphSpacing,
                        ),
            )
        }
    }

    composer.appendTextChildren(
        element.childNodes(),
        subheadUpperCase = subheadUpperCase,
        lazyListScope = this,
        imagePlaceholder = imagePlaceholder,
        onImageClick = onImageClick,
        onLinkClick = onLinkClick,
        baseUrl = baseUrl,
    )

    composer.terminateCurrentText()
}

private fun LazyListScope.formatCodeBlock(
    element: Element,
    @DrawableRes imagePlaceholder: Int,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)?,
    onLinkClick: (String) -> Unit,
    baseUrl: String,
) {
    // Read Ink: code is set in Source Code Pro 15, unboxed, and scrolls sideways.
    val composer = TextComposer(splitParagraphs = false) { paragraphBuilder ->
        item {
            val contentWidth = LocalTextContentWidth.current
            val scrollState = rememberScrollState()
            Box(
                modifier =
                    Modifier.width(contentWidth)
                        .padding(horizontal = textHorizontalPadding().dp)
                        .padding(bottom = ParagraphSpacing)
                        .horizontalScroll(state = scrollState)
            ) {
                Text(
                    text = paragraphBuilder.toAnnotatedString(),
                    style = codeBlockStyle(),
                    softWrap = false,
                )
            }
        }
    }

    composer.appendTextChildren(
        element.childNodes(),
        preFormatted = true,
        lazyListScope = this,
        imagePlaceholder = imagePlaceholder,
        onImageClick = onImageClick,
        onLinkClick = onLinkClick,
        baseUrl = baseUrl,
    )

    composer.terminateCurrentText()
}

/**
 * Read Ink: a quotation, set in italic with a 4 px start bar as Paper draws it. A pull quote
 * ([isPullQuote]) is set larger, at 21/28.
 */
private fun LazyListScope.formatBlockquote(
    element: Element,
    isPullQuote: Boolean,
    @DrawableRes imagePlaceholder: Int,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)?,
    onLinkClick: (String) -> Unit,
    baseUrl: String,
) {
    val composer = TextComposer(splitParagraphs = false) { paragraphBuilder ->
        if (!paragraphBuilder.hasContent) return@TextComposer
        item {
            val paragraph = paragraphBuilder.toAnnotatedString().forReader(onLinkClick)
            val requiresBidi = paragraph.toString().requiresBidi()
            val style =
                (if (isPullQuote) pullQuoteStyle() else quoteStyle())
                    .applyTextDirection(requiresBidi = requiresBidi)
            val contentWidth = LocalTextContentWidth.current
            val barColor = InkTheme.colors.ink
            val barWidth = with(LocalDensity.current) { QuoteBarPx.toDp() }
            InlineLink(
                text = paragraph,
                style = style,
                modifier =
                    Modifier.width(contentWidth)
                        .padding(horizontal = textHorizontalPadding().dp)
                        .padding(bottom = ParagraphSpacing)
                        .drawBehind {
                            val x = if (layoutDirection == LayoutDirection.Ltr) 0f
                                else size.width - QuoteBarPx
                            drawRect(
                                color = barColor,
                                topLeft = Offset(x, 0f),
                                size = Size(QuoteBarPx, size.height),
                            )
                        }
                        .padding(start = barWidth + QuoteIndent),
            )
        }
    }

    composer.appendTextChildren(
        element.childNodes(),
        lazyListScope = this,
        imagePlaceholder = imagePlaceholder,
        onImageClick = onImageClick,
        onLinkClick = onLinkClick,
        baseUrl = baseUrl,
    )

    composer.terminateCurrentText()
}

/** Read Ink: whether a quotation is marked as a pull quote by its class. */
private fun Element.isPullQuote(): Boolean =
    classNames().any { it.contains("pull", ignoreCase = true) }

/**
 * Read Ink: a video as Paper shows it: a 16:9 slot in `wash` with the play glyph, which opens the
 * video.
 */
@Composable
private fun VideoSlot(onClick: () -> Unit) {
    val description = stringResource(R.string.read_ink_reader_play_video)
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .padding(horizontal = imageHorizontalPadding().dp)
                .aspectRatio(16 / 9f)
                .background(InkTheme.colors.wash)
                .clickable(onClick = onClick, onClickLabel = description)
                .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(imageVector = InkIcons.Play, contentDescription = null)
    }
}

/** Read Ink: a figure's slot in the article: an image or a video, spaced as Paper sets figures. */
@Composable
private fun FigureItem(content: @Composable () -> Unit) {
    val contentWidth = LocalImageContentWidth.current
    Column(
        modifier =
            Modifier.width(contentWidth)
                .padding(top = FigureTopSpacing, bottom = FigureBottomSpacing)
    ) {
        DisableSelection { content() }
    }
}

private fun TextComposer.appendTextChildren(
    nodes: List<Node>,
    preFormatted: Boolean = false,
    subheadUpperCase: Boolean = false,
    lazyListScope: LazyListScope,
    @DrawableRes imagePlaceholder: Int,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)?,
    onLinkClick: (String) -> Unit,
    baseUrl: String,
) {
    var node = nodes.firstOrNull()
    while (node != null) {
        when (node) {
            is TextNode -> {
                if (preFormatted) {
                    append(node.wholeText)
                } else {
                    if (endsWithWhitespace) {
                        node.text().trimStart().let { trimmed ->
                            if (trimmed.isNotEmpty()) {
                                append(trimmed)
                            }
                        }
                    } else {
                        node.text().let { text ->
                            if (text.isNotEmpty()) {
                                append(text)
                            }
                        }
                    }
                }
            }

            is Element -> {
                val element = node
                when (element.tagName()) {
                    "p" -> {
                        // Readability4j inserts p-tags in divs for algorithmic purposes.
                        // They screw up formatting.
                        if (node.hasClass("readability-styled")) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        } else {
                            withParagraph {
                                appendTextChildren(
                                    element.childNodes(),
                                    lazyListScope = lazyListScope,
                                    imagePlaceholder = imagePlaceholder,
                                    onImageClick = onImageClick,
                                    onLinkClick = onLinkClick,
                                    baseUrl = baseUrl,
                                )
                            }
                        }
                    }

                    "br" -> append('\n')
                    "h1" -> {
                        withHeading {
                            withComposableStyle(style = { h1Style() }) {
                                append(
                                    "${
                                        if (subheadUpperCase) element.text()
                                            .uppercase() else element.text()
                                    }"
                                )
                            }
                        }
                    }

                    "h2" -> {
                        withHeading {
                            withComposableStyle(style = { h2Style() }) {
                                append(
                                    "${
                                        if (subheadUpperCase) element.text()
                                            .uppercase() else element.text()
                                    }"
                                )
                            }
                        }
                    }

                    "h3" -> {
                        withHeading {
                            withComposableStyle(style = { h3Style() }) {
                                append(
                                    "${
                                        if (subheadUpperCase) element.text()
                                            .uppercase() else element.text()
                                    }"
                                )
                            }
                        }
                    }

                    "h4" -> {
                        withHeading {
                            withComposableStyle(style = { h4Style() }) {
                                append(
                                    "${
                                        if (subheadUpperCase) element.text()
                                            .uppercase() else element.text()
                                    }"
                                )
                            }
                        }
                    }

                    "h5" -> {
                        withHeading {
                            withComposableStyle(style = { h5Style() }) {
                                append(
                                    "${
                                        if (subheadUpperCase) element.text()
                                            .uppercase() else element.text()
                                    }"
                                )
                            }
                        }
                    }

                    "h6" -> {
                        withHeading {
                            withComposableStyle(style = { h6Style() }) {
                                append(
                                    "${
                                        if (subheadUpperCase) element.text()
                                            .uppercase() else element.text()
                                    }"
                                )
                            }
                        }
                    }

                    "strong",
                    "b" -> {
                        withComposableStyle(style = { boldStyle() }) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "i",
                    "em",
                    "cite",
                    "dfn" -> {
                        withSpanStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "tt" -> {
                        withComposableStyle(style = { codeInlineStyle() }) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "u" -> {
                        withSpanStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "sup" -> {
                        withSpanStyle(SpanStyle(baselineShift = BaselineShift.Superscript)) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "sub" -> {
                        withSpanStyle(SpanStyle(baselineShift = BaselineShift.Subscript)) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "font" -> {
                        val fontFamily: FontFamily? = element.attr("face")?.asFontFamily()
                        withSpanStyle(SpanStyle(fontFamily = fontFamily)) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "pre" -> {
                        appendTextChildren(
                            element.childNodes(),
                            preFormatted = true,
                            lazyListScope = lazyListScope,
                            imagePlaceholder = imagePlaceholder,
                            onImageClick = onImageClick,
                            onLinkClick = onLinkClick,
                            baseUrl = baseUrl,
                        )
                    }

                    "code" -> {
                        if (element.parent()?.tagName() == "pre") {
                            terminateCurrentText()
                            lazyListScope.formatCodeBlock(
                                element = element,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        } else {
                            // inline code
                            withComposableStyle(style = { codeInlineStyle() }) {
                                appendTextChildren(
                                    element.childNodes(),
                                    preFormatted = preFormatted,
                                    lazyListScope = lazyListScope,
                                    imagePlaceholder = imagePlaceholder,
                                    onImageClick = onImageClick,
                                    onLinkClick = onLinkClick,
                                    baseUrl = baseUrl,
                                )
                            }
                        }
                    }

                    "blockquote" -> {
                        // Read Ink: a quotation is its own block, with Paper's start bar.
                        terminateCurrentText()
                        lazyListScope.formatBlockquote(
                            element = element,
                            isPullQuote = element.isPullQuote(),
                            imagePlaceholder = imagePlaceholder,
                            onImageClick = onImageClick,
                            onLinkClick = onLinkClick,
                            baseUrl = baseUrl,
                        )
                    }

                    "aside" -> {
                        if (element.isPullQuote()) {
                            terminateCurrentText()
                            lazyListScope.formatBlockquote(
                                element = element,
                                isPullQuote = true,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        } else {
                            appendTextChildren(
                                nodes = element.childNodes(),
                                preFormatted = preFormatted,
                                subheadUpperCase = subheadUpperCase,
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "a" -> {
                        val url = element.attr("abs:href") ?: ""
                        withLink(url = url) {
                            appendTextChildren(
                                element.childNodes(),
                                lazyListScope = lazyListScope,
                                imagePlaceholder = imagePlaceholder,
                                onImageClick = onImageClick,
                                onLinkClick = onLinkClick,
                                baseUrl = baseUrl,
                            )
                        }
                    }

                    "img" -> {
                        val imageCandidates = getImageSource(baseUrl, element)
                        if (imageCandidates.hasImage) {
                            val alt = element.attr("alt") ?: ""
                            appendImage(onLinkClick = onLinkClick) { onClick ->
                                lazyListScope.item {
                                    FigureItem {
                                        ArticleImage(
                                            imageCandidates = imageCandidates,
                                            shape = imageShape(),
                                            contentDescription = alt,
                                            fillMaxWidth = LocalReadingImageMaximize.current.value,
                                            contentPadding =
                                                PaddingValues(
                                                    horizontal = imageHorizontalPadding().dp
                                                ),
                                            onImageClick = onImageClick,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    "figcaption",
                    "caption" -> {
                        terminateCurrentText()
                        val caption = element.text()
                        if (caption.isNotBlank()) {
                            lazyListScope.item {
                                val contentWidth = LocalTextContentWidth.current
                                // Read Ink: the caption sits 8 dp under its image, which keeps
                                // a figure's 18 dp below it.
                                Text(
                                    modifier =
                                        Modifier.width(contentWidth)
                                            .pullUp(FigureBottomSpacing - CaptionSpacing)
                                            .padding(horizontal = textHorizontalPadding().dp)
                                            .padding(bottom = FigureBottomSpacing),
                                    text = caption,
                                    style = captionStyle(),
                                )
                            }
                        }
                    }

                    "ul" -> {
                        element
                            .children()
                            .filter { it.tagName() == "li" }
                            .forEach { listItem ->
                                withParagraph {
                                    // no break space
                                    append("  • ")
                                    appendTextChildren(
                                        listItem.childNodes(),
                                        lazyListScope = lazyListScope,
                                        imagePlaceholder = imagePlaceholder,
                                        onLinkClick = onLinkClick,
                                        onImageClick = onImageClick,
                                        baseUrl = baseUrl,
                                    )
                                }
                            }
                    }

                    "ol" -> {
                        element
                            .children()
                            .filter { it.tagName() == "li" }
                            .forEachIndexed { i, listItem ->
                                withParagraph {
                                    // no break space
                                    append("${i + 1}. ")
                                    appendTextChildren(
                                        listItem.childNodes(),
                                        lazyListScope = lazyListScope,
                                        imagePlaceholder = imagePlaceholder,
                                        onLinkClick = onLinkClick,
                                        onImageClick = onImageClick,
                                        baseUrl = baseUrl,
                                    )
                                }
                            }
                    }

                    "table" -> {
                        appendTable {
                            /*
                            In this order:
                            optionally a caption element (containing text children for instance),
                            followed by zero or more colgroup elements,
                            followed optionally by a thead element,
                            followed by either zero or more tbody elements
                            or one or more tr elements,
                            followed optionally by a tfoot element
                             */
                            element
                                .children()
                                .filter { it.tagName() == "caption" }
                                .forEach {
                                    appendTextChildren(
                                        it.childNodes(),
                                        lazyListScope = lazyListScope,
                                        imagePlaceholder = imagePlaceholder,
                                        onLinkClick = onLinkClick,
                                        onImageClick = onImageClick,
                                        baseUrl = baseUrl,
                                    )
                                    ensureDoubleNewline()
                                    terminateCurrentText()
                                }

                            element
                                .children()
                                .filter {
                                    it.tagName() == "thead" ||
                                        it.tagName() == "tbody" ||
                                        it.tagName() == "tfoot"
                                }
                                .flatMap { it.children().filter { it.tagName() == "tr" } }
                                .forEach { row ->
                                    appendTextChildren(
                                        row.childNodes(),
                                        lazyListScope = lazyListScope,
                                        imagePlaceholder = imagePlaceholder,
                                        onLinkClick = onLinkClick,
                                        onImageClick = onImageClick,
                                        baseUrl = baseUrl,
                                    )
                                    terminateCurrentText()
                                }

                            append("\n\n")
                        }
                    }

                    "iframe" -> {
                        val video: Video? = getVideo(element.attr("abs:src"))

                        if (video != null) {
                            // Read Ink: a video is a 16:9 slot with the play glyph.
                            appendImage(onLinkClick = onLinkClick) {
                                lazyListScope.item {
                                    FigureItem { VideoSlot(onClick = { onLinkClick(video.link) }) }
                                }
                            }
                        }
                    }

                    "video" -> {
                        // Read Ink: a video is a 16:9 slot with the play glyph, which opens it.
                        val src =
                            element.attr("abs:src").ifBlank {
                                element.selectFirst("source")?.attr("abs:src").orEmpty()
                            }
                        if (src.isNotBlank()) {
                            appendImage(onLinkClick = onLinkClick) {
                                lazyListScope.item {
                                    FigureItem { VideoSlot(onClick = { onLinkClick(src) }) }
                                }
                            }
                        }
                    }

                    else -> {
                        appendTextChildren(
                            nodes = element.childNodes(),
                            preFormatted = preFormatted,
                            subheadUpperCase = subheadUpperCase,
                            lazyListScope = lazyListScope,
                            imagePlaceholder = imagePlaceholder,
                            onImageClick = onImageClick,
                            onLinkClick = onLinkClick,
                            baseUrl = baseUrl,
                        )
                    }
                }
            }
        }

        node = node.nextSibling()
    }
}

/** Read Ink: draws this element [by] higher, taking that much less space above it. */
private fun Modifier.pullUp(by: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val shift = by.roundToPx().coerceAtMost(placeable.height)
    layout(placeable.width, placeable.height - shift) { placeable.place(0, -shift) }
}

private fun String.asFontFamily(): FontFamily? =
    when (this.lowercase()) {
        "monospace" -> FontFamily.Monospace
        "serif" -> FontFamily.Serif
        "sans-serif" -> FontFamily.SansSerif
        else -> null
    }

@Preview
@Composable
private fun testIt() {
    val html =
        """
        <p>In Gimp you go to <em>Image</em> in the top menu bar and select <em>Mode</em> followed by <em>Indexed</em>. Now you see a popup where you can select the number of colors for a generated optimum palette.</p> <p>You&rsquo;ll have to experiment a little because it will depend on your image.</p> <p>I used this approach to shrink the size of the cover image in <a href="https://cowboyprogrammer.org/2016/08/zopfli_all_the_things/">the_zopfli post</a> from a 37KB (JPG) to just 15KB (PNG, all PNG sizes listed include Zopfli compression btw).</p> <h2 id="straight-jpg-to-png-conversion-124kb">Straight JPG to PNG conversion: 124KB</h2> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things.png" alt="PNG version RGB colors" /></p> <p>First off, I exported the JPG file as a PNG file. This PNG file had a whopping 124KB! Clearly there was some bloat being stored.</p> <h2 id="256-colors-40kb">256 colors: 40KB</h2> <p>Reducing from RGB to only 256 colors has no visible effect to my eyes.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_256.png" alt="256 colors" /></p> <h2 id="128-colors-34kb">128 colors: 34KB</h2> <p>Still no difference.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_128.png" alt="128 colors" /></p> <h2 id="64-colors-25kb">64 colors: 25KB</h2> <p>You can start to see some artifacting in the shadow behind the text.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_64.png" alt="64 colors" /></p> <h2 id="32-colors-15kb">32 colors: 15KB</h2> <p>In my opinion this is the sweet spot. The shadow artifacting is barely noticable but the size is significantly reduced.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_32.png" alt="32 colors" /></p> <h2 id="16-colors-11kb">16 colors: 11KB</h2> <p>Clear artifacting in the text shadow and the yellow (fire?) in the background has developed an outline.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_16.png" alt="16 colors" /></p> <h2 id="8-colors-7-3kb">8 colors: 7.3KB</h2> <p>The broom has shifted in color from a clear brown to almost grey. Text shadow is just a grey blob at this point. Even clearer outline developed on the yellow background.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_8.png" alt="8 colors" /></p> <h2 id="4-colors-4-3kb">4 colors: 4.3KB</h2> <p>Interestingly enough, I think 4 colors looks better than 8 colors. The outline in the background has disappeared because there&rsquo;s not enough color spectrum to render it. The broom is now black and filled areas tend to get a white separator to the outlines.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_4.png" alt="4 colors" /></p> <h2 id="2-colors-2-4kb">2 colors: 2.4KB</h2> <p>Well, at least the silhouette is well defined at this point I guess.</p> <p><img src="https://cowboyprogrammer.org/images/2017/10/zopfli_all_the_things_2.png" alt="2 colors" /></p> <hr/> <p>Other posts in the <b>Migrating from Ghost to Hugo</b> series:</p> <ul class="series"> <li>2016-10-21 &mdash; Reduce the size of images even further by reducing number of colors with Gimp </li> <li>2016-08-26 &mdash; <a href="https://cowboyprogrammer.org/2016/08/zopfli_all_the_things/">Compress all the images!</a> </li> <li>2016-07-25 &mdash; <a href="https://cowboyprogrammer.org/2016/07/migrating_from_ghost_to_hugo/">Migrating from Ghost to Hugo</a> </li> </ul>
    """
            .trimIndent()

    html.byteInputStream().use { stream ->
        LazyColumn {
            htmlFormattedText(
                inputStream = stream,
                baseUrl = "https://cowboyprogrammer.org",
                imagePlaceholder = R.drawable.ic_telegram,
                onLinkClick = {},
            )
        }
    }
}
