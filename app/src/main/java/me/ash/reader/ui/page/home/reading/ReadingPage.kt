package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.EmptyState
import dev.sargunv.ink.ErrorState
import dev.sargunv.ink.Hairline
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LazyListPagedState
import dev.sargunv.ink.LocalPagingPolicy
import dev.sargunv.ink.PagedState
import dev.sargunv.ink.ScrollPagedState
import dev.sargunv.ink.pageSwipes
import dev.sargunv.ink.rememberPagedState
import dev.sargunv.ink.rowBoundary
import dev.sargunv.ink.ReaderChrome
import dev.sargunv.ink.ReaderChromeDefaults
import dev.sargunv.ink.ReaderFooter
import dev.sargunv.ink.ReaderFooterDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.Text
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import me.ash.reader.R
import me.ash.reader.domain.data.FilterState
import me.ash.reader.infrastructure.android.TextToSpeechManager
import me.ash.reader.infrastructure.preference.LocalReadingAutoHideToolbar
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.ui.component.reader.LocalTextContentWidth
import me.ash.reader.ui.component.reader.articleImages
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.ui.page.home.reading.tts.TtsButton
import org.jsoup.Jsoup

/** Paper: the page's top margin under the status bar, where the summoned top bar lands. */
private val PageTopMargin = 72.dp

/**
 * Paper 4.18: how far below the status bar each page starts. The first page's head starts lower,
 * at [PageTopMargin].
 */
private val PageTopInset = 24.dp

/** Paper: the page's bottom margin, which keeps the last line clear of the footer. */
private val PageBottomMargin = 90.dp

/** Paper: the space between the article's last paragraph and the "Next in…" block. */
private val EndOfArticleSpacing = 24.dp

/**
 * The reader, as Paper draws it (4.13): at rest, the page alone with a quiet footer ("7 min left in
 * article", "12%"); a tap in the middle third of the page (not on a link or an image) summons the
 * top bar and the toolbar over it ([ReaderChrome]), and another tap dismisses them. Each is one
 * panel update, and the page under the bars does not reflow. With "Hide toolbars while reading"
 * off, both bars stay.
 *
 * By default it turns pages (Paper 4.18): a tap in the start or end third of the page, a swipe,
 * the volume keys or Page Up and Down turn one page, ending on a whole line, with no animation.
 * With "Turn pages instead of scrolling" off it scrolls as before.
 *
 * The article ends with a "Next in Technology" block instead of a pull to switch articles. The app
 * never asks the panel for a full refresh here, except the user's own "Refresh screen" and the
 * opt-in "Full refresh every N screens", which counts each article once it has drawn
 * ([onArticleDrawn]) and each page turn.
 *
 * @param onArticleDrawn called with an article's id once its body has drawn.
 */
