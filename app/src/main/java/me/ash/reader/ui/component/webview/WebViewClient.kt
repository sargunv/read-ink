package me.ash.reader.ui.component.webview

import android.content.Context
import android.net.http.SslError
import android.util.Log
import android.webkit.SslErrorHandler
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.core.net.toUri
import androidx.webkit.WebViewAssetLoader
import dev.sargunv.ink.InkWebFonts
import me.ash.reader.ui.ext.isUrl
import java.io.DataInputStream
import java.net.HttpURLConnection
import java.net.URI

class WebViewClient(
    private val context: Context,
    private val refererDomain: String?,
    private val onOpenLink: (url: String) -> Unit,
    private val onPageVisible: () -> Unit = {},
) : WebViewClient() {

    /**
     * Read Ink: serves ink's bundled fonts to the page at [WebViewStyle.FONT_URL_PREFIX], so the
     * article is set in the same files as the native reader. The page has no origin of its own, so
     * the fonts are served to any origin.
     */
    private val fontLoader =
        WebViewAssetLoader.Builder()
            .addPathHandler(FONT_PATH) { path ->
                InkWebFonts.open(context, path)?.let { stream ->
                    WebResourceResponse(InkWebFonts.MimeType, null, stream).apply {
                        responseHeaders = mapOf("Access-Control-Allow-Origin" to "*")
                    }
                }
            }
            .build()

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?,
    ): WebResourceResponse? {
        val url = request?.url?.toString()
        if (url != null && url.startsWith(WebViewStyle.FONT_URL_PREFIX)) {
            return fontLoader.shouldInterceptRequest(url.toUri())
        } else if (url != null && url.isUrl() && request.isImage()) {
            // Read Ink: images are fetched here so an animated one shows its first frame only.
            try {
                var connection = URI.create(url).toURL().openConnection() as HttpURLConnection
                if (connection.responseCode == 403) {
                    connection.disconnect()
                    connection = URI.create(url).toURL().openConnection() as HttpURLConnection
                    connection.setRequestProperty("Referer", refererDomain)
                }
                if (connection.responseCode in 200..299) {
                    return WebViewImages.response(connection.contentType, connection.inputStream)
                }
                connection.disconnect()
            } catch (e: Exception) {
                Log.e("RLog", "shouldInterceptRequest image url: $e")
            }
        } else if (url != null && url.isUrl()) {
            try {
                var connection = URI.create(url).toURL().openConnection() as HttpURLConnection
                if (connection.responseCode == 403) {
                    connection.disconnect()
                    connection = URI.create(url).toURL().openConnection() as HttpURLConnection
                    connection.setRequestProperty("Referer", refererDomain)
                    val inputStream = DataInputStream(connection.inputStream)
                    return WebResourceResponse(connection.contentType, "UTF-8", inputStream)
                }
            } catch (e: Exception) {
                Log.e("RLog", "shouldInterceptRequest url: $e")
            }
        }
        return super.shouldInterceptRequest(view, request)
    }

    /** Read Ink: the loaded page has drawn, for the opt-in "Full refresh every N screens". */
    override fun onPageCommitVisible(view: WebView?, url: String?) {
        super.onPageCommitVisible(view, url)
        onPageVisible()
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        super.onPageFinished(view, url)
        view!!.evaluateJavascript(OnImgClickScript, null)
    }

    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        if (null == request?.url) return false
        val url = request.url.toString()
        if (url.isNotEmpty()) onOpenLink(url)
        return true
    }

    override fun onReceivedError(
        view: WebView?,
        request: WebResourceRequest?,
        error: WebResourceError?,
    ) {
        super.onReceivedError(view, request, error)
        Log.e("RLog", "RYWebView onReceivedError: $error")
    }

    override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
        handler?.cancel()
    }

    /** Read Ink: whether the page asked for this as an image (an `img`, say). */
    private fun WebResourceRequest.isImage(): Boolean =
        requestHeaders?.entries?.any { (name, value) ->
            name.equals("Accept", ignoreCase = true) && value.startsWith("image/")
        } == true

    companion object {
        /** The path of [WebViewStyle.FONT_URL_PREFIX] on the asset loader's domain. */
        private const val FONT_PATH = "/ink/fonts/"

        private const val OnImgClickScript = """
            javascript:(function() {
                var imgs = document.getElementsByTagName("img");
                for(var i = 0; i < imgs.length; i++){
                    imgs[i].pos = i;
                    imgs[i].onclick = function(event) {
                        event.preventDefault();
                        window.${JavaScriptInterface.NAME}.onImgTagClick(this.src, this.alt);
                    }
                }
            })()
            """
    }
}
