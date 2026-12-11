package me.ash.reader.ui.page.home.reading

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.Text
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import me.ash.reader.R
import me.ash.reader.ui.ext.requiresBidi
import me.ash.reader.ui.theme.applyTextDirection

/** Paper: the space between the source line and the headline. */
private val SourceSpacing = 8.dp

/** Paper: the space between the headline and the byline. */
private val HeadlineSpacing = 12.dp

/**
 * The article's head, as Paper sets it: the source in Sans 15 `ink2`, the headline in the reading
 * face at 30/36, 600 (`display`), and a byline in Sans 15 `ink2` ("Mara Lindqvist · Dec 10 · 9 min
 * read"). No rule separates it from the body; the space below does.
 *
 * Read Ink: draw it inside `ReadingTheme`, so the headline is in the chosen typeface. The title
 * style preferences (bold, uppercase, alignment) are no longer applied: Paper's head is fixed.
 *
 * @param readingMinutes the article's reading time, or null while it is unknown.
 * @param onLinkClick called when the source or byline line is tapped, to open the article's page
 *   (upstream opens it from a tap anywhere on the head); null when there is no page. The headline
 *   takes no taps, so a tap on it, often in the middle of the page, shows or hides the toolbars.
 */
@Composable
fun Metadata(
    feedName: String,
    title: String,
    publishedDate: Date,
    modifier: Modifier = Modifier,
    author: String? = null,
    readingMinutes: Int? = null,
    onLinkClick: (() -> Unit)? = null,
) {
    val colors = InkTheme.colors
    val type = InkTheme.type
    val locale = LocalConfiguration.current.locales[0]
    val dateString =
        remember(publishedDate, locale) {
            val now = Calendar.getInstance()
            val then = Calendar.getInstance().apply { time = publishedDate }
            val skeleton = if (now.get(Calendar.YEAR) == then.get(Calendar.YEAR)) "MMMd" else "MMMdyyyy"
            val pattern = android.text.format.DateFormat.getBestDateTimePattern(locale, skeleton)
            SimpleDateFormat(pattern, locale).format(publishedDate)
        }
    val separator = stringResource(R.string.read_ink_reader_byline_separator)
    val minutes =
        readingMinutes?.let { pluralStringResource(R.plurals.read_ink_reader_minutes_read, it, it) }
    val byline =
        // Feeds often indent dc:creator over several lines; collapse that to one line.
        listOfNotNull(
            author?.replace(Regex("\\s+"), " ")?.trim()?.takeIf { it.isNotEmpty() },
            dateString,
            minutes,
        )
            .joinToString(separator)

    // Only as wide as the text, so a tap beside a short line still reaches the page.
    val linkModifier =
        if (onLinkClick == null) Modifier else Modifier.clickable(onClick = onLinkClick)
    Column(modifier = modifier.fillMaxWidth()) {
        if (feedName.isNotBlank()) {
            Text(
                modifier = linkModifier,
                text = feedName,
                color = colors.ink2,
                style = type.meta,
            )
        }
        Text(
            modifier =
                Modifier.fillMaxWidth().padding(top = SourceSpacing, bottom = HeadlineSpacing),
            text = title,
            color = colors.ink,
            style = type.display.applyTextDirection(requiresBidi = title.requiresBidi()),
        )
        Text(
            modifier = linkModifier,
            text = byline,
            color = colors.ink2,
            style = type.meta,
        )
    }
}

/**
 * Read Ink: how long [text] takes to read, in whole minutes (at least one): about 230 words a
 * minute, counting characters of scripts written without spaces at about 500 a minute.
 */
internal fun readingMinutes(text: String): Int {
    var words = 0
    var unspaced = 0
    var inWord = false
    for (char in text) {
        when {
            char.isWhitespace() -> inWord = false
            Character.isIdeographic(char.code) ||
                Character.UnicodeScript.of(char.code) in UnspacedScripts -> {
                unspaced++
                inWord = false
            }
            !inWord -> {
                words++
                inWord = true
            }
        }
    }
    val minutes = words / 230.0 + unspaced / 500.0
    return kotlin.math.ceil(minutes).toInt().coerceAtLeast(1)
}

private val UnspacedScripts =
    setOf(
        Character.UnicodeScript.HAN,
        Character.UnicodeScript.HIRAGANA,
        Character.UnicodeScript.KATAKANA,
        Character.UnicodeScript.THAI,
        Character.UnicodeScript.LAO,
        Character.UnicodeScript.KHMER,
        Character.UnicodeScript.MYANMAR,
    )