@Composable
fun ReadingPage(
    //    navController: NavHostController,
    viewModel: ArticleListReaderViewModel,
    navigationAction: NavigationAction,
    onLoadArticle: (String, Int) -> Unit,
    onNavAction: (NavigationAction) -> Unit,
    onNavigateToStylePage: () -> Unit,
    onArticleDrawn: (articleId: String) -> Unit = {},
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val readingUiState = viewModel.readingUiState.collectAsStateValue()
    val readerState = viewModel.readerStateStateFlow.collectAsStateValue()
    val flowUiState = viewModel.flowUiState.collectAsStateValue()
    val ttsState = viewModel.textToSpeechManager.stateFlow.collectAsStateValue()
    val renderer = LocalReadingRenderer.current
    val hideToolbars = LocalReadingAutoHideToolbar.current.value
    val interfaceType = InkTheme.type

    val chromeSummons = rememberReaderChromeSummons(readerState.articleId)
    val isChromeVisible = !hideToolbars || chromeSummons.isSummonedOver(readerState.articleId)
    // The bars' heights, so that a page with the bars kept up ends between them. Saved, so the
    // reader coming back from the Aa page lays its page out between them from its first frame.
    var topBarHeightValue by rememberSaveable { mutableFloatStateOf(0f) }
    var toolbarHeightValue by rememberSaveable { mutableFloatStateOf(0f) }
    val topBarHeight = topBarHeightValue.dp
    val toolbarHeight = toolbarHeightValue.dp
    val density = LocalDensity.current

    var showFullScreenImageViewer by remember { mutableStateOf(false) }
    // A tap on the top bar (not on its buttons) jumps back to the top of the article, as upstream.
    var bringToTop by remember { mutableStateOf(false) }
    var currentImageData by remember { mutableStateOf(ImageData()) }
    var currentImages by remember { mutableStateOf(emptyList<ImageData>()) }

    val destination = flowUiState?.pagerData?.filterState?.let { destinationName(it) } ?: ""
    val nextArticle = readerState.nextArticle
    val nextTitle = nextArticle?.title
    val onNextArticle: (() -> Unit)? =
        nextArticle?.let { next -> { onLoadArticle(next.articleId, next.index) } }
    val onPreviousArticle: (() -> Unit)? =
        readerState.previousArticle?.let { previous ->
            { onLoadArticle(previous.articleId, previous.index) }
        }

    val layoutDirection = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()

    // While it reads aloud (or gets ready to), the volume keys set the speech's volume, as in
    // Boox's Reader: on the page and in the image viewer over it.
    val pagingPolicy = LocalPagingPolicy.current
    val readerPagingPolicy =
        when (ttsState) {
            is TextToSpeechManager.State.Reading, TextToSpeechManager.State.Preparing ->
                pagingPolicy.copy(volumeKeys = false)
            else -> pagingPolicy
        }

    Box(modifier = Modifier.fillMaxSize().background(InkTheme.colors.paper)) {
        if (readerState.articleId == null) return@Box

        ReaderChrome(
            visible = isChromeVisible,
            topBar = {
                TopBar(
                    modifier =
                        Modifier.onSizeChanged {
                            topBarHeightValue = with(density) { it.height.toDp() }.value
                        }.clickable(
                            onClick = { bringToTop = true },
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                        ),
                    title = readerState.title,
                    link = readerState.link,
                    destination = destination,
                    navigationAction = navigationAction,
                    onNavButtonClick = onNavAction,
                    onNavigateToStylePage = onNavigateToStylePage,
                    onPreviousArticle = onPreviousArticle,
                )
            },
            toolbar = {
                BottomBar(
                    modifier = Modifier.onSizeChanged {
                        toolbarHeightValue = with(density) { it.height.toDp() }.value
                    },
                    isUnread = readingUiState.isUnread,
                    isStarred = readingUiState.isStarred,
                    isNextArticleAvailable = onNextArticle != null,
                    isFullContent =
                        readerState.content is ReaderState.FullContent ||
                            readerState.content is ReaderState.Error,
                    onUnread = { viewModel.updateReadStatus(it) },
                    onStarred = { viewModel.updateStarredStatus(it) },
                    onNextArticle = { onNextArticle?.invoke() },
                    onFullContent = {
                        if (it) viewModel.renderFullContent()
                        else viewModel.renderDescriptionContent()
                    },
                    ttsButton = {
                        TtsButton(
                            onClick = {
                                when (it) {
                                    TextToSpeechManager.State.Error -> {
                                        context.showToast(
                                            resources.getString(R.string.read_ink_reader_tts_failed)
                                        )
                                    }

                                    TextToSpeechManager.State.Idle -> {
                                        viewModel.textToSpeechManager.readHtml(
                                            readerState.content.text ?: ""
                                        )
                                    }

                                    is TextToSpeechManager.State.Reading -> {
                                        viewModel.textToSpeechManager.stop()
                                    }

                                    TextToSpeechManager.State.Preparing -> {
                                        /* no-op */
                                    }
                                }
                            },
                            state = ttsState,
                        )
                    },
                )
            },
        ) {
            // A new article or content state replaces the page at once, like a page turn, and
            // gets a fresh scroll position.
            key(readerState.articleId, readerState.content) {
                CompositionLocalProvider(LocalPagingPolicy provides readerPagingPolicy) {
                with(readerState) {
                    val listState =
                        rememberSaveable(inputs = arrayOf(content), saver = LazyListState.Saver) {
                            LazyListState()
                        }
                    val scrollState = rememberScrollState()
                    val pagedState: PagedState =
                        when (renderer) {
                            ReadingRendererPreference.WebView -> rememberPagedState(scrollState)
                            ReadingRendererPreference.NativeComponent ->
                                rememberPagedState(listState)
                        }
                    // Paper 4.18: a page turn, from a key, a swipe or a tap, dismisses the
                    // summoned bars with it, as on Kindle, so no line passes under them unread.
                    // The reader's own turns only: not the article list's in the other pane.
                    LaunchedEffect(pagedState, hideToolbars) {
                        snapshotFlow { pagedState.turnCount }.drop(1).collect {
                            if (hideToolbars) chromeSummons.dismiss()
                        }
                    }
                    val text = content.text ?: ""
                    val readingMinutes = rememberReadingMinutes(text)
                    val images = rememberArticleImages(text, link)
                    // Each page runs from under the status bar to the footer, or, turning pages
                    // with the bars kept up, between the bars.
                    val statusBarTop =
                        WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
                    val barsKeptUp = !hideToolbars && pagedState.isPaged
                    val pageTop =
                        if (barsKeptUp) maxOf(statusBarTop + PageTopInset, topBarHeight)
                        else statusBarTop + PageTopInset
                    val pageBottom =
                        if (barsKeptUp) maxOf(footerTop(), toolbarHeight) else footerTop()
                    val contentPadding =
                        contentPadding(pagedState.isPaged, statusBarTop + PageTopMargin - pageTop)
                    RestorePageAcrossVisits(renderer, scrollState, pagedState)
                    val endSlackPx =
                        with(LocalDensity.current) {
                            contentPadding.calculateBottomPadding().roundToPx()
                        }
                    val scrolledProgress by
                        rememberReadingProgress(renderer, listState, scrollState, endSlackPx)
                    // Turning pages, the page's share of the article, read as the page turns so
                    // the footer changes in the same frame as the page.
                    val page = pagedState.currentPage
                    val pageCount = pagedState.pageCount
                    val progress =
                        if (pagedState.isPaged && page != null && pageCount != null) {
                            pagesPercent(page, pageCount)
                        } else {
                            scrolledProgress
                        }
                    // Paper 4.18: turning pages, a tap in the start or end third turns a page; the
                    // middle third, or any tap while the bars show over the page, summons or
                    // dismisses them.
                    val onPageTap: (Float) -> Unit = { xFraction ->
                        val chromeOver = hideToolbars && chromeSummons.isSummonedOver(articleId)
                        val turn =
                            if (pagedState.isPaged && !chromeOver) {
                                ReaderChromeDefaults.pageTurnOf(xFraction, layoutDirection)
                            } else {
                                null
                            }
                        if (turn != null) {
                            scope.launch { pagedState.turnPage(turn) }
                        } else {
                            chromeSummons.onPageTap(xFraction, articleId, hideToolbars)
                        }
                    }
                    val currentOnPageTap by rememberUpdatedState(onPageTap)

                    LaunchedEffect(bringToTop) {
                        if (bringToTop) {
                            // At once rather than animated: e-ink draws the top in one update.
                            if (scrollState.value != 0) {
                                scrollState.scrollTo(0)
                            } else if (listState.firstVisibleItemIndex != 0 ||
                                listState.firstVisibleItemScrollOffset != 0
                            ) {
                                listState.scrollToItem(0)
                            }
                            bringToTop = false
                        }
                    }

                    Box(
                        modifier =
                            Modifier.fillMaxSize()
                                // Swipes anywhere on the page turn it, margins included.
                                .pageSwipes(enabled = pagedState.isPaged) { direction ->
                                    scope.launch { pagedState.turnPage(direction) }
                                }
                                .pointerInput(Unit) {
                                    detectTapGestures { offset ->
                                        currentOnPageTap(offset.x / size.width.coerceAtLeast(1))
                                    }
                                }
                    ) {
                        Content(
                            modifier = Modifier.padding(top = pageTop, bottom = pageBottom),
                            content = text,
                            feedName = feedName,
                            title = title.orEmpty(),
                            author = author,
                            link = link,
                            publishedDate = publishedDate,
                            isLoading = content is ReaderState.Loading,
                            scrollState = scrollState,
                            listState = listState,
                            scrollPagedState = pagedState as? ScrollPagedState,
                            listPagedState = pagedState as? LazyListPagedState,
                            contentPadding = contentPadding,
                            readingMinutes = readingMinutes,
                            onImageClick = { imgUrl, altText ->
                                val clicked = images.indexOfFirst { it.imageUrl == imgUrl }
                                    .takeIf { it >= 0 }
                                    ?: images.indexOfFirst { it.matches(imgUrl) }
                                if (clicked >= 0) {
                                    currentImages =
                                        images.mapIndexed { index, image ->
                                            if (index == clicked) {
                                                ImageData(imgUrl, altText, image.caption)
                                            } else {
                                                image.data
                                            }
                                        }
                                    currentImageData = currentImages[clicked]
                                } else {
                                    currentImageData = ImageData(imgUrl, altText)
                                    currentImages = listOf(currentImageData)
                                }
                                showFullScreenImageViewer = true
                            },
                            onPageTap = { currentOnPageTap(it) },
                            onBodyDrawn = { articleId?.let(onArticleDrawn) },
                            bodyState = bodyState(
                                content = content,
                                onRetry = viewModel::renderFullContent,
                                onShowSummary = viewModel::renderDescriptionContent,
                            ),
                            endOfArticle = {
                                InkTheme(type = interfaceType) {
                                    EndOfArticle(
                                        destination = destination,
                                        nextTitle = nextTitle,
                                        onNext = onNextArticle,
                                    )
                                }
                            },
                        )
                        // The status bar is transparent: keep the page's text from scrolling under
                        // its clock and icons. It never changes, so it adds no panel updates.
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .fillMaxWidth()
                                .windowInsetsTopHeight(WindowInsets.statusBars)
                                .background(InkTheme.colors.paper)
                        )
                        ReaderFooter(
                            modifier = Modifier.align(Alignment.BottomCenter),
                            start = footerStart(progress, readingMinutes),
                            end = progress?.let { stringResource(R.string.read_ink_reader_percent, it) }
                                ?: "",
                        )
                    }
                }
                }
            }
        }
    }

    if (showFullScreenImageViewer) CompositionLocalProvider(
        LocalPagingPolicy provides readerPagingPolicy
    ) {
        ReaderImageViewer(
            imageData = currentImageData,
            images = currentImages,
            onDownloadImage = {
                viewModel.downloadImage(
                    it,
                    onSuccess = { context.showToast(resources.getString(R.string.image_saved)) },
                    onFailure = {
                        // FIXME: crash the app for error report
                        th ->
                        throw th
                    },
                )
            },
            onDismissRequest = { showFullScreenImageViewer = false },
        )
    }
}

