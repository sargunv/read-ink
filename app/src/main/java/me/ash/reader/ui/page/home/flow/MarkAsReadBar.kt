package me.ash.reader.ui.page.home.flow

import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.legacy.Button
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.OutlinedButton
import dev.sargunv.ink.legacy.Text
import me.ash.reader.R
import me.ash.reader.domain.model.general.MarkAsReadConditions

@Composable
fun MarkAsReadBar(
    onItemClick: (MarkAsReadConditions) -> Unit = {},
) {
    Row(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .padding(vertical = 12.dp)
            .fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MarkAsReadBarItem(
            modifier = Modifier.width(56.dp),
            text = stringResource(R.string.seven_days),
        ) {
            onItemClick(MarkAsReadConditions.SevenDays)
        }
        MarkAsReadBarItem(
            modifier = Modifier.width(56.dp),
            text = stringResource(R.string.three_days),
        ) {
            onItemClick(MarkAsReadConditions.ThreeDays)
        }
        MarkAsReadBarItem(
            modifier = Modifier.width(56.dp),
            text = stringResource(R.string.one_day),
        ) {
            onItemClick(MarkAsReadConditions.OneDay)
        }
        MarkAsReadBarItem(
            modifier = Modifier.weight(1f),
            text = stringResource(R.string.mark_all_as_read),
            isPrimary = true,
        ) {
            onItemClick(MarkAsReadConditions.All)
        }
    }
}

@Composable
fun MarkAsReadBarItem(
    modifier: Modifier = Modifier,
    text: String,
    isPrimary: Boolean = false,
    onClick: () -> Unit = {},
) {
    val view = LocalView.current

    // The primary action is filled, the others are outlined: e-ink has no tonal containers.
    val onButtonClick = {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        view.playSoundEffect(SoundEffectConstants.CLICK)
        onClick()
    }
    val label: @Composable RowScope.() -> Unit = {
        Text(
            text = text,
            style = InkTheme.typography.titleSmall.copy(
                textAlign = TextAlign.Center,
            ),
        )
    }
    val buttonModifier = modifier.height(56.dp)
    val contentPadding = PaddingValues(horizontal = 5.dp)
    if (isPrimary) {
        Button(
            onClick = onButtonClick,
            modifier = buttonModifier,
            shape = InkTheme.shapes.large,
            contentPadding = contentPadding,
            content = label,
        )
    } else {
        OutlinedButton(
            onClick = onButtonClick,
            modifier = buttonModifier,
            shape = InkTheme.shapes.large,
            contentPadding = contentPadding,
            content = label,
        )
    }
    if (!isPrimary) {
        Spacer(modifier = Modifier.width(8.dp))
    }
}
