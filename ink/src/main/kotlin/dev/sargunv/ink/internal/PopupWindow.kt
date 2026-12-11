package dev.sargunv.ink.internal

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Build
import android.os.SystemClock
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewTreeObserver
import android.view.WindowManager
import android.widget.FrameLayout
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCompositionContext
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionOnScreen
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.dialog
import androidx.compose.ui.semantics.popup
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.round
import androidx.compose.ui.window.PopupPositionProvider
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dev.sargunv.ink.AreaPositionProvider
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * How one of ink's popup windows behaves. See [PopupWindow].
 *
 * @property kind a name for logs ("menu", "dialog", "toast"); also how [InkWindow] names the
 *   transient window that turns REGAL off while it shows.
 * @property focusable whether the window takes key focus: back dismisses it, and a dialog's text
 *   field can bring up the keyboard. A toast is not focusable, so it never takes focus from the
 *   page.
 * @property modal whether the window takes every touch, including those outside it, so the page
 *   behind does not react while it shows. A toast is not modal.
 * @property dismissOnBackPress whether back asks to dismiss the window.
 * @property dismissOnClickOutside whether a touch outside the window asks to dismiss it. The touch
 *   is consumed, so it does not also act on the page.
 * @property textInput whether the window holds a text field: it then works with the keyboard and is
 *   placed in the space above it (`SOFT_INPUT_ADJUST_RESIZE`). Other focusable windows are set to
 *   float over the keyboard without closing it.
 * @property isDialog whether accessibility services should treat the window as a dialog rather than
 *   a popup.
 */
internal class PopupWindowProperties(
  val kind: String,
  val focusable: Boolean,
  val modal: Boolean,
  val dismissOnBackPress: Boolean,
  val dismissOnClickOutside: Boolean,
  val textInput: Boolean = false,
  val isDialog: Boolean = false,
)

/**
 * Shows [content] in a window of its own, exactly the size of what [content] draws, placed by
 * [positionProvider] relative to the layout this is called from (the anchor).
 *
 * This is Paper's popup window, for menus, dialogs and toasts. Compose's own `Popup` and `Dialog`
 * give their windows extra surface around the content for a shadow (8 and 30 dp of elevation), and
 * a platform dialog adds its decor; on an e-ink panel that extra surface takes part in every update
 * of the window, so the panel redraws a band of the page around the popup. Here the window is
 * [content]'s border box and nothing else:
 * - The window's `LayoutParams` width and height are set to the measured size of [content], and its
 *   x and y to the position, in the anchor window's coordinates. There is no elevation, so no
 *   surface insets, and no background.
 * - Until [content] has been measured and placed the window is 0x0, so it never draws a frame at
 *   the wrong place or size: it appears in its final form in one update.
 * - No enter or exit animation, no dim. The page behind is not touched.
 * - Touches outside a [PopupWindowProperties.modal] window reach it as outside touches, which
 *   dismiss it when [PopupWindowProperties.dismissOnClickOutside] is set. There is no full-screen
 *   scrim.
 * - The window gets its own [InkWindow], which turns REGAL off while it shows and back on after it
 *   closes.
 * - [content] is measured within the space of the anchor window that is not covered by system bars
 *   or the keyboard, and [positionProvider] is given that space's bottom-right corner as its window
 *   size, so a placement that keeps within it stays above the keyboard.
 *
 * Composition locals flow from the call site into [content], as with `Popup`, except for the
 * window-scoped ones [InkWindow] provides ([dev.sargunv.ink.LocalRowBoundaries] and
 * [dev.sargunv.ink.LocalInkDisplay]), which belong to the popup's own window.
 *
 * @param flashOnShow whether to clear ghosts from the popup's area once it has reached the panel:
 *   one full (GC) refresh of the popup window's rectangle (see [dev.sargunv.ink.PopupPolicy]).
 */