/**
 * Whether the reader's bars are summoned, tied to the article they were summoned over. They stay
 * across the Aa page and back, but every other article (and the same one opened again from the
 * list, after the reader closed) opens on the page alone.
 */
@Stable
internal class ReaderChromeSummons(private val summonedFor: MutableState<String?>) {
    /** Whether the bars were summoned over [articleId]. */
    fun isSummonedOver(articleId: String?): Boolean =
        articleId != null && summonedFor.value == articleId

    /** Dismisses the bars if they are summoned. */
    fun dismiss() {
        summonedFor.value = null
    }

    /**
     * A tap on the page of [articleId], [xFraction] of the way across: with the bars showing it
     * dismisses them (unless [hideToolbars] is off, which keeps them), and otherwise a tap in the
     * middle third summons them.
     */
    fun onPageTap(xFraction: Float, articleId: String?, hideToolbars: Boolean) {
        val visible = !hideToolbars || isSummonedOver(articleId)
        when {
            visible -> if (hideToolbars) summonedFor.value = null
            ReaderChromeDefaults.isSummonTap(xFraction) -> summonedFor.value = articleId
        }
    }
}

/** The [ReaderChromeSummons] of the reader showing [articleId]; reset when the reader closes. */
@Composable
internal fun rememberReaderChromeSummons(articleId: String?): ReaderChromeSummons {
    val summonedFor = rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(articleId) { if (articleId == null) summonedFor.value = null }
    return remember(summonedFor) { ReaderChromeSummons(summonedFor) }
}

