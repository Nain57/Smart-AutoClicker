/*
 * Copyright (C) 2026 Kevin Buzeau
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */
package com.buzbuz.smartautoclicker.core.common.designsystem.components.lists

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListLayoutInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch


/**
 * State of a LazyColumn whose items can be reordered with a long press and a drag, see [ReorderableItem]. The
 * LazyColumn must use [ReorderableLazyListState.lazyListState] and the [reorderableList] modifier.
 *
 * The caller owns the list: [onMove] must move the item in it immediately, the dragged item follows its new position.
 * Items without a [ReorderableItem] are never moved, but can be dragged over.
 *
 * @param onMove called each time the dragged item is moved over others, with the indexes in the LazyColumn.
 * @param onMoveFinished called when the dragged item is dropped, to persist the new order.
 */
@Composable
fun rememberReorderableLazyListState(
    onMove: (from: Int, to: Int) -> Unit,
    onMoveFinished: () -> Unit,
    lazyListState: LazyListState = rememberLazyListState(),
): ReorderableLazyListState {
    val currentOnMove by rememberUpdatedState(onMove)
    val currentOnMoveFinished by rememberUpdatedState(onMoveFinished)
    val hapticFeedback by rememberUpdatedState(LocalHapticFeedback.current)
    val maxAutoScrollSpeed = with(LocalDensity.current) { AUTO_SCROLL_MAX_SPEED.toPx() }
    val scope = rememberCoroutineScope()

    return remember(lazyListState, scope, maxAutoScrollSpeed) {
        ReorderableLazyListState(
            lazyListState = lazyListState,
            scope = scope,
            maxAutoScrollSpeed = maxAutoScrollSpeed,
            onHapticFeedback = { type -> hapticFeedback.performHapticFeedback(type) },
            onMove = { from, to -> currentOnMove(from, to) },
            onMoveFinished = { currentOnMoveFinished() },
        )
    }
}

