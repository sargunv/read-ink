package me.ash.reader.ui.page.settings.display

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.InkRefreshMode
import dev.sargunv.ink.LocalInkDisplay
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SectionHeadingDefaults
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.pagedVerticalScroll
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.EinkFullRefreshEveryPreference
import me.ash.reader.infrastructure.preference.EinkScrollCleanupPreference
import me.ash.reader.infrastructure.preference.LocalEinkFlashPopups
import me.ash.reader.infrastructure.preference.LocalEinkFullRefreshEvery
import me.ash.reader.infrastructure.preference.LocalEinkPaging
import me.ash.reader.infrastructure.preference.LocalEinkScrollCleanup
import me.ash.reader.infrastructure.preference.LocalEinkVolumeKeys
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.einkScrollCleanup
import me.ash.reader.ui.component.base.rememberInkRefreshMode
import me.ash.reader.ui.ext.showToastLong

/**
 * Read Ink's E-ink display settings (Paper section 7): which Boox refresh mode Read Ink is in, with
 * HD recommended and a way to E-ink Center; page turning ("Turn pages instead of scrolling", "Turn
 * pages with volume keys", Paper 4.18); the opt-in refreshes ("Clean up after long scrolls",
 * "Full refresh every N screens", "Refresh screen"); and the "Flash new popups once" experiment.
 *
 * Nothing here refreshes the panel on its own except the settings the reader turns on and the
 * "Refresh screen" row. Off Boox, the rows are drawn disabled (and switches off) with the reason,
 * since they would change nothing.
 */
@Composable
fun EinkDisplayPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val display = LocalInkDisplay.current
    val mode = rememberInkRefreshMode()
    val scrollCleanup = LocalEinkScrollCleanup.current
    val fullRefreshEvery = LocalEinkFullRefreshEvery.current
    val flashPopups = LocalEinkFlashPopups.current
    val paging = LocalEinkPaging.current
    val volumeKeys = LocalEinkVolumeKeys.current
    val scrollState = rememberScrollState()
    val pagedState = rememberPagedState(scrollState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.read_ink_eink_display),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(scrollState)
                .pagedVerticalScroll(pagedState)
        ) {
            SectionHeading(
                text = stringResource(R.string.read_ink_mode),
                contentPadding = SectionHeadingDefaults.FirstContentPadding,
            )
            SettingsRow(
                title = stringResource(R.string.read_ink_refresh_mode),
                onClick = null,
                // Until the mode has been read, an empty line keeps the row's height, so the page
                // doesn't reflow (or say "unknown") a frame later.
                description = when {
                    !display.isEink -> stringResource(R.string.read_ink_refresh_mode_not_eink_desc)
                    mode == null -> ""
                    mode == InkRefreshMode.Standard ->
                        stringResource(R.string.read_ink_refresh_mode_standard_desc)
                    mode == InkRefreshMode.Speed ->
                        stringResource(R.string.read_ink_refresh_mode_speed_desc)
                    mode == InkRefreshMode.SystemSpeed ->
                        stringResource(R.string.read_ink_refresh_mode_system_speed_desc)
                    else -> stringResource(R.string.read_ink_refresh_mode_unknown_desc)
                },
                showHairline = display.isEink,
            )
            if (display.isEink) {
                if (display.canOpenRefreshSettings) {
                    SettingsRow(
                        title = stringResource(R.string.read_ink_open_eink_center),
                        onClick = {
                            if (!display.openRefreshSettings()) {
                                context.showToastLong(
                                    resources.getString(R.string.read_ink_open_eink_center_unavailable)
                                )
                            }
                        },
                        description = stringResource(
                            if (mode == InkRefreshMode.Standard) {
                                R.string.read_ink_open_eink_center_standard_desc
                            } else {
                                R.string.read_ink_open_eink_center_desc
                            }
                        ),
                        end = SettingsRowEnd.Chevron,
                        showHairline = false,
                    )
                } else {
                    // No known way to open E-ink Center on this device: say where it is instead of
                    // drawing a row that looks like it navigates.
                    SettingsRow(
                        title = stringResource(R.string.read_ink_eink_center),
                        onClick = null,
                        // In HD or Regal there is nothing to fix: say where the mode is set.
                        description = stringResource(
                            if (mode == InkRefreshMode.Standard) {
                                R.string.read_ink_eink_center_standard_desc
                            } else {
                                R.string.read_ink_open_eink_center_unavailable
                            }
                        ),
                        showHairline = false,
                    )
                }
            }

            // Pages (Paper 4.18) work on any display, so these rows are never disabled.
            SectionHeading(text = stringResource(R.string.read_ink_pages))
            SettingsRow(
                title = stringResource(R.string.read_ink_turn_pages),
                onClick = { (!paging).put(context, scope) },
                description = stringResource(R.string.read_ink_turn_pages_desc),
                end = SettingsRowEnd.Switch(paging.value),
            )
            SettingsRow(
                title = stringResource(R.string.read_ink_volume_keys),
                onClick = { (!volumeKeys).put(context, scope) },
                description = stringResource(R.string.read_ink_volume_keys_desc),
                end = SettingsRowEnd.Switch(volumeKeys.value),
                showHairline = false,
            )

            SectionHeading(text = stringResource(R.string.read_ink_refresh))
            // Until the reader sets it, the clean-up follows the mode: on in Speed, off in every
            // other mode. Toggling it sets it for every mode.
            val cleansUp = scrollCleanup.isOnIn(mode)
            SettingsRow(
                title = stringResource(R.string.read_ink_clean_up_after_long_scrolls),
                onClick = {
                    val next =
                        if (cleansUp) EinkScrollCleanupPreference.OFF
                        else EinkScrollCleanupPreference.ON
                    next.put(context, scope)
                },
                description = stringResource(R.string.read_ink_clean_up_after_long_scrolls_desc),
                // It only applies to scrolling: a page turn is one jump, with nothing to clean up.
                end = SettingsRowEnd.Switch(display.isEink && cleansUp && !paging.value),
                enabled = display.isEink && !paging.value,
                disabledReason = stringResource(
                    if (display.isEink) R.string.read_ink_clean_up_paged_reason
                    else R.string.read_ink_display_not_eink_short
                ),
            )
            ChoiceMenuRow(
                title = stringResource(R.string.read_ink_full_refresh_every),
                description = stringResource(R.string.read_ink_full_refresh_every_desc),
                enabled = display.isEink,
                disabledReason = stringResource(R.string.read_ink_display_not_eink_short),
                options = EinkFullRefreshEveryPreference.values.map {
                    RadioDialogOption(
                        text = it.toDesc(context),
                        selected = it == fullRefreshEvery,
                    ) {
                        it.put(context, scope)
                    }
                },
            )
            SettingsRow(
                title = stringResource(R.string.read_ink_refresh_screen),
                onClick = { display.requestFullRefresh() },
                description = stringResource(R.string.read_ink_refresh_screen_desc),
                enabled = display.isEink,
                disabledReason = stringResource(R.string.read_ink_display_not_eink_short),
                showHairline = false,
            )

            SectionHeading(text = stringResource(R.string.read_ink_experiments))
            SettingsRow(
                title = stringResource(R.string.read_ink_flash_new_popups),
                onClick = { (!flashPopups).put(context, scope) },
                description = stringResource(R.string.read_ink_flash_new_popups_desc),
                end = SettingsRowEnd.Switch(display.isEink && flashPopups.value),
                enabled = display.isEink,
                disabledReason = stringResource(R.string.read_ink_display_not_eink_short),
                showHairline = false,
            )
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}
