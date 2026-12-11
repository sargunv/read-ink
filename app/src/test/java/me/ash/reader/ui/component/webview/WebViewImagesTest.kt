package me.ash.reader.ui.component.webview

import java.io.ByteArrayOutputStream
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WebViewImagesTest {

    @Test
    fun animatedGifIsAnimated() {
        assertTrue(WebViewImages.isAnimated(gif(frames = 2, loop = true)))
        assertTrue(WebViewImages.isAnimated(gif(frames = 2, loop = false)))
    }

    @Test
    fun stillGifIsNotAnimated() {
        assertFalse(WebViewImages.isAnimated(gif(frames = 1, loop = false)))
    }

    @Test
    fun animatedWebpIsAnimated() {
        assertTrue(WebViewImages.isAnimated(webpVp8x(flags = 0x02)))
        assertFalse(WebViewImages.isAnimated(webpVp8x(flags = 0x10)))
    }

    @Test
    fun apngIsAnimated() {
        assertTrue(WebViewImages.isAnimated(png(listOf("IHDR", "acTL", "IDAT"))))
        assertFalse(WebViewImages.isAnimated(png(listOf("IHDR", "IDAT", "acTL"))))
    }

    @Test
    fun otherBytesAreNotAnimated() {
        assertFalse(WebViewImages.isAnimated(byteArrayOf()))
        assertFalse(WebViewImages.isAnimated("<svg></svg>".toByteArray()))
    }

    /** A 1x1 GIF with [frames] frames, each led by a graphic control extension. */
    private fun gif(frames: Int, loop: Boolean): ByteArray =
        ByteArrayOutputStream().apply {
            write("GIF89a".toByteArray())
            write(byteArrayOf(1, 0, 1, 0, 0x80.toByte(), 0, 0)) // screen, 2-color table
            write(byteArrayOf(0, 0, 0, -1, -1, -1))
            if (loop) {
                write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
                write("NETSCAPE2.0".toByteArray())
                write(byteArrayOf(3, 1, 0, 0, 0))
            }
            repeat(frames) {
                write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0, 10, 0, 0, 0))
                write(byteArrayOf(0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0))
                write(byteArrayOf(2, 2, 0x44, 0x01, 0))
            }
            write(0x3B)
        }.toByteArray()

    private fun webpVp8x(flags: Int): ByteArray =
        "RIFF".toByteArray() + byteArrayOf(30, 0, 0, 0) + "WEBPVP8X".toByteArray() +
            byteArrayOf(10, 0, 0, 0, flags.toByte(), 0, 0, 0, 0, 0, 0, 0, 0, 0)

    private fun png(chunks: List<String>): ByteArray =
        ByteArrayOutputStream().apply {
            write(byteArrayOf(0x89.toByte(), 'P'.code.toByte(), 'N'.code.toByte(), 'G'.code.toByte(), 13, 10, 26, 10))
            for (chunk in chunks) {
                write(byteArrayOf(0, 0, 0, 4))
                write(chunk.toByteArray())
                write(byteArrayOf(0, 0, 0, 0)) // data
                write(byteArrayOf(0, 0, 0, 0)) // crc
            }
        }.toByteArray()
}
