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
package com.buzbuz.smartautoclicker.core.common.designsystem.components.scroll

import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun rememberFastScrollerState(listState: LazyListState): FastScrollerState =
    remember(listState) {
        FastScrollerState(listState) {
            with(listState.layoutInfo) {
                LayoutSnapshot(
                    items = visibleItemsInfo.map { item ->
                        ItemBounds(index = item.index, topPx = item.offset, heightPx = item.size)
                    },
                    itemCount = totalItemsCount,
                    viewportHeightPx = viewportEndOffset - afterContentPadding,
                )
            }
        }
    }

@Composable
fun rememberFastScrollerState(gridState: LazyGridState): FastScrollerState =
    remember(gridState) {
        FastScrollerState(gridState) {
            with(gridState.layoutInfo) {
                LayoutSnapshot(
                    items = visibleItemsInfo.map { item ->
                        ItemBounds(index = item.index, topPx = item.offset.y, heightPx = item.size.height)
                    },
                    itemCount = totalItemsCount,
                    viewportHeightPx = viewportEndOffset - afterContentPadding,
                )
            }
        }
    }

@Composable
fun rememberFastScrollerState(gridState: LazyStaggeredGridState): FastScrollerState =
    remember(gridState) {
        FastScrollerState(gridState) {
            with(gridState.layoutInfo) {
                LayoutSnapshot(
                    items = visibleItemsInfo.map { item ->
                        ItemBounds(index = item.index, topPx = item.offset.y, heightPx = item.size.height)
                    },
                    itemCount = totalItemsCount,
                    viewportHeightPx = viewportEndOffset - afterContentPadding,
                )
            }
        }
    }

/**
 * State of a [FastScroller] for a lazy list or grid, created with [rememberFastScrollerState].
 *
 * @param scrollableState the state of the list.
 * @param layout reads the current layout of the list.
 */
@Stable
class FastScrollerState internal constructor(
    private val scrollableState: ScrollableState,
    private val layout: () -> LayoutSnapshot,
) {

    /** Progress under the finger, out of bounds if the finger is further than the ends. Null when not dragged. */
    private var dragPosition: Float? by mutableStateOf(null)
    private val dragProgress: Float?
        get() = dragPosition?.coerceIn(0f, 1f)

    /** True while the user drags the thumb. */
    val isDragged: Boolean by derivedStateOf { dragPosition != null }

    internal val isScrolling: Boolean
        get() = isDragged || scrollableState.isScrollInProgress

    internal val canScroll: Boolean by derivedStateOf {
        scrollableState.canScrollBackward || scrollableState.canScrollForward
    }

    /**
     * Position of the thumb, from 0 to 1. While dragged, it follows the finger instead of the list, as the position of
     * the list is only an estimation.
     */
    internal val progress: Float
        get() = dragProgress ?: listProgress

    /** The item described by the bubble, always a displayed one. Goes from the first to the last one with [progress]. */
    internal val labelItemIndex: Int by derivedStateOf {
        (progress * (layout().itemCount - 1)).roundToInt().coerceAtLeast(0)
    }

    private val listProgress: Float
        get() = when {
            !scrollableState.canScrollBackward -> 0f
            !scrollableState.canScrollForward -> 1f
            else -> estimateScroll()?.progress ?: 0f
        }

    /** @return the progress to scroll to. */
    internal fun startDrag(): Float {
        dragPosition = listProgress
        return progress
    }

    /** @return the progress to scroll to. */
    internal fun drag(progressDelta: Float): Float {
        dragPosition = dragPosition?.plus(progressDelta)
        return progress
    }

    internal fun stopDrag() {
        dragPosition = null
    }

    /**
     * Scrolls the list to the given progress.
     *
     * Scrolls by a distance instead of to an item, because the staggered grid loses the lanes of the items it jumps
     * over. As the distance is estimated from the displayed items, it is corrected once scrolled.
     */
    internal suspend fun scrollTo(target: Float) {
        scrollableState.scroll(MutatePriority.UserInput) {
            repeat(MAX_SCROLL_CORRECTIONS) {
                val estimation = estimateScroll() ?: return@scroll
                val distance = (target - estimation.progress) * estimation.rangePx + when (target) {
                    // Overshoots so the estimation can't stop the list before its ends
                    0f -> -layout().viewportHeightPx
                    1f -> layout().viewportHeightPx
                    else -> 0
                }

                if (abs(distance) < 1f || scrollBy(distance) == 0f) return@scroll
            }
        }
    }

    private fun estimateScroll(): ScrollEstimation? =
        with(layout()) { estimateScroll(items, itemCount, viewportHeightPx) }
}

/**
 * The laid out items of a list.
 *
 * @param viewportHeightPx the height of the viewport, without the content padding.
 */
internal class LayoutSnapshot(val items: List<ItemBounds>, val itemCount: Int, val viewportHeightPx: Int)

/** @param topPx the distance from the top of the viewport, after the content padding. */
internal data class ItemBounds(val index: Int, val topPx: Int, val heightPx: Int) {
    val bottomPx: Int
        get() = topPx + heightPx
}

/**
 * @param progress how far the list is scrolled, from 0 to 1.
 * @param rangePx the distance between both ends of the list.
 */
internal data class ScrollEstimation(val progress: Float, val rangePx: Float)

/**
 * Estimates the scroll of a list from its displayed items, in number of items above and below the viewport. All columns
 * are counted, so the result is continuous and always grows with the scroll, whatever the column of the next item.
 *
 * @param items the laid out items, ordered or not. The ones out of the viewport are ignored.
 * @param itemCount the number of items in the list.
 * @param viewportHeightPx the height of the viewport, without the content padding.
 *
 * @return the estimation, null if nothing can be scrolled.
 */
internal fun estimateScroll(items: List<ItemBounds>, itemCount: Int, viewportHeightPx: Int): ScrollEstimation? {
    val visibleItems = items.filter { item ->
        item.heightPx > 0 && item.topPx < viewportHeightPx && item.bottomPx > 0
    }
    if (visibleItems.isEmpty()) return null

    // An item is never above the previous ones, so all the items before the last one are displayed or above the viewport
    val lastIndex = visibleItems.maxOf { item -> item.index }
    var itemsAbove = (lastIndex + 1 - visibleItems.size).toFloat()
    var itemsBelow = (itemCount - lastIndex - 1).toFloat()
    var itemsInside = 0f

    visibleItems.forEach { item ->
        val above = (-item.topPx).coerceAtLeast(0) / item.heightPx.toFloat()
        val below = (item.bottomPx - viewportHeightPx).coerceAtLeast(0) / item.heightPx.toFloat()
        itemsAbove += above
        itemsBelow += below
        itemsInside += 1f - above - below
    }

    val itemsOutside = itemsAbove + itemsBelow
    if (itemsOutside <= 0f) return null

    val insideTopPx = visibleItems.minOf { item -> item.topPx }.coerceAtLeast(0)
    val insideBottomPx = visibleItems.maxOf { item -> item.bottomPx }.coerceAtMost(viewportHeightPx)
    return ScrollEstimation(
        progress = itemsAbove / itemsOutside,
        rangePx = itemsOutside * (insideBottomPx - insideTopPx) / itemsInside,
    )
}

private const val MAX_SCROLL_CORRECTIONS = 4
