package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import dev.sargunv.ink.internal.InkWindow
import dev.sargunv.ink.internal.PopupWindow
import dev.sargunv.ink.internal.StaticDialogWindow
import dev.sargunv.ink.internal.borderPx
import dev.sargunv.ink.internal.dialogWindow

/**
 * How ink's popups ([Menu], [Dialog] and [ToastHost]) treat the e-ink panel, beyond what every
 * popup does (appear in their final form in a window exactly their size, with REGAL off while they
 * show). Provide one with [LocalPopupPolicy].
 *
 * @property flashOnShow whether each new popup clears ghosts from its own rectangle once it has
 *   drawn: one full (GC) refresh limited to the popup's window, like Kindle's menus. Off by
 *   default; an experiment for Boox's fast "Speed" mode, where ghosts of the page can show through
 *   a popup that appears over it. It never flashes the page around the popup.
 */
@Immutable
public class PopupPolicy(public val flashOnShow: Boolean = false) {
  override fun equals(other: Any?): Boolean =
    other is PopupPolicy && flashOnShow == other.flashOnShow

  override fun hashCode(): Int = flashOnShow.hashCode()

  override fun toString(): String = "PopupPolicy(flashOnShow=$flashOnShow)"
}

/** The [PopupPolicy] for popups opened below this point. By default nothing flashes. */
public val LocalPopupPolicy: ProvidableCompositionLocal<PopupPolicy> = staticCompositionLocalOf {
  PopupPolicy()
}

/** Default values for [Dialog]. */
public object DialogDefaults {
  /** 560 dp, the widest a dialog gets on a wide screen. */
  public val MaxWidth: Dp = 560.dp

  /** 22 dp between a dialog's content and its foot. */
  public val FootSpacing: Dp = 22.dp

  /** 8 dp between the actions in a dialog's foot. */
  public val ActionSpacing: Dp = 8.dp

  /** 16 dp between a text dialog's field (or help) and its link line. */
  public val LinkSpacing: Dp = 16.dp

  /** 7 dp between a text dialog's field and its help line. */
  public val HelpSpacing: Dp = 7.dp

  /** A dialog's title: [InkType.title] at weight 500. */
  public val titleStyle: TextStyle
    @Composable get() = InkTheme.type.title.copy(fontWeight = FontWeight.Medium)

  /** A dialog's body text: the interface face at 16/22, regular. */
  public val bodyStyle: TextStyle
    @Composable get() = InkTheme.type.label.copy(lineHeight = 22.sp)
}

/**
 * A Paper dialog (Kindle's tutorial dialog): a title, a body, any content, and a foot of actions,
 * in a bordered box over the page.
 *
 * The box is paper with a 2 px [InkColors.ink] border and nothing else: no dim, no shadow, no
 * animation, and the page behind stays as it was. Its outer edges are on the page's rule extent,
 * [InkSpace.ruleInset] from the screen's sides (at most [DialogDefaults.MaxWidth] wide), so its
 * border covers the ends of any hairline of the page it crosses and nothing pokes out past it. It
 * has [InkSpace.dialogPadding] of padding on every side, so a primary button's end edge lines up
 * with the end of the body and of a text field. The title is [DialogDefaults.titleStyle] with
 * [InkSpace.dialogTitleGap] below it; the body is [DialogDefaults.bodyStyle]; the foot is aligned
 * to the end, text actions first and then at most one primary [Button], and in right-to-left
 * layouts it reverses with the primary still at the end.
 *
 * The dialog's window is exactly its border box. It is placed by [CenteredDialogPosition]: at the
 * vertical centre of the page, then moved up to the nearest boundary between the page's rows (rows
 * marked with [rowBoundary]), so its top border never cuts a row's text in half. With the keyboard
 * up, it is placed the same way in the space above the keyboard. The status bar is left out when
 * centring. REGAL is off while it shows. Content taller than the space scrolls between the title
 * and the foot.
 *
 * Never stack dialogs: for a second step, change what this dialog shows. It keeps its window, and a
 * step that is shorter than an earlier one keeps the box's height (its foot stays put), so the
 * panel redraws only what changed. A taller step grows the box downward: its top edge stays where
 * it was (unless the box would then run past the bottom of the space), so the panel redraws only
 * the new box, in one update. Design steps so that the box grows at most once. An action in
 * progress keeps its place, disabled, with a label that says so ("Find feed" becomes "Finding…").
 *
 * With [LocalPopupPolicy]'s [PopupPolicy.flashOnShow], the dialog's rectangle gets one full refresh
 * once it has drawn.
 *
 * This is not `androidx.compose.ui.window.Dialog`, whose window adds a platform frame, a dim and an
 * animation; import this one (`dev.sargunv.ink.Dialog`) in screens built with ink.
 *
 * @param onDismissRequest called when the user presses back or taps outside the dialog (see
 *   [dismissOnBackPress] and [dismissOnClickOutside]).
 * @param modifier the [Modifier] for the dialog's border box.
 * @param title the title, usually a [Text]; drawn in [DialogDefaults.titleStyle].
 * @param body the body text, usually a [Text]; drawn in [DialogDefaults.bodyStyle].
 * @param actions the foot: [TextAction]s, then at most one [Button].
 * @param dismissOnBackPress whether back calls [onDismissRequest].
 * @param dismissOnClickOutside whether a tap outside the dialog calls [onDismissRequest].
 * @param content anything else, under the body, such as a text field.
 */
