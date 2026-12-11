package me.ash.reader.ui.page.settings.color.reading

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.SettingsRow
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingTextAlign
import me.ash.reader.infrastructure.preference.LocalReadingTextHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingTextLetterSpacing
import me.ash.reader.infrastructure.preference.ReadingTextAlignPreference
import me.ash.reader.infrastructure.preference.ReadingTextHorizontalPaddingPreference
import me.ash.reader.infrastructure.preference.ReadingTextLetterSpacingPreference
import me.ash.reader.infrastructure.preference.ReadingThemePreference
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.ChoiceMenuRow
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.RadioDialogOption
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.component.base.einkScrollCleanup

/**
 * The body text's finer settings: every alignment (the Reading view has only "Justify"), letter
 * spacing, and the horizontal padding (Paper's 24 dp margins by default). Font size, line spacing
 * and "Bold" are on the Reading view.
 */
@Composable
fun ReadingTextPage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val letterSpacing = LocalReadingTextLetterSpacing.current
    val align = LocalReadingTextAlign.current
    val horizontalPadding = LocalReadingTextHorizontalPadding.current

    var letterSpacingDialogVisible by remember { mutableStateOf(false) }
    var letterSpacingValue: String? by remember { mutableStateOf(letterSpacing.toString()) }
    var horizontalPaddingDialogVisible by remember { mutableStateOf(false) }
    var horizontalPaddingValue: Int? by remember { mutableStateOf(horizontalPadding) }

    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.text),
        navigationIcon = { BackIconButton(onClick = onBack) },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .einkScrollCleanup(listState)
                .padding(top = 8.dp)
                .paged(pagedState)
        ) {
            item {
                ChoiceMenuRow(
                    title = stringResource(R.string.alignment),
                    options = ReadingTextAlignPreference.values.map {
                        RadioDialogOption(
                            text = it.toDesc(context),
                            selected = it == align,
                        ) {
                            it.put(context, scope)
                            ReadingThemePreference.Custom.put(context, scope)
                        }
                    },
                )
                SettingsRow(
                    title = stringResource(R.string.letter_spacing),
                    onClick = {
                        letterSpacingValue = letterSpacing.toString()
                        letterSpacingDialogVisible = true
                    },
                    description = "${letterSpacing}sp",
                )
                SettingsRow(
                    title = stringResource(R.string.horizontal_padding),
                    onClick = {
                        horizontalPaddingValue = horizontalPadding
                        horizontalPaddingDialogVisible = true
                    },
                    description = "${horizontalPadding}dp",
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

    TextFieldDialog(
        visible = letterSpacingDialogVisible,
        title = stringResource(R.string.letter_spacing),
        value = (letterSpacingValue ?: "").toString(),
        placeholder = stringResource(R.string.value),
        onValueChange = {
            letterSpacingValue = it
        },
        onDismissRequest = {
            letterSpacingDialogVisible = false
        },
        onConfirm = {
            ReadingTextLetterSpacingPreference.put(
                context,
                scope,
                letterSpacingValue?.toFloatOrNull() ?: 0F
            )
            ReadingThemePreference.Custom.put(context, scope)
            letterSpacingDialogVisible = false
        }
    )

    TextFieldDialog(
        visible = horizontalPaddingDialogVisible,
        title = stringResource(R.string.horizontal_padding),
        value = (horizontalPaddingValue ?: "").toString(),
        placeholder = stringResource(R.string.value),
        onValueChange = {
            horizontalPaddingValue = it.filter { it.isDigit() }.toIntOrNull()
        },
        onDismissRequest = {
            horizontalPaddingDialogVisible = false
        },
        onConfirm = {
            ReadingTextHorizontalPaddingPreference.put(context, scope, horizontalPaddingValue ?: 0)
            ReadingThemePreference.Custom.put(context, scope)
            horizontalPaddingDialogVisible = false
        }
    )
}
