package dev.sargunv.ink.internal

/**
 * The text for a count at a row's or menu item's end: nothing for zero (or less), the number up to
 * [max], and "[max]+" above it, so the column never grows past four characters.
 */
internal fun formatCount(count: Int, max: Int = 999): String? =
  when {
    count <= 0 -> null
    count > max -> "$max+"
    else -> count.toString()
  }
