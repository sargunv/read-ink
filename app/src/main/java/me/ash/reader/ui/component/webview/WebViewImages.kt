package me.ash.reader.ui.component.webview

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.webkit.WebResourceResponse
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.SequenceInputStream

/**
 * Read Ink: keeps the WebView reader from playing animated images. An animated GIF, WebP or PNG
 * redraws its rectangle on every frame, which on e-ink is motion the app never asked for: it ghosts
 * and drains the battery. The native renderer gets the same through Coil, which has no animated
 * decoders ([me.ash.reader.infrastructure.di.ImageLoaderModule]).
 *
 * An image whose first bytes say it is animated is decoded to its first frame and served as a PNG;
 * any other image is streamed through unchanged.
 */
object WebViewImages {

    /** How far into an image to look for the marks of an animation. */
    private const val SNIFF_BYTES = 64 * 1024

    /** Images larger than this are passed through rather than decoded. */
    private const val MAX_DECODE_BYTES = 32 * 1024 * 1024

    /**
     * The response for an image fetched as [stream] with [contentType]: its first frame as a PNG
     * when it is animated, otherwise the image itself.
     */
    fun response(contentType: String?, stream: InputStream): WebResourceResponse {
        val input = BufferedInputStream(stream, SNIFF_BYTES)
        input.mark(SNIFF_BYTES)
        val head = input.readUpTo(SNIFF_BYTES)
        input.reset()
        if (!isAnimated(head)) return WebResourceResponse(contentType, null, input)
        val bytes = input.readUpTo(MAX_DECODE_BYTES)
        // If it can't be decoded, serve it whole: what was read, then the rest of the stream.
        val frame = firstFramePng(bytes)
            ?: return WebResourceResponse(
                contentType,
                null,
                SequenceInputStream(ByteArrayInputStream(bytes), input),
            )
        input.close()
        return WebResourceResponse("image/png", null, ByteArrayInputStream(frame))
    }

    /** Whether [head], the start of an image file, belongs to an animated GIF, WebP or PNG. */
    fun isAnimated(head: ByteArray): Boolean =
        isAnimatedGif(head) || isAnimatedWebp(head) || isAnimatedPng(head)

    /** A GIF with more than one image block. */
    private fun isAnimatedGif(head: ByteArray): Boolean {
        if (!head.startsWith("GIF8")) return false
        // A looping animation names its application extension near the start.
        if (head.contains("NETSCAPE2.0") || head.contains("ANIMEXTS1.0")) return true
        // Otherwise count the frames' graphic control extensions in what was read.
        var frames = 0
        for (i in 0 until head.size - 2) {
            if (head[i] == 0x21.toByte() && head[i + 1] == 0xF9.toByte() && head[i + 2] == 0x04.toByte()) {
                if (++frames > 1) return true
            }
        }
        return false
    }

    /** A WebP in the extended format with its animation flag set. */
    private fun isAnimatedWebp(head: ByteArray): Boolean =
        head.size > 20 &&
            head.startsWith("RIFF") &&
            head.regionEquals(8, "WEBPVP8X") &&
            (head[20].toInt() and 0x02) != 0

    /** A PNG with an animation control chunk (APNG) before its image data. */
    private fun isAnimatedPng(head: ByteArray): Boolean {
        if (head.size < 8 || head[0] != 0x89.toByte() || !head.regionEquals(1, "PNG")) return false
        var offset = 8
        while (offset + 8 <= head.size) {
            val length =
                ((head[offset].toInt() and 0xFF) shl 24) or
                    ((head[offset + 1].toInt() and 0xFF) shl 16) or
                    ((head[offset + 2].toInt() and 0xFF) shl 8) or
                    (head[offset + 3].toInt() and 0xFF)
            if (head.regionEquals(offset + 4, "acTL")) return true
            if (head.regionEquals(offset + 4, "IDAT") || length < 0) return false
            offset += 12 + length
        }
        return false
    }

    private fun firstFramePng(bytes: ByteArray): ByteArray? {
        val bitmap = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
            ?: return null
        return ByteArrayOutputStream().use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            bitmap.recycle()
            out.toByteArray()
        }
    }

    private fun InputStream.readUpTo(limit: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        while (out.size() < limit) {
            val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private fun ByteArray.startsWith(ascii: String): Boolean = regionEquals(0, ascii)

    private fun ByteArray.contains(ascii: String): Boolean =
        (0..size - ascii.length).any { regionEquals(it, ascii) }

    private fun ByteArray.regionEquals(offset: Int, ascii: String): Boolean =
        offset + ascii.length <= size &&
            ascii.indices.all { this[offset + it] == ascii[it].code.toByte() }
}
