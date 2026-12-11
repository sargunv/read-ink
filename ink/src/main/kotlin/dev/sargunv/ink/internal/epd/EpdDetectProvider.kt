package dev.sargunv.ink.internal.epd

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri

/**
 * Detects the e-ink panel ([OnyxEpd.Detected]) on a background thread when the app process starts.
 *
 * Loading the Onyx SDK's device class takes tens of milliseconds and logs a burst of reflection
 * errors (see the README). Started here, it is usually finished before the first composition needs
 * the panel, instead of running on the main thread during it.
 *
 * A content provider rather than an `androidx.startup` initializer: apps often remove the startup
 * provider to initialize WorkManager themselves, which would silently drop the initializer. It
 * serves no data.
 */
internal class EpdDetectProvider : ContentProvider() {
  override fun onCreate(): Boolean {
    Thread({ OnyxEpd.Detected }, "InkEpdDetect").apply { isDaemon = true }.start()
    return true
  }

  override fun query(
    uri: Uri,
    projection: Array<out String>?,
    selection: String?,
    selectionArgs: Array<out String>?,
    sortOrder: String?,
  ): Cursor? = null

  override fun getType(uri: Uri): String? = null

  override fun insert(uri: Uri, values: ContentValues?): Uri? = null

  override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

  override fun update(
    uri: Uri,
    values: ContentValues?,
    selection: String?,
    selectionArgs: Array<out String>?,
  ): Int = 0
}
