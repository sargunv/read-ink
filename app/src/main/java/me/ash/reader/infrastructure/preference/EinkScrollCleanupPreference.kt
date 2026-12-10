package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.einkScrollCleanup
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: "Clean up after long scrolls". One full refresh once the panel is idle after a scroll of
 * more than a screen. On by default; ink only acts on it in Boox's app-scope Speed mode, so it
 * changes nothing in HD or on other devices. Apply it with
 * [me.ash.reader.ui.component.base.einkScrollCleanup].
 */
val LocalEinkScrollCleanup =
    compositionLocalOf<EinkScrollCleanupPreference> { EinkScrollCleanupPreference.default }

sealed class EinkScrollCleanupPreference(val value: Boolean) : Preference() {
    object ON : EinkScrollCleanupPreference(true)
    object OFF : EinkScrollCleanupPreference(false)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.einkScrollCleanup, value)
        }
    }

    companion object {

        val default = ON
        val values = listOf(ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[einkScrollCleanup]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}

operator fun EinkScrollCleanupPreference.not(): EinkScrollCleanupPreference =
    when (value) {
        true -> EinkScrollCleanupPreference.OFF
        false -> EinkScrollCleanupPreference.ON
    }
