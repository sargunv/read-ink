package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.readingHyphenation
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: whether article text is hyphenated. On by default, as Paper sets articles.
 */
val LocalReadingHyphenation =
    compositionLocalOf<ReadingHyphenationPreference> { ReadingHyphenationPreference.default }

sealed class ReadingHyphenationPreference(val value: Boolean) : Preference() {
    object ON : ReadingHyphenationPreference(true)
    object OFF : ReadingHyphenationPreference(false)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.readingHyphenation, value)
        }
    }

    companion object {

        val default = ON
        val values = listOf(ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[readingHyphenation]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}

operator fun ReadingHyphenationPreference.not(): ReadingHyphenationPreference =
    when (value) {
        true -> ReadingHyphenationPreference.OFF
        false -> ReadingHyphenationPreference.ON
    }
