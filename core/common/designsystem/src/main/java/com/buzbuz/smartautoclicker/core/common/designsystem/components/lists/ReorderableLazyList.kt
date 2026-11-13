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

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex

import com.buzbuz.smartautoclicker.core.common.designsystem.preview.ComponentPreviews
import com.buzbuz.smartautoclicker.core.common.designsystem.theme.KlickrTheme


/**
 * State of a LazyColumn whose items can be reordered with a long press and a drag, see [ReorderableItem].
 *
 * The caller owns the list: [onMove] must move the item in it immediately, the dragged item follows its new position.
 * Items without a [ReorderableItem] are never moved, but can be dragged over.
 *
 * @param onMove called each time the dragged item is over another one, with the indexes in the LazyColumn.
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

    return remember(lazyListState) {
        ReorderableLazyListState(
            lazyListState = lazyListState,
            onMove = { from, to -> currentOnMove(from, to) },
            onMoveFinished = { currentOnMoveFinished() },
        )
    }
}

@Stable
class ReorderableLazyListState internal constructor(
    val lazyListState: LazyListState,
    private val onMove: (from: Int, to: Int) -> Unit,
    private val onMoveFinished: () -> Unit,
) {

    /** The key of the item being dragged, null if there is none. */
    var draggedKey: Any? by mutableStateOf(null)
        private set

    /** Vertical offset of the dragged item from its position in the list. */
    internal var draggedOffset: Float by mutableFloatStateOf(0f)
        private set

    internal fun onDragStart(key: Any) {
        draggedKey = key
        draggedOffset = 0f
    }

    internal fun onDrag(delta: Float) {
        val key = draggedKey ?: return
        draggedOffset += delta

        val visibleItems = lazyListState.layoutInfo.visibleItemsInfo
        val dragged = visibleItems.firstOrNull { it.key == key } ?: return
        val draggedCenter = dragged.offset + draggedOffset + dragged.size / 2f
        val target = visibleItems.firstOrNull { item ->
            item.key != key && draggedCenter >= item.offset && draggedCenter < item.offset + item.size
        } ?: return

        // Keep the dragged item under the finger once it is laid out at its new position
        draggedOffset += dragged.offset - dragged.offsetAfterMoveOver(target)
        onMove(dragged.index, target.index)
    }

    internal fun onDragEnd() {
        draggedKey ?: return

        draggedKey = null
        draggedOffset = 0f
        onMoveFinished()
    }

    private fun LazyListItemInfo.offsetAfterMoveOver(target: LazyListItemInfo): Int =
        if (target.index > index) target.offset + target.size - size
        else target.offset
}

/**
 * An item of a LazyColumn using [state], that can be moved with a long press and a drag on it.
 *
 * @param key the key of this item in the LazyColumn.
 * @param isReorderEnabled false to prevent the item from being moved.
 * @param content the item content. isDragged is true while the user is moving it.
 */
@Composable
fun LazyItemScope.ReorderableItem(
    state: ReorderableLazyListState,
    key: Any,
    modifier: Modifier = Modifier,
    isReorderEnabled: Boolean = true,
    content: @Composable (isDragged: Boolean) -> Unit,
) {
    val isDragged = state.draggedKey == key
    val placementModifier =
        if (isDragged) Modifier
            .zIndex(1f)
            .graphicsLayer { translationY = state.draggedOffset }
        else Modifier.animateItem()

    Surface(
        modifier = modifier
            .then(placementModifier)
            .pointerInput(state, key, isReorderEnabled) {
                if (!isReorderEnabled) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = { state.onDragStart(key) },
                    onDragEnd = state::onDragEnd,
                    onDragCancel = state::onDragEnd,
                    onDrag = { change, dragAmount ->
                        change.consume()
                        state.onDrag(dragAmount.y)
                    },
                )
            },
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        shadowElevation = if (isDragged) KlickrTheme.dimensions.elevationLevel3 else 0.dp,
    ) {
        content(isDragged)
    }
}

@ComponentPreviews
@Composable
private fun ReorderableLazyListPreview() {
    var items by remember { mutableStateOf(List(5) { "Item $it" }) }
    val state = rememberReorderableLazyListState(
        onMove = { from, to -> items = items.toMutableList().apply { add(to, removeAt(from)) } },
        onMoveFinished = {},
    )

    KlickrTheme(dynamicColor = false) {
        LazyColumn(state = state.lazyListState) {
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
