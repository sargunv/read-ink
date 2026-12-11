package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize
import dev.sargunv.ink.InkTheme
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
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.Reader
import me.ash.reader.ui.component.reader.textHorizontalPadding
import me.ash.reader.ui.component.webview.RYWebView
import me.ash.reader.ui.ext.extractDomain
import me.ash.reader.ui.theme.ReadingTheme

/** Paper: the space between the byline and the body. */
private val HeadSpacing = 24.dp

/**
 * The article: its head ([Metadata]) and body, in the reading face ([ReadingTheme]), laid out on
 * the whole page. Read Ink sets it as Paper's reader does: the page's top margin
 * ([contentPadding]'s top, about 72 dp below the status bar) is where the summoned top bar lands,
 * and the bottom margin keeps the last line clear of the footer and the toolbar.
 *
 * There is no scroll bar, and no pull to switch articles: [endOfArticle] (the "Next in…" block)
 * follows the body instead. A tap on the head ([Metadata]) opens [link], as upstream's does.
 *
 * @param onPageTap called with where a tap on the WebView renderer's page landed, as a fraction of
 *   its width, when it did not land on a link or an image. Taps on the native renderer reach the
 *   page's own tap handler.
 * @param onBodyDrawn called once the body (or [bodyState]) has drawn: for the WebView renderer,
 *   once its page has loaded and drawn.
 * @param bodyState drawn in place of the body when it has nothing to show (full text that failed or
 *   held no text), or null to draw the body.
 * @param pageEndInset how far above the bottom of the page the text must end: the top of the
 *   footer. Once a scroll settles, the WebView renderer covers the line the footer would cut with
 *   paper, so the page ends on a whole line (Paper 4.13), in one update. The native renderer does
 *   not yet do this.
 * @param pageTopInset how far below the top of the page the text is visible: the height of what is
 *   drawn over the page's top, such as the status bar's strip. A line or image that starts above it
 *   can never be shown whole, so the page end does not hide it.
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
    isLoading: Boolean,
    contentPadding: PaddingValues = PaddingValues(),
    readingMinutes: Int? = null,
    onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
    onPageTap: ((xFraction: Float) -> Unit)? = null,
    pageEndInset: Dp = 0.dp,
    pageTopInset: Dp = 0.dp,
    bodyState: (@Composable () -> Unit)? = null,
    onBodyDrawn: () -> Unit = {},
    endOfArticle: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val currentOnBodyDrawn by rememberUpdatedState(onBodyDrawn)
    val renderer = LocalReadingRenderer.current

    val textContentWidth = LocalTextContentWidth.current
    val maxWidthModifier = Modifier.widthIn(max = textContentWidth)
    val uriHandler = LocalUriHandler.current

    val headline =
        @Composable {
            DisableSelection {
                Metadata(
                    feedName = feedName,
                    title = title,
                    author = author,
                    publishedDate = publishedDate,
                    readingMinutes = readingMinutes,
                    // A tap on the head opens the article's page, as upstream's does.
                    modifier =
                        Modifier.then(maxWidthModifier)
                            .padding(bottom = HeadSpacing)
                            .clickable(enabled = !link.isNullOrBlank()) {
                                link?.let { uriHandler.openUri(it) }
                            }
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
                var viewportHeight by remember { mutableIntStateOf(0) }
                val pageEndInsetPx = with(LocalDensity.current) { pageEndInset.toPx() }
                val pageTopInsetPx = with(LocalDensity.current) { pageTopInset.toPx() }
                val paper = InkTheme.colors.paper
                // Where the paper cover over the line the footer would cut starts, in the page's
                // coordinates; null while scrolling or when no line is cut.
                var coverTop by remember { mutableStateOf<Float?>(null) }
                LaunchedEffect(pageEnd, pageEndInsetPx, pageTopInsetPx, isLoading) {
                    if (pageEndInsetPx <= 0f || isLoading) return@LaunchedEffect
                    snapshotFlow {
                        if (scrollState.isScrollInProgress) null
                        else Triple(scrollState.value, webViewBounds, viewportHeight)
                    }.collectLatest { settled ->
                        if (settled == null) {
                            coverTop = null
                            return@collectLatest
                        }
                        val (scroll, bounds, height) = settled
                        val footerTop = height - pageEndInsetPx
                        val webViewTop = bounds.top - scroll
                        val limit = footerTop - webViewTop
                        // The visible page runs from under the strip at the top to the footer.
                        val visibleTop = pageTopInsetPx - webViewTop
                        coverTop =
                            if (bounds.height <= 0f || limit <= 0f || limit >= bounds.height) {
                                null
                            } else {
                                pageEnd.pageEnd(limit, visibleTop)
                                    ?.let { webViewTop + it }
                                    ?.takeIf { it in pageTopInsetPx..<footerTop }
                            }
                    }
                }
                Column(
                    modifier =
                        modifier
                            .fillMaxSize()
                            .onSizeChanged { viewportHeight = it.height }
                            .drawWithContent {
                                drawContent()
                                val top = coverTop ?: return@drawWithContent
                                drawRect(
                                    color = paper,
                                    topLeft = Offset(0f, top),
                                    size = Size(size.width, size.height - pageEndInsetPx - top),
                                )
                            }
                            .einkScrollCleanup(scrollState)
                            .verticalScroll(scrollState),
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
                                },
                                pageEnd = pageEnd,
                                onPageDrawn = { currentOnBodyDrawn() },
                                content = content,
                                refererDomain = link.extractDomain(),
                                baseUrl = link,
                                onImageClick = onImageClick,
                                onPageTap = onPageTap,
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
                SelectionContainer {
                    LazyColumn(
                        modifier = modifier.fillMaxSize().einkScrollCleanup(listState),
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

/** Paper's loading state: one static italic line where the body will appear. */
@Composable
private fun Loading() {
    LoadingLine(
        text = stringResource(R.string.loading),
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = textHorizontalPadding().dp),
    )
}
