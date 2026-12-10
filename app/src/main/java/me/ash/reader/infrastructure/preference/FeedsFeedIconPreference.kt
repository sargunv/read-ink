package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.feedsFeedIcon
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: whether the feeds home shows each feed's favicon before its name. Off by default: the
 * contents list is names and counts.
 */
val LocalFeedsFeedIcon =
    compositionLocalOf<FeedsFeedIconPreference> { FeedsFeedIconPreference.default }

sealed class FeedsFeedIconPreference(val value: Boolean) : Preference() {
    object ON : FeedsFeedIconPreference(true)
    object OFF : FeedsFeedIconPreference(false)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.feedsFeedIcon, value)
        }
    }

    companion object {

        val default = OFF
        val values = listOf(ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[feedsFeedIcon]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}

operator fun FeedsFeedIconPreference.not(): FeedsFeedIconPreference =
    when (value) {
        true -> FeedsFeedIconPreference.OFF
        false -> FeedsFeedIconPreference.ON
    }