@Composable
public fun Dialog(
  onDismissRequest: () -> Unit,
  modifier: Modifier = Modifier,
  title: (@Composable () -> Unit)? = null,
  body: (@Composable () -> Unit)? = null,
  actions: (@Composable RowScope.() -> Unit)? = null,
  dismissOnBackPress: Boolean = true,
  dismissOnClickOutside: Boolean = true,
  content: (@Composable ColumnScope.() -> Unit)? = null,
) {
  // The page's rows, read here: inside the dialog's window this local is the window's own.
  val rows = LocalRowBoundaries.current
  val position = remember(rows) { CenteredDialogPosition(rows) }
  val properties =
    remember(dismissOnBackPress, dismissOnClickOutside) {
      dialogWindow(dismissOnBackPress, dismissOnClickOutside)
    }
  PopupWindow(
    positionProvider = position,
    properties = properties,
    onDismissRequest = onDismissRequest,
    flashOnShow = LocalPopupPolicy.current.flashOnShow,
  ) {
    DialogBox(modifier, title, body, actions, content)
  }
}

/** The border box of a [Dialog], drawn in place; the dialog's window holds exactly this. */
@Composable
internal fun DialogBox(
  modifier: Modifier = Modifier,
  title: (@Composable () -> Unit)? = null,
  body: (@Composable () -> Unit)? = null,
  actions: (@Composable RowScope.() -> Unit)? = null,
  content: (@Composable ColumnScope.() -> Unit)? = null,
) {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  val space = InkTheme.space
  // A later step never shrinks the box: its foot stays where it was.
  val tallest = remember { TallestHeight() }
  Column(
    modifier
      .popupWidth(space.ruleInset, DialogDefaults.MaxWidth)
      .neverShorter(tallest)
      .borderPx(stroke.rulePx, colors.ink, colors.paper)
      .padding(stroke.rule)
      .padding(space.dialogPadding),
    verticalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(Modifier.weight(1f, fill = false)) {
      if (title != null) {
        ProvideTextStyle(DialogDefaults.titleStyle) { title() }
        Spacer(Modifier.height(space.dialogTitleGap))
      }
      Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
        if (body != null) ProvideTextStyle(DialogDefaults.bodyStyle) { body() }
        content?.invoke(this)
      }
    }
    if (actions != null) {
      Row(
        Modifier.fillMaxWidth().padding(top = DialogDefaults.FootSpacing),
        horizontalArrangement = Arrangement.spacedBy(DialogDefaults.ActionSpacing, Alignment.End),
        verticalAlignment = Alignment.CenterVertically,
        content = actions,
      )
    }
  }
}

