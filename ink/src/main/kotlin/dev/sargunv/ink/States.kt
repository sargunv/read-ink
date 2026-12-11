package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.icons.InkIcons

/** Default values for [EmptyState] and [ErrorState]. */
public object StateDefaults {
  /** The padding around a state: the gutter at the sides, 48 dp above and below. */
  public val ContentPadding: PaddingValues = PaddingValues(horizontal = 24.dp, vertical = 48.dp)

  /** 24 dp between a state's text and its button. */
  public val ButtonSpacing: Dp = 24.dp

  /** The dinkus over an empty state's sentence. */
  public const val Dinkus: String = "* * *"
}

/**
 * Says that there is nothing here, as a book does at the end of a section: a dinkus, one sentence
 * in the reading face's italic ([InkType.dek]), and optionally one [ButtonKind.Secondary] button
 * that offers a way on ("Show all articles"). Centred in the width it is given.
 *
 * @param message the sentence ("No unread articles.").
 * @param modifier the [Modifier] for the state.
 * @param actionLabel the button's label, or null for no button.
 * @param onAction called when the button is tapped.
 * @param contentPadding the padding around the state.
 */
@Composable
public fun EmptyState(
  message: String,
  modifier: Modifier = Modifier,
  actionLabel: String? = null,
  onAction: () -> Unit = {},
  contentPadding: PaddingValues = StateDefaults.ContentPadding,
) {
  val type = InkTheme.type
  Column(
    modifier.fillMaxWidth().padding(contentPadding),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Text(
      StateDefaults.Dinkus,
      Modifier.clearAndSetSemantics {},
      style = type.entry,
      textAlign = TextAlign.Center,
    )
    Spacer(Modifier.height(12.dp))
    Text(message, style = type.dek, textAlign = TextAlign.Center)
    if (actionLabel != null) {
      Spacer(Modifier.height(StateDefaults.ButtonSpacing))
      Button(onClick = onAction, kind = ButtonKind.Secondary) { Text(actionLabel) }
    }
  }
}

/**
 * Says that something went wrong and offers a way on, usually to try again: the [InkIcons.Alert]
 * glyph and a one-line [summary] in [InkType.rowTitle] (600), an [explanation] in plain words in
 * [InkColors.ink2], and a [ButtonKind.Secondary] button. Centred in the width it is given.
 *
 * @param summary what went wrong, in one line ("Couldn't load articles").
 * @param actionLabel the button's label, usually "Try again".
 * @param onAction called when the button is tapped.
 * @param modifier the [Modifier] for the state.
 * @param explanation why, and what to do, in plain words; or null.
 * @param contentPadding the padding around the state.
 */
@Composable
public fun ErrorState(
  summary: String,
  actionLabel: String,
  onAction: () -> Unit,
  modifier: Modifier = Modifier,
  explanation: String? = null,
  contentPadding: PaddingValues = StateDefaults.ContentPadding,
) {
  val explanationText: (@Composable () -> Unit)? = explanation?.let { text ->
    @Composable { Text(text, textAlign = TextAlign.Center) }
  }
  ErrorState(
    summary = summary,
    actionLabel = actionLabel,
    onAction = onAction,
    modifier = modifier,
    horizontalAlignment = Alignment.CenterHorizontally,
    contentPadding = contentPadding,
    explanation = explanationText,
  )
}

/**
 * An [ErrorState] whose [explanation] is content of its own, such as a sentence with an
 * [InlineLink] to a bug tracker, and which can sit at the start of the page instead of in its
 * middle: above a long report (a crash's stack trace), say, where a centred block would float.
 *
 * The explanation is drawn in [InkType.meta] in [InkColors.ink2] (both provided to it as the
 * defaults for [Text]).
 *
 * @param summary what went wrong, in one line ("The app stopped").
 * @param actionLabel the button's label ("Try again", "Copy error report").
 * @param onAction called when the button is tapped.
 * @param modifier the [Modifier] for the state.
 * @param horizontalAlignment where the glyph, summary, explanation and button sit across the width:
 *   centred by default, or [Alignment.Start] above other content.
 * @param contentPadding the padding around the state.
 * @param explanation why, and what to do; or null.
 */
@Composable
public fun ErrorState(
  summary: String,
  actionLabel: String,
  onAction: () -> Unit,
  modifier: Modifier = Modifier,
  horizontalAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
  contentPadding: PaddingValues = StateDefaults.ContentPadding,
  explanation: (@Composable () -> Unit)?,
) {
  val type = InkTheme.type
  Column(
    modifier.fillMaxWidth().padding(contentPadding),
    horizontalAlignment = horizontalAlignment,
  ) {
    Row(
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(InkIcons.Alert, contentDescription = null, size = InkTheme.size.iconInline)
      Text(summary, style = type.rowTitle, maxLines = 1)
    }
    if (explanation != null) {
      Spacer(Modifier.height(4.dp))
      CompositionLocalProvider(
        LocalContentColor provides InkTheme.colors.ink2,
        LocalTextStyle provides type.meta,
        content = explanation,
      )
    }
    Spacer(Modifier.height(StateDefaults.ButtonSpacing))
    Button(onClick = onAction, kind = ButtonKind.Secondary) { Text(actionLabel) }
  }
}

@Preview(widthDp = 440)
@Composable
private fun StatesPreview() {
  InkTheme {
    Column(Modifier.background(InkTheme.colors.paper)) {
      EmptyState("No unread articles.", actionLabel = "Show all articles")
      ErrorState(
        "Couldn't load articles",
        actionLabel = "Try again",
        onAction = {},
        explanation = "The server didn't answer. Check the connection and try again.",
      )
    }
  }
}
