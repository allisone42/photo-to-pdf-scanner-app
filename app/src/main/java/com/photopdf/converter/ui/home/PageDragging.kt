package com.photopdf.converter.ui.home

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.center
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Reordering pages by touching and holding one, then dragging it to its new place.
 *
 * While the finger moves, only the order on screen changes: the document is changed once, when the page is
 * dropped. Near the top or bottom edge the grid scrolls, so a page can be moved past the pages in view.
 */
@Stable
class PageDragState internal constructor(
    private val gridState: LazyGridState,
    private val scope: CoroutineScope,
    /** Index of the first page among the grid's items; the items before it are not pages. */
    private val firstPageIndex: Int,
    private val autoScrollEdge: Float,
    private val maxAutoScrollStep: Float,
    private val onMove: (pageId: String, offset: Int) -> Unit,
) {
    /** The page being dragged, or null when no page is. */
    var draggedPageId: String? by mutableStateOf(null)
        private set

    /** The order shown while dragging and until the document has the new order; null shows the document's order. */
    private var shownOrder: List<String>? by mutableStateOf(null)

    /** How far the finger has moved since the drag began. */
    private var dragDistance by mutableStateOf(Offset.Zero)

    private var documentOrder: List<String> = emptyList()
    private var startIndex = -1
    private var startItemOffset = Offset.Zero
    private var startFinger = Offset.Zero
    private var viewportHeight = 0f
    private var autoScroll: Job? = null

    /** Where each page card is, in the grid's coordinates; only used to find the card the finger touches. */
    private val cardBounds = mutableMapOf<String, Rect>()

    /** The pages in the order to show them, numbered by their position on screen. */
    fun arranged(pages: List<PageItem>): List<PageItem> {
        val order = shownOrder ?: return pages
        val pagesById = pages.associateBy { it.id }
        val arranged = order.mapNotNull(pagesById::get) + pages.filter { it.id !in order }
        return arranged.mapIndexed { index, page ->
            page.copy(number = index + 1, canMoveEarlier = index > 0, canMoveLater = index < arranged.lastIndex)
        }
    }

    /** Call whenever the document's page order changes; the shown order is dropped once the document has caught up. */
    fun onPagesChanged(pageIds: List<String>) {
        documentOrder = pageIds
        val order = shownOrder ?: return
        if (draggedPageId == null && (pageIds == order || pageIds.toSet() != order.toSet())) shownOrder = null
    }

    fun onCardPlaced(pageId: String, bounds: Rect) {
        cardBounds[pageId] = bounds
    }

    fun onCardRemoved(pageId: String) {
        cardBounds.remove(pageId)
    }

    /** How far the card of [pageId] is drawn from its place in the grid, so that it follows the finger. */
    fun translationOf(pageId: String): Offset {
        if (pageId != draggedPageId) return Offset.Zero
        val item = itemInfo(pageId) ?: return Offset.Zero
        return startItemOffset + dragDistance - item.offset.toOffset()
    }

    internal fun start(finger: Offset, viewportHeight: Float): Boolean {
        val order = shownOrder ?: documentOrder
        if (order.size < 2) return false
        val pageId = cardBounds.entries.firstOrNull { (_, bounds) -> bounds.contains(finger) }?.key ?: return false
        val item = itemInfo(pageId) ?: return false
        startIndex = order.indexOf(pageId).takeIf { it >= 0 } ?: return false
        shownOrder = order
        draggedPageId = pageId
        startItemOffset = item.offset.toOffset()
        startFinger = finger
        dragDistance = Offset.Zero
        this.viewportHeight = viewportHeight
        autoScroll = scope.launch { scrollWhileNearEdge() }
        return true
    }

    internal fun drag(amount: Offset) {
        if (draggedPageId == null) return
        dragDistance += amount
        moveOntoTouchedPage()
    }

    internal fun drop() {
        val pageId = draggedPageId ?: return
        val endIndex = shownOrder?.indexOf(pageId) ?: startIndex
        stop()
        if (endIndex >= 0 && endIndex != startIndex) onMove(pageId, endIndex - startIndex) else shownOrder = null
    }

    internal fun cancel() {
        stop()
        shownOrder = null
    }

    private fun stop() {
        autoScroll?.cancel()
        autoScroll = null
        draggedPageId = null
        dragDistance = Offset.Zero
    }

    /** Moves the dragged page to the place of the page under its centre. */
    private fun moveOntoTouchedPage() {
        val pageId = draggedPageId ?: return
        val order = shownOrder ?: return
        val visibleItems = gridState.layoutInfo.visibleItemsInfo
        val dragged = visibleItems.firstOrNull { it.key == pageId } ?: return
        // Right after a move the grid still shows the previous order; wait until it has been laid out again.
        if (dragged.index - firstPageIndex != order.indexOf(pageId)) return

        val draggedCenter = startItemOffset + dragDistance + dragged.size.toSize().center
        val targetIndex = visibleItems
            .filter { it.key != pageId && it.bounds().contains(draggedCenter) }
            .firstNotNullOfOrNull { item -> (item.key as? String)?.let(order::indexOf)?.takeIf { it >= 0 } }
            ?: return
        shownOrder = order.toMutableList().apply { add(targetIndex, removeAt(order.indexOf(pageId))) }
    }

    /** Scrolls the grid while the finger is near its top or bottom edge, faster the closer it gets. */
    private suspend fun scrollWhileNearEdge() {
        while (true) {
            withFrameNanos { }
            val fingerY = startFinger.y + dragDistance.y
            val step = when {
                fingerY < autoScrollEdge -> -maxAutoScrollStep * (1 - fingerY / autoScrollEdge)
                fingerY > viewportHeight - autoScrollEdge -> maxAutoScrollStep * (1 - (viewportHeight - fingerY) / autoScrollEdge)
                else -> 0f
            }.coerceIn(-maxAutoScrollStep, maxAutoScrollStep)
            if (step != 0f && gridState.scrollBy(step) != 0f) moveOntoTouchedPage()
        }
    }

    private fun itemInfo(pageId: String): LazyGridItemInfo? =
        gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == pageId }

    private fun LazyGridItemInfo.bounds() = Rect(offset.toOffset(), size.toSize())
}

