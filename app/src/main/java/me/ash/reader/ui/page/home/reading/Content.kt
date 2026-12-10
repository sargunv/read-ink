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
import me.ash.reader.infrastructure.preference.LocalReadingSubheadUpperCase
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
 * follows the body instead.
 *
 * @param onPageTap called with where a tap on the WebView renderer's page landed, as a fraction of
 *   its width, when it did not land on a link or an image. Taps on the native renderer reach the
 *   page's own tap handler.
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
    endOfArticle: @Composable () -> Unit = {},
) {
    val context = LocalContext.current
    val subheadUpperCase = LocalReadingSubheadUpperCase.current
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
                    modifier =
                        Modifier.then(maxWidthModifier)
                            .padding(horizontal = textHorizontalPadding().dp)
                            .padding(bottom = HeadSpacing),
                )
            }
        }

    ReadingTheme {
        when (renderer) {
            ReadingRendererPreference.WebView -> {
                Column(
                    modifier =
                        modifier
                            .fillMaxSize()
                            .einkScrollCleanup(scrollState)
                            .verticalScroll(scrollState),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Column(modifier = Modifier.then(maxWidthModifier)) {
                        Spacer(modifier = Modifier.height(contentPadding.calculateTopPadding()))
                        headline()
                        if (isLoading) {
                            Loading()
                        } else {
                            RYWebView(
                                modifier = Modifier.fillMaxWidth(),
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
                        } else {
                            Reader(
                                context = context,
                                subheadUpperCase = subheadUpperCase.value,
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
