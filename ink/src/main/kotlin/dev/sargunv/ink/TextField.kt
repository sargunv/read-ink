package dev.sargunv.ink

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Defaults for the text fields. */
public object TextFieldDefaults {
  /** The minimum height of the input area. */
  public val MinHeight: Dp = 48.dp

  /** The border or underline thickness when the field is idle. */
  public val UnfocusedBorderThickness: Dp = 1.dp

  /** The border or underline thickness when the field is focused or in error. */
  public val FocusedBorderThickness: Dp = 2.dp

  /** The width of the text cursor. */
  public val CursorWidth: Dp = 2.dp

  /** Keyboard options for secure fields: a password keyboard without suggestions. */
  public val SecureKeyboardOptions: KeyboardOptions =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password)
}

/**
 * A single- or multi-line text input with an underline, holding its text in [state].
 *
 * E-ink adaptations shared by all ink text fields:
 * - The label sits above the field and stays there; it never floats or animates.
 * - The cursor is a solid bar that does not blink. A blinking cursor would refresh the panel twice
 *   a second for as long as the field has focus.
 * - Focus and errors are shown with a thicker line and a [supportingText] message rather than
 *   color, which a monochrome panel cannot show.
 *
 * @param state the editable text and selection.
 * @param modifier the [Modifier] for this field.
 * @param enabled whether the field is editable and focusable; disabled fields are gray.
 * @param readOnly whether the text can be selected and copied but not edited.
 * @param textStyle the style of the input text.
 * @param label a label shown above the field.
 * @param placeholder text shown while the field is empty.
 * @param leadingIcon an icon at the start of the field.
 * @param trailingIcon an icon or button at the end of the field.
 * @param supportingText help or error text shown below the field.
 * @param isError whether the input is invalid.
 * @param inputTransformation filters or changes the user's edits before they reach [state].
 * @param keyboardOptions software keyboard options.
 * @param onKeyboardAction handles the keyboard's action button (such as Done or Search).
 * @param lineLimits single-line or multi-line behavior.
 * @param scrollState the scroll position of text that does not fit.
 * @param interactionSource an optional source of the field's interactions, for observing them.
 */
@Composable
public fun TextField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  textStyle: TextStyle = LocalTextStyle.current,
  label: (@Composable () -> Unit)? = null,
  placeholder: (@Composable () -> Unit)? = null,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  supportingText: (@Composable () -> Unit)? = null,
  isError: Boolean = false,
  inputTransformation: InputTransformation? = null,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  onKeyboardAction: KeyboardActionHandler? = null,
  lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
  scrollState: ScrollState = rememberScrollState(),
  interactionSource: MutableInteractionSource? = null,
) {
  InkTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    readOnly = readOnly,
    textStyle = textStyle,
    decoration =
      FieldDecoration(
        FieldStyle.Underlined,
        label,
        placeholder,
        leadingIcon,
        trailingIcon,
        supportingText,
        isError,
      ),
    inputTransformation = inputTransformation,
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    lineLimits = lineLimits,
    scrollState = scrollState,
    interactionSource = interactionSource,
  )
}

/**
 * A text input inside a rectangular outline, the clearest text field style on e-ink. See
 * [TextField] for the shared e-ink behavior and the parameters.
 */
@Composable
public fun OutlinedTextField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  readOnly: Boolean = false,
  textStyle: TextStyle = LocalTextStyle.current,
  label: (@Composable () -> Unit)? = null,
  placeholder: (@Composable () -> Unit)? = null,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  supportingText: (@Composable () -> Unit)? = null,
  isError: Boolean = false,
  inputTransformation: InputTransformation? = null,
  keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
  onKeyboardAction: KeyboardActionHandler? = null,
  lineLimits: TextFieldLineLimits = TextFieldLineLimits.Default,
  scrollState: ScrollState = rememberScrollState(),
  interactionSource: MutableInteractionSource? = null,
) {
  InkTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    readOnly = readOnly,
    textStyle = textStyle,
    decoration =
      FieldDecoration(
        FieldStyle.Outlined,
        label,
        placeholder,
        leadingIcon,
        trailingIcon,
        supportingText,
        isError,
      ),
    inputTransformation = inputTransformation,
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    lineLimits = lineLimits,
    scrollState = scrollState,
    interactionSource = interactionSource,
  )
}

/**
 * A single-line [TextField] for passwords and other secrets, which hides its text according to
 * [textObfuscationMode]. Add a [trailingIcon] button that switches the mode to let users reveal the
 * text. See [TextField] for the other parameters.
 *
 * @param textObfuscationMode how to hide the text.
 * @param textObfuscationCharacter the character shown in place of each hidden character.
 */
