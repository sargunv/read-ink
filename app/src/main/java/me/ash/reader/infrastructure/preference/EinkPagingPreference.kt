package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.einkPaging
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: "Turn pages instead of scrolling" (Paper section 4.18). On by default: lists and the
 * reader move a page at a time, with a page count in the list footer. Off, they scroll
 * continuously. The app theme passes it to ink as [dev.sargunv.ink.PagingPolicy.paged].
 */
val LocalEinkPaging =
    compositionLocalOf<EinkPagingPreference> { EinkPagingPreference.default }

sealed class EinkPagingPreference(val value: Boolean) : Preference() {
    object ON : EinkPagingPreference(true)
    object OFF : EinkPagingPreference(false)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.einkPaging, value)
        }
    }

    companion object {

        val default = ON
        val values = listOf(ON, OFF)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[einkPaging]?.key as Preferences.Key<Boolean>]) {
                true -> ON
                false -> OFF
                else -> default
            }
    }
}

operator fun EinkPagingPreference.not(): EinkPagingPreference =
    when (value) {
        true -> EinkPagingPreference.OFF
        false -> EinkPagingPreference.ON
    }
