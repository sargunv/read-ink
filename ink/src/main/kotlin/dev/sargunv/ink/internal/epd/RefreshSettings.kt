package dev.sargunv.ink.internal.epd

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Opens Boox's per-app E-ink settings (E-ink Center, or EinkWise on newer firmware) for the calling
 * app, where the device offers a way to.
 *
 * Boox exposes no documented intent for these settings, so each of [candidates] is resolved with
 * the package manager before it is started, and nothing is started where none resolves. Add an
 * intent here only once it has been confirmed on a device (for example with `adb shell cmd package
 * query-activities`), so the button an app shows never opens the wrong page.
 */
internal object RefreshSettings {
  /** Intents that open the per-app E-ink settings for a package, in the order to try them. */
  private val candidates: List<(packageName: String) -> Intent> = emptyList()

  /** Whether a candidate resolves, so [open] would start something. */
  fun canOpen(context: Context, isEink: Boolean): Boolean =
    isEink &&
      candidates.any { it(context.packageName).resolveActivity(context.packageManager) != null }

  /** Starts the first candidate that resolves; returns whether one was started. */
  fun open(context: Context, isEink: Boolean): Boolean {
    if (!isEink) {
      Log.d(EpdLogTag, "openRefreshSettings -> SKIPPED (no Onyx panel)")
      return false
    }
    for (candidate in candidates) {
      val intent = candidate(context.packageName)
      if (intent.resolveActivity(context.packageManager) == null) continue
      return try {
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        Log.d(EpdLogTag, "openRefreshSettings -> ok intent=$intent")
        true
      } catch (e: ActivityNotFoundException) {
        Log.w(EpdLogTag, "openRefreshSettings failed", e)
        false
      } catch (e: SecurityException) {
        Log.w(EpdLogTag, "openRefreshSettings failed", e)
        false
      }
    }
    Log.d(EpdLogTag, "openRefreshSettings -> SKIPPED (no known intent resolves)")
    return false
  }
}
