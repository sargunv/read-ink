package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.FullRefreshEffect
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.LocalTextStyle
import dev.sargunv.ink.Scaffold
import kotlin.math.abs
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.infrastructure.android.TextToSpeechManager
import me.ash.reader.infrastructure.preference.LocalPullToSwitchArticle
import me.ash.reader.infrastructure.preference.LocalReadingAutoHideToolbar
import me.ash.reader.infrastructure.preference.LocalReadingBoldCharacters
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.ext.collectAsStateValue
import me.ash.reader.ui.ext.showToast
import me.ash.reader.ui.page.adaptive.ArticleListReaderViewModel
import me.ash.reader.ui.page.adaptive.NavigationAction
import me.ash.reader.ui.page.adaptive.ReaderState
import me.ash.reader.ui.page.home.reading.tts.TtsButton

@Composable
fun ReadingPage(
    //    navController: NavHostController,
    viewModel: ArticleListReaderViewModel,
    navigationAction: NavigationAction,
    onLoadArticle: (String, Int) -> Unit,
    onNavAction: (NavigationAction) -> Unit,
    onNavigateToStylePage: () -> Unit,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val isPullToSwitchArticleEnabled = LocalPullToSwitchArticle.current.value
    val readingUiState = viewModel.readingUiState.collectAsStateValue()
    val readerState = viewModel.readerStateStateFlow.collectAsStateValue()
    val boldCharacters = LocalReadingBoldCharacters.current
    val coroutineScope = rememberCoroutineScope()
    val inkDisplay = LocalInkDisplay.current

    var isReaderScrollingDown by remember { mutableStateOf(false) }
    var showFullScreenImageViewer by remember { mutableStateOf(false) }

    var currentImageData by remember { mutableStateOf(ImageData()) }

    val isShowToolBar =
        if (LocalReadingAutoHideToolbar.current.value) {
            readerState.articleId != null && !isReaderScrollingDown
        } else {
            true
        }

    var showTopDivider by remember { mutableStateOf(false) }

    //    LaunchedEffect(readerState.listIndex) {
    //        readerState.listIndex?.let {
    //            navController.previousBackStackEntry?.savedStateHandle?.set("articleIndex", it)
    //        }
    //    }

    var bringToTop by remember { mutableStateOf(false) }

    // A new article, or the full content replacing the description, is a page turn on e-ink:
    // flash once it has been drawn to clear the ghost of the previous page.
    FullRefreshEffect(
        readerState.articleId,
        readerState.content,
        enabled = readerState.articleId != null && readerState.content !is ReaderState.Loading,
    )
    // Closing the full-screen image viewer uncovers the whole article: flash once the viewer's
    // window is gone and the article has been drawn again.
    FullRefreshEffect(showFullScreenImageViewer, enabled = !showFullScreenImageViewer)

    Scaffold(
        containerColor = InkTheme.colors.surface,
        content = { paddings ->
            Box(modifier = Modifier.fillMaxSize()) {
                if (readerState.articleId != null) {
                    TopBar(
                        isShow = isShowToolBar,
                        isScrolled = showTopDivider,
                        title = readerState.title,
                        link = readerState.link,
                        onClick = { bringToTop = true },
                        navigationAction = navigationAction,
                        onNavButtonClick = onNavAction,
                        onNavigateToStylePage = onNavigateToStylePage,
                    )
                }

                val isNextArticleAvailable = readerState.nextArticle != null
                val isPreviousArticleAvailable = readerState.previousArticle != null

                if (readerState.articleId != null) {
                    // Content. A new article or content state replaces the page at once, like a
                    // page turn, and gets fresh pull and scroll state.
                    key(readerState.articleId, readerState.content) {
                        with(readerState) {
                            val state =
                                rememberPullToLoadState(
                                    key = content,
                                    onLoadNext =
                                        if (isNextArticleAvailable) {
                                            {
                                                val (id, index) = readerState.nextArticle
                                                onLoadArticle(id, index)
                                            }
                                        } else null,
                                    onLoadPrevious =
                                        if (isPreviousArticleAvailable) {
                                            {
                                                val (id, index) = readerState.previousArticle
                                                onLoadArticle(id, index)
                                            }
                                        } else null,
                                    // Read Ink: the content does not follow the pull on e-ink, and
                                    // each switch costs a full refresh, so ask for a longer pull.
                                    loadThreshold = PullToLoadDefaults.loadThreshold(.15f),
                                )

                            val listState =
                                rememberSaveable(
                                    inputs = arrayOf(content),
                                    saver = LazyListState.Saver,
                                ) {
                                    LazyListState()
                                }

                            val scrollState = rememberScrollState()

                            val scope = rememberCoroutineScope()

                            LaunchedEffect(bringToTop) {
                                if (bringToTop) {
                                    scope
                                        .launch {
                                            if (scrollState.value != 0) {
                                                scrollState.scrollTo(0)
                                                inkDisplay.requestFullRefresh()
                                            } else if (listState.firstVisibleItemIndex != 0) {
                                                listState.scrollToItem(0)
                                                inkDisplay.requestFullRefresh()
                                            }
                                        }
                                        .invokeOnCompletion { bringToTop = false }
                                }
                            }

                            showTopDivider =
                                snapshotFlow {
                                        scrollState.value >= 120 ||
                                            listState.firstVisibleItemIndex != 0
                                    }
                                    .collectAsStateValue(initial = false)

                            CompositionLocalProvider(
                                LocalTextStyle provides
                                    LocalTextStyle.current.run {
                                        merge(
                                            lineHeight =
                                                if (lineHeight.isSpecified)
                                                    (lineHeight.value *
                                                            LocalReadingTextLineHeight.current)
                                                        .sp
                                                else TextUnit.Unspecified
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Content(
                                        modifier =
                                            Modifier.pullToLoad(
                                                state = state,
                                                onScroll = { f ->
                                                    if (abs(f) > 2f)
                                                        isReaderScrollingDown = f < 0f
                                                },
                                                enabled = isPullToSwitchArticleEnabled,
                                            ),
                                        contentPadding = paddings,
                                        content = content.text ?: "",
                                        feedName = feedName,
                                        title = title.toString(),
                                        author = author,
                                        link = link,
                                        publishedDate = publishedDate,
                                        isLoading = content is ReaderState.Loading,
                                        scrollState = scrollState,
                                        listState = listState,
                                        onImageClick = { imgUrl, altText ->
                                            currentImageData = ImageData(imgUrl, altText)
                                            showFullScreenImageViewer = true
                                        },
                                    )
                                    PullToLoadIndicator(
                                        state = state,
                                        canLoadPrevious = isPreviousArticleAvailable,
                                        canLoadNext = isNextArticleAvailable,
                                    )
                                }
                            }
                        }
                    }
                }
                // Bottom Bar
                if (readerState.articleId != null) {
                    BottomBar(
                        isShow = isShowToolBar,
                        isUnread = readingUiState.isUnread,
                        isStarred = readingUiState.isStarred,
                        isNextArticleAvailable = isNextArticleAvailable,
                        isFullContent =
                            readerState.content is ReaderState.FullContent ||
                                readerState.content is ReaderState.Error,
                        isBoldCharacters = boldCharacters.value,
                        onUnread = { viewModel.updateReadStatus(it) },
                        onStarred = { viewModel.updateStarredStatus(it) },
                        onNextArticle = {
                            readerState.nextArticle?.let {
                                val (id, index) = it
                                onLoadArticle(id, index)
                            }
                        },
                        onFullContent = {
                            if (it) viewModel.renderFullContent()
                            else viewModel.renderDescriptionContent()
                        },
                        onBoldCharacters = { (!boldCharacters).put(context, coroutineScope) },
                        onReadAloud = {
                            viewModel.textToSpeechManager.readHtml(
                                readerState.content.text ?: return@BottomBar
                            )
                        },
                        ttsButton = {
                            TtsButton(
                                onClick = {
                                    when (it) {
                                        TextToSpeechManager.State.Error -> {
                                            context.showToast("TextToSpeech initialization failed")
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
                                state =
                                    viewModel.textToSpeechManager.stateFlow.collectAsStateValue(),
                            )
                        },
                    )
                }
            }
        },
    )
    if (showFullScreenImageViewer) {

        ReaderImageViewer(
            imageData = currentImageData,
            onDownloadImage = {
                viewModel.downloadImage(
                    it,
                    onSuccess = { context.showToast(context.getString(R.string.image_saved)) },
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