/**
 * The article's margins inside the page, which starts [top] above the head's place, 72 dp under
 * the status bar (usually [PageTopInset] under it), and ends at the footer: the head starts at the
 * 72 dp top margin, and, scrolling, the last line can clear the toolbar. Turning pages there is no
 * bottom margin: it would make a page of its own.
 */
@Composable
private fun contentPadding(isPaged: Boolean, top: Dp): PaddingValues {
    val bottom =
        if (isPaged) 0.dp
        else {
            WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() +
                PageBottomMargin - footerTop()
        }
    return PaddingValues(top = top.coerceAtLeast(0.dp), bottom = bottom.coerceAtLeast(0.dp))
}

/**
 * Keeps the WebView renderer's place when the reader leaves and comes back (the Aa page and back):
 * the WebView loads its page again and is short until it has, so the column's own saved position
 * would be cut to its top. The place is saved as the reader settles, with the article's height at
 * the time, and restored once the page's height and count have held still (or after a few seconds):
 * at the same pixel if the article is as tall as it was, otherwise at the same share of it, as a
 * change made on the Aa page (a larger text size, say) reflows it. The column then settles on the
 * page there. A page turned while it waits cancels it, so a late restore never overrides the user.
 * The native renderer's list keeps its own place.
 */
@OptIn(FlowPreview::class)
@Composable
private fun RestorePageAcrossVisits(
    renderer: ReadingRendererPreference,
    scrollState: ScrollState,
    pagedState: PagedState,
) {
    if (renderer != ReadingRendererPreference.WebView) return
    val saved = rememberSaveable { mutableIntStateOf(0) }
    val savedMax = rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(scrollState) {
        val target = saved.intValue
        val max = savedMax.intValue
        if (target > 0 && max > 0) {
            val turns = pagedState.turnCount
            withTimeoutOrNull(RestoreTimeoutMillis) {
                snapshotFlow {
                    Triple(scrollState.maxValue, pagedState.pageCount, pagedState.turnCount)
                }
                    .debounce(RestoreQuietMillis)
                    .first { (height, count, turned) ->
                        turned != turns || (height > 0 && count != null)
                    }
            }
            val height = scrollState.maxValue
            if (pagedState.turnCount == turns && height > 0) {
                val to = if (height == max) target else (target.toLong() * height / max).toInt()
                scrollState.scrollTo(to.coerceAtMost(height))
            }
        }
        snapshotFlow {
            if (scrollState.isScrollInProgress) null else scrollState.value to scrollState.maxValue
        }
            .filterNotNull()
            .collect { (value, height) ->
                saved.intValue = value
                savedMax.intValue = height
            }
    }
}

