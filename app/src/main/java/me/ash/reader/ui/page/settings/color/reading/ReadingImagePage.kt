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
import dev.sargunv.ink.SettingsRowEnd
import dev.sargunv.ink.paged
import dev.sargunv.ink.rememberPagedState
import me.ash.reader.R
import me.ash.reader.infrastructure.preference.LocalReadingImageHorizontalPadding
import me.ash.reader.infrastructure.preference.LocalReadingImageMaximize
import me.ash.reader.infrastructure.preference.ReadingImageHorizontalPaddingPreference
import me.ash.reader.infrastructure.preference.LocalReadingRenderer
import me.ash.reader.infrastructure.preference.ReadingRendererPreference
import me.ash.reader.infrastructure.preference.ReadingThemePreference
import me.ash.reader.infrastructure.preference.not
import me.ash.reader.ui.component.base.BackIconButton
import me.ash.reader.ui.component.base.RYScaffold
import me.ash.reader.ui.component.base.TextFieldDialog
import me.ash.reader.ui.component.base.einkScrollCleanup

/**
 * How the reader sizes article images: their horizontal padding, and "Maximize", which applies
 * only to the native component renderer and says so when unavailable. Paper sets images
 * square-cornered (2.4), so upstream's rounded corners have no control (they stay stored).
 */
@Composable
fun ReadingImagePage(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val maximize = LocalReadingImageMaximize.current
    val horizontalPadding = LocalReadingImageHorizontalPadding.current
    var horizontalPaddingDialogVisible by remember { mutableStateOf(false) }
    var horizontalPaddingValue: Int? by remember { mutableStateOf(horizontalPadding) }
    val renderer = LocalReadingRenderer.current

    val listState = rememberLazyListState()
    val pagedState = rememberPagedState(listState)

    RYScaffold(
        pagedState = pagedState,
        title = stringResource(R.string.images),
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
                SettingsRow(
                    title = stringResource(R.string.horizontal_padding),
                    onClick = {
                        horizontalPaddingValue = horizontalPadding
                        horizontalPaddingDialogVisible = true
                    },
                    description = "${horizontalPadding}dp",
                )
                SettingsRow(
                    title = stringResource(R.string.maximize),
                    onClick = {
                        (!maximize).put(context, scope)
                        ReadingThemePreference.Custom.put(context, scope)
                    },
                    end = SettingsRowEnd.Switch(maximize.value),
                    enabled = renderer == ReadingRendererPreference.NativeComponent,
                    disabledReason = stringResource(R.string.read_ink_settings_maximize_native_only),
                    showHairline = false,
                )
            }

            item {
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }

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
            ReadingImageHorizontalPaddingPreference.put(context, scope, horizontalPaddingValue ?: 0)
            ReadingThemePreference.Custom.put(context, scope)
            horizontalPaddingDialogVisible = false
        }
    )
}
