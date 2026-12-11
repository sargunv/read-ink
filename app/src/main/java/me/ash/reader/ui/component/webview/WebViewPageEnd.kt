package me.ash.reader.ui.component.webview

import android.webkit.WebView
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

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
            val css = evaluate(view, script) ?: return null
            if (css >= 0f) return css * density
            delay(FontRetryDelayMillis)
        }
        return null
    }

    private suspend fun evaluate(view: WebView, script: String): Float? =
        suspendCancellableCoroutine { continuation ->
            view.evaluateJavascript(script) { result ->
                if (continuation.isActive) continuation.resume(result?.toFloatOrNull())
            }
        }

    private companion object {
        const val FontRetries = 20
        const val FontRetryDelayMillis = 100L
    }
}
