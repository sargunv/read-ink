package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.einkVolumeKeys
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: "Turn pages with volume keys" (Paper section 4.18). On by default: volume down turns
 * to the next page, volume up to the previous one, in lists and the reader. The app theme passes it
 * to ink as [dev.sargunv.ink.PagingPolicy.volumeKeys].
 */
val LocalEinkVolumeKeys =
    compositionLocalOf<EinkVolumeKeysPreference> { EinkVolumeKeysPreference.default }

sealed class EinkVolumeKeysPreference(val value: Boolean) : Preference() {
    object ON : EinkVolumeKeysPreference(true)
    object OFF : EinkVolumeKeysPreference(false)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.einkVolumeKeys, value)
        }
    }

    companion object {

        val default = ON
        val values = listOf(ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[einkVolumeKeys]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}

operator fun EinkVolumeKeysPreference.not(): EinkVolumeKeysPreference =
    when (value) {
        true -> EinkVolumeKeysPreference.OFF
        false -> EinkVolumeKeysPreference.ON
    }
