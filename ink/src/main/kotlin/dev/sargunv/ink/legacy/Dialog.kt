package dev.sargunv.ink.legacy

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.StaticDialogWindow

/**
 * A window above the app for custom content, with ink's e-ink window behavior: it appears and
 * disappears without animation and without dimming the screen behind it, so the panel redraws only
 * the region it covers, and its system bars follow the theme. Use it instead of Compose's own
 * `Dialog`, which animates and dims the whole screen.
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
  InkDialogWindow(
    onDismissRequest = onDismissRequest,
    properties = properties,
    transientKind = if (transient) "dialog" else null,
    content = content,
  )
}

/**
 * The platform dialog window behind [Dialog], [BasicAlertDialog] and [ModalBottomSheet], set up
 * with [StaticDialogWindow] and [InkWindow].
 *
 * @param transientKind for transient windows, a name for logs (see [InkWindow]); null otherwise.
 */
@Composable
internal fun InkDialogWindow(
  onDismissRequest: () -> Unit,
  properties: DialogProperties,
  transientKind: String?,
  content: @Composable () -> Unit,
) {
  androidx.compose.ui.window.Dialog(onDismissRequest = onDismissRequest, properties = properties) {
    StaticDialogWindow()
    InkWindow(transientKind = transientKind, content = content)
  }
}

/**
 * [properties] for a window that covers the whole screen and lays out its content itself, around
 * the system bars and the keyboard.
 */
internal fun fullScreenDialogProperties(properties: DialogProperties): DialogProperties =
  DialogProperties(
    dismissOnBackPress = properties.dismissOnBackPress,
    dismissOnClickOutside = properties.dismissOnClickOutside,
    securePolicy = properties.securePolicy,
    usePlatformDefaultWidth = false,
    decorFitsSystemWindows = false,
  )

/**
 * Fills its parent and calls [onDismiss] when tapped: the area around a dialog card or above a
 * sheet in a full-screen window. Place it under the card as a sibling, not as its parent, so taps
 * on the card itself (even on plain text) never reach it.
 */
@Composable
internal fun DismissArea(label: String, onDismiss: () -> Unit) {
  val currentDismiss by rememberUpdatedState(onDismiss)
  Spacer(
    Modifier.fillMaxSize()
      .pointerInput(Unit) { detectTapGestures { currentDismiss() } }
      .semantics {
        contentDescription = label
        onClick {
          currentDismiss()
          true
        }
      },
  )
}
