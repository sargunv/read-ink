package dev.sargunv.ink

import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.ViewRootForTest
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import dev.sargunv.ink.internal.LocalEpdSession
import dev.sargunv.ink.internal.PopupHost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Each popup is a window exactly the size of its 2 px border box: the window's `LayoutParams` equal
 * the box the component draws, with nothing transparent around it, and the window is placed by the
 * component's position rule.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w440dp-h880dp-300dpi")
class PopupWindowSizeTest {
  @get:Rule val rule = createComposeRule()

  private val test = TestSession()

  private fun setInkContent(content: @Composable () -> Unit) {
    rule.setContent {
      CompositionLocalProvider(LocalEpdSession provides test.session) {
        InkTheme { Box(Modifier.fillMaxSize()) { content() } }
      }
    }
  }

  @Test
  fun menuWindowIsItsBorderBox() {
    setInkContent {
      Box(Modifier.fillMaxWidth().height(100.dp)) {
        Menu(
          expanded = true,
          onDismissRequest = {},
          anchor = MenuAnchor.BelowValueRowAtRuleEnd,
          modifier = Modifier.testTag("box"),
        ) {
          MenuItem("Newest first", onClick = {}, end = MenuItemEnd.Check)
          MenuItem("Oldest first", onClick = {})
          MenuDivider()
          MenuItem("Share (offline)", onClick = {}, enabled = false)
        }
      }
    }
    val host = popupHost(isPopup())
    assertWindowIsBox(host)
    // Narrow items: the menu is a value menu's minimum width, 240 dp. Height: a 2 px border and 8
    // dp (15 px)
    // of paper at the top and bottom, three 48 dp (90 px) items, and a divider of 15 + 1 + 15 px.
    assertEquals(450, host.params.width)
    assertEquals(2 * (2 + 15) + 3 * 90 + (15 + 1 + 15), host.params.height)
    // Its end edge is on the row's rule end (12 dp = 23 px in from the end) and it overlaps the
    // row's bottom (100 dp = 188 px) by 6 dp (11 px).
    val width = rootWidth()
    assertEquals(width - 23 - 450, host.params.x)
    assertEquals(188 - 11, host.params.y)
  }

  @Test
  fun overflowMenuHangsFromTheTabsRule() {
    setInkContent {
      Box(Modifier.fillMaxWidth().height(104.dp)) {
        Menu(expanded = true, onDismissRequest = {}, anchor = MenuAnchor.BelowTabsAtEnd) {
          MenuItem("Refresh screen", onClick = {})
        }
      }
    }
    val host = popupHost(isPopup())
    assertWindowIsBox(host)
    // 104 dp is 195 px; the menu's 2 px top border overlaps the rule's 2 px; its end edge is
    // 8 px from the screen's end.
    assertEquals(195 - 2, host.params.y)
    assertEquals(rootWidth() - 8 - host.params.width, host.params.x)
  }

  @Test
  fun longPressMenuHangsFromTheBlockStart() {
    setInkContent {
      Column {
        Box(Modifier.height(200.dp))
        Box(Modifier.fillMaxWidth().height(44.dp)) {
          Menu(
            expanded = true,
            onDismissRequest = {},
            anchor = MenuAnchor.BelowRowAtBlockStart(blockStart = 44.dp),
          ) {
            MenuItem("Rename…", onClick = {})
          }
        }
      }
    }
    val host = popupHost(isPopup())
    assertWindowIsBox(host)
    // The row spans 375..458 px (200 and 244 dp); the block starts 44 dp (83 px) in.
    assertEquals(458, host.params.y)
    assertEquals(83, host.params.x)
  }

  @Test
  fun dialogWindowIsItsBorderBoxCentredOnARowBoundary() {
    setInkContent {
      Column {
        // Rows of 100 dp (188 px): boundaries at 0, 188, 376, 564, 752, ...
        repeat(10) { Box(Modifier.fillMaxWidth().height(100.dp).rowBoundary()) }
      }
      ConfirmDialog(
        onDismissRequest = {},
        title = "Unsubscribe from The Verge?",
        text = "Its 24 unread articles go too. Starred articles stay.",
        confirmLabel = "Unsubscribe",
        onConfirm = {},
        dismissLabel = "Keep",
        modifier = Modifier.testTag("box"),
      )
    }
    val host = popupHost(isDialog())
    assertWindowIsBox(host)
    // On the rule extent, 12 dp (23 px) from both sides of the screen, where rows' hairlines end,
    // so its 2 px border covers their ends.
    val width = rootWidth()
    assertEquals(width - 2 * 23, host.params.width)
    assertEquals(23, host.params.x)
    // Centred, then moved up to the top of the row the centre falls in.
    val centred = (rootHeight() - host.params.height) / 2
    val expected = (0..10).map { it * 188 }.last { it <= centred }
    assertEquals(expected, host.params.y)
    assertTrue(host.params.y < centred)
    // The dialog's window resizes for the keyboard; no dim, no animation.
    @Suppress("DEPRECATION")
    assertEquals(
      WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE,
      host.params.softInputMode and WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST,
    )
    assertEquals(0, host.params.flags and WindowManager.LayoutParams.FLAG_DIM_BEHIND)
    assertEquals(0, host.params.windowAnimations)
    assertEquals(
      0,
      host.params.flags and WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM,
    )
  }

