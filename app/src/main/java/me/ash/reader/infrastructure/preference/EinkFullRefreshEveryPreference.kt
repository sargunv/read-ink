package me.ash.reader.infrastructure.preference

import android.content.Context
import androidx.compose.runtime.compositionLocalOf
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.DataStoreKey.Companion.einkFullRefreshEvery
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.put

/**
 * Read Ink: "Full refresh every N screens". The panel flashes once every [value] screens (a new
 * page or article); 0, the default, never does. Applied with
 * [me.ash.reader.ui.component.base.EinkFullRefreshEveryEffect].
 */
val LocalEinkFullRefreshEvery =
    compositionLocalOf<EinkFullRefreshEveryPreference> { EinkFullRefreshEveryPreference.default }

sealed class EinkFullRefreshEveryPreference(val value: Int) : Preference() {
    object Off : EinkFullRefreshEveryPreference(0)
    object Five : EinkFullRefreshEveryPreference(5)
    object Ten : EinkFullRefreshEveryPreference(10)
    object Twenty : EinkFullRefreshEveryPreference(20)

    override fun put(context: Context, scope: CoroutineScope) {
        scope.launch {
            context.dataStore.put(DataStoreKey.einkFullRefreshEvery, value)
        }
    }

    fun toDesc(context: Context): String =
        when (this) {
            Off -> context.getString(R.string.read_ink_off)
            else -> context.resources.getQuantityString(R.plurals.read_ink_screens, value, value)
        }

    companion object {

        val default = Off
        val values = listOf(Off, Five, Ten, Twenty)

        fun fromPreferences(preferences: Preferences) =
            when (preferences[DataStoreKey.keys[einkFullRefreshEvery]?.key as Preferences.Key<Int>]) {
                5 -> Five
                10 -> Ten
                20 -> Twenty
                else -> default
            }
    }
}
