package me.ash.reader.ui.ext

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.ui.text.font.FontFamily
import dev.sargunv.ink.legacy.InkTypography
import me.ash.reader.ui.theme.SystemTypography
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

        fun loadBasicTypography(ctx: Context): InkTypography = loadTypography(ctx, FontType.BasicFont)

        fun loadReadingTypography(ctx: Context): InkTypography = loadTypography(ctx, FontType.ReadingFont)

        private var basicTypography: InkTypography? = null
        private var readingTypography: InkTypography? = null

        private fun createFontFamily(ctx: Context, type: FontType): FontFamily =
            File(type.toPath(ctx)).takeIf { it.exists() }
                ?.run { FontFamily(Typeface.createFromFile(this)) } ?: FontFamily.Default

        private fun createTypography(fontFamily: FontFamily): InkTypography =
            SystemTypography.withFontFamily(fontFamily)

        private fun loadTypography(ctx: Context, type: FontType): InkTypography =
            when (type) {
                FontType.BasicFont -> basicTypography ?: createTypography(createFontFamily(ctx, type))
                    .also { basicTypography = it }

                FontType.ReadingFont -> readingTypography ?: createTypography(createFontFamily(ctx, type))
                    .also { readingTypography = it }
            }
    }
}