@Composable
internal fun PopupWindow(
  positionProvider: PopupPositionProvider,
  properties: PopupWindowProperties,
  onDismissRequest: (() -> Unit)?,
  flashOnShow: Boolean = false,
  content: @Composable () -> Unit,
) {
  val view = LocalView.current
  val layoutDirection = LocalLayoutDirection.current
  val parentComposition = rememberCompositionContext()
  val currentContent by rememberUpdatedState(content)
  val currentLayoutDirection by rememberUpdatedState(layoutDirection)
  val host =
    remember(view) {
      PopupHost(view, properties).apply {
        setContent(parentComposition) {
          CompositionLocalProvider(LocalLayoutDirection provides currentLayoutDirection) {
            InkWindow(transientKind = properties.kind) {
              Box(
                Modifier.semantics {
                  if (properties.isDialog) dialog() else popup()
                },
              ) {
                currentContent()
              }
            }
          }
        }
      }
    }
  DisposableEffect(host) {
    host.show()
    onDispose { host.dismiss() }
  }
  SideEffect { host.update(positionProvider, properties, onDismissRequest, layoutDirection) }
  if (flashOnShow) {
    val session = LocalEpdSession.current
    LaunchedEffect(host) {
      host.firstDraw.await()
      // The popup has drawn into its window, but the compositor puts a new window on the panel
      // later, in a few full-screen partial updates; until then the panel looks idle. Let those
      // start, wait for the panel to finish them, then refresh the popup's own rectangle from
      // what is on screen. A GC for the panel's next update instead (applyGCOnce) lands on the
      // window change, which covers the whole screen, before the popup has reached the panel.
      // A window that moves, or is about to (a dialog with a focused field, which makes room for
      // the keyboard once it comes up), starts over: the flash is for where the popup comes to
      // rest. A keyboard that never comes is waited for only so long.
      val keyboardDeadline = SystemClock.uptimeMillis() + PopupFlashKeyboardWaitMillis
      fun moving(placement: Int) =
        host.placements != placement ||
          host.insetsAnimating ||
          host.awaitingKeyboard && SystemClock.uptimeMillis() < keyboardDeadline
      while (true) {
        val placement = host.placements
        delay(PopupFlashSettleMillis)
        if (moving(placement)) continue
        withContext(Dispatchers.IO) { session.waitForUpdateFinished("${properties.kind} flash") }
        if (!moving(placement)) break
      }
      if (host.isAttachedToWindow) {
        val bounds = host.screenBounds()
        session.refreshRegion(
          bounds.left,
          bounds.top,
          bounds.width,
          bounds.height,
          "${properties.kind} flash",
        )
      }
    }
  }
  // An empty layout whose parent is the anchor, as Compose's own popups find theirs.
  Layout(
    content = {},
    modifier =
      Modifier.onGloballyPositioned { host.updateAnchor(it.parentLayoutCoordinates ?: it) },
  ) { _, _ ->
    layout(0, 0) {}
  }
}

/**
 * The root view of a [PopupWindow]: a window of its own, added with [WindowManager.addView], that
 * measures [composeView] within the anchor window's visible space and sizes and places the window
 * to exactly what it measured.
 */