/**
 * The tallest height a box has been measured at, in px. Not state: only the next measure reads it.
 */
private class TallestHeight {
  var px = 0
}

/** Measures the element at least as tall as it has ever been, within the constraints. */
private fun Modifier.neverShorter(tallest: TallestHeight): Modifier =
  layout { measurable, constraints ->
    val minHeight = maxOf(constraints.minHeight, tallest.px).coerceAtMost(constraints.maxHeight)
    val placeable = measurable.measure(constraints.copy(minHeight = minHeight))
    tallest.px = maxOf(tallest.px, placeable.height)
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
  }

/**
 * Makes a popup's box as wide as the space it is offered less [margin] on each side, and at most
 * [max]: its window is offered the whole width of the screen, and the margin is page, not window.
 */
internal fun Modifier.popupWidth(margin: Dp, max: Dp): Modifier =
  layout { measurable, constraints ->
    val width =
      minOf(constraints.maxWidth - 2 * margin.roundToPx(), max.roundToPx())
        .coerceIn(constraints.minWidth, constraints.maxWidth)
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
  }

/**
 * A dialog that asks to confirm an action: [title], an optional [text], a [dismissLabel] text
 * action and a [confirmLabel] primary button ("Keep" and "Unsubscribe"). Name the button for what
 * it does, so a destructive action is only ever a primary button inside its own confirmation.
 *
 * @param onDismissRequest called when the user presses back or taps outside the dialog.
 * @param title the question ("Unsubscribe from The Verge?").
 * @param confirmLabel the action's name, on the primary button.
 * @param onConfirm called when the primary button is tapped.
 * @param dismissLabel the safe choice, as a text action ("Keep", "Cancel").
 * @param modifier the [Modifier] for the dialog's border box.
 * @param text what the action does, if the title does not say it all.
 * @param onDismiss called when the safe choice is tapped; by default [onDismissRequest].
 */
@Composable
public fun ConfirmDialog(
  onDismissRequest: () -> Unit,
  title: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  dismissLabel: String,
  modifier: Modifier = Modifier,
  text: String? = null,
  onDismiss: () -> Unit = onDismissRequest,
) {
  Dialog(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    title = { Text(title) },
    body = text?.let { { Text(it) } },
    actions = {
      TextAction(onClick = onDismiss) { Text(dismissLabel) }
      Button(onClick = onConfirm) { Text(confirmLabel) }
    },
  )
}

/**
 * A dialog that asks for a line of text ("Subscribe"): [title], the [field], an optional [help]
 * line and [link] line, and a foot with a [dismissLabel] text action and a [confirmLabel] primary
 * button.
 *
 * The field is a slot, so any text field fits; it needs no label of its own, since the title says
 * what it is for, and its placeholder and help carry the rest. The dialog works with the keyboard:
 * it moves to the space above it.
 *
 * Change what the dialog shows to move between steps, never open a second dialog. While the action
 * runs, pass [inProgressLabel]: the button keeps its place, disabled, and says so ("Finding…").
 *
 * @param onDismissRequest called when the user presses back or taps outside the dialog.
 * @param title what the dialog is for ("Subscribe").
 * @param confirmLabel the action, on the primary button ("Find feed").
 * @param onConfirm called when the primary button is tapped.
 * @param dismissLabel the text action that closes the dialog ("Cancel"); it calls [onDismiss].
 * @param modifier the [Modifier] for the dialog's border box.
 * @param confirmEnabled whether the primary button can be tapped, for example once the field has
 *   text.
 * @param inProgressLabel while the action runs, the button's label ("Finding…"); the button is
 *   disabled meanwhile. Null when nothing is running.
 * @param help a line under the field in [InkType.meta] and [InkColors.ink2], for a field that does
 *   not draw its own help.
 * @param link a line under the field and help, usually an [InlineLink] to an alternative ("Have a
 *   list of feeds? Import an OPML file"); drawn in [DialogDefaults.bodyStyle].
 * @param onDismiss called when the [dismissLabel] text action is tapped; by default
 *   [onDismissRequest].
 * @param field the text field.
 */