@Composable
public fun SecureTextField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  textStyle: TextStyle = LocalTextStyle.current,
  label: (@Composable () -> Unit)? = null,
  placeholder: (@Composable () -> Unit)? = null,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  supportingText: (@Composable () -> Unit)? = null,
  isError: Boolean = false,
  inputTransformation: InputTransformation? = null,
  textObfuscationMode: TextObfuscationMode = TextObfuscationMode.RevealLastTyped,
  textObfuscationCharacter: Char = DefaultObfuscationCharacter,
  keyboardOptions: KeyboardOptions = TextFieldDefaults.SecureKeyboardOptions,
  onKeyboardAction: KeyboardActionHandler? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  InkSecureTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    textStyle = textStyle,
    decoration =
      FieldDecoration(
        FieldStyle.Underlined,
        label,
        placeholder,
        leadingIcon,
        trailingIcon,
        supportingText,
        isError,
      ),
    inputTransformation = inputTransformation,
    textObfuscationMode = textObfuscationMode,
    textObfuscationCharacter = textObfuscationCharacter,
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    interactionSource = interactionSource,
  )
}

/** An [OutlinedTextField] that hides its text. See [SecureTextField] for the parameters. */
@Composable
public fun OutlinedSecureTextField(
  state: TextFieldState,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  textStyle: TextStyle = LocalTextStyle.current,
  label: (@Composable () -> Unit)? = null,
  placeholder: (@Composable () -> Unit)? = null,
  leadingIcon: (@Composable () -> Unit)? = null,
  trailingIcon: (@Composable () -> Unit)? = null,
  supportingText: (@Composable () -> Unit)? = null,
  isError: Boolean = false,
  inputTransformation: InputTransformation? = null,
  textObfuscationMode: TextObfuscationMode = TextObfuscationMode.RevealLastTyped,
  textObfuscationCharacter: Char = DefaultObfuscationCharacter,
  keyboardOptions: KeyboardOptions = TextFieldDefaults.SecureKeyboardOptions,
  onKeyboardAction: KeyboardActionHandler? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  InkSecureTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    textStyle = textStyle,
    decoration =
      FieldDecoration(
        FieldStyle.Outlined,
        label,
        placeholder,
        leadingIcon,
        trailingIcon,
        supportingText,
        isError,
      ),
    inputTransformation = inputTransformation,
    textObfuscationMode = textObfuscationMode,
    textObfuscationCharacter = textObfuscationCharacter,
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    interactionSource = interactionSource,
  )
}

private const val DefaultObfuscationCharacter = '•'

private enum class FieldStyle {
  Underlined,
  Outlined,
}

private class FieldDecoration(
  val style: FieldStyle,
  val label: (@Composable () -> Unit)?,
  val placeholder: (@Composable () -> Unit)?,
  val leadingIcon: (@Composable () -> Unit)?,
  val trailingIcon: (@Composable () -> Unit)?,
  val supportingText: (@Composable () -> Unit)?,
  val isError: Boolean,
)

/** Where the static cursor should be drawn; filled in from the text field's layout callback. */
private class CursorTracker {
  var layout: (() -> TextLayoutResult?)? = null
}

@Composable
private fun InkTextField(
  state: TextFieldState,
  modifier: Modifier,
  enabled: Boolean,
  readOnly: Boolean,
  textStyle: TextStyle,
  decoration: FieldDecoration,
  inputTransformation: InputTransformation?,
  keyboardOptions: KeyboardOptions,
  onKeyboardAction: KeyboardActionHandler?,
  lineLimits: TextFieldLineLimits,
  scrollState: ScrollState,
  interactionSource: MutableInteractionSource?,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val tracker = remember { CursorTracker() }
  val colors = InkTheme.colors
  BasicTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    readOnly = readOnly,
    inputTransformation = inputTransformation,
    textStyle = resolveTextStyle(textStyle, enabled),
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    lineLimits = lineLimits,
    onTextLayout = { getResult -> tracker.layout = getResult },
    interactionSource = source,
    // The built-in cursor blinks; hide it and draw a static one instead.
    cursorBrush = SolidColor(Color.Unspecified),
    scrollState = scrollState,
    decorator =
      fieldDecorator(
        state = state,
        decoration = decoration,
        enabled = enabled,
        showCursor = enabled && !readOnly,
        interactionSource = source,
        tracker = tracker,
        cursorColor = if (decoration.isError) colors.error else colors.primary,
        scrollOffset = {
          if (lineLimits == TextFieldLineLimits.SingleLine) Offset(scrollState.value.toFloat(), 0f)
          else Offset(0f, scrollState.value.toFloat())
        },
      ),
  )
}

