package me.ash.reader.ui.ext

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import me.ash.reader.R

/**
 * Read Ink: copies [link] to the clipboard, labelled [title], saying so where the system does not
 * (before Android 13).
 */
fun Context.copyLink(title: String?, link: String) {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(title ?: link, link))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        showToast(getString(R.string.read_ink_reader_link_copied))
    }
}
