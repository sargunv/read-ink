@file:Suppress("SpellCheckingInspection")

package me.ash.reader.ui.ext

import me.ash.reader.BuildConfig

const val GITHUB = "github"
const val FDROID = "fdroid"
const val GOOGLE_PLAY = "googlePlay"

const val isFDroid = BuildConfig.FLAVOR == FDROID
const val isGitHub = BuildConfig.FLAVOR == GITHUB
const val isGooglePlay = BuildConfig.FLAVOR == GOOGLE_PLAY

// Read Ink: a release's version name is its version (0.1.0). Dev and snapshot builds name theirs
// (dev, snapshot-1a2b3c4); they are newer than any release, so no release is an update to them.
val isReleaseVersion = BuildConfig.VERSION_NAME.firstOrNull()?.isDigit() == true
