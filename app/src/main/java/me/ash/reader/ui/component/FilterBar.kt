package me.ash.reader.ui.component

import android.view.SoundEffectConstants
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.Tab
import dev.sargunv.ink.Tabs
import me.ash.reader.domain.model.general.Filter

/**
 * The Unread / Starred / All tabs under the top bar of the feeds home and the article list (Paper's
 * tabs: words only, the chosen one with a 6 px underline and a 600 label, on the bar's 2 px rule).
 * Put it in [me.ash.reader.ui.component.base.RYScaffold]'s `tabs` slot; the bar above then draws
 * no rule of its own. Both screens share one filter state.
 *
 * The tabs carry no counts or icons, so the upstream style parameters ([filterBarStyle],
 * [filterBarFilled], [filterBarPadding]) and [filterBarTonalElevation] are ignored; their
 * preferences stay stored with no UI.
 */
@Composable
fun FilterBar(
    modifier: Modifier = Modifier,
    filter: Filter,
    @Suppress("UNUSED_PARAMETER") filterBarStyle: Int = 0,
    @Suppress("UNUSED_PARAMETER") filterBarFilled: Boolean = false,
    @Suppress("UNUSED_PARAMETER") filterBarPadding: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") filterBarTonalElevation: Dp = 0.dp,
    filterOnClick: (Filter) -> Unit = {},
) {
    val view = LocalView.current
    Tabs(modifier = modifier) {
        FilterTabOrder.forEach { item ->
            Tab(
                selected = filter == item,
                onClick = {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                    filterOnClick(item)
                },
                label = item.toName(),
            )
        }
    }
}

/** Paper's tab order. Upstream's [Filter.values] (Starred, Unread, All) is left as it is. */
private val FilterTabOrder = listOf(Filter.Unread, Filter.Starred, Filter.All)
