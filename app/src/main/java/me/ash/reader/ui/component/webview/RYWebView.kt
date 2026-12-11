package me.ash.reader.ui.component.webview

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.runtime.snapshotFlow
import dev.sargunv.ink.PagedState
import dev.sargunv.ink.pageLines
import kotlinx.coroutines.flow.drop
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import dev.sargunv.ink.ErrorState
import dev.sargunv.ink.InkTheme
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalOpenLink
import me.ash.reader.infrastructure.preference.LocalOpenLinkSpecificBrowser
import me.ash.reader.infrastructure.preference.LocalReadingBoldCharacters
import me.ash.reader.infrastructure.preference.LocalReadingFonts
import me.ash.reader.infrastructure.preference.LocalReadingHyphenation
import me.ash.reader.infrastructure.preference.LocalReadingImageHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextBold
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.infrastructure.preference.ReadingFontsPreference
import me.ash.reader.infrastructure.preference.ReadingTextAlignPreference
import me.ash.reader.ui.component.reader.BodyLineHeightRatio
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.ext.openURL

/**
 * The WebView renderer of an article. Read Ink: it sets the article as Paper's native reader does,
 * with the same tokens injected as CSS custom properties ([WebViewStyle.Tokens]) and ink's bundled
 * fonts. The page loads once per [content]; a theme or reading settings change restyles it in place,
 * so it keeps its place and the panel redraws it once.
 *
 * @param baseUrl the article's address, against which its relative links and images resolve.
 * @param onPageTap called with where a tap landed, as a fraction of the page's width, when it did
 *   not land on a link, an image or a video.
 * @param pageEnd asks the page where its lines end, so the reader can end its page on a whole line.
 * @param pageHeight the height of a page while the reader turns pages (Paper 4.18), or null while
 *   it scrolls. Turning pages, an image taller than a page is scaled to fit one, and the article's
 *   lines are rows of the paged column around the WebView ([pageLines]), so pages end on whole
 *   lines.
 * @param pagedState the paged column the page is in, whose turns clear a text selection.
 * @param onPageDrawn called once each loaded page has drawn.
 */
@Suppress("DEPRECATION")
@Composable
fun RYWebView(
    modifier: Modifier = Modifier,
    content: String,
    refererDomain: String? = null,
    baseUrl: String? = null,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
    onPageTap: ((xFraction: Float) -> Unit)? = null,
    pageEnd: WebViewPageEnd? = null,
    pageHeight: Dp? = null,
    pagedState: PagedState? = null,
    onPageDrawn: () -> Unit = {},
) {
    val context = LocalContext.current
    val openLink = LocalOpenLink.current
    val openLinkSpecificBrowser = LocalOpenLinkSpecificBrowser.current
    val boldCharacters = LocalReadingBoldCharacters.current
    val locale = LocalConfiguration.current.locales[0]
    val pageHeightCss = pageHeight?.value?.toInt()
    val tokens = rememberWebViewTokens().let {
        if (it.pageHeight == pageHeightCss) it else it.copy(pageHeight = pageHeightCss)
    }
    // Pages drawn so far, to measure the lines of each once it has drawn.
    var drawnPages by remember { mutableIntStateOf(0) }

    val currentOnOpenLink by rememberUpdatedState { url: String ->
        context.openURL(url, openLink, openLinkSpecificBrowser)
    }
    val currentOnImageClick by rememberUpdatedState(onImageClick)
    val currentOnPageTap by rememberUpdatedState(onPageTap)
    val currentOnPageDrawn by rememberUpdatedState(onPageDrawn)

    // Read Ink: a device without a WebView provider throws here; say so rather than crash.
    val webView =
        remember(refererDomain) {
            runCatching {
                WebViewLayout.get(
                    context = context,
                    webViewClient =
                        WebViewClient(
                            context = context,
                            refererDomain = refererDomain,
                            onOpenLink = { url -> currentOnOpenLink(url) },
                            onPageVisible = {
                                drawnPages++
                                currentOnPageDrawn()
                            },
                        ),
                    onImageClick = { url, alt -> currentOnImageClick?.invoke(url, alt) },
                    onPageTap = { x -> currentOnPageTap?.invoke(x) },
                )
            }
                .onFailure { Log.e("RLog", "RYWebView: no WebView", it) }
                .getOrNull()
        }
    if (webView == null) {
        // The error has drawn once a frame has passed, which counts as the page drawing.
        LaunchedEffect(content, baseUrl) {
            withFrameNanos {}
            currentOnPageDrawn()
        }
        ErrorState(
            summary = stringResource(R.string.read_ink_reader_no_webview),
            explanation = stringResource(R.string.read_ink_reader_no_webview_desc),
            actionLabel = stringResource(R.string.open_in_browser),
            onAction = { baseUrl?.let { currentOnOpenLink(it) } },
        )
        return
    }
    val loaded = remember(webView) { LoadedPage() }
    if (pageEnd != null) {
        DisposableEffect(webView, pageEnd) {
            pageEnd.webView = webView
            onDispose { if (pageEnd.webView === webView) pageEnd.webView = null }
        }
    }

    // Read Ink: turning pages, the article's lines, measured again whenever the page draws, restyles
    // or changes size (an image without a size loads).
    var size by remember(webView) { mutableStateOf(IntSize.Zero) }
    var lines by remember(webView) { mutableStateOf<List<IntRange>?>(null) }
    val pagedLines = pageHeight != null
    LaunchedEffect(webView, pagedLines, drawnPages, size, tokens) {
        if (!pagedLines || drawnPages == 0) return@LaunchedEffect
        // After the frame that applies a restyle in the view's update.
        withFrameNanos {}
        webView.pageLines()?.let { lines = it }
    }

    // Read Ink: a page turn takes a text selection away with the page it was on, so the next tap
    // on the new page is a tap, not one that only clears a selection no longer shown.
    if (pagedState != null) {
        LaunchedEffect(webView, pagedState) {
            snapshotFlow { pagedState.turnCount }.drop(1).collect {
                webView.evaluateJavascript("window.getSelection().removeAllRanges();", null)
            }
        }
    }

    AndroidView(
        modifier = modifier
            .onSizeChanged { size = it }
            .pageLines(if (pagedLines) lines else null),
        factory = { webView },
        update = {
            val page = PageKey(content, baseUrl, boldCharacters.value)
            if (loaded.page != page) {
                loaded.page = page
                loaded.tokens = tokens
                it.loadDataWithBaseURL(
                    null,
                    WebViewHtml.HTML.format(
                        locale.toLanguageTag(),
                        WebViewStyle.get(tokens),
                        baseUrl.orEmpty(),
                        WebViewHtml.prepare(content, baseUrl),
                        WebViewScript.get(boldCharacters.value),
                    ),
                    "text/HTML",
                    "UTF-8",
                    null,
                )
            } else if (loaded.tokens != tokens) {
                loaded.tokens = tokens
                it.evaluateJavascript(WebViewStyle.applyScript(tokens), null)
            }
        },
    )
}

