package me.ash.reader.infrastructure.android

import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import dagger.hilt.android.AndroidEntryPoint
import dev.sargunv.ink.Button
import dev.sargunv.ink.ButtonKind
import dev.sargunv.ink.Icon
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.InlineLink
import dev.sargunv.ink.Page
import dev.sargunv.ink.Text
import dev.sargunv.ink.icons.InkIcons
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalDarkTheme
import me.ash.reader.infrastructure.preference.SettingsProvider
import me.ash.reader.ui.ext.getCurrentVersion
import me.ash.reader.ui.theme.AppTheme
import javax.inject.Inject

@AndroidEntryPoint
class CrashReportActivity : AppCompatActivity() {
    @Inject
    lateinit var settingsProvider: SettingsProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()

        val errorMessage: String = intent.getStringExtra(ERROR_REPORT_KEY).toString()

        setContent {
            settingsProvider.ProvidesSettings {
                AppTheme(useDarkTheme = LocalDarkTheme.current.isDarkTheme()) {
                    val clipboardManager = LocalClipboardManager.current
                    val appVersion = getCurrentVersion().toString()
                    val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}"
                    val androidVersion =
                        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

                    val prefix =
                        "Version: $appVersion\nDevice: $deviceModel\nSystem: $androidVersion\n\n"

                    val stackTrace = "Stack trace: \n\n$errorMessage"

                    val stacktraceBlock = "Stack trace: \n\n```$errorMessage```"

                    CrashReportPage(text = prefix + stackTrace) {
                        clipboardManager.setText(AnnotatedString(prefix + stacktraceBlock))
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) finishAffinity()
    }

    companion object {
        const val ERROR_REPORT_KEY = "error_stack_trace"
    }

}


@Composable
@Preview(apiLevel = 33)
fun CrashReportPage(
    text: String = "Version: 0.9.11\n" +
            "Model: Google Pixel 6 Pro\n" + "System: Android 13 (API 33)\n\n" +
            "Stack trace: \n" +
            "\nFATAL EXCEPTION: main\n" +
            "Process: me.ash.reader, PID: 29184\n" +
            "java.lang.IllegalArgumentException: performMeasureAndLayout called during measure layout\n" +
            "\tat androidx.compose.ui.node.MeasureAndLayoutDelegate.measureAndLayout(MeasureAndLayoutDelegate.kt:133)\n" +
            "\tat androidx.compose.ui.platform.AndroidComposeView.measureAndLayout(AndroidComposeView.android.kt:34)\n" +
            "\tat androidx.compose.ui.platform.AndroidComposeView.dispatchDraw(AndroidComposeView.android.kt:15)\n" +
            "\tat android.view.View.draw(View.java:24193)\n" +
            "\tat android.view.View.updateDisplayListIfDirty(View.java:23056)\n" +
            "\tat android.view.ViewGroup.recreateChildDisplayList(ViewGroup.java:4550)\n",
    onClick: () -> Unit = {}
) {
    // Paper's error state on a page of its own: the alert glyph and a one-line summary, the
    // explanation in ink2 with its link, a secondary button to copy the report, then the report
    // itself in the code face, unboxed on the gutter.
    Page { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 48.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = InkIcons.Alert,
                    contentDescription = null,
                    size = InkTheme.size.iconInline,
                )
                Text(
                    text = stringResource(R.string.unexpected_error_title),
                    style = InkTheme.type.rowTitle,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            val hyperLinkText = stringResource(R.string.submit_bug_report)
            val msg = stringResource(R.string.unexpected_error_msg).format(hyperLinkText)
            val issueTracerUrl = stringResource(R.string.issue_tracer_url)

            val annotatedString = buildAnnotatedString {
                append(msg)
                val startIndex = msg.indexOf(hyperLinkText)
                if (startIndex >= 0) {
                    addLink(
                        LinkAnnotation.Url(url = issueTracerUrl),
                        start = startIndex,
                        end = startIndex + hyperLinkText.length,
                    )
                }
            }

            InlineLink(
                text = annotatedString,
                color = InkTheme.colors.ink2,
                style = InkTheme.type.meta,
            )

            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onClick, kind = ButtonKind.Secondary) {
                Text(text = stringResource(R.string.copy_error_report))
            }
            Spacer(modifier = Modifier.height(32.dp))

            SelectionContainer {
                Text(
                    text = text,
                    style = InkTheme.type.codeText,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