  @Test
  fun dialogStepsKeepTheirBoxAndWindow() {
    var step by mutableStateOf(1)
    setInkContent {
      Dialog(
        onDismissRequest = {},
        modifier = Modifier.testTag("box"),
        title = { Text("Subscribe") },
        body = {
          if (step == 1) Text("A site or feed address.\nRead Ink finds the feed for you.")
          else Text("Finding…")
        },
        actions = { Button(onClick = {}, enabled = step == 1) { Text("Find feed") } },
      )
    }
    val host = popupHost(isDialog())
    val height = host.params.height
    val y = host.params.y
    step = 2
    rule.waitForIdle()
    // The same window, never shorter: the foot stays where it was.
    assertEquals(host, popupHost(isDialog()))
    assertEquals(height, host.params.height)
    assertEquals(y, host.params.y)
    assertWindowIsBox(host)
  }

  @Test
  fun aTallerStepGrowsTheBoxDownward() {
    var step by mutableStateOf(1)
    setInkContent {
      Dialog(
        onDismissRequest = {},
        modifier = Modifier.testTag("box"),
        title = { Text("Subscribe") },
        actions = { Button(onClick = {}) { Text("Find feed") } },
      ) {
        Box(Modifier.fillMaxWidth().height(if (step == 1) 100.dp else 250.dp))
      }
    }
    val host = popupHost(isDialog())
    val height = host.params.height
    val y = host.params.y
    step = 2
    rule.waitForIdle()
    // The same window, 150 dp (281 px) taller, with its top edge where it was.
    assertEquals(host, popupHost(isDialog()))
    assertEquals(height + 281, host.params.height)
    assertEquals(y, host.params.y)
    assertWindowIsBox(host)
  }

  @Test
  fun menuInsideADialogIsPlacedOnThePage() {
    setInkContent {
      Dialog(onDismissRequest = {}, title = { Text("Sort") }) {
        Box(Modifier.fillMaxWidth().height(50.dp)) {
          Menu(expanded = true, onDismissRequest = {}, anchor = MenuAnchor.BelowValueRowAtRuleEnd) {
            MenuItem("Oldest first", onClick = {})
          }
        }
      }
    }
    val dialog = popupHost(isDialog())
    val menu = popupHost(isPopup())
    assertWindowIsBox(menu)
    // A sub-window of the page's window, placed in its coordinates: the anchor row spans the
    // dialog's content, inside its 2 px border and 24 dp (45 px) of padding.
    val anchorEnd = dialog.params.x + dialog.params.width - 2 - 45
    assertEquals(anchorEnd - 23 - menu.params.width, menu.params.x)
    assertTrue(
      menu.params.y > dialog.params.y && menu.params.y < dialog.params.y + dialog.params.height,
    )
  }

  @Test
  fun toastWindowIsItsBorderBoxAtTheBottom() {
    val toasts = ToastHostState()
    setInkContent { ToastHost(toasts, Modifier.testTag("box")) }
    toasts.show("Marked 48 articles as read", actionLabel = "Undo")
    rule.waitForIdle()
    val host = popupHost(isPopup())
    assertWindowIsBox(host)
    // 12 dp (23 px) from each side, as a dialog, so its border covers the ends of page hairlines.
    assertEquals(rootWidth() - 2 * 23, host.params.width)
    // A 48 dp (90 px) text action, 4 dp (8 px) of padding above and below it, and the border.
    assertEquals(90 + 2 * 8 + 2 * 2, host.params.height)
    assertEquals(rootHeight() - 30 - host.params.height, host.params.y)
    // A toast never takes focus or blocks the page.
    assertTrue(host.params.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE != 0)
    assertTrue(host.params.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL != 0)
  }

  @Test
  fun toastStaysAboveABottomBar() {
    val toasts = ToastHostState()
    var barTop = 0
    setInkContent {
      Box(Modifier.fillMaxSize()) {
        Toolbar(
          Modifier.align(androidx.compose.ui.Alignment.BottomCenter).onGloballyPositioned {
            barTop = it.positionInWindow().y.toInt()
          },
        ) {
          ToolbarItem(onClick = {}, icon = dev.sargunv.ink.icons.InkIcons.Star, label = "Star")
        }
        ToastHost(toasts, Modifier.testTag("box"))
      }
    }
    toasts.show("Text to speech couldn't start")
    rule.waitForIdle()
    val host = popupHost(isPopup())
    assertWindowIsBox(host)
    assertTrue(barTop > 0)
    // 16 dp (30 px) above the bar's top edge rather than the bottom of the screen.
    assertEquals(barTop - 30 - host.params.height, host.params.y)
  }