/** What the WebView last loaded, and the tokens its page has now. */
private class LoadedPage {
    var page: PageKey? = null
    var tokens: WebViewStyle.Tokens? = null
}

private data class PageKey(val content: String, val baseUrl: String?, val boldCharacters: Boolean)

/** Paper's article tokens for the current theme and reading settings. */
@Composable
private fun rememberWebViewTokens(): WebViewStyle.Tokens {
    val colors = InkTheme.colors
    val density = LocalDensity.current.density
    val fonts = LocalReadingFonts.current
    val bolder = LocalReadingTextBold.current.value
    val size = LocalReadingTextFontSize.current
    val lineHeight = LocalReadingTextLineHeight.current
    val measure = LocalTextContentWidth.current.value.toInt()
    val margin = LocalReadingTextHorizontalPadding.current
    val imageMargin = LocalReadingImageHorizontalPadding.current
    val justify = LocalReadingTextAlign.current == ReadingTextAlignPreference.Justify
    val hyphenate = LocalReadingHyphenation.current.value
    return remember(
        colors,
        density,
        fonts,
        bolder,
        size,
        lineHeight,
        measure,
        margin,
        imageMargin,
        justify,
        hyphenate,
    ) {
        WebViewStyle.Tokens(
            ink = colors.ink.toArgb(),
            ink2 = colors.ink2.toArgb(),
            line = colors.line.toArgb(),
            paper = colors.paper.toArgb(),
            wash = colors.wash.toArgb(),
            face = fonts.cssFamily(),
            size = size,
            lineHeight = BodyLineHeightRatio * lineHeight,
            measure = measure,
            margin = margin,
            imageMargin = imageMargin,
            justify = justify,
            hyphenate = hyphenate,
            weightShift = if (bolder) fonts.bolderWeightShift() else 0,
            devicePixelRatio = density,
            imageBrightness = if (colors.isLight) 1f else 0.82f,
        )
    }
}

/**
 * The reading face as a CSS font-family list: ink's bundled family, then the system's Noto face of
 * the same kind for scripts it does not cover.
 */
private fun ReadingFontsPreference.cssFamily(): String =
    when (this) {
        ReadingFontsPreference.SourceSerif -> "'Source Serif 4', 'Noto Serif', serif"
        ReadingFontsPreference.AtkinsonHyperlegible ->
            "'Atkinson Hyperlegible Next', 'Noto Sans', sans-serif"
        else -> "'Literata', 'Noto Serif', serif"
    }

/**
 * How much heavier "Bolder text" draws the body, as a CSS weight difference that lands on a weight
 * the face bundles: Literata has Medium (500); the others go to Bold (700).
 */
private fun ReadingFontsPreference.bolderWeightShift(): Int =
    when (this) {
        ReadingFontsPreference.SourceSerif,
        ReadingFontsPreference.AtkinsonHyperlegible -> 300
        else -> 100
    }
