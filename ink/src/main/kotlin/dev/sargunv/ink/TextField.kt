package dev.sargunv.ink

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.withPixelLineHeight
import kotlin.math.floor

/**
 * A text field: an outline around the text, and a line of help below it. Nothing else is drawn
 * inside: no clear or paste cells (the keyboard covers both), no floating label.
 *
 * - **At rest** the outline is [InkStroke.hairlinePx] of [InkColors.ink]; **while focused** it is
 *   [InkStroke.rulePx]. The text stays where it is when the outline thickens.
 * - The cursor is a steady [InkStroke.rulePx] bar that never blinks. A blinking cursor makes the
 *   panel redraw twice a second for as long as the field has focus; a steady one redraws only when
 *   the text or the cursor moves.
 * - **Error**: pass [error]. The outline is [InkStroke.rulePx], and the message replaces the help
 *   line, set in 600 [InkColors.ink] after an inline `alert` glyph. Accessibility services announce
 *   it as the field's error.
 * - **Disabled**: the outline and text are [InkColors.ink2]; say why in [help].
 * - **Read-only** ([readOnly]): drawn as at rest, in [InkColors.ink], but never thickens or shows a
 *   cursor. With a [trailing] glyph button it makes a picker field (a certificate, a folder): watch
 *   the field's presses through [interactionSource] to open the picker from the field too.
 *
 * Leave out [label] when the surrounding title already says what the field is for (a dialog titled
 * "Subscribe"); the [placeholder] and [help] carry it. On a form with several fields, give each a
 * [label] (interface 15/600) above.
 *
 * The field is 50 dp tall for one line, with the text (interface 17/22, [InkType.item]) 14 dp in
 * from the outline.
 *
 * [modifier] applies to the whole field, label and help included; a `focusRequester` in it reaches
 * the editable text.
 *
 * @param state the text and selection, which the field edits.
 * @param modifier the [Modifier] for the field.
 * @param enabled whether the field can be edited and focused.
 * @param readOnly whether the text can be selected and copied but not edited.
 * @param placeholder shown in [InkColors.ink2] while the field is empty ("Site or feed address").
 * @param label shown above the field, on a form of several fields.
 * @param help one line under the field in [InkColors.ink2] that explains what to enter.
 * @param error a message saying what is wrong with the text; non-null puts the field in its error
 *   state and replaces [help].
 * @param inputTransformation filters or changes what is typed, as for [BasicTextField].
 * @param outputTransformation changes how the text is shown without changing [state].
 * @param keyboardOptions the software keyboard's options.
 * @param onKeyboardAction called when the keyboard's action key is pressed.
 * @param lineLimits single line (the default, scrolling sideways) or several lines.
 * @param interactionSource the field's [MutableInteractionSource], to observe its focus.
 * @param trailing drawn after the field, outside its outline and centred on it, as a password
 *   field's "Show" is: an [IconButton] or a [TextAction]. Paper puts nothing inside a field.
 */
@Composable
public fun TextField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  placeholder: String? = null,
  label: String? = null,
  help: String? = null,
  error: String? = null,
  inputTransformation: InputTransformation? = null,
  outputTransformation: OutputTransformation? = null,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  onKeyboardAction: KeyboardActionHandler? = null,
  lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
  interactionSource: MutableInteractionSource? = null,
  trailing: (@Composable RowScope.() -> Unit)? = null,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val cursor = remember { StaticCursor() }
  val scrollState = rememberScrollState()
  val singleLine = lineLimits == TextFieldLineLimits.SingleLine
  FieldColumn(modifier, label, help, error) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      BasicTextField(
        state = state,
        modifier = Modifier.weight(1f).fieldSemantics(label, error),
        enabled = enabled,
        readOnly = readOnly,
        inputTransformation = inputTransformation,
        textStyle = fieldTextStyle(enabled),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        lineLimits = lineLimits,
        onTextLayout = { getResult -> cursor.layout = getResult },
        interactionSource = source,
        // The built-in cursor blinks; it is hidden and a steady one is drawn instead.
        cursorBrush = SolidColor(Color.Unspecified),
        outputTransformation = outputTransformation,
        decorator =
          fieldDecorator(
            state = state,
            enabled = enabled,
            editable = enabled && !readOnly,
            isError = error != null,
            placeholder = placeholder,
            leadingIcon = null,
            minHeight = TextFieldDefaults.MinHeight,
            interactionSource = source,
            cursor = cursor,
            scroll = { scrollOffset(scrollState, singleLine) },
          ),
        scrollState = scrollState,
      )
      trailing?.invoke(this)
    }
  }
}