@SuppressLint("ViewConstructor")
internal class PopupHost(private val parentView: View, initial: PopupWindowProperties) :
  FrameLayout(parentView.context) {

  private val windowManager =
    parentView.context.getSystemService(Context.WINDOW_SERVICE) as WindowManager

  private val composeView = ComposeView(parentView.context)

  /** The window's layout params; exposed for tests, which check them against the content. */
  val params: WindowManager.LayoutParams =
    WindowManager.LayoutParams().apply {
      type = WindowManager.LayoutParams.TYPE_APPLICATION_PANEL
      gravity = Gravity.START or Gravity.TOP
      // 0x0 until the content has been measured and placed, so no frame draws anywhere else.
      width = 0
      height = 0
      format = PixelFormat.TRANSLUCENT
      windowAnimations = 0
      title = "InkPopup:${initial.kind}"
    }

  private var properties = initial
  private var positionProvider: PopupPositionProvider? = null
  private var onDismissRequest: (() -> Unit)? = null
  private var popupLayoutDirection = LayoutDirection.Ltr
  private var anchorBounds: IntRect? = null
  private var shown = false
  private var consumingOutsideTouch = false
  private val tmpRect = Rect()
  private val tmpLocation = IntArray(2)

  /** Completes after the window first draws at its final size. */
  val firstDraw: CompletableDeferred<Unit> = CompletableDeferred()

  /** How many times the window has been sized or moved; read on the main thread. */
  var placements: Int = 0
    private set

  /** Whether the window's insets are animating (the keyboard coming or going). */
  var insetsAnimating: Boolean = false
    private set

  /** Whether a text field in the window has focus but the keyboard has not come up yet. */
  val awaitingKeyboard: Boolean
    get() {
      val focused = findFocus() ?: return false
      if (!focused.onCheckIsTextEditor()) return false
      val insets = ViewCompat.getRootWindowInsets(this) ?: return false
      return !insets.isVisible(WindowInsetsCompat.Type.ime())
    }

  /** Re-places the popup when the anchor window's layout or insets change (keyboard, rotation). */
  private val parentLayoutListener = ViewTreeObserver.OnGlobalLayoutListener { requestLayout() }

  private var backCallback: Any? = null

  init {
    setViewTreeLifecycleOwner(parentView.findViewTreeLifecycleOwner())
    setViewTreeSavedStateRegistryOwner(parentView.findViewTreeSavedStateRegistryOwner())
    // A unique id keys the popup's saved state apart from other windows' in the shared registry.
    composeView.id = generateViewId()
    addView(composeView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT))
    applyFlags()
    // The page's window does not always lay out again when the keyboard comes or goes (nothing in
    // it may read the keyboard's insets), but this window, the keyboard's target, is told.
    ViewCompat.setOnApplyWindowInsetsListener(this) { _, insets ->
      requestLayout()
      insets
    }
    ViewCompat.setWindowInsetsAnimationCallback(
      this,
      object : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_STOP) {
        override fun onPrepare(animation: WindowInsetsAnimationCompat) {
          insetsAnimating = true
        }

        override fun onProgress(
          insets: WindowInsetsCompat,
          running: List<WindowInsetsAnimationCompat>,
        ) = insets

        override fun onEnd(animation: WindowInsetsAnimationCompat) {
          insetsAnimating = false
          requestLayout()
        }
      },
    )
  }

  fun setContent(parent: CompositionContext, content: @Composable () -> Unit) {
    composeView.setParentCompositionContext(parent)
    composeView.setContent(content)
  }

  fun update(
    positionProvider: PopupPositionProvider,
    properties: PopupWindowProperties,
    onDismissRequest: (() -> Unit)?,
    layoutDirection: LayoutDirection,
  ) {
    this.onDismissRequest = onDismissRequest
    val placementChanged =
      this.positionProvider != positionProvider || popupLayoutDirection != layoutDirection
    this.positionProvider = positionProvider
    popupLayoutDirection = layoutDirection
    val viewDirection =
      if (layoutDirection == LayoutDirection.Rtl) LAYOUT_DIRECTION_RTL else LAYOUT_DIRECTION_LTR
    if (this.layoutDirection != viewDirection) this.layoutDirection = viewDirection
    if (this.properties !== properties) {
      this.properties = properties
      if (applyFlags()) updateWindow()
    }
    if (placementChanged) requestLayout()
  }

  /**
   * The root view of the application window this popup is attached to and placed in: the page's
   * window, also when the popup is opened from inside another popup (a sub-window cannot have
   * sub-windows of its own).
   */
  private val baseRoot: View
    get() {
      var root = parentView.rootView
      while (root is PopupHost) root = root.parentView.rootView
      return root
    }

  fun updateAnchor(coordinates: LayoutCoordinates) {
    baseRoot.getLocationOnScreen(tmpLocation)
    val onScreen = coordinates.positionOnScreen().round()
    val position = IntOffset(onScreen.x - tmpLocation[0], onScreen.y - tmpLocation[1])
    val bounds = IntRect(position, coordinates.size)
    if (bounds != anchorBounds) {
      anchorBounds = bounds
      requestLayout()
    }
  }

  /** Sets the window flags for [properties]; returns whether they changed. */
  private fun applyFlags(): Boolean {
    val p = properties
    var flags = 0
    if (!p.focusable) flags = flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
    if (!p.modal) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
    if (p.dismissOnClickOutside)
      flags = flags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
    if (p.focusable && !p.textInput) {
      flags = flags or WindowManager.LayoutParams.FLAG_ALT_FOCUSABLE_IM
    }
    @Suppress("DEPRECATION") // Still how a window asks to be laid out above the keyboard.
    val softInput =
      if (p.textInput) WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
      else WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
    if (params.flags == flags && params.softInputMode == softInput) return false
    params.flags = flags
    params.softInputMode = softInput
    return true
  }

  fun show() {
    if (shown) return
    params.token = parentView.applicationWindowToken
    windowManager.addView(this, params)
    shown = true
    parentView.viewTreeObserver.addOnGlobalLayoutListener(parentLayoutListener)
  }

  fun dismiss() {
    if (!shown) return
    shown = false
    if (parentView.viewTreeObserver.isAlive) {
      parentView.viewTreeObserver.removeOnGlobalLayoutListener(parentLayoutListener)
    }
    windowManager.removeViewImmediate(this)
    composeView.disposeComposition()
    firstDraw.cancel()
  }

  /** The popup window's rectangle on the screen, in pixels. */
  fun screenBounds(): IntRect {
    getLocationOnScreen(tmpLocation)
    return IntRect(tmpLocation[0], tmpLocation[1], tmpLocation[0] + width, tmpLocation[1] + height)
  }

  /**
   * The part of the page's window that system bars and the keyboard leave visible, in that window's
   * coordinates.
   */
  private fun visibleArea(): IntRect {
    val root = baseRoot
    val width = root.width
    val height = root.height
    if (width <= 0 || height <= 0) return IntRect(0, 0, 0, 0)
    root.getLocationOnScreen(tmpLocation)
    root.getWindowVisibleDisplayFrame(tmpRect)
    val left = (tmpRect.left - tmpLocation[0]).coerceIn(0, width)
    val top = (tmpRect.top - tmpLocation[1]).coerceIn(0, height)
    val right = (tmpRect.right - tmpLocation[0]).coerceIn(left, width)
    var bottom = (tmpRect.bottom - tmpLocation[1]).coerceIn(top, height)
    // From Android 11 the keyboard is reported as an inset of the anchor window even where the
    // visible frame does not account for it (an anchor window that does not resize for it).
    val ime =
      ViewCompat.getRootWindowInsets(root)?.getInsets(WindowInsetsCompat.Type.ime())?.bottom ?: 0
    if (ime > 0) bottom = minOf(bottom, height - ime).coerceAtLeast(top)
    if (right <= left || bottom <= top) return IntRect(0, 0, width, height)
    return IntRect(left, top, right, bottom)
  }

  override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
    val area = visibleArea()
    composeView.measure(
      MeasureSpec.makeMeasureSpec(area.width, MeasureSpec.AT_MOST),
      MeasureSpec.makeMeasureSpec(area.height, MeasureSpec.AT_MOST),
    )
    val size = IntSize(composeView.measuredWidth, composeView.measuredHeight)
    place(size, area)
    setMeasuredDimension(size.width, size.height)
  }

  override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
    composeView.layout(0, 0, composeView.measuredWidth, composeView.measuredHeight)
  }

  /** Sizes the window to [size] and places it where [positionProvider] says, within [area]. */
  private fun place(size: IntSize, area: IntRect) {
    val provider = positionProvider ?: return
    val anchor = anchorBounds ?: return
    if (size.width <= 0 || size.height <= 0 || area.width <= 0) return
    val position =
      if (provider is AreaPositionProvider) {
        provider.calculatePosition(anchor, area, popupLayoutDirection, size)
      } else {
        provider.calculatePosition(
          anchorBounds = anchor,
          windowSize = IntSize(area.right, area.bottom),
          layoutDirection = popupLayoutDirection,
          popupContentSize = size,
        )
      }
    val x = position.x.coerceIn(area.left, maxOf(area.left, area.right - size.width))
    val y = position.y.coerceIn(area.top, maxOf(area.top, area.bottom - size.height))
    if (
      params.width == size.width && params.height == size.height && params.x == x && params.y == y
    ) {
      return
    }
    params.width = size.width
    params.height = size.height
    params.x = x
    params.y = y
    placements++
    updateWindow()
  }

  private fun updateWindow() {
    if (shown && isAttachedToWindow) windowManager.updateViewLayout(this, params)
  }

  override fun dispatchDraw(canvas: android.graphics.Canvas) {
    super.dispatchDraw(canvas)
    if (width > 0 && height > 0 && params.width > 0 && !firstDraw.isCompleted) {
      firstDraw.complete(Unit)
    }
  }

  override fun dispatchTouchEvent(event: MotionEvent): Boolean {
    if (properties.dismissOnClickOutside) {
      val outside =
        event.actionMasked == MotionEvent.ACTION_OUTSIDE ||
          (event.actionMasked == MotionEvent.ACTION_DOWN &&
            (event.x < 0 || event.y < 0 || event.x >= width || event.y >= height))
      if (outside) {
        // Swallow the rest of the gesture too, so it does not act on the page behind.
        consumingOutsideTouch = event.actionMasked == MotionEvent.ACTION_DOWN
        onDismissRequest?.invoke()
        return true
      }
    }
    if (consumingOutsideTouch) {
      if (
        event.actionMasked == MotionEvent.ACTION_UP ||
          event.actionMasked == MotionEvent.ACTION_CANCEL
      ) {
        consumingOutsideTouch = false
      }
      return true
    }
    return super.dispatchTouchEvent(event)
  }

  override fun dispatchKeyEvent(event: KeyEvent): Boolean {
    if (event.keyCode == KeyEvent.KEYCODE_BACK && properties.dismissOnBackPress) {
      val state = keyDispatcherState ?: return super.dispatchKeyEvent(event)
      if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
        state.startTracking(event, this)
        return true
      }
      if (event.action == KeyEvent.ACTION_UP && state.isTracking(event) && !event.isCanceled) {
        onDismissRequest?.invoke()
        return true
      }
    }
    return super.dispatchKeyEvent(event)
  }

  override fun onAttachedToWindow() {
    super.onAttachedToWindow()
    if (Build.VERSION.SDK_INT >= 33) registerBackCallback()
  }

  override fun onDetachedFromWindow() {
    if (Build.VERSION.SDK_INT >= 33) unregisterBackCallback()
    super.onDetachedFromWindow()
  }

  /** Apps that opt into predictive back no longer get the back key; they get this callback. */
  @RequiresApi(33)
  private fun registerBackCallback() {
    if (!properties.focusable) return
    val callback = OnBackInvokedCallback {
      if (properties.dismissOnBackPress) onDismissRequest?.invoke()
    }
    findOnBackInvokedDispatcher()
      ?.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_DEFAULT, callback)
    backCallback = callback
  }

  @RequiresApi(33)
  private fun unregisterBackCallback() {
    val callback = backCallback as? OnBackInvokedCallback ?: return
    findOnBackInvokedDispatcher()?.unregisterOnBackInvokedCallback(callback)
    backCallback = null
  }
}

