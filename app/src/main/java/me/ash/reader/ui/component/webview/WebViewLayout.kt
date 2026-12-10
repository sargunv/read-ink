package me.ash.reader.ui.component.webview

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.webkit.JavascriptInterface
import android.webkit.WebView

object WebViewLayout {

    /**
     * The article's WebView. Read Ink: the page sets its own faces (ink's bundled fonts, see
     * [WebViewStyle]) and its own light or dark colors, so the WebView's algorithmic darkening is
     * off, and its JavaScript callbacks run on the main thread.
     */
    @SuppressLint("SetJavaScriptEnabled")
    fun get(
        context: Context,
        webViewClient: WebViewClient,
        onImageClick: ((imgUrl: String, altText: String) -> Unit)? = null,
        onPageTap: ((xFraction: Float) -> Unit)? = null,
    ) =
        WebView(context).apply {
            this.webViewClient = webViewClient
            scrollBarSize = 0
            isHorizontalScrollBarEnabled = false
            isVerticalScrollBarEnabled = false
            overScrollMode = WebView.OVER_SCROLL_NEVER
            setBackgroundColor(Color.TRANSPARENT)
            val view = this
            with(this.settings) {
                domStorageEnabled = true
                javaScriptEnabled = true
                addJavascriptInterface(
                    object : JavaScriptInterface {
                        @JavascriptInterface
                        override fun onImgTagClick(imgUrl: String?, alt: String?) {
                            if (onImageClick != null && imgUrl != null) {
                                view.post { onImageClick.invoke(imgUrl, alt ?: "") }
                            }
                        }

                        @JavascriptInterface
                        override fun onPageTap(xFraction: Float) {
                            if (onPageTap != null) view.post { onPageTap.invoke(xFraction) }
                        }
                    },
                    JavaScriptInterface.NAME,
                )
                setSupportZoom(false)
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    isAlgorithmicDarkeningAllowed = false
                }
            }
        }
}
