package dev.sargunv.ink.legacy

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle

/**
 * The preferred color for text and icons at this point in the hierarchy. Containers such as
 * [Surface], [Button] and [Scaffold] set it from their background, and [Text] and [Icon] read it
 * when no color is given.
 */
public val LocalContentColor: ProvidableCompositionLocal<Color> = compositionLocalOf { Color.Black }

/**
 * The text style [Text] uses by default. [InkTheme] sets it to `typography.bodyLarge`, and
 * components set the role they need, for example `labelLarge` inside buttons.
 */
public val LocalTextStyle: ProvidableCompositionLocal<TextStyle> =
  compositionLocalOf(structuralEqualityPolicy()) { TextStyle.Default }

/** Merges [value] into the current [LocalTextStyle] for [content]. */
@Composable
public fun ProvideTextStyle(value: TextStyle, content: @Composable () -> Unit) {
  val merged = LocalTextStyle.current.merge(value)
  CompositionLocalProvider(LocalTextStyle provides merged, content = content)
}
