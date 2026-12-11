package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toSize
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LazyListPagedState
import dev.sargunv.ink.ScrollPagedState
import dev.sargunv.ink.paged
import dev.sargunv.ink.pagedVerticalScroll
import kotlinx.coroutines.flow.collectLatest
import me.ash.reader.ui.component.webview.WebViewPageEnd
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.LoadingLine
import java.util.Date
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.component.reader.LocalImageMaxHeight
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.Reader
import me.ash.reader.ui.component.reader.textHorizontalPadding
import me.ash.reader.ui.component.webview.RYWebView
import me.ash.reader.ui.ext.extractDomain
import me.ash.reader.ui.theme.ReadingTheme

/** Paper: the space between the byline and the body. */
private val HeadSpacing = 24.dp

/**
 * How much of a page an image scaled to fit one leaves for its margins and a two-line caption.
 */
private val ImageCaptionRoom = 72.dp

/**
 * The article: its head ([Metadata]) and body, in the reading face ([ReadingTheme]), laid out on
 * the page that [modifier] places. Read Ink sets it as Paper's reader does: [contentPadding]'s top
 * brings the head down to the page's top margin (about 72 dp below the status bar, where the
 * summoned top bar lands), and its bottom keeps the last line clear of the toolbar.
 *
 * It turns pages (Paper 4.18) with [scrollPagedState] (the WebView renderer) or [listPagedState]
 * (the native renderer): each page is the height of the box [modifier] gives it and ends on a
 * whole line, and an image taller than a page is scaled to fit one. Its page keys and swipes are
 * the paged state's; the reader adds its tap zones. Scrolling instead (pages off), the WebView
 * renderer covers the line the page's bottom edge would cut with paper once a scroll settles, so
 * the page still ends on a whole line, in one update. The native renderer does not.
 *
 * There is no scroll bar, and no pull to switch articles: [endOfArticle] (the "Next in…" block)
 * follows the body instead. A tap on the head's source or byline line ([Metadata]) opens [link],
 * as a tap on upstream's head does; the headline is left to page taps, which show and hide the
 * toolbars.
 *
 * @param onPageTap called with where a tap on the WebView renderer's page landed, as a fraction of
 *   its width, when it did not land on a link or an image. Taps on the native renderer reach the
 *   page's own tap handler.
 * @param onBodyDrawn called once the body (or [bodyState]) has drawn: for the WebView renderer,
 *   once its page has loaded and drawn.
 * @param bodyState drawn in place of the body when it has nothing to show (full text that failed or
 *   held no text), or null to draw the body.
 */
