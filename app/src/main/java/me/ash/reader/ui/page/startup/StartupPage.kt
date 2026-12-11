package me.ash.reader.ui.page.startup

import android.text.Spanned
import android.text.style.UnderlineSpan
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Button
import dev.sargunv.ink.Dialog
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Text
import dev.sargunv.ink.TextAction
import dev.sargunv.ink.pagedVerticalScroll
import dev.sargunv.ink.rememberPagedState
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * The first page: a title and a few lines of Literata, as a book's first page, a link to the terms
 * of service and privacy policy, and one primary button that agrees and continues. The terms open
 * in a dialog that can agree too.
 */
@Composable
fun StartupPage(
    //    navController: NavHostController,
    onNavigateToFeeds: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tosVisible by remember { mutableStateOf(false) }

    val onAgree = {
        onNavigateToFeeds()
        scope.launch { context.dataStore.put(DataStoreKey.isFirstLaunch, false) }
        Unit
    }

    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(scrollState)

    RYScaffold(pagedState = pagedState) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(scrollState)
                .pagedVerticalScroll(pagedState)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp)
        ) {
            Spacer(modifier = Modifier.height(96.dp))
            Text(
                text = stringResource(R.string.welcome),
                style = InkTheme.type.title,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.read_ink_tos_tips),
                style = InkTheme.type.entry,
            )
            Spacer(modifier = Modifier.height(16.dp))
            // Upstream's sentence underlines the words that name the terms ("Browse the <u>terms of
            // service and privacy policy</u>"); those words are the link, or all of it when a
            // translation drops the markup.
            val sentence = remember(context) { context.resources.getText(R.string.browse_tos_tips) }
            InlineLink(
                text = buildAnnotatedString {
                    val underlined = (sentence as? Spanned)?.let { spanned ->
                        spanned.getSpans(0, spanned.length, UnderlineSpan::class.java)
                            .firstOrNull()
                            ?.let { spanned.getSpanStart(it) to spanned.getSpanEnd(it) }
                    }
                    val (start, end) = underlined ?: (0 to sentence.length)
                    append(sentence.substring(0, start))
                    withLink(LinkAnnotation.Clickable("terms") { tosVisible = true }) {
                        append(sentence.substring(start, end))
                    }
                    append(sentence.substring(end))
                },
                style = InkTheme.type.entry,
            )
            Spacer(modifier = Modifier.height(40.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                Button(onClick = onAgree) {
                    Text(text = stringResource(R.string.agree))
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    if (tosVisible) {
        Dialog(
            onDismissRequest = { tosVisible = false },
            title = { Text(text = stringResource(R.string.terms_of_service)) },
            body = {
                SelectionContainer {
                    Text(
                        text = AnnotatedString.fromHtml(
                            stringResource(R.string.read_ink_tos_content)
                        ),
                        style = InkTheme.type.meta,
                    )
                }
            },
            actions = {
                TextAction(onClick = { tosVisible = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
                Button(onClick = onAgree) {
                    Text(text = stringResource(R.string.agree))
                }
            },
        )
    }
}
