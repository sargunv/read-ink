/**
 * Copyright (C) 2021 Kyant0
 *
 * @link https://github.com/Kyant0/MusicYou
 * @author Kyant0
 * @modifier Ashinch
 */

package me.ash.reader.ui.page.settings

import android.view.SoundEffectConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.sargunv.ink.legacy.Icon
import dev.sargunv.ink.legacy.InkTheme
import dev.sargunv.ink.legacy.Surface
import dev.sargunv.ink.legacy.Text

@Composable
fun SelectableSettingGroupItem(
    modifier: Modifier = Modifier,
    enable: Boolean = true,
    selected: Boolean = false,
    title: String,
    desc: String? = null,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    val colors = InkTheme.colors
    // Selected rows are inverted; disabled ones use the disabled gray instead of alpha.
    val contentColor = when {
        !enable -> colors.disabled
        selected -> colors.onPrimary
        else -> colors.onSurface
    }

    Surface(
        modifier = modifier
            .clickable {
                view.playSoundEffect(SoundEffectConstants.CLICK)
                onClick()
            },
        color = Color.Transparent,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .background(
                    color = if (selected) colors.primary else Color.Unspecified,
                    shape = InkTheme.shapes.large
                )
                .padding(8.dp, 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = title,
                    modifier = Modifier.padding(start = 8.dp, end = 16.dp),
                    tint = contentColor
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    maxLines = if (desc == null) 2 else 1,
                    style = InkTheme.typography.titleLarge.copy(fontSize = 20.sp),
                    color = contentColor,
                )
                desc?.let {
                    Text(
                        text = it,
                        color = contentColor,
                        maxLines = 1,
                        style = InkTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