@Stable
class ReorderableLazyListState internal constructor(
    val lazyListState: LazyListState,
    private val scope: CoroutineScope,
    private val maxAutoScrollSpeed: Float,
    private val onHapticFeedback: (HapticFeedbackType) -> Unit,
    private val onMove: (from: Int, to: Int) -> Unit,
    private val onMoveFinished: () -> Unit,
) {

    /** The key of the item being dragged, null if there is none. */
    var draggedKey: Any? by mutableStateOf(null)
        private set

    /** The key of the item animating from where it was dropped to its position in the list, null if there is none. */
    internal var droppedKey: Any? by mutableStateOf(null)
        private set

    /** Keys of the composed [ReorderableItem], with true if they can be moved. */
    private val reorderableKeys = mutableMapOf<Any, Boolean>()

    /** Offset of the dragged item in the list when the drag started. */
    private var dragStartOffset by mutableIntStateOf(0)
    /** Distance travelled by the pointer since the drag started. */
    private var dragDistance by mutableFloatStateOf(0f)
    /** The layout when the last move was requested: the list isn't reordered until it is measured again. */
    private var layoutAtLastMove: LazyListLayoutInfo? = null

    private val dropAnimation = Animatable(0f)
    private var dropJob: Job? = null
    private var autoScrollJob: Job? = null

    private val draggedItemInfo: LazyListItemInfo?
        get() = draggedKey?.let { key -> lazyListState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } }

    /** Vertical offset of the dragged item from its position in the list. */
    internal val draggedOffset: Float
        get() = draggedItemInfo?.let { item -> draggedTop(item.size) - item.offset } ?: 0f

    /** Position of the dragged item under the pointer, without leaving the list as it would be clipped. */
    private fun draggedTop(size: Int): Float {
        val layoutInfo = lazyListState.layoutInfo
        val viewportTop = layoutInfo.viewportStartOffset.toFloat()
        val viewportBottom = viewportTop + layoutInfo.viewportSize.height
        return (dragStartOffset + dragDistance).coerceIn(viewportTop, maxOf(viewportTop, viewportBottom - size))
    }

    /** Vertical offset of the dropped item from its position in the list. */
    internal val droppedOffset: Float
        get() = dropAnimation.value

    internal fun registerItem(key: Any, isReorderEnabled: Boolean) {
        reorderableKeys[key] = isReorderEnabled
    }

    internal fun unregisterItem(key: Any) {
        reorderableKeys.remove(key)
    }

    /** @param y the pointer position in the LazyColumn. @return true if an item can be dragged at this position. */
    internal fun onDragStart(y: Float): Boolean {
        val layoutInfo = lazyListState.layoutInfo
        val offset = y + layoutInfo.viewportStartOffset
        val item = layoutInfo.visibleItemsInfo.firstOrNull { offset >= it.offset && offset < it.offset + it.size }
        if (item == null || reorderableKeys[item.key] != true) return false

        dropJob?.cancel()
        droppedKey = null

        draggedKey = item.key
        dragStartOffset = item.offset
        dragDistance = 0f
        layoutAtLastMove = null
        onHapticFeedback(HapticFeedbackType.LongPress)

        autoScrollJob = scope.launch { autoScroll() }
        return true
    }

    internal fun onDrag(delta: Float) {
        if (draggedKey == null) return
        dragDistance += delta
        moveOverTargets()
    }

    internal fun onDragEnd() {
        autoScrollJob?.cancel()
        autoScrollJob = null
        val key = draggedKey ?: return

        val offset = draggedOffset
        draggedKey = null
        droppedKey = key
        dropJob = scope.launch {
            dropAnimation.snapTo(offset)
            dropAnimation.animateTo(0f)
            droppedKey = null
        }

        onMoveFinished()
    }

    private fun moveOverTargets() {
        val layoutInfo = lazyListState.layoutInfo
        if (layoutInfo === layoutAtLastMove) return
        val dragged = draggedItemInfo ?: return

        // Swap once the dragged item passes the middle of another one, as the platform lists do
        val draggedTop = draggedTop(dragged.size)
        val draggedBottom = draggedTop + dragged.size
        val candidates = layoutInfo.visibleItemsInfo.filter { it.key != dragged.key && reorderableKeys[it.key] == true }
        val target =
            candidates.lastOrNull { it.index > dragged.index && draggedBottom > it.offset + it.size / 2f }
                ?: candidates.firstOrNull { it.index < dragged.index && draggedTop < it.offset + it.size / 2f }
                ?: return

        // The LazyColumn keeps its first visible item in place: moving it would scroll the list along with it
        val firstVisibleIndex = lazyListState.firstVisibleItemIndex
        if (dragged.index == firstVisibleIndex || target.index == firstVisibleIndex) {
            lazyListState.requestScrollToItem(firstVisibleIndex, lazyListState.firstVisibleItemScrollOffset)
        }

        layoutAtLastMove = layoutInfo
        onMove(dragged.index, target.index)
        onHapticFeedback(HapticFeedbackType.SegmentTick)
    }

    /** Scrolls the list while the dragged item is held over one of its edges. */
    private suspend fun CoroutineScope.autoScroll() {
        while (isActive) {
            withFrameNanos { }

            val speed = autoScrollSpeed()
            if (speed == 0f) continue

            try {
                lazyListState.scrollBy(speed)
            } catch (_: CancellationException) {
                // Moving the first visible item cancels the current scroll, but not the drag
                ensureActive()
            }
            moveOverTargets()
        }
    }

    private fun autoScrollSpeed(): Float {
        val dragged = draggedItemInfo ?: return 0f
        val layoutInfo = lazyListState.layoutInfo
        val viewportTop = layoutInfo.viewportStartOffset
        val viewportBottom = viewportTop + layoutInfo.viewportSize.height

        // The item is kept in the list, but the pointer can go past its edges
        val pointerTop = dragStartOffset + dragDistance
        val pointerBottom = pointerTop + dragged.size
        val overflow = when {
            pointerTop < viewportTop -> pointerTop - viewportTop
            pointerBottom > viewportBottom -> pointerBottom - viewportBottom
            else -> return 0f
        }

        // Starts slowly when reaching the edge, and accelerates as the pointer goes further
        val ratio = (overflow / dragged.size).coerceIn(-1f, 1f)
        return maxAutoScrollSpeed * ratio * ratio * if (ratio < 0) -1 else 1
    }
}

