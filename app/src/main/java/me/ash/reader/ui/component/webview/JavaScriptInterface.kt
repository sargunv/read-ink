package me.ash.reader.ui.component.webview

import android.webkit.JavascriptInterface

interface JavaScriptInterface {

    @JavascriptInterface
    fun onImgTagClick(imgUrl: String?, alt: String?)

    /**
     * Read Ink: a tap on the page that did not land on a link, an image or a video, at
     * [xFraction] of the page's width.
     */
    @JavascriptInterface
    fun onPageTap(xFraction: Float)

    companion object {

        const val NAME = "JavaScriptInterface"
    }
}
