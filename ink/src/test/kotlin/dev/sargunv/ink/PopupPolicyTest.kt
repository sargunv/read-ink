package dev.sargunv.ink

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.LocalEpdSession
import dev.sargunv.ink.internal.PopupFlashSettleMillis
import dev.sargunv.ink.internal.PopupHost
import dev.sargunv.ink.internal.epd.EpdSession
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What popups ask of the panel: REGAL off while one shows and back on after it closes, nothing else
 * by default, and with [PopupPolicy.flashOnShow] one GC of the popup's own rectangle once it has
 * drawn.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w440dp-h880dp-300dpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PopupPolicyTest {
  @get:Rule val rule = createComposeRule()

  private val test = TestSession()

  private fun setInkContent(policy: PopupPolicy = PopupPolicy(), content: @Composable () -> Unit) {
    rule.setContent {
      CompositionLocalProvider(
        LocalEpdSession provides test.session,
        LocalPopupPolicy provides policy,
      ) {
        InkTheme { Box(Modifier.fillMaxSize()) { content() } }
      }
    }
  }

  @Test
  fun menuTurnsRegalOffWhileItShowsAndRequestsNoRefresh() {
    var expanded by mutableStateOf(false)
    setInkContent {
      Box(Modifier.fillMaxWidth().height(100.dp)) {
        Menu(expanded, { expanded = false }, MenuAnchor.BelowValueRowAtRuleEnd) {
          MenuItem("Oldest first", onClick = {})
        }
      }
    }
    expanded = true
    rule.waitForIdle()
    assertEquals(listOf("disableRegal"), test.epd.calls)
    expanded = false
    rule.waitForIdle()
    test.advanceBy(EpdSession.RegalRestoreDelayMillis)
    assertEquals(listOf("disableRegal", "enableRegal"), test.epd.calls)
  }

  @Test
  fun dialogAndToastAreTransientToo() {
    var open by mutableStateOf(true)
    val toasts = ToastHostState()
    setInkContent {
      if (open) {
        Dialog(onDismissRequest = { open = false }, title = { Text("Subscribe") })
      }
      ToastHost(toasts)
    }
    rule.waitForIdle()
    toasts.show("Marked 48 articles as read")
    rule.waitForIdle()
    // Two transient windows, one REGAL change.
    assertEquals(listOf("disableRegal"), test.epd.calls)
    open = false
    toasts.dismiss()
    rule.waitForIdle()
    test.advanceBy(EpdSession.RegalRestoreDelayMillis)
    assertEquals(listOf("disableRegal", "enableRegal"), test.epd.calls)
  }

  @Test
  fun toastLeavesAfterItsDuration() {
    val toasts = ToastHostState()
    setInkContent { ToastHost(toasts) }
    rule.mainClock.autoAdvance = false
    toasts.show("Marked 48 articles as read", durationMillis = 1_000)
    rule.waitForIdle()
    rule.mainClock.advanceTimeBy(4_000)
    assertEquals("Marked 48 articles as read", toasts.current?.message)
    rule.mainClock.advanceTimeBy(1_100)
    rule.waitForIdle()
    assertEquals(null, toasts.current)
  }

  @Test
  fun flashOnShowRefreshesThePopupOnceAfterItDraws() {
    setInkContent(PopupPolicy(flashOnShow = true)) {
      Box(Modifier.fillMaxWidth().height(100.dp)) {
        Menu(true, {}, MenuAnchor.BelowValueRowAtRuleEnd) { MenuItem("Oldest first", onClick = {}) }
      }
    }
    rule.waitForIdle()
    // Nothing asks the panel for a refresh before the popup has drawn. Robolectric does not draw
    // windows, so draw the popup's window here as the platform would.
    assertEquals(listOf("disableRegal"), test.epd.calls)
    val host = popupHost()
    rule.runOnUiThread {
      host.draw(Canvas(Bitmap.createBitmap(host.width, host.height, Bitmap.Config.ARGB_8888)))
    }
    // The flash lets the compositor start putting the window on the panel, waits for the panel on
    // a background thread, then refreshes the popup's rectangle from the main thread.
    rule.mainClock.advanceTimeBy(PopupFlashSettleMillis)
    repeat(100) {
      if ("refreshScreen" in test.epd.calls) return@repeat
      Thread.sleep(10)
      shadowOf(Looper.getMainLooper()).idle()
      rule.mainClock.advanceTimeByFrame()
    }
    assertEquals(
      listOf("disableRegal", "waitForUpdateFinished", "refreshScreen"),
      test.epd.calls.toList(),
    )
    // Only the popup's own rectangle, where it is on the screen: no full-screen GC.
    val location = IntArray(2).also { host.getLocationOnScreen(it) }
    assertEquals(
      listOf("[${location[0]},${location[1]} ${host.width}x${host.height}]"),
      test.epd.regions.toList(),
    )
  }

  private fun popupHost(): PopupHost {
    val node = rule.onNode(isPopup()).fetchSemanticsNode()
    var view: View? = (node.root as ViewRootForTest).view
    while (view != null && view !is PopupHost) view = view.parent as? View
    return view as PopupHost
  }

  @Test
  fun popupsDoNotFlashByDefault() {
    setInkContent {
      Box(Modifier.fillMaxWidth().height(100.dp)) {
        Menu(true, {}, MenuAnchor.BelowValueRowAtRuleEnd) { MenuItem("Oldest first", onClick = {}) }
      }
      ConfirmDialog({}, "Unsubscribe?", "Unsubscribe", {}, "Keep")
    }
    rule.waitForIdle()
    rule.mainClock.advanceTimeBy(2_000)
    assertEquals(listOf("disableRegal"), test.epd.calls)
  }
}
