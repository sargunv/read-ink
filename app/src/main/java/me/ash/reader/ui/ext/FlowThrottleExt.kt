package me.ash.reader.ui.ext

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flow

/**
 * Read Ink: emits the first value at once, then at most one value every [periodMillis], always
 * the latest. Counts and status lines go through this so they redraw on the e-ink panel at most
 * once a second (Paper, section 7), however fast a sync writes to the database. The last value
 * is always delivered.
 */
fun <T> Flow<T>.throttleLatest(periodMillis: Long): Flow<T> = flow {
    this@throttleLatest.conflate().collect { value ->
        emit(value)
        delay(periodMillis)
    }
}
