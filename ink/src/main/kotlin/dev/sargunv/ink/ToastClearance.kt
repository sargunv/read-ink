package dev.sargunv.ink

import android.os.Looper
import android.view.View
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalView
import java.util.WeakHashMap
import kotlin.math.roundToInt

/**
 * Keeps toasts clear of this element: while it is laid out, a toast shown over this element's
 * window is placed [InkSpace.popupMargin] above this element's top edge rather than above the
 * bottom of the screen, so a toast never covers a bar's controls. [Toolbar] and [BottomBar] apply
 * it themselves; apply it to any other bar fixed to the bottom of the screen.
 *
 * Toasts show over the window in front, so a bar in a [FullScreenWindow] lifts the toasts shown
 * while that window is open, and bars in the windows behind it do not. If a bar appears or leaves
 * while a toast shows, the toast moves in one update of its own window; nothing else redraws.
 */
public fun Modifier.toastClearance(): Modifier = this then ToastClearanceElement

private data object ToastClearanceElement : ModifierNodeElement<ToastClearanceNode>() {
  override fun create(): ToastClearanceNode = ToastClearanceNode()

  override fun update(node: ToastClearanceNode) {}

  override fun InspectorInfo.inspectableProperties() {
    name = "toastClearance"
  }
}

private class ToastClearanceNode :
  Modifier.Node(), GlobalPositionAwareModifierNode, CompositionLocalConsumerModifierNode {
  private var clearances: ToastClearances? = null

  override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
    val target =
      clearances ?: ToastClearances.of(currentValueOf(LocalView)).also { clearances = it }
    target.set(this, coordinates.positionOnScreen().y.roundToInt())
  }

  override fun onDetach() {
    clearances?.remove(this)
    clearances = null
  }
}

/**
 * The top edges, on screen, of the elements a window's toasts keep clear of. Keyed by the window's
 * Compose view (`LocalView`), which the bars and the toasts drawn over that window share. Main
 * thread.
 */
internal class ToastClearances {
  private val tops = mutableStateMapOf<Any, Int>()

  /** The highest of the top edges, in screen pixels, or null when nothing asks for clearance. */
  val top: Int?
    get() = tops.values.minOrNull()

  fun set(key: Any, top: Int) {
    if (tops[key] != top) tops[key] = top
  }

  fun remove(key: Any) {
    tops.remove(key)
  }

  companion object {
    private val byView = WeakHashMap<View, ToastClearances>()

    /** The clearances of the window whose Compose view is [view]. */
    fun of(view: View): ToastClearances {
      check(Looper.myLooper() == Looper.getMainLooper()) { "ToastClearances is main-thread only" }
      return byView.getOrPut(view) { ToastClearances() }
    }
  }
}
