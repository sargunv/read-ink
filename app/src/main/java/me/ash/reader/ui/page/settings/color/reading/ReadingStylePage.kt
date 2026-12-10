package me.ash.reader.ui.page.settings.color.reading

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.InkTheme
import dev.sargunv.ink.SectionHeading
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.SliderRow
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingAutoHideToolbar
import me.ash.reader.infrastructure.preference.LocalReadingBoldCharacters
import me.ash.reader.infrastructure.preference.LocalReadingFonts
import me.ash.reader.infrastructure.preference.LocalReadingHyphenation
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextBold
import me.ash.reader.infrastructure.preference.LocalReadingTextFontSize
import me.ash.reader.infrastructure.preference.LocalReadingTextLineHeight
import me.ash.reader.infrastructure.preference.ReadingFontsPreference
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.infrastructure.preference.ReadingTextAlignPreference
import me.ash.reader.infrastructure.preference.ReadingTextFontSizePreference
import me.ash.reader.infrastructure.preference.ReadingTextLineHeightPreference
import me.ash.reader.infrastructure.preference.ReadingThemePreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.ChoicePage
import me.ash.reader.ui.component.base.ChoicePageOption
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.einkScrollCleanup
import kotlin.math.abs

/** The text sizes the reading view's slider offers, in sp. */
private val TextSizes = 12..26

/** Named line spacings, as multiples of the reader's 18/28 body leading. */
private enum class LineSpacing(val multiple: Float, @StringRes val label: Int) {
    Compact(0.9f, R.string.ink_settings_line_spacing_compact),
    Normal(1.0f, R.string.ink_settings_line_spacing_normal),
    Relaxed(1.15f, R.string.ink_settings_line_spacing_relaxed),
    Loose(1.3f, R.string.ink_settings_line_spacing_loose),
    ;

    companion object {
        /** The named spacing [multiple] was set to, or null for a value set elsewhere. */
        fun of(multiple: Float): LineSpacing? = entries.firstOrNull { abs(it.multiple - multiple) < 0.01f }
    }
}

/**
 * Reading view (Paper `13-settings-reading`, Kobo's reading settings and Kindle's Aa panel): a live
 * specimen, the typeface as a list with a check (each name in its own face), the text size as a
 * slider, line spacing as a menu, and switches for justified text, hyphenation, "Bolder text" and
 * hiding the toolbars. "More" holds the renderer (a sub-page of explained choices), bold
 * characters and the title, text and image pages.
 *
 * Upstream's reading theme presets, toolbar rearranging and pull to switch article have no
 * controls in Paper; their preferences stay stored. [navigateToReadingPageVideo] is not used: the
 * videos page has no settings yet.
 */