  @Test
  fun toastShowsOverAFullScreenWindowAboveItsBar() {
    val toasts = ToastHostState()
    var viewerOpen by mutableStateOf(true)
    var barTop = 0
    var viewerToken: android.os.IBinder? = null
    setInkContent {
      ToastHost(toasts, Modifier.testTag("box"))
      if (viewerOpen) {
        FullScreenWindow(onDismissRequest = {}) {
          val view = androidx.compose.ui.platform.LocalView.current
          Box(Modifier.fillMaxSize()) {
            Toolbar(
              Modifier.align(androidx.compose.ui.Alignment.BottomCenter).onGloballyPositioned {
                barTop = it.positionInWindow().y.toInt()
                viewerToken = view.applicationWindowToken
              },
            ) {
              ToolbarItem(onClick = {}, icon = dev.sargunv.ink.icons.InkIcons.Star, label = "Save")
            }
          }
        }
      }
    }
    toasts.show("Image saved")
    rule.waitForIdle()
    val host = popupHost(isPopup())
    assertWindowIsBox(host)
    // A sub-window of the viewer's window, so it is stacked over the viewer, and clear of its bar.
    assertTrue(viewerToken != null)
    assertEquals(viewerToken, host.params.token)
    assertTrue(barTop > 0)
    assertEquals(barTop - 30 - host.params.height, host.params.y)
    assertEquals(1, rule.onAllNodes(isPopup()).fetchSemanticsNodes().size)

    // Once the viewer closes, the activity's host shows the toast over the activity again.
    viewerOpen = false
    rule.waitForIdle()
    val back = popupHost(isPopup())
    assertTrue(back.params.token != viewerToken)
    assertEquals(1, rule.onAllNodes(isPopup()).fetchSemanticsNodes().size)
  }

  @Test
  fun touchOutsideAndBackDismissAMenu() {
    var expanded by mutableStateOf(true)
    setInkContent {
      Box(Modifier.fillMaxWidth().height(100.dp)) {
        Menu(
          expanded = expanded,
          onDismissRequest = { expanded = false },
          anchor = MenuAnchor.BelowValueRowAtRuleEnd,
        ) {
          MenuItem("Oldest first", onClick = {})
        }
      }
    }
    val host = popupHost(isPopup())
    rule.runOnUiThread {
      val down = MotionEvent.obtain(0, 0, MotionEvent.ACTION_DOWN, -10f, -10f, 0)
      host.dispatchTouchEvent(down)
      down.recycle()
    }
    rule.waitForIdle()
    assertFalse(expanded)
    assertFalse(host.isAttachedToWindow)

    expanded = true
    rule.waitForIdle()
    val second = popupHost(isPopup())
    rule.runOnUiThread {
      second.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_BACK))
      second.dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_BACK))
    }
    rule.waitForIdle()
    assertFalse(expanded)
  }

  /** The window's params equal the host's size, and the component's box fills the window. */
  private fun assertWindowIsBox(host: PopupHost) {
    rule.waitForIdle()
    assertTrue("window not sized", host.params.width > 0 && host.params.height > 0)
    assertEquals(host.params.width, host.width)
    assertEquals(host.params.height, host.height)
    val box = boxNode()
    if (box != null) {
      val bounds = box.boundsInRoot
      assertEquals(0f, bounds.left)
      assertEquals(0f, bounds.top)
      assertEquals(host.params.width.toFloat(), bounds.right)
      assertEquals(host.params.height.toFloat(), bounds.bottom)
    }
  }

  private fun boxNode(): SemanticsNode? =
    rule
      .onAllNodes(
        SemanticsMatcher("box") { it.config.getOrElseNullable(testTagKey) { null } == "box" },
      )
      .fetchSemanticsNodes()
      .firstOrNull()

  private val testTagKey = androidx.compose.ui.semantics.SemanticsProperties.TestTag

  private fun popupHost(matcher: SemanticsMatcher): PopupHost {
    rule.waitForIdle()
    val node = rule.onNode(matcher).fetchSemanticsNode()
    var view: View? = (node.root as ViewRootForTest).view
    while (view != null && view !is PopupHost) view = view.parent as? View
    return view as PopupHost
  }

  private fun rootWidth(): Int = pageRoot().width

  private fun rootHeight(): Int = pageRoot().height

  private fun pageRoot(): View {
    val node = rule.onAllNodes(SemanticsMatcher("root") { it.isRoot }).fetchSemanticsNodes()
    return node
      .map { (it.root as ViewRootForTest).view.rootView }
      .first {
        it.layoutParams !is WindowManager.LayoutParams ||
          (it.layoutParams as WindowManager.LayoutParams).type !=
            WindowManager.LayoutParams.TYPE_APPLICATION_PANEL
      }
  }
}
