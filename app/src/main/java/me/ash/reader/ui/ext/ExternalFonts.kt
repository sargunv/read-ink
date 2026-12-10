package me.ash.reader.ui.ext

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import java.io.File

class ExternalFonts(
    private val ctx: Context,
    private val uri: Uri,
    private val type: FontType,
) {

    enum class FontType(val value: String) {
        BasicFont("basic_font.ttf"),
        ReadingFont("reading_font.ttf"),
        ;

        fun toPath(ctx: Context): String = ctx.filesDir.absolutePath + File.separator + value
    }

    private lateinit var fontByteArray: ByteArray

    init {
        ctx.contentResolver.openInputStream(uri)?.use { inputStream ->
            fontByteArray = inputStream.readBytes()
            // File(inputStream.readString()).let {
            //     if (!it.exists()) throw IllegalArgumentException("Invalid path")
            //     if (!it.isFile) throw IllegalArgumentException("Invalid path")
            //     if (it.extension.lowercase() != "ttf") throw IllegalArgumentException("Only *.ttf fonts are supported")
            //     fontByteArray = it
            // }
        }
    }

    fun copyToInternalStorage() {
        File(type.toPath(ctx)).let {
            if (it.exists()) it.delete()
            if (it.createNewFile()) it.writeBytes(fontByteArray)
        }
    }

    companion object {

        fun loadBasicFontFamily(ctx: Context): FontFamily = loadFontFamily(ctx, FontType.BasicFont)

        fun loadReadingFontFamily(ctx: Context): FontFamily = loadFontFamily(ctx, FontType.ReadingFont)

        private var basicFontFamily: FontFamily? = null
        private var readingFontFamily: FontFamily? = null

        private fun createFontFamily(ctx: Context, type: FontType): FontFamily =
            File(type.toPath(ctx)).takeIf { it.exists() }
                ?.run { FontFamily(Typeface.createFromFile(this)) } ?: FontFamily.Default

        private fun loadFontFamily(ctx: Context, type: FontType): FontFamily =
            when (type) {
                FontType.BasicFont -> basicFontFamily ?: createFontFamily(ctx, type)
                    .also { basicFontFamily = it }

                FontType.ReadingFont -> readingFontFamily ?: createFontFamily(ctx, type)
                    .also { readingFontFamily = it }
            }
    }
}
