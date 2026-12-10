package dev.sargunv.ink

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.icons.InkIcons
import dev.sargunv.ink.internal.RowFrame

/**
 * An item in a list of articles, as in Instapaper's list: a source line, the headline, a short
 * summary, and an optional thumbnail at the end.
 *
 * - The [source] line ("The Verge · 2h") is interface 14 in [InkColors.ink2], followed by a small
 *   filled star when [starred]. An app may let people turn on the feed's icon before it
 *   ([sourceIcon]), a [ArticleRowDefaults.SourceIconSize] square with no frame, drawn in grayscale;
 *   Paper leaves it off by default.
 * - The [headline] is the reading face at 18/23.5, up to three lines: 600 while [unread], 400 once
 *   read ([InkType.head] and [InkType.headRead]). Weight is the only unread mark; there is no dot.
 * - The [summary] is interface 15/21 in [InkColors.ink2], two lines at most, the page's lighter
 *   level, so each item reads as a headline and a whisper.
 * - The [thumbnail] slot is a 72 dp square at the end with no frame, its top edge on the headline's
 *   cap height. Its space is reserved and filled with [InkColors.wash] before the image loads, so
 *   loading never reflows the list. Draw images in grayscale; see
 *   [ArticleRowDefaults.thumbnailColorFilter]. The thumbnail is not inverted while the row is
 *   pressed: inside it, [InkTheme.colors] are the page's.
 *
 * A hairline separates rows, 12 dp past the gutter on both sides; leave it off the last row before
 * a date divider or the end of the list. While pressed, or while [inverted], the row inverts within
 * that extent, instantly and for at least 80 ms, and no hairline touches the block. Keep [inverted]
 * true while its long-press menu is open, and for the open article's row in a two-pane layout; call
 * the menu from a `Box` around the row, with [MenuAnchor.BelowRowAtBlockStart].
 *
 * @param headline the article's title.
 * @param onClick called when the row is tapped, to open the article.
 * @param modifier the [Modifier] for the row.
 * @param source the source and age, one line, ellipsized; null for none.
 * @param sourceIcon the source's icon before the [source] line, filling a
 *   [ArticleRowDefaults.SourceIconSize] square; null for none. Like the thumbnail, it keeps its
 *   look while the row is pressed.
 * @param summary the article's first lines; null for none.
 * @param unread whether the article is unread, which sets the headline's weight.
 * @param starred whether to show the filled star after the source line.
 * @param thumbnail the thumbnail, filling a [ArticleRowDefaults.ThumbnailSize] square; null for an
 *   article without an image, which lets the text run to the end.
 * @param showHairline whether a hairline closes the row.
 * @param inverted keeps the row inverted while not pressed.
 * @param enabled whether the row can be tapped.
 * @param onLongClick called when the row is long-pressed, to open its action menu.
 * @param interactionSource the row's [MutableInteractionSource], to observe its presses.
 */
