package me.ash.reader.ui.component.menu

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupPositionProvider

class AnchorEndPopupPositionProvider(
    private val density: Density,
    private val offset: IntOffset,
    private val verticalMargin: Int = with(density) { DropdownMenuVerticalPadding.roundToPx() },
) : PopupPositionProvider {

    /**
     * Calculates the position of the popup.
     *
     * @param anchorBounds The window relative bounds of the anchor layout.
     * @param windowSize The size of the window containing the anchor.
     * @param layoutDirection The layout direction (LTR or RTL).
     * @param popupContentSize The size of the popup's content.
     * @return The calculated window relative position (IntOffset) for the popup.
     */
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {

        val popupX = offset.x - popupContentSize.width / 2

        val popupYPrimary = anchorBounds.bottom

        val fitsBelow = (popupYPrimary + popupContentSize.height) <= windowSize.height

        val popupYSecondary = anchorBounds.top - popupContentSize.height

        val popupY = if (fitsBelow) {
            popupYPrimary + verticalMargin
        } else {
            popupYSecondary - verticalMargin
        }

        return IntOffset(popupX, popupY)
    }
}

// Size defaults.
internal val DropdownMenuVerticalPadding = 8.dp
