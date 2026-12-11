package dev.sargunv.ink

import android.content.Context
import android.os.Looper
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalContext
import java.util.WeakHashMap
import kotlin.math.roundToInt

/**
 * Keeps toasts clear of this element: while it is laid out, a [ToastHost] of the same activity
 * places its toast [InkSpace.popupMargin] above this element's top edge rather than above the
 * bottom of the screen, so a toast never covers a bar's controls. [Toolbar] and [BottomBar] apply
 * it themselves; apply it to any other bar fixed to the bottom of the screen.
 *
 * It works across windows (a bar in a full-screen viewer lifts the activity's toasts too). If a bar
 * appears or leaves while a toast shows, the toast moves in one update of its own window; nothing
 * else redraws.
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
      clearances ?: ToastClearances.of(currentValueOf(LocalContext)).also { clearances = it }
    target.set(this, coordinates.positionOnScreen().y.roundToInt())
  }

  override fun onDetach() {
    clearances?.remove(this)
    clearances = null
  }
}

/** The top edges, on screen, of the elements an activity's toasts keep clear of. Main thread. */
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
    private val byContext = WeakHashMap<Context, ToastClearances>()

    /** The clearances of the activity (or other context) [context]'s windows share. */
    fun of(context: Context): ToastClearances {
      check(Looper.myLooper() == Looper.getMainLooper()) { "ToastClearances is main-thread only" }
      return byContext.getOrPut(context) { ToastClearances() }
    }
  }
}
