package me.ash.reader.ui.component.webview

import android.webkit.WebView
import kotlin.coroutines.resume
import kotlin.math.ceil
import kotlin.math.floor
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONArray

/**
 * Read Ink: asks an article's WebView ([RYWebView]) where its page should end so that the reader's
 * page ends on a whole line above its footer (Paper 4.13), as snap.js does for the mockups.
 */
class WebViewPageEnd {
    internal var webView: WebView? = null

    /**
     * Where the page should end, in pixels from the WebView's top, given the footer's top [limitPx]
     * and the top of the visible page [topPx] (below anything drawn over the screen's top, such as
     * the status bar's strip) in the same coordinates: the bottom of the last whole line above the
     * footer, or [limitPx] when no line crosses it that could be shown whole. Null when the WebView
     * is gone or did not answer. Waits for the page's fonts, as lines move when they arrive. Call
     * on the main thread.
     */
    suspend fun pageEnd(limitPx: Float, topPx: Float): Float? {
        val view = webView ?: return null
        val density = view.resources.displayMetrics.density
        repeat(FontRetries) {
            val script = "inkPageEnd(${limitPx / density}, ${topPx / density})"
            val css = view.evaluate(script)?.toFloatOrNull() ?: return null
            if (css >= 0f) return css * density
            delay(FontRetryDelayMillis)
        }
        return null
    }
}

/**
 * Read Ink: the lines of the article this WebView shows, for turning pages on whole lines (Paper
 * 4.18): each line of text, image, video slot or rule as `top until bottom` in pixels from the
 * WebView's top, in order. Waits for the page's fonts, as lines move when they arrive. Null when
 * the page has not loaded its script yet, or did not answer. Call on the main thread.
 */
internal suspend fun WebView.pageLines(): List<IntRange>? {
    val density = resources.displayMetrics.density
    repeat(FontRetries) {
        val json = evaluate("inkLines()") ?: return null
        if (json != "null") {
            return runCatching {
                val lines = JSONArray(json)
                val tops = IntArray(lines.length()) {
                    floor(lines.getJSONArray(it).getDouble(0) * density).toInt()
                }
                List(lines.length()) { index ->
                    val bottom = ceil(lines.getJSONArray(index).getDouble(1) * density).toInt()
                    // The script's lines do not overlap: rounding out to whole pixels must not
                    // make two of them overlap, or the page would take them as one.
                    val next = tops.getOrNull(index + 1)
                    tops[index] until (if (next != null) minOf(bottom, next) else bottom)
                }
            }.getOrNull()
        }
        delay(FontRetryDelayMillis)
    }
    return null
}

/** The result of [script] on the page, as JSON, or null if the page has no answer. */
private suspend fun WebView.evaluate(script: String): String? =
    suspendCancellableCoroutine { continuation ->
        evaluateJavascript(script) { result ->
            if (continuation.isActive) continuation.resume(result)
        }
    }

private const val FontRetries = 20
private const val FontRetryDelayMillis = 100L
