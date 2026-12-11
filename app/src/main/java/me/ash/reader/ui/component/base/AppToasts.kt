package me.ash.reader.ui.component.base

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import dev.sargunv.ink.ToastDefaults
import dev.sargunv.ink.ToastHost
import dev.sargunv.ink.ToastHostState
import java.util.concurrent.atomic.AtomicInteger

/**
 * The app's toasts: Paper's [dev.sargunv.ink.Toast], a bordered strip at the bottom of the screen
 * that stays at least 5 s, shown by the activity in front through [AppToastHost].
 *
 * [me.ash.reader.ui.ext.showToast] goes through here, so code with only a [android.content.Context]
 * (view models, services) gets the same toast. When no activity with an [AppToastHost] is showing,
 * [show] returns false and the caller falls back to the system toast. The host state is a plain
 * object with no reference to any activity, so nothing leaks.
 *
 * For a toast with an action ("Marked 48 articles as read · Undo"), call [show] with an
 * `actionLabel` and `onAction`.
 */
object AppToasts {
    /** How long a long toast stays. */
    const val LongDurationMillis: Long = 8_000

    val hostState: ToastHostState = ToastHostState()

    private val startedHosts = AtomicInteger(0)

    /** Whether an activity with an [AppToastHost] is started, so a toast would be seen. */
    val hasHost: Boolean
        get() = startedHosts.get() > 0

    /**
     * Shows [message] in the app's toast, replacing any toast showing now, and returns true; returns
     * false, showing nothing, when no [AppToastHost] is on screen. Safe to call from any thread.
     */
    fun show(
        message: String,
        long: Boolean = false,
        actionLabel: String? = null,
        onAction: (() -> Unit)? = null,
    ): Boolean {
        if (!hasHost) return false
        hostState.show(
            message = message,
            actionLabel = actionLabel,
            durationMillis = if (long) LongDurationMillis else ToastDefaults.MinDurationMillis,
            onAction = onAction,
        )
        return true
    }

    internal fun onHostStarted() {
        startedHosts.incrementAndGet()
    }

    internal fun onHostStopped() {
        startedHosts.decrementAndGet()
    }
}

/**
 * Shows [AppToasts] in this activity while it is started. Place it once, inside the app theme, next
 * to the activity's content.
 */
@Composable
fun AppToastHost() {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        var counted = false
        val observer = LifecycleEventObserver { _, _ ->
            val started = lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
            if (started != counted) {
                counted = started
                if (started) AppToasts.onHostStarted() else AppToasts.onHostStopped()
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (counted) AppToasts.onHostStopped()
        }
    }
    ToastHost(AppToasts.hostState)
}