@Composable
public fun TextDialog(
  onDismissRequest: () -> Unit,
  title: String,
  confirmLabel: String,
  onConfirm: () -> Unit,
  dismissLabel: String,
  modifier: Modifier = Modifier,
  confirmEnabled: Boolean = true,
  inProgressLabel: String? = null,
  help: String? = null,
  link: (@Composable () -> Unit)? = null,
  onDismiss: () -> Unit = onDismissRequest,
  field: @Composable () -> Unit,
) {
  Dialog(
    onDismissRequest = onDismissRequest,
    modifier = modifier,
    title = { Text(title) },
    actions = {
      TextDialogFoot(
        dismissLabel,
        onDismiss,
        confirmLabel,
        onConfirm,
        confirmEnabled,
        inProgressLabel,
      )
    },
  ) {
    TextDialogContent(help, link, field)
  }
}

@Composable
internal fun RowScope.TextDialogFoot(
  dismissLabel: String,
  onDismiss: () -> Unit,
  confirmLabel: String,
  onConfirm: () -> Unit,
  confirmEnabled: Boolean,
  inProgressLabel: String?,
) {
  TextAction(onClick = onDismiss) { Text(dismissLabel) }
  Button(onClick = onConfirm, enabled = confirmEnabled && inProgressLabel == null) {
    Text(inProgressLabel ?: confirmLabel)
  }
}

@Composable
internal fun ColumnScope.TextDialogContent(
  help: String?,
  link: (@Composable () -> Unit)?,
  field: @Composable () -> Unit,
) {
  field()
  if (help != null) {
    Text(
      help,
      Modifier.padding(top = DialogDefaults.HelpSpacing),
      color = InkTheme.colors.ink2,
      style = InkTheme.type.meta,
    )
  }
  if (link != null) {
    Box(Modifier.padding(top = DialogDefaults.LinkSpacing)) {
      ProvideTextStyle(DialogDefaults.bodyStyle) { link() }
    }
  }
}

/**
 * A window over the whole screen for content in its own right, such as an image viewer: not a
 * popup, so it draws with the panel's normal waveform (REGAL stays as the app set it) and fills the
 * screen with [InkColors.paper]. It appears and goes without animation or dim. [content] lays
 * itself out around the system bars and the keyboard (it is drawn behind them). While it is open,
 * the toasts of the [ToastHost]s behind it show over it, clear of its bottom bar.
 *
 * @param onDismissRequest called when the user presses back.
 * @param content the window's content.
 */
@Composable
public fun FullScreenWindow(onDismissRequest: () -> Unit, content: @Composable () -> Unit) {
  val level = LocalFullScreenLevel.current + 1
  androidx.compose.ui.window.Dialog(
    onDismissRequest = onDismissRequest,
    properties =
      DialogProperties(
        dismissOnClickOutside = false,
        usePlatformDefaultWidth = false,
        decorFitsSystemWindows = false,
      ),
  ) {
    StaticDialogWindow()
    InkWindow(transientKind = null) {
      CompositionLocalProvider(LocalFullScreenLevel provides level) {
        Box(Modifier.fillMaxSize().background(InkTheme.colors.paper)) { content() }
        ToastsOfHostsBeneath(level)
      }
    }
  }
}

@Preview(widthDp = 440)
@Composable
private fun DialogPreview() {
  // Popup windows do not render in previews, so this shows the dialog's box on its own.
  InkTheme {
    Box(Modifier.background(InkTheme.colors.paper).padding(vertical = 16.dp)) {
      DialogBox(
        title = { Text("Unsubscribe from The Verge?") },
        body = { Text("Its 24 unread articles go too. Starred articles stay.") },
        actions = {
          TextAction(onClick = {}) { Text("Keep") }
          Button(onClick = {}) { Text("Unsubscribe") }
        },
      )
    }
  }
}