/** Detects the long press and drags reordering the items of the LazyColumn using [state]. */
fun Modifier.reorderableList(state: ReorderableLazyListState): Modifier =
    pointerInput(state) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val longPress = awaitLongPressOrCancellation(down.id) ?: return@awaitEachGesture
            if (!state.onDragStart(longPress.position.y)) return@awaitEachGesture

            try {
                followDrag(longPress.id, state)
            } finally {
                state.onDragEnd()
            }
        }
    }

/**
 * Follows the pointer until it is released.
 * Events are consumed in the initial pass, before the LazyColumn and the items can use them to scroll or click.
 */
private suspend fun AwaitPointerEventScope.followDrag(pointerId: PointerId, state: ReorderableLazyListState) {
    var currentPointerId = pointerId
    while (true) {
        val event = awaitPointerEvent(PointerEventPass.Initial)
        val change = event.changes.firstOrNull { it.id == currentPointerId } ?: return
        event.changes.forEach { it.consume() }

        if (change.changedToUpIgnoreConsumed()) {
            // Continue with another finger if there is one, as the platform lists do
            currentPointerId = event.changes.firstOrNull { it.pressed }?.id ?: return
            continue
        }

        val delta = change.positionChangeIgnoreConsumed().y
        if (delta != 0f) state.onDrag(delta)
    }
}

/**
 * An item of a LazyColumn using [state], that can be moved with a long press and a drag on it.
 *
 * @param key the key of this item in the LazyColumn.
 * @param isReorderEnabled false to prevent the item from being moved.
 * @param content the item content. isDragged is true while the user is moving it, until it is back in the list.
 */
@Composable
fun LazyItemScope.ReorderableItem(
    state: ReorderableLazyListState,
    key: Any,
    modifier: Modifier = Modifier,
    isReorderEnabled: Boolean = true,
    content: @Composable (isDragged: Boolean) -> Unit,
) {
    DisposableEffect(state, key, isReorderEnabled) {
        state.registerItem(key, isReorderEnabled)
        onDispose { state.unregisterItem(key) }
    }

    val isDragged = state.draggedKey == key
    val isDropped = state.droppedKey == key
    val placementModifier = when {
        isDragged -> Modifier.zIndex(1f).graphicsLayer { translationY = state.draggedOffset }
        isDropped -> Modifier.zIndex(1f).graphicsLayer { translationY = state.droppedOffset }
        else -> Modifier.animateItem()
    }

    Surface(
        modifier = modifier.then(placementModifier),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = if (isDragged || isDropped) KlickrTheme.dimensions.elevationLevel3 else 0.dp,
    ) {
        content(isDragged || isDropped)
    }
}

/** Maximum distance scrolled per frame while the dragged item is held over an edge of the list. */
private val AUTO_SCROLL_MAX_SPEED = 20.dp

@ComponentPreviews
@Composable
private fun ReorderableLazyListPreview() {
    var items by remember { mutableStateOf(List(5) { "Item $it" }) }
    val state = rememberReorderableLazyListState(
        onMove = { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } },
        onMoveFinished = {},
    )

    KlickrTheme(dynamicColor = false) {
        LazyColumn(state = state.lazyListState, modifier = Modifier.reorderableList(state)) {
            items(items, key = { it }) { item ->
                ReorderableItem(state = state, key = item) {
                    Text(
                        text = item,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(KlickrTheme.spacing.l),
                    )
                }
            }
        }
    }
}
