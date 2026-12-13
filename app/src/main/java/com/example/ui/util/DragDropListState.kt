package com.example.ui.util

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Robust, production-grade state holder and gesture coordinator for LazyColumn drag-and-drop reordering.
 *
 * Guarantees:
 * 1. Maintains one stable drag state containing the dragged item ID, original index, current index, and pointer offset.
 * 2. Visual stability: supports both container-level floating overlay ([floatingOverlayTopPx]) and inline
 *    slot translation ([translationY]) with zero jumping, clipping, or flickering.
 * 3. Surrounding rows animate smoothly using Compose's placement animations ([Modifier.animateItem]), while the
 *    dragged slot does NOT animate its placement, preventing animation fight/flicker.
 * 4. Midpoint crossing threshold strictly scoped to laid-out visible items so items never teleport off-screen
 *    during fast drags or auto-scroll, and automatically anchors [LazyListState.firstVisibleItemIndex] when
 *    swapping across the top visible item.
 * 5. Frame-synchronized (`withFrameNanos`), density-aware edge auto-scrolling in both directions while dragging
 *    near the top or bottom edge of the list container, continuously reordering items as they scroll underneath.
 * 6. Dropping commits the final order; cancellation safely restores the initial order with no stuck states.
 */
class DragDropListState(
    val lazyListState: LazyListState,
    var onMove: (fromIndex: Int, toIndex: Int) -> Unit,
    var onDragEnd: () -> Unit = {},
    var onDragCancel: () -> Unit = {},
    private val scope: CoroutineScope,
    var indexOffset: Int = 0,
    var keyProvider: ((index: Int) -> Any)? = null,
    val liveReorder: Boolean = true,
    var edgeThresholdPx: Float = 220f,
    var maxAutoScrollSpeedPxPerSec: Float = 1600f
) {
    // Stable identifier for the currently dragged item (e.g. key or ID)
    var draggedItemId by mutableStateOf<Any?>(null)
        private set

    var originalIndex by mutableIntStateOf(-1)
        private set

    var currentIndex by mutableIntStateOf(-1)
        private set

    var targetIndex by mutableIntStateOf(-1)
        private set

    var isDragging by mutableStateOf(false)
        private set

    var dragOffsetY by mutableFloatStateOf(0f)
        private set

    var initialItemOffset by mutableFloatStateOf(0f)
        private set

    var itemHeight by mutableFloatStateOf(160f)
        private set

    private var lastKnownSlotOffset by mutableFloatStateOf(0f)
    private var usesPointerPosition by mutableStateOf(false)
    private var touchOffsetInItem by mutableFloatStateOf(0f)
    private var currentPointerLayoutY by mutableFloatStateOf(0f)

    /** Backward-compatible accessor for existing screens */
    val draggedIndex: Int?
        get() = if (isDragging) currentIndex else null

    private var autoScrollJob: Job? = null
    var currentListSize: Int = 0
        private set

    val floatingItemTop: Float
        get() = if (usesPointerPosition) {
            currentPointerLayoutY - touchOffsetInItem
        } else {
            initialItemOffset + dragOffsetY
        }

    val clampedFloatingItemTop: Float
        get() {
            val layoutInfo = lazyListState.layoutInfo
            val viewportStart = layoutInfo.viewportStartOffset.toFloat()
            val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
            if (viewportEnd <= viewportStart) {
                return floatingItemTop
            }
            val minOffset = viewportStart
            val maxOffset = (viewportEnd - itemHeight).coerceAtLeast(minOffset)
            return floatingItemTop.coerceIn(minOffset, maxOffset)
        }

    /**
     * Floating card top coordinate in the LazyColumn container's own coordinate space (`0..viewportHeight`).
     * Ideal for rendering a dedicated elevated overlay above the LazyColumn.
     */
    val floatingOverlayTopPx: Float
        get() {
            val viewportStart = lazyListState.layoutInfo.viewportStartOffset.toFloat()
            return (clampedFloatingItemTop - viewportStart).coerceAtLeast(0f)
        }

    val floatingCenterY: Float
        get() {
            val layoutInfo = lazyListState.layoutInfo
            val viewportStart = layoutInfo.viewportStartOffset.toFloat()
            val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
            val rawCenter = floatingItemTop + itemHeight / 2f
            if (!usesPointerPosition || viewportEnd <= viewportStart) {
                return clampedFloatingItemTop + itemHeight / 2f
            }
            val effectiveCenter = when {
                floatingItemTop < viewportStart || currentPointerLayoutY < viewportStart + itemHeight * 0.5f -> {
                    minOf(rawCenter, currentPointerLayoutY)
                }
                floatingItemTop + itemHeight > viewportEnd || currentPointerLayoutY > viewportEnd - itemHeight * 0.5f -> {
                    maxOf(rawCenter, currentPointerLayoutY)
                }
                else -> rawCenter
            }
            return effectiveCenter.coerceIn(viewportStart, viewportEnd)
        }

    /**
     * Continuous visual translation for inline dragged items:
     * `clampedFloatingItemTop - currentSlotOffset`
     */
    val translationY: Float
        get() {
            if (!isDragging) return 0f
            val key = draggedItemId
            val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
            val currentInfo = (if (key != null) visibleItems.firstOrNull { it.key == key } else null)
                ?: visibleItems.firstOrNull { it.index == (currentIndex + indexOffset) }
            if (currentInfo != null) {
                lastKnownSlotOffset = currentInfo.offset.toFloat()
            }
            val slotOffset = currentInfo?.offset?.toFloat() ?: lastKnownSlotOffset
            return clampedFloatingItemTop - slotOffset
        }

    fun canStartDragAtPosition(pointerY: Float, listSize: Int): Boolean {
        if (listSize <= 1) return false
        val layoutInfo = lazyListState.layoutInfo
        val pointerLayoutY = pointerY + layoutInfo.viewportStartOffset
        return layoutInfo.visibleItemsInfo.any { item ->
            val modelIdx = item.index - indexOffset
            modelIdx in 0 until listSize &&
                pointerLayoutY >= item.offset &&
                pointerLayoutY <= (item.offset + item.size)
        }
    }

    /**
     * Starts dragging the item located at [pointerY] (in the LazyColumn container's coordinate space).
     * Returns `true` if a draggable item was hit and drag started.
     */
    fun onDragStartAtPosition(pointerY: Float, listSize: Int): Boolean {
        if (listSize <= 1) return false
        val layoutInfo = lazyListState.layoutInfo
        val pointerLayoutY = pointerY + layoutInfo.viewportStartOffset
        val hitItem = layoutInfo.visibleItemsInfo.firstOrNull { item ->
            val modelIdx = item.index - indexOffset
            modelIdx in 0 until listSize &&
                pointerLayoutY >= item.offset &&
                pointerLayoutY <= (item.offset + item.size)
        } ?: return false

        val modelIdx = hitItem.index - indexOffset
        val itemId = keyProvider?.invoke(modelIdx) ?: hitItem.key

        currentListSize = listSize
        draggedItemId = itemId
        originalIndex = modelIdx
        currentIndex = modelIdx
        targetIndex = modelIdx
        initialItemOffset = hitItem.offset.toFloat()
        itemHeight = hitItem.size.toFloat().coerceAtLeast(40f)
        lastKnownSlotOffset = initialItemOffset
        touchOffsetInItem = (pointerLayoutY - hitItem.offset).coerceIn(0f, itemHeight)
        currentPointerLayoutY = pointerLayoutY
        dragOffsetY = 0f
        usesPointerPosition = true
        isDragging = true

        startAutoScrollLoop()
        return true
    }

    /**
     * Updates the drag using the current pointer Y coordinate in the LazyColumn container's coordinate space.
     */
    fun onDragToPosition(pointerY: Float, listSize: Int) {
        if (!isDragging) return
        currentListSize = listSize
        val viewportStart = lazyListState.layoutInfo.viewportStartOffset.toFloat()
        currentPointerLayoutY = pointerY + viewportStart
        dragOffsetY = (currentPointerLayoutY - touchOffsetInItem) - initialItemOffset

        if (liveReorder) {
            checkAndPerformReorder(listSize)
        } else {
            updateTargetIndexStatic(listSize)
        }
    }

    fun onDragStart(itemId: Any, index: Int, listSize: Int) {
        if (index !in 0 until listSize || listSize <= 1) return
        currentListSize = listSize
        draggedItemId = itemId
        originalIndex = index
        currentIndex = index
        targetIndex = index
        dragOffsetY = 0f
        usesPointerPosition = false
        isDragging = true

        val targetLazyIndex = index + indexOffset
        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
        val itemInfo = visibleItems.firstOrNull { it.key == itemId }
            ?: visibleItems.firstOrNull { it.index == targetLazyIndex }

        if (itemInfo != null) {
            initialItemOffset = itemInfo.offset.toFloat()
            itemHeight = itemInfo.size.toFloat().coerceAtLeast(40f)
            lastKnownSlotOffset = initialItemOffset
        } else {
            val estimated = (index + indexOffset) * 68f
            initialItemOffset = estimated
            itemHeight = 68f
            lastKnownSlotOffset = estimated
        }

        startAutoScrollLoop()
    }

    /** Overload for index-only caller */
    fun onDragStart(index: Int, listSize: Int) {
        val key = keyProvider?.invoke(index) ?: index
        onDragStart(key, index, listSize)
    }

    fun onDrag(dragAmountY: Float, listSize: Int) {
        if (!isDragging) return
        currentListSize = listSize
        usesPointerPosition = false

        val layoutInfo = lazyListState.layoutInfo
        val viewportStart = layoutInfo.viewportStartOffset.toFloat()
        val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
        val nextOffset = dragOffsetY + dragAmountY
        dragOffsetY = if (viewportEnd > viewportStart) {
            val minTop = viewportStart - itemHeight * 0.15f
            val maxTop = (viewportEnd - itemHeight * 0.85f).coerceAtLeast(minTop)
            (initialItemOffset + nextOffset).coerceIn(minTop, maxTop) - initialItemOffset
        } else {
            nextOffset
        }

        if (liveReorder) {
            checkAndPerformReorder(listSize)
        } else {
            updateTargetIndexStatic(listSize)
        }
    }

    /**
     * Checks if the dragged item's visual center has crossed an adjacent visible item's midpoint.
     *
     * Key safeguards:
     * - Never swaps into an off-screen index beyond the currently visible range (prevents teleporting
     *   ahead of auto-scroll or unmounting the dragged slot).
     * - If fast scrolling temporarily pushes [currentIndex] outside the visible range, steps it back
     *   into the visible range so the drop placeholder stays aligned under the finger.
     * - Preserves [LazyListState.firstVisibleItemIndex] via [LazyListState.requestScrollToItem] whenever
     *   a swap involves the top anchored item, eliminating Compose's key-follow scroll jump.
     */
    fun checkAndPerformReorder(listSize: Int) {
        if (!isDragging || listSize <= 1) return
        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
            .filter { it.index in indexOffset until (indexOffset + listSize) }
        if (visibleItems.isEmpty()) return

        val firstVisibleModelIdx = (visibleItems.first().index - indexOffset).coerceIn(0, listSize - 1)
        val lastVisibleModelIdx = (visibleItems.last().index - indexOffset).coerceIn(0, listSize - 1)
        val center = floatingCenterY

        var hasMoved = true
        var iterations = 0
        val swappedTargetKeys = mutableSetOf<Any>()

        while (hasMoved && iterations < listSize) {
            hasMoved = false
            iterations++
            val activeIdx = currentIndex
            if (activeIdx !in 0 until listSize) break

            // Safety catch-up: if fast auto-scroll moved activeIdx above or below the visible window,
            // step it cleanly back toward the visible window.
            if (activeIdx < firstVisibleModelIdx && activeIdx < listSize - 1) {
                performSingleSwap(activeIdx, activeIdx + 1)
                hasMoved = true
                continue
            }
            if (activeIdx > lastVisibleModelIdx && activeIdx > 0) {
                performSingleSwap(activeIdx, activeIdx - 1)
                hasMoved = true
                continue
            }

            // Check moving DOWN (towards listSize - 1), strictly against visible next item
            if (activeIdx < listSize - 1 && activeIdx < lastVisibleModelIdx) {
                val nextModelIdx = activeIdx + 1
                val nextKey = keyProvider?.invoke(nextModelIdx)
                val nextItemInfo = (if (nextKey != null) visibleItems.firstOrNull { it.key == nextKey } else null)
                    ?: visibleItems.firstOrNull { it.index == nextModelIdx + indexOffset }

                if (nextItemInfo != null && nextItemInfo.key != draggedItemId && nextItemInfo.key !in swappedTargetKeys) {
                    val nextThreshold = nextItemInfo.offset + nextItemInfo.size / 2f
                    if (center > nextThreshold) {
                        swappedTargetKeys.add(nextItemInfo.key)
                        performSingleSwap(activeIdx, nextModelIdx)
                        hasMoved = true
                        continue
                    }
                }
            }

            // Check moving UP (towards 0), strictly against visible previous item
            if (activeIdx > 0 && activeIdx > firstVisibleModelIdx) {
                val prevModelIdx = activeIdx - 1
                val prevKey = keyProvider?.invoke(prevModelIdx)
                val prevItemInfo = (if (prevKey != null) visibleItems.firstOrNull { it.key == prevKey } else null)
                    ?: visibleItems.firstOrNull { it.index == prevModelIdx + indexOffset }

                if (prevItemInfo != null && prevItemInfo.key != draggedItemId && prevItemInfo.key !in swappedTargetKeys) {
                    val prevThreshold = prevItemInfo.offset + prevItemInfo.size / 2f
                    if (center < prevThreshold) {
                        swappedTargetKeys.add(prevItemInfo.key)
                        performSingleSwap(activeIdx, prevModelIdx)
                        hasMoved = true
                        continue
                    }
                }
            }
        }
    }

    private fun performSingleSwap(fromIndex: Int, toIndex: Int) {
        val firstVisibleIdx = lazyListState.firstVisibleItemIndex
        val firstVisibleOffset = lazyListState.firstVisibleItemScrollOffset
        val touchesAnchor = (fromIndex + indexOffset == firstVisibleIdx) ||
            (toIndex + indexOffset == firstVisibleIdx)

        currentIndex = toIndex
        targetIndex = toIndex
        onMove(fromIndex, toIndex)

        // Prevent LazyColumn from jumping scroll position to chase the moved firstVisibleItem's key
        if (touchesAnchor) {
            lazyListState.requestScrollToItem(firstVisibleIdx, firstVisibleOffset)
        }
    }

    /** Static target index calculation for floating preview mode (non-live reordering) */
    private fun updateTargetIndexStatic(listSize: Int) {
        val currentDragged = currentIndex
        if (currentDragged !in 0 until listSize) return
        val floatingCenter = floatingCenterY

        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
            .filter { it.index in indexOffset until (indexOffset + listSize) }

        if (visibleItems.isNotEmpty()) {
            val first = visibleItems.first()
            val last = visibleItems.last()
            val computedTarget = when {
                floatingCenter <= first.offset + first.size / 2f -> {
                    first.index - indexOffset
                }
                floatingCenter >= last.offset + last.size / 2f -> {
                    last.index - indexOffset
                }
                else -> {
                    val directHit = visibleItems.firstOrNull { item ->
                        floatingCenter >= item.offset && floatingCenter <= (item.offset + item.size)
                    }
                    if (directHit != null) {
                        directHit.index - indexOffset
                    } else {
                        visibleItems.minByOrNull { item ->
                            val c = item.offset + item.size / 2f
                            abs(c - floatingCenter)
                        }?.let { it.index - indexOffset } ?: (targetIndex.takeIf { it != -1 } ?: currentDragged)
                    }
                }
            }
            targetIndex = computedTarget.coerceIn(0, listSize - 1)
        }
    }

    fun onDragEnd() {
        if (!isDragging) return
        val from = originalIndex
        val to = if (liveReorder) currentIndex else targetIndex
        resetDragState()

        if (!liveReorder && from != -1 && to != -1 && from != to) {
            onMove(from, to)
        }
        onDragEnd.invoke()
    }

    fun onDragCancel() {
        if (!isDragging) return
        val original = originalIndex
        val current = currentIndex
        resetDragState()

        if (liveReorder && original != -1 && current != -1 && original != current) {
            onMove(current, original)
        }
        onDragCancel.invoke()
    }

    fun resetDragState() {
        autoScrollJob?.cancel()
        autoScrollJob = null
        isDragging = false
        draggedItemId = null
        originalIndex = -1
        currentIndex = -1
        targetIndex = -1
        dragOffsetY = 0f
        usesPointerPosition = false
        touchOffsetInItem = 0f
        currentPointerLayoutY = 0f
    }

    private fun startAutoScrollLoop() {
        autoScrollJob?.cancel()
        autoScrollJob = scope.launch {
            var lastFrameNanos = 0L
            while (isActive && isDragging) {
                val frameNanos = withFrameNanos { it }
                if (!isDragging) break

                val dtSeconds = if (lastFrameNanos == 0L) {
                    1f / 60f
                } else {
                    ((frameNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                }
                lastFrameNanos = frameNanos

                val layoutInfo = lazyListState.layoutInfo
                val viewportStart = layoutInfo.viewportStartOffset.toFloat()
                val viewportEnd = layoutInfo.viewportEndOffset.toFloat()
                val viewportHeight = (viewportEnd - viewportStart).coerceAtLeast(1f)
                val edgeThreshold = minOf(edgeThresholdPx, viewportHeight * 0.26f).coerceAtLeast(48f)

                val top = clampedFloatingItemTop
                val bottom = top + itemHeight
                val pointerTopProbe = if (usesPointerPosition) minOf(top, currentPointerLayoutY - itemHeight * 0.25f) else top
                val pointerBottomProbe = if (usesPointerPosition) maxOf(bottom, currentPointerLayoutY + itemHeight * 0.25f) else bottom

                val canScrollUp = lazyListState.canScrollBackward
                val canScrollDown = lazyListState.canScrollForward

                val scrollSpeedPxPerSec = when {
                    pointerTopProbe < viewportStart + edgeThreshold && canScrollUp -> {
                        val distance = (viewportStart + edgeThreshold - pointerTopProbe).coerceIn(0f, edgeThreshold)
                        val ratio = (distance / edgeThreshold).coerceIn(0f, 1f)
                        val eased = 0.24f + 0.76f * ratio * ratio
                        -maxAutoScrollSpeedPxPerSec * eased
                    }
                    pointerBottomProbe > viewportEnd - edgeThreshold && canScrollDown -> {
                        val distance = (pointerBottomProbe - (viewportEnd - edgeThreshold)).coerceIn(0f, edgeThreshold)
                        val ratio = (distance / edgeThreshold).coerceIn(0f, 1f)
                        val eased = 0.24f + 0.76f * ratio * ratio
                        maxAutoScrollSpeedPxPerSec * eased
                    }
                    else -> 0f
                }

                if (scrollSpeedPxPerSec != 0f) {
                    val scrollDelta = scrollSpeedPxPerSec * dtSeconds
                    val consumed = lazyListState.scrollBy(scrollDelta)
                    if (consumed != 0f && currentListSize > 0) {
                        if (liveReorder) {
                            checkAndPerformReorder(currentListSize)
                        } else {
                            updateTargetIndexStatic(currentListSize)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun rememberDragDropListState(
    lazyListState: LazyListState,
    onMove: (Int, Int) -> Unit,
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    indexOffset: Int = 0,
    keyProvider: ((Int) -> Any)? = null,
    liveReorder: Boolean = true,
    edgeThresholdDp: Dp = 84.dp,
    maxAutoScrollSpeedDpPerSec: Dp = 620.dp
): DragDropListState {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val edgeThresholdPx = with(density) { edgeThresholdDp.toPx() }
    val maxAutoScrollSpeedPxPerSec = with(density) { maxAutoScrollSpeedDpPerSec.toPx() }

    val state = remember(lazyListState, indexOffset, liveReorder) {
        DragDropListState(
            lazyListState = lazyListState,
            onMove = onMove,
            onDragEnd = onDragEnd,
            onDragCancel = onDragCancel,
            scope = scope,
            indexOffset = indexOffset,
            keyProvider = keyProvider,
            liveReorder = liveReorder,
            edgeThresholdPx = edgeThresholdPx,
            maxAutoScrollSpeedPxPerSec = maxAutoScrollSpeedPxPerSec
        )
    }

    // Keep dynamic callbacks & density metrics up to date
    state.onMove = onMove
    state.onDragEnd = onDragEnd
    state.onDragCancel = onDragCancel
    state.keyProvider = keyProvider
    state.indexOffset = indexOffset
    state.edgeThresholdPx = edgeThresholdPx
    state.maxAutoScrollSpeedPxPerSec = maxAutoScrollSpeedPxPerSec

    DisposableEffect(state) {
        onDispose {
            state.resetDragState()
        }
    }

    return state
}

/**
 * Container-level long-press drag-and-reorder modifier applied to the Box wrapping a LazyColumn.
 *
 * Why container-level?
 * - Never gets disposed when items scroll off-screen during edge auto-scrolling.
 * - Reads pointer positions directly in the container's coordinate space (zero drift from scale/translation/scroll).
 * - Uses [PointerEventPass.Initial] once drag begins so neither LazyColumn scrolling nor item clickables steal the gesture.
 * - Normal taps and normal vertical scroll swipes pass through completely unimpeded.
 */
@Composable
fun Modifier.reorderableContainerDrag(
    state: DragDropListState,
    listSize: Int,
    enabled: Boolean = true,
    onLongPressFeedback: () -> Unit = {}
): Modifier {
    val currentListSize by rememberUpdatedState(listSize)
    val currentFeedback by rememberUpdatedState(onLongPressFeedback)

    return this.pointerInput(state, enabled) {
        if (!enabled) return@pointerInput
        awaitEachGesture {
            val down = awaitFirstDown(
                requireUnconsumed = false,
                pass = PointerEventPass.Initial
            )
            if (!state.canStartDragAtPosition(down.position.y, currentListSize)) {
                return@awaitEachGesture
            }

            var lastPosition = down.position
            val touchSlop = viewConfiguration.touchSlop
            // Wait for long-press on Initial pass without consuming events so taps & normal scrolling pass through untouched
            val abortedBeforeLongPress = withTimeoutOrNull(viewConfiguration.longPressTimeoutMillis) {
                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id } ?: return@withTimeoutOrNull true
                    if (!change.pressed) {
                        return@withTimeoutOrNull true
                    }
                    if (event.changes.count { it.pressed } > 1) {
                        return@withTimeoutOrNull true
                    }
                    lastPosition = change.position
                    if ((change.position - down.position).getDistance() > touchSlop) {
                        return@withTimeoutOrNull true
                    }
                }
            }
            // Non-null means the pointer lifted, moved past touchSlop, or was cancelled before long-press completed
            if (abortedBeforeLongPress != null) {
                return@awaitEachGesture
            }

            if (!state.onDragStartAtPosition(lastPosition.y, currentListSize)) {
                return@awaitEachGesture
            }

            currentFeedback()
            var finishedNormally = false
            try {
                while (state.isDragging) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                    if (change == null) {
                        finishedNormally = true
                        state.onDragEnd()
                        break
                    }
                    if (!change.pressed) {
                        change.consume()
                        finishedNormally = true
                        state.onDragEnd()
                        break
                    }
                    if (change.positionChanged()) {
                        change.consume()
                        state.onDragToPosition(change.position.y, currentListSize)
                    } else {
                        change.consume()
                    }
                }
            } finally {
                if (!finishedNormally && state.isDragging) {
                    state.onDragCancel()
                }
            }
        }
    }
}

/**
 * Standard Six-Dot Drag Handle (⠿) component.
 */
@Composable
fun SixDotDragHandle(
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
) {
    Canvas(modifier = modifier.size(width = 16.dp, height = 22.dp)) {
        val dotRadius = 2.2.dp.toPx()
        val spacingX = 6.dp.toPx()
        val spacingY = 6.dp.toPx()
        val startX = (size.width - spacingX) / 2f
        val startY = (size.height - spacingY * 2) / 2f

        for (col in 0..1) {
            for (row in 0..2) {
                drawCircle(
                    color = tint,
                    radius = dotRadius,
                    center = Offset(startX + col * spacingX, startY + row * spacingY)
                )
            }
        }
    }
}

/**
 * Modifier applied to a drag handle to initiate reordering via long press.
 */
@Composable
fun Modifier.reorderableDragHandle(
    key: Any,
    index: Int,
    listSize: Int,
    state: DragDropListState,
    onLongPressFeedback: () -> Unit = {}
): Modifier {
    val currentKey by rememberUpdatedState(key)
    val currentIndex by rememberUpdatedState(index)
    val currentListSize by rememberUpdatedState(listSize)
    val currentFeedback by rememberUpdatedState(onLongPressFeedback)

    return this.pointerInput(currentKey) {
        detectDragGesturesAfterLongPress(
            onDragStart = {
                currentFeedback()
                state.onDragStart(currentKey, currentIndex, currentListSize)
            },
            onDrag = { change, dragAmount ->
                change.consume()
                state.onDrag(dragAmount.y, currentListSize)
            },
            onDragEnd = {
                state.onDragEnd()
            },
            onDragCancel = {
                state.onDragCancel()
            }
        )
    }
}

/**
 * Modifier applied to an entire list item row to support long-press drag-and-drop
 * while allowing normal short taps to trigger [onClick].
 */
@Composable
fun Modifier.reorderableDragRow(
    key: Any,
    index: Int,
    listSize: Int,
    state: DragDropListState,
    enabled: Boolean = true,
    onLongPressFeedback: () -> Unit = {},
    onClick: () -> Unit
): Modifier {
    val currentKey by rememberUpdatedState(key)
    val currentIndex by rememberUpdatedState(index)
    val currentListSize by rememberUpdatedState(listSize)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentFeedback by rememberUpdatedState(onLongPressFeedback)

    return this
        .pointerInput(currentKey, enabled) {
            if (!enabled) return@pointerInput
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    currentFeedback()
                    state.onDragStart(currentKey, currentIndex, currentListSize)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    state.onDrag(dragAmount.y, currentListSize)
                },
                onDragEnd = {
                    state.onDragEnd()
                },
                onDragCancel = {
                    state.onDragCancel()
                }
            )
        }
        .clickable(enabled = enabled) {
            if (!state.isDragging) {
                currentOnClick()
            }
        }
}

/**
 * Modifier applied to an entire list item to enable long-press drag-and-drop reordering.
 */
@Composable
fun Modifier.dragDropItem(
    index: Int,
    listSize: Int,
    state: DragDropListState
): Modifier {
    val currentIndex by rememberUpdatedState(index)
    val currentListSize by rememberUpdatedState(listSize)

    return this
        .graphicsLayer {
            alpha = if (state.draggedIndex == currentIndex) 0.35f else 1f
        }
        .pointerInput(Unit) {
            detectDragGesturesAfterLongPress(
                onDragStart = {
                    state.onDragStart(currentIndex, currentListSize)
                },
                onDrag = { change, dragAmount ->
                    change.consume()
                    state.onDrag(dragAmount.y, currentListSize)
                },
                onDragEnd = {
                    state.onDragEnd()
                },
                onDragCancel = {
                    state.onDragCancel()
                }
            )
        }
}

/**
 * Modifier applied to the category drag handle icon for immediate vertical drag-and-drop on touch.
 */
@Composable
fun Modifier.categoryDragHandle(
    index: Int,
    listSize: Int,
    state: DragDropListState
): Modifier {
    val currentIndex by rememberUpdatedState(index)
    val currentListSize by rememberUpdatedState(listSize)

    return this.pointerInput(Unit) {
        detectVerticalDragGestures(
            onDragStart = {
                state.onDragStart(currentIndex, currentListSize)
            },
            onVerticalDrag = { change, dragAmount ->
                change.consume()
                state.onDrag(dragAmount, currentListSize)
            },
            onDragEnd = {
                state.onDragEnd()
            },
            onDragCancel = {
                state.onDragCancel()
            }
        )
    }
}

/** Backward compatible alias for dragHandle */
@Composable
fun Modifier.dragHandle(
    index: Int,
    listSize: Int,
    state: DragDropListState
): Modifier = categoryDragHandle(index = index, listSize = listSize, state = state)
