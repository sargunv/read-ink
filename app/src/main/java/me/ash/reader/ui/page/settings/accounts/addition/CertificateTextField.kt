package me.ash.reader.ui.page.settings.accounts.addition

import android.app.Activity
import android.security.KeyChain
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import dev.sargunv.ink.IconButton
import dev.sargunv.ink.TextField
import dev.sargunv.ink.icons.InkIcons
import kotlinx.coroutines.launch
import me.ash.reader.R
import me.ash.reader.ui.ext.findActivity
import me.ash.reader.ui.ext.showToastSuspend

/**
 * The client certificate field of an add-account form: a read-only Paper text field, labelled like
 * the form's other fields, showing the chosen certificate's alias, with the key glyph after it as
 * the field's affordance (as a password field has "Show" after it). Tapping the field or the key
 * opens Android's certificate chooser.
 */
@Composable
fun CertificateSelector(
    value: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onValueChange: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val state = rememberTextFieldState(value)
    val interactionSource = remember { MutableInteractionSource() }
    val noCertificate = stringResource(R.string.ink_accounts_no_certificate)

    val choose = {
        KeyChain.choosePrivateKeyAlias(
            context.findActivity() ?: context as Activity,
            { alias ->
                if (alias == null) {
                    scope.launch { context.showToastSuspend(noCertificate) }
                } else {
                    onValueChange(alias)
                }
            },
            null,
            null,
            null,
            null
        )
    }

    LaunchedEffect(value) {
        if (state.text.toString() != value) state.setTextAndPlaceCursorAtEnd(value)
    }
    LaunchedEffect(interactionSource, enabled) {
        interactionSource.interactions.collect {
            if (enabled && it is PressInteraction.Release) choose()
        }
    }

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
        TextField(
            state = state,
            modifier = Modifier.weight(1f),
            enabled = enabled,
            readOnly = true,
            label = stringResource(R.string.client_certificate),
            placeholder = stringResource(R.string.ink_accounts_certificate_none),
            interactionSource = interactionSource,
        )
        IconButton(
            onClick = choose,
            icon = InkIcons.Key,
            contentDescription = stringResource(R.string.ink_accounts_choose_certificate),
            enabled = enabled,
        )
    }
}