/**
 * A password field: a [TextField] whose text is hidden as dots, with a "Show" text action after the
 * field (not inside it) that reveals the text, and "Hide" that hides it again.
 *
 * Hidden characters are never revealed one by one as they are typed, which would redraw the panel
 * again a moment after each key.
 *
 * See [TextField] for how the field is drawn and for the parameters it shares.
 *
 * @param state the text and selection, which the field edits.
 * @param modifier the [Modifier] for the field, its action, label and help.
 * @param enabled whether the field can be edited and focused.
 * @param readOnly whether the text can be focused but not edited, while a form that holds it is
 *   being submitted, say; it is drawn as at rest, not as disabled.
 * @param placeholder shown in [InkColors.ink2] while the field is empty.
 * @param label shown above the field, on a form of several fields.
 * @param help one line under the field in [InkColors.ink2].
 * @param error a message saying what is wrong; non-null puts the field in its error state.
 * @param inputTransformation filters or changes what is typed.
 * @param keyboardOptions the software keyboard's options; a password keyboard by default.
 * @param onKeyboardAction called when the keyboard's action key is pressed.
 * @param interactionSource the field's [MutableInteractionSource], to observe its focus.
 */
@Composable
public fun SecureTextField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  placeholder: String? = null,
  label: String? = null,
  help: String? = null,
  error: String? = null,
  inputTransformation: InputTransformation? = null,
  keyboardOptions: KeyboardOptions = TextFieldDefaults.SecureKeyboardOptions,
  onKeyboardAction: KeyboardActionHandler? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val cursor = remember { StaticCursor() }
  var revealed by rememberSaveable { mutableStateOf(false) }
  FieldColumn(modifier, label, help, error) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      BasicSecureTextField(
        state = state,
        modifier = Modifier.weight(1f).fieldSemantics(label, error),
        enabled = enabled,
        readOnly = readOnly,
        inputTransformation = inputTransformation,
        textStyle = fieldTextStyle(enabled),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        onTextLayout = { getResult -> cursor.layout = getResult },
        interactionSource = source,
        cursorBrush = SolidColor(Color.Unspecified),
        decorator =
          fieldDecorator(
            state = state,
            enabled = enabled,
            editable = enabled && !readOnly,
            isError = error != null,
            placeholder = placeholder,
            leadingIcon = null,
            minHeight = TextFieldDefaults.MinHeight,
            interactionSource = source,
            cursor = cursor,
            // A secure field scrolls inside itself; the cursor is kept within the field instead.
            scroll = { Offset.Zero },
          ),
        textObfuscationMode =
          if (revealed) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
      )
      FieldAction(
        text =
          stringResource(
            if (revealed) R.string.ink_secure_field_hide else R.string.ink_secure_field_show,
          ),
        enabled = enabled,
        onClick = { revealed = !revealed },
      )
    }
  }
}

/**
 * A search field for the tabs' slot under a top bar, so that opening search moves nothing else: a
 * [TextField] with the `search` glyph at its start, [SearchFieldDefaults.MinHeight] tall so it fits
 * the slot. Put "Done" as a text action at the end of the bar to close the search.
 *
 * @param state the query, which the field edits.
 * @param modifier the [Modifier] for the field.
 * @param enabled whether the field can be edited and focused.
 * @param placeholder shown in [InkColors.ink2] while the field is empty ("Search").
 * @param keyboardOptions the software keyboard's options; a search action by default.
 * @param onKeyboardAction called when the keyboard's search key is pressed.
 * @param interactionSource the field's [MutableInteractionSource], to observe its focus.
 */