/** How long a reader coming back waits for its WebView's page to settle before it restores. */
private const val RestoreTimeoutMillis = 5_000L

/** How long the page's height and count must hold still before a returning reader restores. */
private const val RestoreQuietMillis = 300L

/**
 * What the page shows in place of the body when full text has nothing to show (Paper 4.12): an
 * error with "Try again" when it could not be fetched, or a note with "Show summary" when the page
 * held no article text. Null when there is a body to show.
 */
@Composable
private fun bodyState(
    content: ReaderState.ContentState,
    onRetry: () -> Unit,
    onShowSummary: () -> Unit,
): (@Composable () -> Unit)? {
    val isBlankFullText =
        content is ReaderState.FullContent &&
            remember(content) {
                val document = Jsoup.parse(content.content)
                document.text().isBlank() && document.select("img, video, iframe").isEmpty()
            }
    val interfaceType = InkTheme.type
    return when {
        content is ReaderState.Error -> {
            {
                InkTheme(type = interfaceType) {
                    ErrorState(
                        summary = stringResource(R.string.read_ink_reader_full_text_failed),
                        explanation = stringResource(R.string.read_ink_reader_full_text_failed_desc),
                        actionLabel = stringResource(R.string.read_ink_try_again),
                        onAction = onRetry,
                    )
                }
            }
        }

        isBlankFullText -> {
            {
                InkTheme(type = interfaceType) {
                    EmptyState(
                        message = stringResource(R.string.read_ink_reader_full_text_empty),
                        actionLabel = stringResource(R.string.read_ink_reader_show_summary),
                        onAction = onShowSummary,
                    )
                }
            }
        }

        else -> null
    }
}

