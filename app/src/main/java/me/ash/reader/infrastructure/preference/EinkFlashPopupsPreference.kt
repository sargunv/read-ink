package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.einkFlashPopups
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: the "Flash new popups once" experiment. Each new menu, dialog or toast gets one full
 * refresh limited to its own window once it has drawn. Off by default; the app theme passes it to
 * ink as [dev.sargunv.ink.PopupPolicy.flashOnShow].
 */
val LocalEinkFlashPopups =
    compositionLocalOf<EinkFlashPopupsPreference> { EinkFlashPopupsPreference.default }

sealed class EinkFlashPopupsPreference(val value: Boolean) : Preference() {
    object ON : EinkFlashPopupsPreference(true)
    object OFF : EinkFlashPopupsPreference(false)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.einkFlashPopups, value)
        }
    }

    companion object {

        val default = OFF
        val values = listOf(ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[einkFlashPopups]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}

operator fun EinkFlashPopupsPreference.not(): EinkFlashPopupsPreference =
    when (value) {
        true -> EinkFlashPopupsPreference.OFF
        false -> EinkFlashPopupsPreference.ON
    }
