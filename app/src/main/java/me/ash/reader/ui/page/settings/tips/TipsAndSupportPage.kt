package me.ash.reader.ui.page.settings.tips

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.pagedVerticalScroll
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.BuildConfig
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.OpenLinkPreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.ext.DataStoreKey
import me.ash.reader.ui.ext.dataStore
import me.ash.reader.ui.ext.isGitHub
import me.ash.reader.ui.ext.isReleaseVersion
import me.ash.reader.ui.ext.openURL
import me.ash.reader.ui.ext.put
import me.ash.reader.ui.ext.showToast

/**
 * About Read Ink: a page of rows (the version, which checks for updates, the license, the source
 * code, help, sponsoring and the open source licenses), with no icons and no hero.
 */
@Composable
fun TipsAndSupportPage(
    updateViewModel: UpdateViewModel = hiltViewModel(),
    onBack: () -> Unit,
    navigateToLicenseList: () -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val view = LocalView.current
    // Read Ink: the version name as built, so a snapshot shows which commit it is.
    val currentVersion = BuildConfig.VERSION_NAME
    val canCheckUpdate = isGitHub && isReleaseVersion
    val githubLink = stringResource(R.string.github_link)

    val openLink = { url: String ->
        view.playSoundEffect(SoundEffectConstants.CLICK)
        context.openURL(url, OpenLinkPreference.AutoPreferCustomTabs)
    }

    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(scrollState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.tips_and_support),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        Column(modifier = Modifier.fillMaxSize().einkScrollCleanup(scrollState).pagedVerticalScroll(pagedState)) {
            SettingsRow(
                title = stringResource(R.string.read_ink_about_version),
                onClick =
                    if (canCheckUpdate) {
                        {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            view.playSoundEffect(SoundEffectConstants.CLICK)
                            updateViewModel.checkUpdate(
                                {
                                    context.showToast(resources.getString(R.string.checking_updates))
                                    context.dataStore.put(DataStoreKey.skipVersionNumber, "")
                                },
                                {
                                    if (!it) {
                                        context.showToast(
                                            resources.getString(R.string.is_latest_version)
                                        )
                                    }
                                },
                            )
                        }
                    } else {
                        null
                    },
                description =
                    if (canCheckUpdate) {
                        stringResource(R.string.read_ink_about_version_check_desc, currentVersion)
                    } else {
                        currentVersion
                    },
            )
            SettingsRow(
                title = stringResource(R.string.read_ink_about_license),
                onClick = { openLink("$githubLink/blob/main/LICENSE") },
                description = stringResource(R.string.read_ink_about_license_desc),
                end = SettingsRowEnd.Chevron,
            )
            SettingsRow(
                title = stringResource(R.string.read_ink_about_source),
                onClick = { openLink(githubLink) },
                description = githubLink.removePrefix("https://"),
                end = SettingsRowEnd.Chevron,
            )
            // Read Ink: no help, Telegram or sponsor rows. Upstream's guide, chat and sponsors are
            // Read You's, and Read Ink's questions belong in its own issues, not upstream's.
            SettingsRow(
                title = stringResource(R.string.open_source_licenses),
                onClick = navigateToLicenseList,
                description = stringResource(R.string.read_ink_about_libraries_desc),
                end = SettingsRowEnd.Chevron,
                showHairline = false,
            )
            Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }

    UpdateDialog()
}
