package dev.sargunv.ink

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.StaticDialogWindow

/**
 * Whether a [ModalBottomSheet] is showing. Hoist it to open and close a sheet from elsewhere, for
 * example from a long-press handler.
 *
 * Sheets do not animate, so [show] and [hide] take effect on the next frame.
 *
 * @param initiallyVisible whether the sheet starts out showing.
 */
@Stable
public class SheetState(initiallyVisible: Boolean) {
  /** Whether the sheet is showing. */
  public var isVisible: Boolean by mutableStateOf(initiallyVisible)
    private set

  /** Shows the sheet. */
  public fun show() {
    isVisible = true
  }

  /** Hides the sheet. */
  public fun hide() {
    isVisible = false
  }

  public companion object {
    /** Saves and restores a [SheetState] across configuration changes and process death. */
    public val Saver: Saver<SheetState, Boolean> =
      Saver(save = { it.isVisible }, restore = { SheetState(it) })
  }
}

/**
 * Remembers a [SheetState] that survives configuration changes, for a sheet shown and hidden with
 * [SheetState.show] and [SheetState.hide]. It starts hidden; a [ModalBottomSheet] without a hoisted
 * state instead starts visible, so it can be shown by composing it conditionally.
 */
@Composable
public fun rememberModalBottomSheetState(initiallyVisible: Boolean = false): SheetState =
  rememberSaveable(saver = SheetState.Saver) { SheetState(initiallyVisible) }

/** Defaults for [ModalBottomSheet]. */
public object BottomSheetDefaults {
  /** The widest a sheet gets on large screens. */
  public val SheetMaxWidth: Dp = 640.dp

  /** Space kept free above the sheet so there is always somewhere to tap to close it. */
  public val TopMargin: Dp = 48.dp

  /** The default shape: rounded top corners, square bottom corners. */
  public val shape: Shape
    @Composable
    get() = InkTheme.shapes.large.copy(bottomStart = CornerSize(0.dp), bottomEnd = CornerSize(0.dp))

  /** The default border, which stands in for the sheet's shadow. */
  @Composable public fun border(): BorderStroke = BorderStroke(1.dp, InkTheme.colors.outline)
}

/**
 * A sheet of content anchored to the bottom of the screen, in its own window above the app.
 *
 * The sheet appears at full height instantly, with no slide, drag or dimmed backdrop, and REGAL is
 * off while it is showing, as with Onyx's own dialogs. Tapping outside the sheet or pressing back
 * hides [sheetState] and then calls [onDismissRequest]; taps on the sheet itself never close it.
 *
 * Show it either by composing it conditionally (the default [sheetState] starts visible) or by
 * hoisting a [SheetState] from [rememberModalBottomSheetState] and calling [SheetState.show].
 *
 * @param onDismissRequest called after the user dismissed the sheet.
 * @param modifier the [Modifier] for the sheet.
 * @param sheetState whether the sheet is showing.
 * @param shape the sheet shape.
 * @param containerColor the sheet background.
 * @param contentColor the color for content on the sheet.
 * @param border the sheet border.
 * @param contentWindowInsets insets the sheet content is padded by.
 * @param content the sheet content.
 */
@Composable
public fun ModalBottomSheet(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  sheetState: SheetState = rememberModalBottomSheetState(initiallyVisible = true),
  shape: Shape = BottomSheetDefaults.shape,
  containerColor: Color = InkTheme.colors.surface,
  contentColor: Color = contentColorFor(containerColor),
  border: BorderStroke? = BottomSheetDefaults.border(),
  contentWindowInsets: WindowInsets =
    WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal),
  content: @Composable ColumnScope.() -> Unit,
) {
  if (!sheetState.isVisible) return
  val dismiss = {
    sheetState.hide()
    onDismissRequest()
  }
  val currentDismiss by rememberUpdatedState(dismiss)
  Dialog(
    onDismissRequest = dismiss,
    properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
  ) {
    StaticDialogWindow()
    InkWindow(transientKind = "sheet") {
      val closeLabel = stringResource(R.string.ink_close_sheet)
      Box(Modifier.fillMaxSize()) {
        // The tap-to-close area is a sibling under the sheet, not its parent, so taps on the sheet
        // itself (even on plain text) never reach it.
        Spacer(
          Modifier.fillMaxSize()
            .pointerInput(Unit) { detectTapGestures { currentDismiss() } }
            .semantics {
              contentDescription = closeLabel
              onClick {
                currentDismiss()
                true
              }
            },
        )
        Surface(
          modifier =
            modifier
              .align(Alignment.BottomCenter)
              .windowInsetsPadding(WindowInsets.statusBars)
              .padding(top = BottomSheetDefaults.TopMargin)
              .widthIn(max = BottomSheetDefaults.SheetMaxWidth)
              .fillMaxWidth(),
          shape = shape,
          color = containerColor,
          contentColor = contentColor,
          border = border,
        ) {
          Column(Modifier.windowInsetsPadding(contentWindowInsets), content = content)
        }
      }
    }
  }
}

@Preview
@Composable
private fun ModalBottomSheetContentPreview() {
  // Dialog windows do not render in previews, so this shows the sheet surface on its own.
  InkTheme {
    Surface(shape = BottomSheetDefaults.shape, border = BottomSheetDefaults.border()) {
      Column(Modifier.fillMaxWidth().padding(24.dp)) {
        Text("Sheet title", style = InkTheme.typography.titleLarge)
        Text("Sheet content", Modifier.padding(top = 8.dp))
      }
    }
  }
}