/**
 * The popup window of a menu: focusable (back dismisses it), modal, and dismissed by a touch
 * outside it.
 */
internal val MenuWindow =
  PopupWindowProperties(
    kind = "menu",
    focusable = true,
    modal = true,
    dismissOnBackPress = true,
    dismissOnClickOutside = true,
  )

/** The popup window of a dialog, which may hold a text field. */
internal fun dialogWindow(dismissOnBackPress: Boolean, dismissOnClickOutside: Boolean) =
  PopupWindowProperties(
    kind = "dialog",
    focusable = true,
    modal = true,
    dismissOnBackPress = dismissOnBackPress,
    dismissOnClickOutside = dismissOnClickOutside,
    textInput = true,
    isDialog = true,
  )

/** The popup window of a toast: never focused, and the page behind keeps taking touches. */
internal val ToastWindow =
  PopupWindowProperties(
    kind = "toast",
    focusable = false,
    modal = false,
    dismissOnBackPress = false,
    dismissOnClickOutside = false,
  )

/**
 * How long after a popup first draws its flash waits before asking whether the panel is idle: long
 * enough for the compositor to start putting the new window on the panel. On a BOOX Palma a menu's
 * window reached the panel about 120 to 190 ms after it was shown.
 */
internal const val PopupFlashSettleMillis: Long = 250

/**
 * The longest a popup's flash waits for the keyboard a focused text field asks for. On a BOOX Palma
 * the keyboard came up about 600 ms after a dialog with a focused field was shown.
 */
internal const val PopupFlashKeyboardWaitMillis: Long = 2_000