@Composable
public fun SearchField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  placeholder: String? = null,
  keyboardOptions: KeyboardOptions = SearchFieldDefaults.KeyboardOptions,
  onKeyboardAction: KeyboardActionHandler? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val cursor = remember { StaticCursor() }
  val scrollState = rememberScrollState()
  BasicTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    textStyle = fieldTextStyle(enabled),
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    lineLimits = TextFieldLineLimits.SingleLine,
    onTextLayout = { getResult -> cursor.layout = getResult },
    interactionSource = source,
    cursorBrush = SolidColor(Color.Unspecified),
    decorator =
      fieldDecorator(
        state = state,
        enabled = enabled,
        editable = enabled,
        isError = false,
        placeholder = placeholder,
        leadingIcon = InkIcons.Search,
        minHeight = SearchFieldDefaults.MinHeight,
        interactionSource = source,
        cursor = cursor,
        scroll = { scrollOffset(scrollState, singleLine = true) },
      ),
    scrollState = scrollState,
  )
}

/** Default values for [TextField], [SecureTextField] and [SearchField]. */
public object TextFieldDefaults {
  /** 50 dp, a one-line field's height. */
  public val MinHeight: Dp = 50.dp

  /** 14 dp between the outline and the text, at the sides and above and below the line. */
  public val ContentPadding: Dp = 14.dp

  /** 6 dp between a label and the field. */
  public val LabelGap: Dp = 6.dp

  /** 7 dp between the field and its help or error line. */
  public val HelpGap: Dp = 7.dp

  /** 6 dp between the error glyph and the error message. */
  public val ErrorGlyphGap: Dp = 6.dp

  /** A password keyboard with the "Done" action. */
  public val SecureKeyboardOptions: KeyboardOptions =
    KeyboardOptions(
      keyboardType = KeyboardType.Password,
      imeAction = ImeAction.Done,
      autoCorrectEnabled = false,
    )
}

/** Default values for [SearchField]. */
public object SearchFieldDefaults {
  /** 40 dp, so the field sits inside the 48 dp tabs slot with 4 dp to spare above and below. */
  public val MinHeight: Dp = 40.dp

  /** A keyboard with the search action. */
  public val KeyboardOptions: KeyboardOptions = KeyboardOptions(imeAction = ImeAction.Search)
}

// ---------------------------------------------------------------------------------------------

/** Where the steady cursor is drawn, from the text field's latest layout. */
private class StaticCursor {
  var layout: (() -> TextLayoutResult?)? = null
}

private fun scrollOffset(scrollState: ScrollState, singleLine: Boolean): Offset =
  if (singleLine) Offset(scrollState.value.toFloat(), 0f)
  else Offset(0f, scrollState.value.toFloat())

@Composable
private fun fieldTextStyle(enabled: Boolean) =
  InkTheme.type.item
    .copy(color = if (enabled) InkTheme.colors.ink else InkTheme.colors.ink2)
    .withPixelLineHeight()

/** Names the field after its [label] (the visible label is hidden from accessibility services). */
private fun Modifier.fieldSemantics(label: String?, error: String?): Modifier =
  if (label == null && error == null) {
    this
  } else {
    semantics {
      if (label != null) contentDescription = label
      if (error != null) error(error)
    }
  }

/** The label, the field itself ([field]), and the help or error line under it. */
@Composable
private fun FieldColumn(
  modifier: Modifier,
  label: String?,
  help: String?,
  error: String?,
  field: @Composable () -> Unit,
) {
  val type = InkTheme.type
  val colors = InkTheme.colors
  Column(modifier) {
    if (label != null) {
      Text(
        label,
        modifier = Modifier.padding(bottom = TextFieldDefaults.LabelGap).clearAndSetSemantics {},
        style = type.divider.copy(lineHeight = 19.sp),
      )
    }
    field()
    if (error != null) {
      val errorStyle = type.meta.copy(fontWeight = FontWeight.SemiBold)
      val glyph = InkTheme.size.iconInline
      // The glyph sits on the first line, centred in its line box, however many lines follow.
      val glyphTop = with(LocalDensity.current) { (errorStyle.lineHeight.toDp() - glyph) / 2 }
      Row(Modifier.padding(top = TextFieldDefaults.HelpGap)) {
        Icon(
          InkIcons.Alert,
          contentDescription = null,
          modifier = Modifier.padding(top = glyphTop.coerceAtLeast(0.dp)),
          size = glyph,
        )
        Spacer(Modifier.width(TextFieldDefaults.ErrorGlyphGap))
        Text(error, style = errorStyle, color = colors.ink)
      }
    } else if (help != null) {
      Text(
        help,
        modifier = Modifier.padding(top = TextFieldDefaults.HelpGap),
        style = type.meta,
        color = colors.ink2,
      )
    }
  }
}

