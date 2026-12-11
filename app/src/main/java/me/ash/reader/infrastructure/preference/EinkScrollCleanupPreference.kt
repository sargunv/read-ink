package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import dev.sargunv.ink.InkRefreshMode
import dev.sargunv.ink.LongScrollCleanup
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.einkScrollCleanup
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: "Clean up after long scrolls". One full refresh once the panel is idle after a scroll of
 * more than a screen. Until the user sets it ([DEFAULT]) it follows Paper's default: on in Boox's
 * app-scope Speed mode, off in every other mode. Once set, [ON] and [OFF] apply in every mode. It
 * changes nothing on other devices. Apply it with
 * [me.ash.reader.ui.component.base.einkScrollCleanup].
 */
val LocalEinkScrollCleanup =
    compositionLocalOf<EinkScrollCleanupPreference> { EinkScrollCleanupPreference.default }

sealed class EinkScrollCleanupPreference(val value: Boolean?) : Preference() {
    object DEFAULT : EinkScrollCleanupPreference(null)
    object ON : EinkScrollCleanupPreference(true)
    object OFF : EinkScrollCleanupPreference(false)

    /** When ink cleans up, for [dev.sargunv.ink.cleanUpAfterLongScroll]. */
    val cleanup: LongScrollCleanup
        get() = when (value) {
            null -> LongScrollCleanup.InSpeedMode
            true -> LongScrollCleanup.Always
            false -> LongScrollCleanup.Off
        }

    /** Whether it cleans up in [mode]. */
    fun isOnIn(mode: InkRefreshMode?): Boolean = value ?: (mode == InkRefreshMode.Speed)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            when (value) {
                null -> context.dataStore.edit { it.remove(booleanPreferencesKey(einkScrollCleanup)) }
                else -> context.dataStore.put(DataStoreKey.einkScrollCleanup, value)
            }
        }
    }

    companion object {

        val default = DEFAULT
        val values = listOf(DEFAULT, ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[einkScrollCleanup]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}