/** How far above the bottom of the page the footer's top is: where the page's text must end. */
@Composable
private fun footerTop(): Dp =
    ReaderFooterDefaults.Height +
        ReaderFooterDefaults.windowInsets.asPaddingValues().calculateBottomPadding()

/**
 * The name of where the reader's back arrow goes: the group or feed the articles come from, or the
 * filter ("Unread").
 */
@Composable
private fun destinationName(filterState: FilterState): String =
    filterState.group?.name ?: filterState.feed?.name ?: filterState.filter.toName()

/** The footer's start note: the time left in the article, or that it has ended. */
@Composable
internal fun footerStart(progress: Int?, readingMinutes: Int?): String =
    when {
        progress == null || readingMinutes == null -> ""
        progress >= 100 -> stringResource(R.string.read_ink_reader_end_of_article)
        else -> {
            val left = (readingMinutes * (100 - progress) / 100f).roundToInt().coerceAtLeast(1)
            pluralStringResource(R.plurals.read_ink_reader_minutes_left, left, left)
        }
    }

/**
 * The end of the article (Paper 4.13): a hairline, "Next in Technology", then the next headline as
 * a row with a chevron. Nothing when there is no next article. Turning pages, it is one row: a page
 * never splits it, so the label never ends a page without its headline.
 */
@Composable
internal fun EndOfArticle(destination: String, nextTitle: String?, onNext: (() -> Unit)?) {
    if (onNext == null) return
    val space = InkTheme.space
    Column(
        modifier =
            Modifier.widthIn(max = LocalTextContentWidth.current)
                .fillMaxWidth()
                .padding(top = EndOfArticleSpacing)
                .rowBoundary()
    ) {
        Hairline()
        Text(
            text = stringResource(R.string.read_ink_reader_next_in, destination),
            modifier = Modifier.padding(horizontal = space.gutter).padding(top = space.gutter),
            style = InkTheme.type.divider,
        )
        SettingsRow(
            title = nextTitle ?: stringResource(R.string.next_article),
            onClick = onNext,
            titleStyle = InkTheme.type.headRead,
            end = SettingsRowEnd.Chevron,
            showHairline = false,
        )
    }
}

