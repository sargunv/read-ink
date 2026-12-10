package dev.sargunv.ink

import androidx.compose.runtime.Composable
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.StaticDialogWindow

/**
 * A window above the app for custom content, with ink's e-ink window behavior: it appears and
 * disappears without animation and without dimming the screen behind it, its system bars follow the
 * theme, and scrolling inside it uses fast mode like the main window. Use it instead of Compose's
 * own `Dialog`, which has none of this.
 *
 * [content] is placed as is; give it a background and border, for example with a [Surface]. For a
 * dialog card with a title and buttons, use [AlertDialog].
 *
 * @param onDismissRequest called when the user asks to close the window, by pressing back or
 *   tapping outside of it (see [properties]).
 * @param properties platform dialog options. Set `usePlatformDefaultWidth = false` for a
 *   full-screen window.
 * @param transient whether this is short-lived UI over the app, such as a prompt or picker. Like
 *   Onyx's own dialogs, the panel's REGAL waveform is off while a transient window shows. Pass
 *   false for windows that are content in their own right, such as a full-screen image viewer, so
 *   they draw with the normal waveform.
 * @param content the window content.
 */
@Composable
public fun Dialog(
  onDismissRequest: () -> Unit,
  properties: DialogProperties = DialogProperties(),
  transient: Boolean = true,
  content: @Composable () -> Unit,
) {
  androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest, properties = properties) {
    StaticDialogWindow()
    InkWindow(transientKind = if (transient) "dialog" else null, content = content)
  }
}
