package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.text.font.FontFamily
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import dev.sargunv.ink.InkFonts
import me.ash.reader.R
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.readingFonts
import me.ash.reader.ui.ext.ExternalFonts
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put
import me.ash.reader.ui.ext.restart
import me.ash.reader.ui.theme.GoogleSansFontFamily

val LocalReadingFonts =
    compositionLocalOf<ReadingFontsPreference> { ReadingFontsPreference.default }

/**
 * The reading face. Read Ink offers Paper's three bundled reading faces ([Literata], [SourceSerif]
 * and [AtkinsonHyperlegible]); upstream's options stay defined so their stored values and call
 * sites keep working, but they are no longer offered, and a stored upstream value reads as the
 * default.
 */
sealed class ReadingFontsPreference(val value: Int) : Preference() {
    object Literata : ReadingFontsPreference(7)

    object SourceSerif : ReadingFontsPreference(8)

    object AtkinsonHyperlegible : ReadingFontsPreference(9)

    object GoogleSans : ReadingFontsPreference(6)

    object System : ReadingFontsPreference(0)

    object Serif : ReadingFontsPreference(1)

    object SansSerif : ReadingFontsPreference(2)

    object Monospace : ReadingFontsPreference(3)

    object Cursive : ReadingFontsPreference(4)

    object External : ReadingFontsPreference(5)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.readingFonts, value)
            if (this@ReadingFontsPreference == External) {
                context.restart()
            }
        }
    }

    fun toDesc(context: Context): String =
        when (this) {
            Literata -> "Literata"
            SourceSerif -> "Source Serif"
            AtkinsonHyperlegible -> "Atkinson Hyperlegible"
            GoogleSans -> context.getString(R.string.google_sans)
            System -> context.getString(R.string.system_default)
            Serif -> "Serif"
            SansSerif -> "Sans-Serif"
            Monospace -> "Monospace"
            Cursive -> "Cursive"
            External -> context.getString(R.string.external_fonts)
        }

    fun asFontFamily(context: Context): FontFamily =
        when (this) {
            Literata -> InkFonts.Literata
            SourceSerif -> InkFonts.SourceSerif4
            AtkinsonHyperlegible -> InkFonts.AtkinsonHyperlegibleNext
            GoogleSans -> GoogleSansFontFamily
            System -> FontFamily.Default
            Serif -> FontFamily.Serif
            SansSerif -> FontFamily.SansSerif
            Monospace -> FontFamily.Monospace
            Cursive -> FontFamily.Cursive
            External ->
                ExternalFonts.loadReadingTypography(context).displayLarge.fontFamily
                    ?: FontFamily.Default
        }

    /**
     * The face for display sizes (the article title): Literata's display optical size, or the face
     * itself for faces without optical sizes.
     */
    fun asDisplayFontFamily(context: Context): FontFamily =
        when (this) {
            Literata -> InkFonts.LiterataDisplay
            else -> asFontFamily(context)
        }

    companion object {

        val default = Literata
        val values = listOf(Literata, SourceSerif, AtkinsonHyperlegible)

        fun fromPreferences(preferences: Preferences): ReadingFontsPreference =
            when (preferences[DataStoreKey.keys[readingFonts]?.key as Preferences.Key<Int>]) {
                7 -> Literata
                8 -> SourceSerif
                9 -> AtkinsonHyperlegible
                else -> default
            }
    }
}