@Composable
public fun ArticleRow(
  headline: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  source: String? = null,
  sourceIcon: (@Composable () -> Unit)? = null,
  summary: String? = null,
  unread: Boolean = true,
  starred: Boolean = false,
  thumbnail: (@Composable () -> Unit)? = null,
  showHairline: Boolean = true,
  inverted: Boolean = false,
  enabled: Boolean = true,
  onLongClick: (() -> Unit)? = null,
  interactionSource: MutableInteractionSource? = null,
) {
  val space = InkTheme.space
  val type = InkTheme.type
  // Weight is the only visible unread mark; accessibility services hear it as a state.
  val unreadState = stringResource(R.string.ink_item_unread)
  RowFrame(
    modifier = if (unread) modifier.semantics { stateDescription = unreadState } else modifier,
    minHeight = 0.dp,
    onClick = onClick,
    onLongClick = onLongClick,
    enabled = enabled,
    inverted = inverted,
    role = Role.Button,
    blockStart = space.ruleInset,
    hairline = showHairline,
    hairlineStart = space.ruleInset,
    interactionSource = interactionSource,
  ) {
    val colors = InkTheme.colors
    Column(Modifier.padding(ArticleRowDefaults.ContentPadding)) {
      if (source != null || starred) {
        Row(verticalAlignment = Alignment.CenterVertically) {
          if (sourceIcon != null && source != null) {
            Box(
              Modifier.size(ArticleRowDefaults.SourceIconSize).clipToBounds(),
              propagateMinConstraints = true,
            ) {
              UninvertedScope(sourceIcon)
            }
            Spacer(Modifier.width(ArticleRowDefaults.SourceIconGap))
          }
          if (source != null) {
            Text(
              source,
              modifier = Modifier.weight(1f, fill = false),
              style = type.source,
              color = colors.ink2,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (starred) {
            if (source != null) Spacer(Modifier.width(ArticleRowDefaults.StarGap))
            Icon(
              InkIcons.StarOn,
              contentDescription = stringResource(R.string.ink_item_starred),
              tint = colors.ink2,
              size = InkTheme.size.iconInline,
            )
          }
        }
      }
      Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f)) {
          Text(
            headline,
            modifier = Modifier.padding(vertical = ArticleRowDefaults.HeadlineGap),
            style = if (unread) type.head else type.headRead,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
          if (summary != null) {
            Text(
              summary,
              style = type.meta.copy(lineHeight = ArticleRowDefaults.SummaryLineHeight),
              color = colors.ink2,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        if (thumbnail != null) {
          Spacer(Modifier.width(ArticleRowDefaults.ThumbnailGap))
          Box(
            Modifier.padding(top = ArticleRowDefaults.ThumbnailTop)
              .size(ArticleRowDefaults.ThumbnailSize)
              .background(colors.wash)
              .clipToBounds(),
            propagateMinConstraints = true,
          ) {
            // A photo keeps its look while the row is pressed, and its image request survives it.
            UninvertedScope(thumbnail)
          }
        }
      }
    }
  }
}

/** Default values for [ArticleRow]. */
public object ArticleRowDefaults {
  /** 16 dp above the source line, 17 below the summary, and the 24 dp gutter at the sides. */
  public val ContentPadding: PaddingValues =
    PaddingValues(start = 24.dp, top = 16.dp, end = 24.dp, bottom = 17.dp)

  /** 4 dp above and below the headline. */
  public val HeadlineGap: Dp = 4.dp

  /** 5 dp between the source line and the star. */
  public val StarGap: Dp = 5.dp

  /** 16 dp, the side of the source line's icon, about the height of its capitals and descenders. */
  public val SourceIconSize: Dp = 16.dp

  /** 6 dp between the source line's icon and its text. */
  public val SourceIconGap: Dp = 6.dp

  /** 21 sp, the summary's line height. */
  public val SummaryLineHeight: TextUnit = 21.sp

  /** 72 dp, the thumbnail's side. */
  public val ThumbnailSize: Dp = 72.dp

  /** 16 dp between the text and the thumbnail. */
  public val ThumbnailGap: Dp = 16.dp

  /** 9 dp from the top of the headline's line box to the thumbnail, its cap height. */
  public val ThumbnailTop: Dp = 9.dp

  /**
   * A color filter that draws a thumbnail as Paper shows images: grayscale, with contrast raised by
   * 8% so small photos hold up on the panel's 16 levels, and dimmed on a dark theme; see
   * [ImageDefaults.colorFilter].
   */
  public fun thumbnailColorFilter(colors: InkColors): ColorFilter =
    ImageDefaults.colorFilter(colors, contrast = ImageDefaults.ThumbnailContrast)
}

@Preview(widthDp = 440)
@Composable
private fun ArticleRowPreview() {
  InkTheme {
    Column(Modifier.fillMaxWidth()) {
      ArticleRow(
        headline = "Boox’s Palma 2 Pro puts a color E Ink screen in your pocket",
        onClick = {},
        source = "The Verge · 2h",
        summary = "The phone-shaped e-reader adds a Kaleido 3 panel and a faster chip.",
        thumbnail = {},
      )
      ArticleRow(
        headline = "The long, strange afterlife of RSS",
        onClick = {},
        source = "Ars Technica · 3h",
        summary =
          "Two decades after it was declared dead, the humble feed quietly powers podcasts.",
        starred = true,
        unread = false,
        showHairline = false,
      )
    }
  }
}