@Composable
private fun InkSecureTextField(
  state: TextFieldState,
  modifier: Modifier,
  enabled: Boolean,
  textStyle: TextStyle,
  decoration: FieldDecoration,
  inputTransformation: InputTransformation?,
  textObfuscationMode: TextObfuscationMode,
  textObfuscationCharacter: Char,
  keyboardOptions: KeyboardOptions,
  onKeyboardAction: KeyboardActionHandler?,
  interactionSource: MutableInteractionSource?,
) {
  val source = interactionSource ?: remember { MutableInteractionSource() }
  val tracker = remember { CursorTracker() }
  val colors = InkTheme.colors
  BasicSecureTextField(
    state = state,
    modifier = modifier,
    enabled = enabled,
    inputTransformation = inputTransformation,
    textStyle = resolveTextStyle(textStyle, enabled),
    keyboardOptions = keyboardOptions,
    onKeyboardAction = onKeyboardAction,
    onTextLayout = { getResult -> tracker.layout = getResult },
    interactionSource = source,
    cursorBrush = SolidColor(Color.Unspecified),
    decorator =
      fieldDecorator(
        state = state,
        decoration = decoration,
        enabled = enabled,
        showCursor = enabled,
        interactionSource = source,
        tracker = tracker,
        cursorColor = if (decoration.isError) colors.error else colors.primary,
        // Secure fields scroll internally; the cursor is clamped to the visible area instead.
        scrollOffset = { Offset.Zero },
      ),
    textObfuscationMode = textObfuscationMode,
    textObfuscationCharacter = textObfuscationCharacter,
  )
}

@Composable
private fun resolveTextStyle(textStyle: TextStyle, enabled: Boolean): TextStyle {
  val colors = InkTheme.colors
  val color = textStyle.color.takeOrElse { if (enabled) colors.onSurface else colors.disabled }
  return textStyle.merge(TextStyle(color = color))
}

@Composable
private fun fieldDecorator(
  state: TextFieldState,
  decoration: FieldDecoration,
  enabled: Boolean,
  showCursor: Boolean,
  interactionSource: MutableInteractionSource,
  tracker: CursorTracker,
  cursorColor: Color,
  scrollOffset: () -> Offset,
): TextFieldDecorator {
  val colors = InkTheme.colors
  val typography = InkTheme.typography
  val focused by interactionSource.collectIsFocusedAsState()
  val lineColor =
    when {
      !enabled -> colors.disabled
      decoration.isError -> colors.error
      else -> colors.outline
    }
  val lineWidth =
    if (focused || decoration.isError) TextFieldDefaults.FocusedBorderThickness
    else TextFieldDefaults.UnfocusedBorderThickness
  val secondaryColor =
    when {
      !enabled -> colors.disabled
      decoration.isError -> colors.error
      else -> colors.onSurfaceVariant
    }
  val shape = InkTheme.shapes.extraSmall
  return TextFieldDecorator { innerTextField ->
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
      if (decoration.label != null) {
        CompositionLocalProvider(LocalContentColor provides secondaryColor) {
          ProvideTextStyle(typography.labelLarge, decoration.label)
        }
      }
      val container =
        when (decoration.style) {
          FieldStyle.Outlined -> Modifier.border(lineWidth, lineColor, shape)
          FieldStyle.Underlined ->
            Modifier.drawBehind {
              val stroke = lineWidth.toPx()
              drawRect(lineColor, Offset(0f, size.height - stroke), Size(size.width, stroke))
            }
        }
      Row(
        container
          .defaultMinSize(minHeight = TextFieldDefaults.MinHeight)
          .padding(horizontal = if (decoration.style == FieldStyle.Outlined) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        CompositionLocalProvider(
          LocalContentColor provides if (enabled) colors.onSurface else colors.disabled,
        ) {
          decoration.leadingIcon?.invoke()
          Box(Modifier.weight(1f).padding(vertical = 12.dp)) {
            if (decoration.placeholder != null && state.text.isEmpty()) {
              CompositionLocalProvider(LocalContentColor provides colors.onSurfaceVariant) {
                ProvideTextStyle(typography.bodyLarge, decoration.placeholder)
              }
            }
            Box(
              Modifier.drawWithContent {
                drawContent()
                if (!showCursor || !focused) return@drawWithContent
                val selection = state.selection
                if (!selection.collapsed) return@drawWithContent
                val layout = tracker.layout?.invoke() ?: return@drawWithContent
                val offset = selection.start.coerceIn(0, layout.layoutInput.text.length)
                val rect = layout.getCursorRect(offset).translate(-scrollOffset())
                val width = TextFieldDefaults.CursorWidth.toPx()
                val x = rect.left.coerceIn(0f, maxOf(0f, size.width - width))
                drawRect(cursorColor, Offset(x, rect.top), Size(width, rect.height))
              },
            ) {
              innerTextField()
            }
          }
          decoration.trailingIcon?.invoke()
        }
      }
      if (decoration.supportingText != null) {
        CompositionLocalProvider(LocalContentColor provides secondaryColor) {
          ProvideTextStyle(typography.bodySmall, decoration.supportingText)
        }
      }
    }
  }
}

@Preview
@Composable
private fun TextFieldPreview() {
  InkTheme {
    Surface {
      Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        OutlinedTextField(
          state = rememberTextFieldState("https://example.com/feed.xml"),
          label = { Text("Feed URL") },
          lineLimits = TextFieldLineLimits.SingleLine,
        )
        TextField(
          state = rememberTextFieldState(),
          label = { Text("Name") },
          placeholder = { Text("Optional") },
        )
        OutlinedSecureTextField(
          state = rememberTextFieldState("hunter2"),
          label = { Text("Password") },
          isError = true,
          supportingText = { Text("Wrong password") },
        )
      }
    }
  }
}