/** The outline, the optional leading glyph, the placeholder and the steady cursor. */
@Composable
private fun fieldDecorator(
  state: TextFieldState,
  enabled: Boolean,
  editable: Boolean,
  isError: Boolean,
  placeholder: String?,
  leadingIcon: ImageVector?,
  minHeight: Dp,
  interactionSource: MutableInteractionSource,
  cursor: StaticCursor,
  scroll: () -> Offset,
): TextFieldDecorator {
  val colors = InkTheme.colors
  val stroke = InkTheme.stroke
  val focused by interactionSource.collectIsFocusedAsState()
  val outlinePx = if ((focused && editable) || isError) stroke.rulePx else stroke.hairlinePx
  val outlineColor = if (enabled) colors.ink else colors.ink2
  val cursorColor = colors.ink
  val cursorPx = stroke.rulePx
  return TextFieldDecorator { innerTextField ->
    Row(
      Modifier.pixelSnap(minHeight)
        .drawWithContent {
          val w = outlinePx.toFloat()
          drawRect(
            outlineColor,
            topLeft = Offset(w / 2, w / 2),
            size = Size(size.width - w, size.height - w),
            style = Stroke(w),
          )
          drawContent()
        }
        .padding(
          start =
            if (leadingIcon != null) SearchFieldGlyphInset else TextFieldDefaults.ContentPadding,
          end = TextFieldDefaults.ContentPadding,
        ),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (leadingIcon != null) {
        Icon(leadingIcon, contentDescription = null, tint = outlineColor)
        Spacer(Modifier.width(SearchFieldGlyphGap))
      }
      Box(
        Modifier.weight(1f)
          .padding(
            vertical = if (leadingIcon != null) 0.dp else TextFieldDefaults.ContentPadding,
          )
          .drawWithContent {
            drawContent()
            if (!editable || !focused) return@drawWithContent
            val selection = state.selection
            if (!selection.collapsed) return@drawWithContent
            val layout = cursor.layout?.invoke() ?: return@drawWithContent
            val offset = selection.start.coerceIn(0, layout.layoutInput.text.length)
            val rect = layout.getCursorRect(offset).translate(-scroll())
            val maxX = (size.width - cursorPx).coerceAtLeast(0f)
            val x = floor(rect.left.coerceIn(0f, maxX))
            drawRect(cursorColor, Offset(x, rect.top), Size(cursorPx.toFloat(), rect.height))
          },
        contentAlignment = Alignment.CenterStart,
      ) {
        if (placeholder != null && state.text.isEmpty()) {
          Text(placeholder, style = InkTheme.type.item, color = colors.ink2, maxLines = 1)
        }
        innerTextField()
      }
    }
  }
}

private val SearchFieldGlyphInset = 8.dp
private val SearchFieldGlyphGap = 8.dp

/** A text action after a field ("Show"): a word on a 48 dp target, nothing drawn around it. */
@Composable
private fun FieldAction(text: String, enabled: Boolean, onClick: () -> Unit) {
  Box(
    Modifier.touchTarget(InkTheme.size.target)
      .clickable(
        enabled = enabled,
        role = Role.Button,
        interactionSource = null,
        indication = LocalIndication.current,
        onClick = onClick,
      )
      .padding(horizontal = 12.dp),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      text,
      style = InkTheme.type.action,
      color = if (enabled) InkTheme.colors.ink else InkTheme.colors.ink2,
    )
  }
}

@Preview(widthDp = 440)
@Composable
private fun TextFieldPreview() {
  InkTheme {
    Column(Modifier.padding(24.dp)) {
      TextField(
        rememberTextFieldState("theverge.com"),
        placeholder = "Site or feed address",
        help = "A site or feed address",
      )
      Spacer(Modifier.width(16.dp))
      TextField(rememberTextFieldState("theverge"), error = "No feed found here")
      SecureTextField(rememberTextFieldState("hunter2"), label = "Password")
      SearchField(rememberTextFieldState(), placeholder = "Search")
    }
  }
}
