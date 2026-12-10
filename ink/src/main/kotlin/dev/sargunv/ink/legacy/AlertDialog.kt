package dev.sargunv.ink.legacy

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.R

/** Defaults for [AlertDialog]. */
public object AlertDialogDefaults {
  /** The minimum width of the dialog card. */
  public val MinWidth: Dp = 280.dp

  /** The maximum width of the dialog card. */
  public val MaxWidth: Dp = 560.dp

  /** The least space between the dialog card and the window edges, system bars or keyboard. */
  public val WindowMargin: Dp = 24.dp

  /** The default shape. */
  public val shape: Shape
    @Composable get() = InkTheme.shapes.extraLarge

  /** The default border: a 2 dp outline instead of a shadow and scrim. */
  @Composable public fun border(): BorderStroke = BorderStroke(2.dp, InkTheme.colors.outline)
}

/**
 * A transient [Dialog] for custom dialog content: no animation or dimmed backdrop, and REGAL off
 * while it is showing, as with Onyx's own dialogs.
 *
 * Every dialog has the same width: the window width less [AlertDialogDefaults.WindowMargin] on each
 * side, up to [AlertDialogDefaults.MaxWidth]. Its height is limited to the space left by the system
 * bars and the keyboard, less the same margin, so a dialog with a text field stays fully visible
 * while typing; give tall content a scrollable part that can shrink.
 *
 * [content] is placed as is, centered in that space; give it a background and border, for example
 * with a [Surface]. For a full-screen window that is not a prompt, such as an image viewer, use
 * [Dialog] with `transient = false`.
 *
 * @param onDismissRequest called when the user asks to close the dialog, by pressing back or
 *   tapping outside of it (see [properties]).
 * @param modifier the [Modifier] for the dialog content.
 * @param properties dialog options. `usePlatformDefaultWidth` and `decorFitsSystemWindows` are
 *   ignored: the dialog sizes itself as described above.
 * @param content the dialog content.
 */
@Composable
public fun BasicAlertDialog(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  properties: DialogProperties = DialogProperties(),
  content: @Composable () -> Unit,
) {
  // The window covers the screen so the dialog can keep clear of the bars and the keyboard itself;
  // a platform-sized window does not shrink its content to fit when the keyboard opens.
  InkDialogWindow(
    onDismissRequest = onDismissRequest,
    properties = fullScreenDialogProperties(properties),
    transientKind = "dialog",
  ) {
    Box(Modifier.fillMaxSize()) {
      if (properties.dismissOnClickOutside) {
        DismissArea(label = stringResource(R.string.ink_close_dialog), onDismiss = onDismissRequest)
      }
      Box(
        Modifier.align(Alignment.Center)
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(AlertDialogDefaults.WindowMargin)
          .widthIn(max = AlertDialogDefaults.MaxWidth)
          .fillMaxWidth()
          .then(modifier),
        propagateMinConstraints = true,
      ) {
        content()
      }
    }
  }
}

/**
 * A dialog that asks the user to confirm or choose something: a white card with a 2 dp border
 * holding an optional [icon], [title] and [text], and buttons along the bottom.
 *
 * It behaves and is sized like [BasicAlertDialog]: no animation, no dimmed backdrop, REGAL off
 * while showing, one width for every dialog, and a height that keeps clear of the keyboard, with
 * [text] shrinking first.
 *
 * @param onDismissRequest called when the user asks to close the dialog.
 * @param confirmButton the button that confirms, usually a [TextButton].
 * @param modifier the [Modifier] for the dialog card.
 * @param dismissButton the button that cancels, placed before [confirmButton].
 * @param icon an icon shown above the title.
 * @param title the title, styled with `headlineSmall`.
 * @param text the body, styled with `bodyMedium`. It shrinks first when space is short.
 * @param shape the card shape.
 * @param containerColor the card background.
 * @param contentColor the color for content on the card.
 * @param border the card border.
 * @param properties dialog options; see [BasicAlertDialog].
 */
@Composable
public fun AlertDialog(
  onDismissRequest: () -> Unit,
  confirmButton: @Composable () -> Unit,
  modifier: Modifier = Modifier,
  dismissButton: (@Composable () -> Unit)? = null,
  icon: (@Composable () -> Unit)? = null,
  title: (@Composable () -> Unit)? = null,
  text: (@Composable () -> Unit)? = null,
  shape: Shape = AlertDialogDefaults.shape,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  border: BorderStroke? = AlertDialogDefaults.border(),
  properties: DialogProperties = DialogProperties(),
) {
  BasicAlertDialog(onDismissRequest = onDismissRequest, properties = properties) {
    Surface(
      modifier =
        modifier.sizeIn(
          minWidth = AlertDialogDefaults.MinWidth,
          maxWidth = AlertDialogDefaults.MaxWidth,
        ),
      shape = shape,
      color = containerColor,
      contentColor = contentColor,
      border = border,
    ) {
      Column(Modifier.padding(24.dp)) {
        if (icon != null) {
          Box(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 16.dp)) { icon() }
        }
        if (title != null) {
          Box(
            Modifier.padding(bottom = 16.dp)
              .align(if (icon != null) Alignment.CenterHorizontally else Alignment.Start),
          ) {
            ProvideTextStyle(InkTheme.typography.headlineSmall, title)
          }
        }
        if (text != null) {
          Box(Modifier.weight(1f, fill = false).padding(bottom = 24.dp)) {
            ProvideTextStyle(InkTheme.typography.bodyMedium, text)
          }
        }
        FlowRow(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
          dismissButton?.invoke()
          confirmButton()
        }
      }
    }
  }
}

@Preview
@Composable
private fun AlertDialogContentPreview() {
  // Dialog windows do not render in previews, so this shows the card on its own.
  InkTheme {
    Surface(
      modifier = Modifier.padding(16.dp),
      shape = AlertDialogDefaults.shape,
      border = AlertDialogDefaults.border(),
    ) {
      Column(Modifier.padding(24.dp)) {
        Text(
          "Discard draft?",
          Modifier.padding(bottom = 16.dp),
          style = InkTheme.typography.headlineSmall,
        )
        Text(
          "Your changes will be lost.",
          Modifier.padding(bottom = 24.dp),
          style = InkTheme.typography.bodyMedium,
        )
        FlowRow(
          Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
        ) {
          TextButton(onClick = {}) { Text("Cancel") }
          TextButton(onClick = {}) { Text("Discard") }
        }
      }
    }
  }
}