@Composable
fun Content(
    modifier: Modifier = Modifier,
    content: String,
    feedName: String,
    title: String,
    author: String? = null,
    link: String? = null,
    publishedDate: Date,
    scrollState: ScrollState,
    listState: LazyListState,
    scrollPagedState: ScrollPagedState? = null,
    listPagedState: LazyListPagedState? = null,
    isLoading: Boolean,
    contentPadding: PaddingValues = PaddingValues(),
    readingMinutes: Int? = null,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
    onPageTap: ((xFraction: Float) -> Unit)? = null,
    bodyState: (@Composable () -> Unit)? = null,
    onBodyDrawn: () -> Unit = {},
    endOfArticle: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val currentOnBodyDrawn by rememberUpdatedState(onBodyDrawn)
    val renderer = LocalReadingRenderer.current
    val density = LocalDensity.current

    val textContentWidth = LocalTextContentWidth.current
    val maxWidthModifier = Modifier.widthIn(max = textContentWidth)
    val uriHandler = LocalUriHandler.current

    // The page's height, which a turn moves by and an image is scaled to fit.
    var viewportHeight by remember { mutableIntStateOf(0) }
    val isPaged = when (renderer) {
        ReadingRendererPreference.WebView -> scrollPagedState?.isPaged == true
        ReadingRendererPreference.NativeComponent -> listPagedState?.isPaged == true
    }
    val pageHeight = with(density) { viewportHeight.toDp() }.takeIf { isPaged && viewportHeight > 0 }

    val headline =
        @Composable {
            DisableSelection {
                Metadata(
                    feedName = feedName,
                    title = title,
                    author = author,
                    publishedDate = publishedDate,
                    readingMinutes = readingMinutes,
                    onLinkClick = link?.takeIf { it.isNotBlank() }?.let { { uriHandler.openUri(it) } },
                    modifier =
                        Modifier.then(maxWidthModifier)
                            .padding(bottom = HeadSpacing)
                            .padding(horizontal = textHorizontalPadding().dp),
                )
            }
        }

    // The WebView says when its page has drawn; anything else has drawn a frame after composing.
    val drawsWebView =
        renderer == ReadingRendererPreference.WebView && !isLoading && bodyState == null
    LaunchedEffect(content, isLoading, drawsWebView) {
        if (!isLoading && !drawsWebView) {
            withFrameNanos {}
            currentOnBodyDrawn()
        }
    }

    ReadingTheme {
        when (renderer) {
            ReadingRendererPreference.WebView -> {
                val pageEnd = remember { WebViewPageEnd() }
                var webViewBounds by remember { mutableStateOf(Rect.Zero) }
                // The page's and the WebView's places, to turn a tap's place across the WebView
                // (which is at most the text's width) into its place across the page, as the page's
                // own taps are measured.
                val places = remember { TapPlaces() }
                val paper = InkTheme.colors.paper
                // Scrolling: where the paper cover over the line the page's bottom edge would cut
                // starts, in the page's coordinates; null while scrolling or when no line is cut.
                // Turning pages, the paged column ends each page on a whole line itself.
                var coverTop by remember { mutableStateOf<Float?>(null) }
                LaunchedEffect(pageEnd, isPaged, isLoading) {
                    coverTop = null
                    if (isPaged || isLoading) return@LaunchedEffect
                    snapshotFlow {
                        if (scrollState.isScrollInProgress) null
                        else Triple(scrollState.value, webViewBounds, viewportHeight)
                    }.collectLatest { settled ->
                        if (settled == null) {
                            coverTop = null
                            return@collectLatest
                        }
                        val (scroll, bounds, height) = settled
                        val webViewTop = bounds.top - scroll
                        val limit = height - webViewTop
                        coverTop =
                            if (bounds.height <= 0f || limit <= 0f || limit >= bounds.height) {
                                null
                            } else {
                                pageEnd.pageEnd(limit, -webViewTop)
                                    ?.let { webViewTop + it }
                                    ?.takeIf { it in 0f..<height.toFloat() }
                            }
                    }
                }
                Column(
                    modifier =
                        modifier
                            .fillMaxSize()
                            .onSizeChanged { viewportHeight = it.height }
                            .onPlaced { places.page = it }
                            .drawWithContent {
                                drawContent()
                                val top = coverTop ?: return@drawWithContent
                                drawRect(
                                    color = paper,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, size.height - top),
                                )
                            }
                            .einkScrollCleanup(scrollState)
                            .then(
                                if (scrollPagedState != null) {
                                    Modifier.pagedVerticalScroll(scrollPagedState)
                                } else {
                                    Modifier.verticalScroll(scrollState)
                                }
                            ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(modifier = Modifier.then(maxWidthModifier)) {
                        Spacer(modifier = Modifier.height(contentPadding.calculateTopPadding()))
                        headline()
                        if (isLoading) {
                            Loading()
                        } else if (bodyState != null) {
                            bodyState()
                        } else {
                            RYWebView(
                                modifier = Modifier.fillMaxWidth().onPlaced {
                                    webViewBounds = Rect(it.positionInParent(), it.size.toSize())
                                    places.webView = it
                                },
                                pageEnd = pageEnd,
                                pageHeight = pageHeight,
                                pagedState = scrollPagedState,
                                onPageDrawn = { currentOnBodyDrawn() },
                                content = content,
                                refererDomain = link.extractDomain(),
                                baseUrl = link,
                                onImageClick = onImageClick,
                                onPageTap = onPageTap?.let { tap ->
                                    { x -> tap(places.acrossPage(x)) }
                                },
                            )
                            endOfArticle()
                        }
                        Spacer(
                            modifier = Modifier.height(contentPadding.calculateBottomPadding())
                        )
                    }
                }
            }

            ReadingRendererPreference.NativeComponent -> {
                CompositionLocalProvider(
                    LocalImageMaxHeight provides pageHeight?.minus(ImageCaptionRoom)
                ) {
                    SelectionContainer {
                        LazyColumn(
                            modifier =
                                modifier
                                    .fillMaxSize()
                                    .onSizeChanged { viewportHeight = it.height }
                                    .einkScrollCleanup(listState)
                                    .then(
                                        if (listPagedState != null) {
                                            Modifier.paged(listPagedState)
                                        } else {
                                            Modifier
                                        }
                                    ),
                            state = listState,
                            contentPadding = contentPadding,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            item { headline() }

                            if (isLoading) {
                                item { Loading() }
                            } else if (bodyState != null) {
                                item { bodyState() }
                            } else {
                                Reader(
                                    context = context,
                                    subheadUpperCase = false, // Paper sets no text in capitals
                                    link = link ?: "",
                                    content = content,
                                    onImageClick = onImageClick,
                                    onLinkClick = { uriHandler.openUri(it) },
                                )

                                item { endOfArticle() }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Where the reader's page and its WebView are, to place a tap on the WebView across the page. */
private class TapPlaces {
    var page: LayoutCoordinates? = null
    var webView: LayoutCoordinates? = null

    /** A tap [xFraction] of the way across the WebView, as a fraction of the page's width. */
    fun acrossPage(xFraction: Float): Float {
        val page = page?.takeIf { it.isAttached && it.size.width > 0 } ?: return xFraction
        val webView = webView?.takeIf { it.isAttached } ?: return xFraction
        val x = page.localPositionOf(webView, Offset(xFraction * webView.size.width, 0f)).x
        return x / page.size.width
    }
}

/** Paper's loading state: one static italic line where the body will appear. */
@Composable
private fun Loading() {
    LoadingLine(
        text = stringResource(R.string.loading),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = textHorizontalPadding().dp),
    )
}