@Composable
fun rememberPageDragState(
    gridState: LazyGridState,
    firstPageIndex: Int,
    onMove: (pageId: String, offset: Int) -> Unit,
): PageDragState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentOnMove by rememberUpdatedState(onMove)
    return remember(gridState, scope, firstPageIndex, density) {
        PageDragState(
            gridState = gridState,
            scope = scope,
            firstPageIndex = firstPageIndex,
            autoScrollEdge = with(density) { AutoScrollEdge.toPx() },
            maxAutoScrollStep = with(density) { MaxAutoScrollStep.toPx() },
            onMove = { pageId, offset -> currentOnMove(pageId, offset) },
        )
    }
}

/** Lets the user drag the page cards inside this grid; [onDragStarted] is called when a page is picked up. */
fun Modifier.pageDragging(state: PageDragState, onDragStarted: () -> Unit): Modifier =
    pointerInput(state) {
        detectDragGesturesAfterLongPress(
            onDragStart = { finger -> if (state.start(finger, size.height.toFloat())) onDragStarted() },
            onDrag = { _, amount -> state.drag(amount) },
            onDragEnd = state::drop,
            onDragCancel = state::cancel,
        )
    }

/** Reports where a page card is, so that touching and holding it can pick it up. */
fun Modifier.draggablePage(state: PageDragState, pageId: String): Modifier =
    onGloballyPositioned { coordinates -> state.onCardPlaced(pageId, coordinates.boundsInParent()) }

private val AutoScrollEdge = 72.dp
private val MaxAutoScrollStep = 16.dp
