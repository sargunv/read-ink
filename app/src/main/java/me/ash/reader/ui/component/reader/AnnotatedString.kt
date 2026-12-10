/*
 * Feeder: Android RSS reader app
 * https://gitlab.com/spacecowboy/Feeder
 *
 * Copyright (C) 2022  Jonas Kalderstam
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package me.ash.reader.ui.component.reader

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.ParagraphStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle

class AnnotatedParagraphStringBuilder {

    // Private for a reason
    private val builder: AnnotatedString.Builder = AnnotatedString.Builder()

    private val poppedComposableStyles = mutableListOf<ComposableStyleWithStartEnd>()
    val composableStyles = mutableListOf<ComposableStyleWithStartEnd>()
    val lastTwoChars: MutableList<Char> = mutableListOf()

    /** Read Ink: whether anything but whitespace has been appended, so blank paragraphs are skipped. */
    var hasContent: Boolean = false
        private set

    /** Read Ink: whether this paragraph is a subhead, which takes more space above it. */
    var isHeading: Boolean = false

    val length: Int
        get() = builder.length

    val endsWithWhitespace: Boolean
        get() {
            if (lastTwoChars.isEmpty()) {
                return true
            }
            lastTwoChars.peekLatest()?.let { latest ->
                // Non-breaking space (160) is not caught by trim or whitespace identification
                if (latest.isWhitespace() || latest.code == 160) {
                    return true
                }
            }

            return false
        }

    fun pushStyle(style: SpanStyle): Int = builder.pushStyle(style = style)

    fun pushStyle(style: ParagraphStyle): Int = builder.pushStyle(style)

    fun pop(index: Int) = builder.pop(index)

    fun pop() = builder.pop()

    fun pushComposableStyle(style: @Composable () -> TextStyle): Int {
        composableStyles.add(ComposableStyleWithStartEnd(style = style, start = builder.length))
        return composableStyles.lastIndex
    }

    fun popComposableStyle(index: Int) {
        poppedComposableStyles.add(composableStyles.removeAt(index).copy(end = builder.length))
    }

    fun pushLink(link: LinkAnnotation) = builder.pushLink(link)

    fun append(text: String) {
        if (text.count() >= 2) {
            lastTwoChars.pushMaxTwo(text.secondToLast())
        }
        if (text.isNotEmpty()) {
            lastTwoChars.pushMaxTwo(text.last())
        }
        if (!hasContent && text.any { !it.isWhitespace() && it.code != 160 }) hasContent = true
        builder.append(text)
    }

    fun append(char: Char) {
        lastTwoChars.pushMaxTwo(char)
        if (!char.isWhitespace() && char.code != 160) hasContent = true
        builder.append(char)
    }

    /**
     * The text with its composable styles resolved. Read Ink: the builder is left as it is, so
     * recomposing does not add the styles again, and a style that sets no paragraph attributes
     * (bold, inline code) is applied as a span only: a paragraph style over part of a text would
     * break it into a paragraph of its own.
     */
    @Composable
    fun toAnnotatedString(): AnnotatedString {
        val base = builder.toAnnotatedString()
        val ranges =
            poppedComposableStyles.cleanup() +
                composableStyles.map { it.copy(end = base.length) }.cleanup()
        if (ranges.isEmpty()) return base
        val resolved = ranges.map { it to it.style() }
        return AnnotatedString.Builder(base)
            .apply {
                for ((range, style) in resolved) {
                    addStyle(style = style.toSpanStyle(), start = range.start, end = range.end)
                    val paragraphStyle = style.toParagraphStyle()
                    if (paragraphStyle != DefaultParagraphStyle) {
                        addStyle(style = paragraphStyle, start = range.start, end = range.end)
                    }
                }
            }
            .toAnnotatedString()
    }
}

private val DefaultParagraphStyle = ParagraphStyle()

fun AnnotatedParagraphStringBuilder.isEmpty() = lastTwoChars.isEmpty()

fun AnnotatedParagraphStringBuilder.isNotEmpty() = lastTwoChars.isNotEmpty()

fun AnnotatedParagraphStringBuilder.ensureDoubleNewline() {
    when {
        lastTwoChars.isEmpty() -> {
            // Nothing to do
        }

        length == 1 && lastTwoChars.peekLatest()?.isWhitespace() == true -> {
            // Nothing to do
        }

        length == 2 &&
            lastTwoChars.peekLatest()?.isWhitespace() == true &&
            lastTwoChars.peekSecondLatest()?.isWhitespace() == true -> {
            // Nothing to do
        }

        lastTwoChars.peekLatest() == '\n' && lastTwoChars.peekSecondLatest() == '\n' -> {
            // Nothing to do
        }

        lastTwoChars.peekLatest() == '\n' -> {
            append('\n')
        }

        else -> {
            append("\n\n")
        }
    }
}

fun AnnotatedParagraphStringBuilder.ensureSingleNewline() {
    when {
        lastTwoChars.isEmpty() -> {
            // Nothing to do
        }

        length == 1 && lastTwoChars.peekLatest()?.isWhitespace() == true -> {
            // Nothing to do
        }

        lastTwoChars.peekLatest() == '\n' -> {
            // Nothing to do
        }

        else -> {
            append('\n')
        }
    }
}

private fun CharSequence.secondToLast(): Char {
    if (count() < 2) {
        throw NoSuchElementException("List has less than two items.")
    }
    return this[lastIndex - 1]
}

private fun <T> MutableList<T>.pushMaxTwo(item: T) {
    this.add(0, item)
    if (count() > 2) {
        this.removeAt(lastIndex)
    }
}

private fun <T> List<T>.peekLatest(): T? {
    return this.firstOrNull()
}

private fun <T> List<T>.peekSecondLatest(): T? {
    if (count() < 2) {
        return null
    }
    return this[1]
}

data class ComposableStyleWithStartEnd(
    val style: @Composable () -> TextStyle,
    val start: Int,
    val end: Int = -1,
)

private fun List<ComposableStyleWithStartEnd>.cleanup(): List<ComposableStyleWithStartEnd> {
    val sortedStyles =
        this.sortedWith(
            compareBy<ComposableStyleWithStartEnd> { it.start }.thenByDescending { it.end }
        )

    val validStyles = mutableListOf<ComposableStyleWithStartEnd>()

    var lastStyleEnd = -1

    for (currentStyle in sortedStyles) {
        if (currentStyle.start >= currentStyle.end) continue
        if (currentStyle.start < lastStyleEnd) {
            val fixedStart = lastStyleEnd
            if (fixedStart < currentStyle.end) {
                validStyles.add(currentStyle.copy(start = fixedStart))
                lastStyleEnd = currentStyle.end
            }
        } else {
            validStyles.add(currentStyle)
            lastStyleEnd = currentStyle.end
        }
    }
    return validStyles
}