/** How long the article takes to read, worked out off the main thread; null until known. */
@Composable
private fun rememberReadingMinutes(html: String): Int? {
    val minutes by
        produceState<Int?>(null, html) {
            value =
                withContext(Dispatchers.Default) {
                    runCatching { readingMinutes(Jsoup.parse(html).text()) }.getOrNull()
                }
        }
    return minutes
}

/** An image of the article, with what the viewer needs to show it. */
private class ReaderImage(
    val data: ImageData,
    private val matches: (String) -> Boolean,
) {
    val imageUrl: String
        get() = data.imageUrl

    val caption: String?
        get() = data.caption

    fun matches(url: String): Boolean = matches.invoke(url)
}

/** The article's images, in order, for the image viewer; worked out off the main thread. */
@Composable
private fun rememberArticleImages(html: String, baseUrl: String?): List<ReaderImage> {
    val density = LocalDensity.current.density
    val configuration = LocalConfiguration.current
    val screen =
        coil.size.Size(
            (configuration.screenWidthDp * density).roundToInt().coerceAtLeast(1),
            (configuration.screenHeightDp * density).roundToInt().coerceAtLeast(1),
        )
    val images by
        produceState(emptyList<ReaderImage>(), html, baseUrl, screen) {
            value =
                withContext(Dispatchers.Default) {
                    articleImages(html, baseUrl.orEmpty()).map { image ->
                        val url =
                            image.candidates.getBestImageForMaxSize(
                                maxSize = screen,
                                pixelDensity = density,
                            )
                        ReaderImage(
                            data = ImageData(url, image.altText, image.caption),
                            matches = image.candidates::matches,
                        )
                    }
                }
        }
    return images
}

/**
 * How far into the article the page is, in percent, counting what has passed the bottom of the
 * page. It changes only once the page has settled after a scroll, so the footer is redrawn at most
 * once per scroll; null until the page is laid out. It is 100 once no more than [endSlackPx] (the
 * page's empty bottom margin) is left below the page, including when the article fits on it.
 *
 * Turning pages, the footer shows [pagesPercent] instead, once the pages are counted.
 */
@Composable
private fun rememberReadingProgress(
    renderer: ReadingRendererPreference,
    listState: LazyListState,
    scrollState: ScrollState,
    endSlackPx: Int,
): State<Int?> =
    produceState<Int?>(null, renderer, listState, scrollState, endSlackPx) {
        snapshotFlow {
                when (renderer) {
                    ReadingRendererPreference.WebView ->
                        if (scrollState.isScrollInProgress) null
                        else scrollState.progressPercent(endSlackPx)
                    ReadingRendererPreference.NativeComponent ->
                        if (listState.isScrollInProgress) null else listState.progressPercent()
                }
            }
            .filterNotNull()
            .distinctUntilChanged()
            .collect { value = it }
    }

/** Page [page] of [count] in percent: 100 on the last page only. */
internal fun pagesPercent(page: Int, count: Int): Int =
    if (page >= count) 100 else (page * 100 / count.coerceAtLeast(1)).coerceIn(0, 99)

private fun LazyListState.progressPercent(): Int? {
    val info = layoutInfo
    val total = info.totalItemsCount
    val last = info.visibleItemsInfo.lastOrNull() ?: return null
    if (total == 0) return null
    if (!canScrollForward) return 100
    val end = info.viewportEndOffset - info.afterContentPadding
    if (last.index == total - 1 && last.offset + last.size <= end) return 100
    val shown =
        ((info.viewportEndOffset - info.afterContentPadding - last.offset).toFloat() /
                last.size.coerceAtLeast(1))
            .coerceIn(0f, 1f)
    return ((last.index + shown) / total * 100).toInt().coerceIn(0, 99)
}

private fun ScrollState.progressPercent(endSlackPx: Int): Int? {
    if (viewportSize == 0) return null
    if (maxValue - value <= endSlackPx) return 100
    val total = maxValue + viewportSize
    return ((value + viewportSize).toFloat() / total * 100).toInt().coerceIn(0, 99)
}