@Composable
fun ReadingStylePage(
    onBack: () -> Unit,
    navigateToReadingBoldCharacters: () -> Unit,
    navigateToReadingPageTitle: () -> Unit,
    navigateToReadingPageText: () -> Unit,
    navigateToReadingPageImage: () -> Unit,
    @Suppress("UNUSED_PARAMETER") navigateToReadingPageVideo: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val fonts = LocalReadingFonts.current
    val fontSize = LocalReadingTextFontSize.current
    val lineHeight = LocalReadingTextLineHeight.current
    val align = LocalReadingTextAlign.current
    val hyphenation = LocalReadingHyphenation.current
    val bolder = LocalReadingTextBold.current
    val autoHideToolbar = LocalReadingAutoHideToolbar.current
    val renderer = LocalReadingRenderer.current
    val boldCharacters = LocalReadingBoldCharacters.current
    val isWebView = renderer == ReadingRendererPreference.WebView

    // The renderer's options each need a line of explanation, so they get a sub-page, shown in
    // place of this one (the app has no route for it).
    var rendererPageVisible by rememberSaveable { mutableStateOf(false) }
    if (rendererPageVisible) {
        BackHandler { rendererPageVisible = false }
        ChoicePage(
            title = stringResource(R.string.content_renderer),
            onBack = { rendererPageVisible = false },
            options = ReadingRendererPreference.values.map {
                ChoicePageOption(
                    title = it.toDesc(context),
                    description = stringResource(
                        when (it) {
                            ReadingRendererPreference.WebView ->
                                R.string.ink_settings_renderer_webview_desc

                            ReadingRendererPreference.NativeComponent ->
                                R.string.ink_settings_renderer_native_desc
                        }
                    ),
                    selected = it == renderer,
                ) {
                    it.put(context, scope)
                }
            },
        )
        return
    }

    RYScaffold(
        title = stringResource(R.string.ink_settings_reading_view),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState),
            state = listState,
        ) {
            item { TitleAndTextPreview() }

            item {
                SectionHeading(text = stringResource(R.string.ink_settings_typeface))
                ReadingFontsPreference.values.forEach {
                    SettingsRow(
                        title = it.toDesc(context),
                        onClick = { it.put(context, scope) },
                        end = SettingsRowEnd.Check(it == fonts),
                        titleStyle = InkTheme.type.entry.copy(fontFamily = it.asFontFamily(context)),
                        showHairline = false,
                    )
                }
            }

            item {
                SectionHeading(text = stringResource(R.string.ink_settings_layout))
                SliderRow(
                    title = stringResource(R.string.ink_settings_text_size),
                    value = fontSize.coerceIn(TextSizes),
                    onValueChange = {
                        ReadingTextFontSizePreference.put(context, scope, it)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    valueRange = TextSizes,
                )
                val spacing = LineSpacing.of(lineHeight)
                ChoiceMenuRow(
                    title = stringResource(R.string.ink_settings_line_spacing),
                    options = LineSpacing.entries.map {
                        RadioDialogOption(
                            text = stringResource(it.label),
                            selected = it == spacing,
                        ) {
                            ReadingTextLineHeightPreference.put(context, scope, it.multiple)
                            ReadingThemePreference.Custom.put(context, scope)
                        }
                    },
                    value = spacing?.let { stringResource(it.label) } ?: "%.2f×".format(lineHeight),
                )
                SettingsRow(
                    title = stringResource(R.string.ink_settings_justify_text),
                    onClick = {
                        if (align == ReadingTextAlignPreference.Justify) {
                            ReadingTextAlignPreference.Start.put(context, scope)
                        } else {
                            ReadingTextAlignPreference.Justify.put(context, scope)
                        }
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    end = SettingsRowEnd.Switch(align == ReadingTextAlignPreference.Justify),
                )
                SettingsRow(
                    title = stringResource(R.string.ink_settings_hyphenation),
                    onClick = { (!hyphenation).put(context, scope) },
                    end = SettingsRowEnd.Switch(hyphenation.value),
                )
                SettingsRow(
                    title = stringResource(R.string.ink_settings_bolder_text),
                    onClick = {
                        (!bolder).put(context, scope)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    description = stringResource(R.string.ink_settings_bolder_text_desc),
                    end = SettingsRowEnd.Switch(bolder.value),
                )
                SettingsRow(
                    title = stringResource(R.string.ink_settings_hide_toolbars),
                    onClick = { (!autoHideToolbar).put(context, scope) },
                    description = stringResource(R.string.ink_settings_hide_toolbars_desc),
                    end = SettingsRowEnd.Switch(autoHideToolbar.value),
                    showHairline = false,
                )
            }

            item {
                SectionHeading(text = stringResource(R.string.ink_settings_more))
                SettingsRow(
                    title = stringResource(R.string.content_renderer),
                    onClick = { rendererPageVisible = true },
                    description = renderer.toDesc(context),
                    end = SettingsRowEnd.Chevron,
                )
                SettingsRow(
                    title = stringResource(R.string.bold_characters),
                    onClick = navigateToReadingBoldCharacters,
                    description = stringResource(if (boldCharacters.value) R.string.on else R.string.off),
                    end = SettingsRowEnd.Chevron,
                    enabled = isWebView,
                    disabledReason = stringResource(R.string.ink_settings_bold_characters_webview_only),
                )
                SettingsRow(
                    title = stringResource(R.string.title),
                    onClick = navigateToReadingPageTitle,
                    description = stringResource(R.string.ink_settings_reading_title_desc),
                    end = SettingsRowEnd.Chevron,
                )
                SettingsRow(
                    title = stringResource(R.string.text),
                    onClick = navigateToReadingPageText,
                    description = stringResource(R.string.ink_settings_reading_text_desc),
                    end = SettingsRowEnd.Chevron,
                )
                SettingsRow(
                    title = stringResource(R.string.images),
                    onClick = navigateToReadingPageImage,
                    description = stringResource(R.string.ink_settings_reading_images_desc),
                    end = SettingsRowEnd.Chevron,
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}
