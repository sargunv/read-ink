package dev.sargunv.ink

import android.view.InputEvent
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollDispatcher
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PagingTest {
  @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

  private var policy by mutableStateOf(PagingPolicy())

  /** How many items [setLazyList] lists, when not given. */
  private var itemCount by mutableStateOf(30)

  /** Focuses row 0 of [setLazyList] when requested. */
  private val firstRowFocus = FocusRequester()

  /** A row of [height] marked as a page row, tagged "row<i>". */
  @Composable
  private fun TestRow(i: Int, height: Dp, onClick: () -> Unit = {}, onLongClick: () -> Unit = {}) {
    Box(
      Modifier.fillMaxWidth()
        .height(height)
        .rowBoundary()
        .testTag("row$i")
        .then(if (i == 0) Modifier.focusRequester(firstRowFocus).focusable() else Modifier)
        .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    )
  }

  private lateinit var lazy: LazyListPagedState

  /**
   * A 200 dp list of 30 lazy items, each holding two 30 dp rows (rows 2i and 2i+1), so a page holds
   * three whole items (180 dp) and the fourth item's first row would also fit (210 > 200: no).
   */
  private fun setLazyList(
    clicks: MutableList<Int> = mutableListOf(),
    longClicks: MutableList<Int> = mutableListOf(),
    items: Int? = null,
  ) {
    rule.setContent {
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          val listState = rememberLazyListState()
          lazy = rememberPagedState(listState)
          Column {
            Box(Modifier.size(200.dp)) {
              LazyColumn(Modifier.fillMaxSize().testTag("list").paged(lazy), listState) {
                items(items ?: itemCount) { item ->
                  Column {
                    TestRow(2 * item, 30.dp, { clicks += 2 * item }, { longClicks += 2 * item })
                    TestRow(2 * item + 1, 30.dp, { clicks += 2 * item + 1 })
                  }
                }
              }
            }
            PageFooter(lazy, Modifier.testTag("footer"))
          }
        }
      }
    }
    rule.waitForIdle()
  }

  /** The top of row [i] relative to the list's top, in dp, as drawn. */
  private fun rowTop(i: Int): Dp {
    val list = rule.onNodeWithTag("list").getBoundsInRoot()
    val row = rule.onNodeWithTag("row$i", useUnmergedTree = true).getBoundsInRoot()
    return row.top - list.top
  }

  private fun turn(direction: PageDirection): Boolean {
    var moved = false
    rule.runOnIdle { runBlocking { moved = lazy.turnPage(direction) } }
    rule.waitForIdle()
    return moved
  }

  @Test
  fun lazyPagesSnapToRowsInsideItemsAndCountFromTheTop() {
    setLazyList()
    // 60 rows of 30 dp: each page shows 6 rows (180 dp); 10 pages.
    assertEquals(1, lazy.currentPage)
    assertEquals(10, lazy.pageCount)
    assertTrue(turn(PageDirection.Forward))
    assertEquals(0.dp, rowTop(6))
    assertEquals(2, lazy.currentPage)
    assertTrue(turn(PageDirection.Forward))
    assertEquals(0.dp, rowTop(12))
    assertTrue(turn(PageDirection.Backward))
    assertEquals(0.dp, rowTop(6))
    assertEquals(2, lazy.currentPage)
  }

  @Test
  fun beforeItIsMeasuredAListEndsOnTheLastWholeRowPlaced() {
    setLazyList()
    val px = with(rule.density) { 180.dp.roundToPx() }
    // Rows 0 to 5 fill 180 dp; row 6 would be cut at 200.
    rule.runOnIdle { assertEquals(px, lazy.provisionalPageEnd()) }
    turn(PageDirection.Forward)
    rule.runOnIdle { assertEquals(px, lazy.provisionalPageEnd()) }
  }

  @Test
  fun lazyLastPageStartsOnARowWithPaperBelow() {
    // 7 items, 14 rows of 30 dp: pages start at rows 0, 6, 12; the last shows rows 12 and 13 at
    // the top, beyond the list's scroll range.
    setLazyList(items = 7)
    assertEquals(3, lazy.pageCount)
    turn(PageDirection.Forward)
    turn(PageDirection.Forward)
    assertEquals(3, lazy.currentPage)
    assertEquals(0.dp, rowTop(12))
    assertFalse(lazy.canTurnForward)
    assertFalse(turn(PageDirection.Forward))
    assertTrue(turn(PageDirection.Backward))
    assertEquals(0.dp, rowTop(6))
    assertEquals(2, lazy.currentPage)
  }

  /**
   * Items that leave the screen go to the lazy list's reuse pool still attached and never placed:
   * their rows must not count where they last were (the Reading page from a reader: back on page 1
   * the next items' rows landed inside a long item, and the list counted three pages and stuck).
   */
  @Test
  fun rowsOfItemsKeptForReuseDoNotCountWhereTheyWere() {
    rule.setContent {
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          val listState = rememberLazyListState()
          lazy = rememberPagedState(listState)
          Column {
            Box(Modifier.size(200.dp)) {
              LazyColumn(Modifier.fillMaxSize().testTag("list").paged(lazy), listState) {
                // Content 46, then rows at 46..98, 98..210 and 210..305: page 2 starts at row 10
                // (194) and is the last, drawn shifted; rows 0 to 3 are scrolled out under it.
                item { Box(Modifier.fillMaxWidth().height(46.dp)) }
                item { Column { repeat(4) { TestRow(it, 13.dp) } } }
                item { Column { repeat(7) { TestRow(4 + it, 16.dp) } } }
                item { Column { repeat(5) { TestRow(11 + it, 19.dp) } } }
              }
            }
            PageFooter(lazy, Modifier.testTag("footer"))
          }
        }
      }
    }
    rule.waitForIdle()
    assertEquals(2, lazy.pageCount)
    repeat(2) {
      assertTrue(turn(PageDirection.Forward))
      assertEquals(2, lazy.currentPage)
      assertEquals(0.dp, rowTop(10))
      assertTrue(turn(PageDirection.Backward))
      assertEquals(1, lazy.currentPage)
      assertEquals(2, lazy.pageCount)
      assertEquals(46.dp, rowTop(0))
      rule.onNodeWithTag("row9", useUnmergedTree = true).assertIsDisplayed()
    }
  }

  @Test
  fun aSwipeTurnsOnePageAndTapsAndLongPressesStillWork() {
    val clicks = mutableListOf<Int>()
    val longClicks = mutableListOf<Int>()
    setLazyList(clicks, longClicks)
    rule.onNodeWithTag("list").performTouchInput {
      swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.1f), durationMillis = 300)
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(6))
    assertEquals(emptyList<Int>(), clicks)
    rule.onNodeWithTag("row7", useUnmergedTree = true).performClick()
    rule.onNodeWithTag("row8", useUnmergedTree = true).performTouchInput { longClick() }
    rule.waitForIdle()
    assertEquals(listOf(7), clicks)
    assertEquals(listOf(8), longClicks)
    // Down turns back.
    rule.onNodeWithTag("list").performTouchInput {
      swipe(Offset(centerX, height * 0.1f), Offset(centerX, height * 0.9f), durationMillis = 300)
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(0))
    // A horizontal swipe to the left turns forward.
    rule.onNodeWithTag("list").performTouchInput {
      swipe(Offset(width * 0.9f, centerY), Offset(width * 0.1f, centerY), durationMillis = 300)
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(6))
  }

  @Test
  fun aSwipeTheSystemTakesOverDoesNotTurn() {
    // Boox's gesture navigation watches every touch and, once it sees its own gesture (a swipe up
    // from the bottom edge goes back), takes the pointer: the window gets a cancel, not a lift.
    setLazyList()
    rule.onNodeWithTag("list").performTouchInput {
      down(Offset(centerX, height * 0.95f))
      repeat(10) { moveBy(Offset(0f, -height * 0.05f)) }
      cancel()
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(0))
    assertEquals(1, lazy.currentPage)
  }

  @Test
  fun twoFingersNeitherTurnNorScrollAList() {
    setLazyList()
    rule.onNodeWithTag("list").performTouchInput {
      down(0, Offset(centerX, centerY - 10f))
      down(1, Offset(centerX, centerY + 10f))
      repeat(10) {
        moveBy(0, Offset(0f, -8f))
        moveBy(1, Offset(0f, 8f))
      }
      up(0)
      up(1)
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(0))
    assertEquals(1, lazy.currentPage)
  }

  @Test
  fun aPinchIsLeftToTheContentUnderPageSwipes() {
    var turns = 0
    var consumedSeen = false
    var moves = 0
    rule.setContent {
      Box(
        Modifier.size(200.dp)
          .testTag("page")
          .pageSwipes { turns++ }
          .pointerInput(Unit) {
            awaitPointerEventScope {
              while (true) {
                val event = awaitPointerEvent()
                if (event.type == PointerEventType.Move) moves++
                if (event.changes.any { it.isConsumed }) consumedSeen = true
              }
            }
          },
      )
    }
    rule.onNodeWithTag("page").performTouchInput {
      // The first finger lands alone, then the second; they spread apart.
      down(0, Offset(centerX, centerY - 10f))
      moveBy(0, Offset(0f, -1f))
      down(1, Offset(centerX, centerY + 10f))
      repeat(10) {
        moveBy(0, Offset(0f, -8f))
        moveBy(1, Offset(0f, 8f))
      }
      up(0)
      up(1)
    }
    rule.waitForIdle()
    assertEquals(0, turns)
    assertTrue(moves > 0)
    assertFalse(consumedSeen)
  }

  /**
   * A press held past the long-press timeout before it moves is left to the rows, and on a row with
   * no long press the drag that follows reaches the list's own scrolling (on the Palma, a hesitant
   * swipe on a settings heading scrolled and flung the list). While paged, the list takes every
   * drag and fling as their nested-scroll parent, so its scrolling never moves it; scrolling
   * continuously, it takes none.
   */
  @Test
  fun aPagedListTakesTheDragsAndFlingsOfItsOwnScrolling() {
    val dispatcher = NestedScrollDispatcher()
    rule.setContent {
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          val listState = rememberLazyListState()
          lazy = rememberPagedState(listState)
          Box(Modifier.size(200.dp)) {
            LazyColumn(Modifier.fillMaxSize().paged(lazy), listState) {
              item {
                Box(
                  Modifier.fillMaxWidth()
                    .height(30.dp)
                    .rowBoundary()
                    .nestedScroll(object : NestedScrollConnection {}, dispatcher),
                )
              }
            }
          }
        }
      }
    }
    rule.waitForIdle()
    val drag = Offset(0f, -100f)
    rule.runOnIdle {
      assertEquals(drag, dispatcher.dispatchPreScroll(drag, NestedScrollSource.UserInput))
      // Not a jump made by the app or by focus.
      assertEquals(Offset.Zero, dispatcher.dispatchPreScroll(drag, NestedScrollSource.SideEffect))
      runBlocking {
        assertEquals(Velocity(0f, -3000f), dispatcher.dispatchPreFling(Velocity(0f, -3000f)))
      }
    }
    policy = PagingPolicy(paged = false)
    rule.runOnIdle {
      assertEquals(Offset.Zero, dispatcher.dispatchPreScroll(drag, NestedScrollSource.UserInput))
      runBlocking {
        assertEquals(Velocity.Zero, dispatcher.dispatchPreFling(Velocity(0f, -3000f)))
      }
    }
  }

  /**
   * A list that leaves composition on its last page, drawn shifted past its scroll range, comes
   * back on it, though its own saved position is only the end of that range, and though it comes
   * back laid out a little taller, so that position is no longer the end (on the Palma, the feeds
   * page back from Settings).
   */
  @Test
  fun aListComesBackOnItsShiftedLastPage() {
    var compositions = 0
    val restoration = StateRestorationTester(rule)
    restoration.setContent {
      // Taller once it comes back.
      val taller = remember { compositions++ > 0 }
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          val listState = rememberLazyListState()
          lazy = rememberPagedState(listState)
          Column {
            Box(Modifier.size(200.dp)) {
              LazyColumn(Modifier.fillMaxSize().testTag("list").paged(lazy), listState) {
                items(7) { item ->
                  Column {
                    TestRow(2 * item, 30.dp)
                    TestRow(2 * item + 1, 30.dp)
                    // Space, not a row: the pages stay rows 0-5, 6-11 and 12-13.
                    if (item == 6) Box(Modifier.height(if (taller) 100.dp else 0.dp))
                  }
                }
              }
            }
            PageFooter(lazy, Modifier.testTag("footer"))
          }
        }
      }
    }
    rule.waitForIdle()
    turn(PageDirection.Forward)
    turn(PageDirection.Forward)
    assertEquals(3, lazy.currentPage)
    assertEquals(0.dp, rowTop(12))
    restoration.emulateSavedInstanceStateRestore()
    rule.waitForIdle()
    assertEquals(3, lazy.currentPage)
    assertEquals(3, lazy.pageCount)
    assertEquals(0.dp, rowTop(12))
    assertFalse(lazy.canTurnForward)
    assertTrue(turn(PageDirection.Backward))
    assertEquals(0.dp, rowTop(6))
  }

  /** A list that leaves composition on a middle page comes back on it. */
  @Test
  fun aListComesBackOnItsPage() {
    val restoration = StateRestorationTester(rule)
    restoration.setContent {
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          val listState = rememberLazyListState()
          lazy = rememberPagedState(listState)
          Box(Modifier.size(200.dp)) {
            LazyColumn(Modifier.fillMaxSize().testTag("list").paged(lazy), listState) {
              items(30) { item ->
                Column {
                  TestRow(2 * item, 30.dp)
                  TestRow(2 * item + 1, 30.dp)
                }
              }
            }
          }
        }
      }
    }
    rule.waitForIdle()
    repeat(3) { turn(PageDirection.Forward) }
    assertEquals(4, lazy.currentPage)
    restoration.emulateSavedInstanceStateRestore()
    rule.waitForIdle()
    assertEquals(4, lazy.currentPage)
    assertEquals(0.dp, rowTop(18))
  }

  @Test
  fun continuousListsScrollAndHideTheFooter() {
    policy = PagingPolicy(paged = false)
    setLazyList()
    rule.onNodeWithTag("footer").assertDoesNotExist()
    rule.onNodeWithTag("list").performTouchInput {
      swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.6f), durationMillis = 300)
    }
    rule.waitForIdle()
    val list = lazy.listState
    assertTrue(list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0)
  }

  /**
   * Presses and releases [code] through the window's input pipeline, as a hardware key arrives (the
   * activity's `dispatchKeyEvent` skips the stage that runs unhandled-key listeners).
   */
  private fun key(code: Int) {
    rule.runOnIdle {
      val root = rule.activity.window.decorView.parent
      val dispatch = root.javaClass.getMethod("dispatchInputEvent", InputEvent::class.java)
      dispatch.invoke(root, KeyEvent(KeyEvent.ACTION_DOWN, code))
      dispatch.invoke(root, KeyEvent(KeyEvent.ACTION_UP, code))
    }
    rule.waitForIdle()
  }

  @Test
  fun volumeAndPageKeysTurnPages() {
    setLazyList()
    key(KeyEvent.KEYCODE_VOLUME_DOWN)
    assertEquals(0.dp, rowTop(6))
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(0.dp, rowTop(12))
    key(KeyEvent.KEYCODE_VOLUME_UP)
    assertEquals(0.dp, rowTop(6))
    key(KeyEvent.KEYCODE_PAGE_UP)
    assertEquals(0.dp, rowTop(0))
  }

  @Test
  fun volumeKeysAreLeftAloneWhenTurnedOff() {
    policy = PagingPolicy(volumeKeys = false)
    setLazyList()
    key(KeyEvent.KEYCODE_VOLUME_DOWN)
    assertEquals(0.dp, rowTop(0))
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(0.dp, rowTop(6))
  }

  @Test
  fun pageKeysTurnOnePageWithFocusInsideTheList() {
    setLazyList()
    rule.runOnIdle { firstRowFocus.requestFocus() }
    rule.waitForIdle()
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(0.dp, rowTop(6))
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(0.dp, rowTop(12))
    key(KeyEvent.KEYCODE_PAGE_UP)
    assertEquals(0.dp, rowTop(6))
    assertEquals(2, lazy.currentPage)
  }

  @Test
  fun theHiddenStartOfTheNextPageTakesNoTaps() {
    val clicks = mutableListOf<Int>()
    setLazyList(clicks)
    // Rows 0 to 5 fill 180 dp; row 6's top 20 dp is in the list, under the page's end.
    rule.onNodeWithTag("list").performTouchInput { click(Offset(centerX, 190.dp.toPx())) }
    rule.waitForIdle()
    assertEquals(emptyList<Int>(), clicks)
    rule.onNodeWithTag("list").performTouchInput { click(Offset(centerX, 170.dp.toPx())) }
    rule.waitForIdle()
    assertEquals(listOf(5), clicks)
    // A swipe that starts there still turns the page.
    rule.onNodeWithTag("list").performTouchInput {
      swipe(Offset(centerX, 195.dp.toPx()), Offset(centerX, 20.dp.toPx()), durationMillis = 300)
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(6))
  }

  @Test
  fun aSwipeOnThePaperBelowAShortLastPageTurnsBack() {
    // 7 items, 14 rows: the last page shows rows 12 and 13 (60 dp), drawn shifted, paper below.
    setLazyList(items = 7)
    turn(PageDirection.Forward)
    turn(PageDirection.Forward)
    assertEquals(0.dp, rowTop(12))
    rule.onNodeWithTag("list").performTouchInput {
      swipe(Offset(centerX, 100.dp.toPx()), Offset(centerX, 190.dp.toPx()), durationMillis = 300)
    }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(6))
    assertEquals(2, lazy.currentPage)
  }

  @Test
  fun continuousPageKeysStopAtTheEndOfTheScrollRange() {
    policy = PagingPolicy(paged = false)
    setLazyList(items = 7)
    // 420 dp of rows in 200: the range ends at 220 dp, so the screen after the one from row 6
    // (row 12 at the top) is not reached; the list stops at its end, not drawn past it.
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(0.dp, rowTop(6))
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(140.dp, rowTop(12))
    assertFalse(lazy.listState.canScrollForward)
    assertFalse(turn(PageDirection.Forward))
  }

  @Test
  fun continuousPageKeysMoveAScreenFromWhereTheListIs() {
    policy = PagingPolicy(paged = false)
    setLazyList()
    // 10 dp above row 12 (360 dp): a key moves one screen, to the first row it cuts.
    val offset = with(rule.density) { 50.dp.roundToPx() }
    rule.runOnIdle { runBlocking { lazy.listState.scrollToItem(5, offset) } }
    rule.waitForIdle()
    key(KeyEvent.KEYCODE_PAGE_DOWN)
    assertEquals(0.dp, rowTop(18))
    // Back: the screen ending at row 18, starting on the first row that fits whole on it.
    key(KeyEvent.KEYCODE_PAGE_UP)
    assertEquals(0.dp, rowTop(12))
  }

  @Test
  fun rowsAddedToTheLastPageAreDrawn() {
    // 7 items, 14 rows: the last page shows rows 12 and 13, drawn shifted past the list's end.
    itemCount = 7
    setLazyList()
    turn(PageDirection.Forward)
    turn(PageDirection.Forward)
    assertEquals(0.dp, rowTop(12))
    itemCount = 8
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(12))
    assertEquals(60.dp, rowTop(14))
    rule.onNodeWithTag("row15", useUnmergedTree = true).assertIsDisplayed()
    assertEquals(3, lazy.currentPage)
  }

  @Test
  fun rowsRemovedFromTheLastPageLeaveItOnItsStart() {
    itemCount = 8
    setLazyList()
    turn(PageDirection.Forward)
    turn(PageDirection.Forward)
    assertEquals(0.dp, rowTop(12))
    itemCount = 7
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(12))
    assertEquals(3, lazy.currentPage)
  }

  @Test
  fun aListLeftSlightlyScrolledMeasuresItsRowsWhereTheyAre() {
    setLazyList()
    // A few pixels down, with the same items shown as at the top.
    rule.runOnIdle { lazy.listState.dispatchRawDelta(with(rule.density) { 5.dp.toPx() }) }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(0))
    assertEquals(10, lazy.pageCount)
    repeat(3) { turn(PageDirection.Forward) }
    assertEquals(0.dp, rowTop(18))
    assertEquals(4, lazy.currentPage)
  }

  @Test
  fun everyTurnCountsAsAScreen() {
    var turns: PageTurns? = null
    rule.setContent {
      InkTheme {
        turns = LocalPageTurns.current
        val listState = rememberLazyListState()
        lazy = rememberPagedState(listState)
        Box(Modifier.size(200.dp)) {
          LazyColumn(Modifier.fillMaxSize().testTag("list").paged(lazy), listState) {
            items(20) { TestRow(it, 70.dp) }
          }
        }
      }
    }
    rule.waitForIdle()
    turn(PageDirection.Forward)
    turn(PageDirection.Forward)
    turn(PageDirection.Backward)
    assertEquals(3, turns!!.count)
  }

  @Test
  fun columnPagesSnapToRowsAndLeaveTextBetweenThemWhole() {
    lateinit var column: ScrollPagedState
    rule.setContent {
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          column = rememberPagedState(rememberScrollState())
          Box(Modifier.size(200.dp)) {
            Column(Modifier.fillMaxSize().testTag("list").pagedVerticalScroll(column)) {
              repeat(20) { TestRow(it, 45.dp) }
            }
          }
        }
      }
    }
    rule.waitForIdle()
    // 20 rows of 45 dp: four to a page (180 dp), five pages.
    assertEquals(5, column.pageCount)
    rule.runOnIdle { runBlocking { column.turnPage(PageDirection.Forward) } }
    rule.waitForIdle()
    assertEquals(0.dp, rowTop(4))
    assertEquals(2, column.currentPage)
    repeat(3) { rule.runOnIdle { runBlocking { column.turnPage(PageDirection.Forward) } } }
    rule.waitForIdle()
    // The last page starts on row 16, past the column's scroll range.
    assertEquals(0.dp, rowTop(16))
    assertEquals(5, column.currentPage)
  }

  @Test
  fun aListThatLoadsAsItGoesCountsOnlyItsPage() {
    rule.setContent {
      InkTheme {
        val listState = rememberLazyListState()
        lazy = rememberPagedState(listState, countAllPages = false)
        Box(Modifier.size(200.dp)) {
          LazyColumn(Modifier.fillMaxSize().testTag("list").paged(lazy), listState) {
            items(50) { TestRow(it, 60.dp) }
          }
        }
      }
    }
    rule.waitForIdle()
    assertEquals(1, lazy.currentPage)
    assertNull(lazy.pageCount)
    turn(PageDirection.Forward)
    assertEquals(0.dp, rowTop(3))
    assertEquals(2, lazy.currentPage)
    assertNull(lazy.pageCount)
  }

  /**
   * A 200 dp page over a 600 dp block of lines (each 30 dp, 10 dp apart: 40 dp a line), turned by
   * swipes on a box around it, as a reader turns its WebView's page.
   */
  private fun setLinesColumn(lines: () -> List<IntRange>?): ScrollPagedState {
    lateinit var column: ScrollPagedState
    rule.setContent {
      CompositionLocalProvider(LocalPagingPolicy provides policy) {
        InkTheme {
          column = rememberPagedState(rememberScrollState())
          val scope = rememberCoroutineScope()
          Box(
            Modifier.size(200.dp).testTag("page").pageSwipes { direction ->
              scope.launch { column.turnPage(direction) }
            },
          ) {
            Column(Modifier.fillMaxSize().testTag("list").pagedVerticalScroll(column)) {
              Box(Modifier.fillMaxWidth().height(600.dp).testTag("block").pageLines(lines()))
            }
          }
        }
      }
    }
    rule.waitForIdle()
    return column
  }

  private fun dpLines(count: Int, pitch: Dp, height: Dp): List<IntRange> =
    with(rule.density) {
      List(count) { i ->
        val top = (pitch * i).roundToPx()
        top until top + height.roundToPx()
      }
    }

  private fun blockTop(): Dp {
    val list = rule.onNodeWithTag("list").getBoundsInRoot()
    return rule.onNodeWithTag("block").getUnclippedBoundsInRoot().top - list.top
  }

  @Test
  fun pagesEndBetweenLinesAndASwipeAroundThePageTurnsOnce() {
    val column = setLinesColumn { dpLines(15, 40.dp, 30.dp) }
    // Lines at 0, 40, ..., 160 (ends 190) fit on the first page; the next starts at 200.
    assertEquals(3, column.pageCount)
    rule.onNodeWithTag("page").performTouchInput {
      swipe(Offset(centerX, height * 0.9f), Offset(centerX, height * 0.1f), durationMillis = 300)
    }
    rule.waitForIdle()
    // One turn, though the paged column inside sees the swipe too.
    assertEquals(-200.dp, blockTop())
    assertEquals(2, column.currentPage)
  }

  @Test
  fun linesMeasuredLaterAreCounted() {
    var lines by mutableStateOf<List<IntRange>?>(null)
    val column = setLinesColumn { lines }
    // With no lines yet, the block is shown a page at a time.
    assertEquals(3, column.pageCount)
    // Lines 50 dp apart and 45 dp tall, from 10 dp: the fourth (160 to 205 dp) is cut by the page's
    // edge, so it starts the next page.
    lines =
      dpLines(12, 50.dp, 45.dp)
        .map { with(rule.density) { it.first + 10.dp.roundToPx() } }
        .let { tops -> with(rule.density) { tops.map { it until it + 45.dp.roundToPx() } } }
    rule.waitForIdle()
    rule.runOnIdle { runBlocking { column.turnPage(PageDirection.Forward) } }
    rule.waitForIdle()
    assertEquals(-160.dp, blockTop())
  }

  @Test
  fun readerTapZonesTurnByThirdsMirroredInRightToLeft() {
    val ltr = LayoutDirection.Ltr
    val rtl = LayoutDirection.Rtl
    assertEquals(PageDirection.Backward, ReaderChromeDefaults.pageTurnOf(0.1f, ltr))
    assertEquals(PageDirection.Forward, ReaderChromeDefaults.pageTurnOf(0.9f, ltr))
    assertNull(ReaderChromeDefaults.pageTurnOf(0.5f, ltr))
    assertEquals(PageDirection.Forward, ReaderChromeDefaults.pageTurnOf(0.1f, rtl))
    assertEquals(PageDirection.Backward, ReaderChromeDefaults.pageTurnOf(0.9f, rtl))
  }
}
