package me.ash.reader.ui.component.base

import android.content.Context
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import dev.sargunv.ink.FullRefreshEveryEffect
import dev.sargunv.ink.InkRefreshMode
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.cleanUpAfterLongScroll
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.EinkScrollCleanupPreference
import me.ash.reader.infrastructure.preference.LocalEinkFullRefreshEvery
import me.ash.reader.infrastructure.preference.LocalEinkScrollCleanup

/**
 * Applies the "Clean up after long scrolls" setting to a scrollable: one full refresh once the
 * panel is idle after the user scrolls it by more than its own size. Ink only acts in Boox's
 * app-scope Speed mode, so this does nothing in HD or on other devices.
 *
 * Apply it to the scrollable itself (the `LazyColumn`, or the element with `verticalScroll`):
 * ```
 * LazyColumn(modifier = Modifier.einkScrollCleanup(listState), state = listState) { ... }
 * ```
 */
@Composable
fun Modifier.einkScrollCleanup(state: ScrollableState): Modifier =
    cleanUpAfterLongScroll(state, enabled = LocalEinkScrollCleanup.current.value)

/**
 * Applies the "Full refresh every N screens" setting: each time [screenKey] changes (a new page, a
 * new article), a screen is counted, and every Nth one the panel flashes once after it has drawn.
 * Off by default. The app keeps one, in [me.ash.reader.ui.page.nav3.AppEntry], keyed on the top of
 * the back stack and what that entry shows inside itself (the list, or an article once drawn), so
 * every kind of screen change counts toward the same N. Don't add another.
 */
@Composable
fun EinkFullRefreshEveryEffect(screenKey: Any?) {
    FullRefreshEveryEffect(screens = LocalEinkFullRefreshEvery.current.value, screenKey = screenKey)
}

/**
 * The panel's current Boox refresh mode, or null until it has been read. It is read again each
 * time the screen resumes, since the user may have changed it in E-ink Center meanwhile. Off Boox
 * devices it is [InkRefreshMode.Unknown].
 */
@Composable
fun rememberInkRefreshMode(): InkRefreshMode? {
    val display = LocalInkDisplay.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mode by remember { mutableStateOf<InkRefreshMode?>(null) }
    LaunchedEffect(display, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) { mode = display.refreshMode() }
    }
    return mode
}

/**
 * A short name for [mode] ("Speed mode"), for the E-ink display row on the settings page and the
 * mode row on the E-ink display page.
 */
fun InkRefreshMode.toName(context: Context): String =
    context.getString(
        when (this) {
            InkRefreshMode.Standard -> R.string.read_ink_mode_standard
            InkRefreshMode.Speed -> R.string.read_ink_mode_speed
            InkRefreshMode.SystemSpeed -> R.string.read_ink_mode_system_speed
            InkRefreshMode.Unknown -> R.string.read_ink_mode_unknown
        }
    )

/**
 * The live description of the E-ink display settings for the settings page's row: the refresh mode,
 * and whether long scrolls are cleaned up there ("Speed mode, cleans up after long scrolls").
 */
@Composable
fun einkDisplaySummary(): String {
    val context = LocalContext.current
    val isEink = LocalInkDisplay.current.isEink
    val mode = rememberInkRefreshMode()
    val cleanUp = LocalEinkScrollCleanup.current == EinkScrollCleanupPreference.ON
    return when {
        !isEink -> context.getString(R.string.read_ink_display_not_eink_short)
        mode == null -> ""
        mode == InkRefreshMode.Speed && cleanUp ->
            context.getString(R.string.read_ink_display_summary_cleanup, mode.toName(context))
        else -> mode.toName(context)
    }
}
