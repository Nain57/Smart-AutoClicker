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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FastScrollerStateTest {

    @Test
    fun `nothing to scroll without items`() {
        assertNull(estimateScroll(items = emptyList(), itemCount = 0, viewportHeightPx = VIEWPORT))
    }

    @Test
    fun `nothing to scroll when all items are displayed`() {
        val items = List(3) { index -> ItemBounds(index, topPx = index * 100, heightPx = 100) }
        assertNull(estimateScroll(items, itemCount = 3, viewportHeightPx = VIEWPORT))
    }

    @Test
    fun `ends and middle of a list of same size items`() {
        val list = TestList(heights = List(50) { 100 })

        assertEquals(0f, list.estimate(0).progress, DELTA)
        assertEquals(0.5f, list.estimate(list.rangePx / 2).progress, DELTA)
        assertEquals(1f, list.estimate(list.rangePx).progress, DELTA)
    }

    @Test
    fun `range of a list of same size items is exact`() {
        val list = TestList(heights = List(50) { 100 })

        assertEquals(4000f, list.estimate(0).rangePx, 1f)
        assertEquals(4000f, list.estimate(1234).rangePx, 1f)
    }

    @Test
    fun `range of a list with two columns is exact`() {
        val list = TestList(heights = List(50) { 100 }, columnCount = 2)

        assertEquals(1500f, list.estimate(0).rangePx, 1f)
        assertEquals(1500f, list.estimate(432).rangePx, 1f)
    }

    @Test
    fun `items out of the viewport are ignored`() {
        val list = TestList(heights = List(50) { 100 })

        assertEquals(list.estimate(1234), list.estimate(1234, laidOutMargin = 250))
        assertEquals(
            list.estimate(1234),
            estimateScroll(
                items = list.getItems(1234) + ItemBounds(index = 40, topPx = 2766, heightPx = 100),
                itemCount = 50,
                viewportHeightPx = VIEWPORT,
            ),
        )
    }

    @Test
    fun `item taller than the viewport`() {
        val list = TestList(heights = listOf(100, 5000, 100))
        assertEquals(0.5f, list.estimate(list.rangePx / 2).progress, DELTA)
    }

    @Test
    fun `progress is continuous and always grows with rows of different sizes`() {
        val heights = List(60) { index -> if (index % 7 == 0) 450 else 90 }

        listOf(1, 2, 3).forEach { columnCount ->
            val list = TestList(heights, columnCount, spacing = 3)
            var previous = list.estimate(0).progress
            assertEquals(0f, previous, DELTA)

            for (scroll in 1..list.rangePx) {
                val progress = list.estimate(scroll).progress
                assertTrue("$columnCount columns, at $scroll", progress >= previous - DELTA)
                assertTrue("$columnCount columns, at $scroll", progress - previous < 0.005f)
                previous = progress
            }
            assertEquals(1f, previous, DELTA)
        }
    }

    /** List laid out as a staggered grid: each item is added to the shortest column. */
    private class TestList(heights: List<Int>, columnCount: Int = 1, spacing: Int = 0) {

        private val items: List<ItemBounds>
        val rangePx: Int

        init {
            val columns = IntArray(columnCount)
            items = heights.mapIndexed { index, height ->
                val column = columns.indices.minBy { columns[it] }
                ItemBounds(index, columns[column], height).also { columns[column] += height + spacing }
            }
            rangePx = columns.max() - spacing - VIEWPORT
        }

        fun getItems(scroll: Int, laidOutMargin: Int = 0): List<ItemBounds> =
            items
                .map { item -> item.copy(topPx = item.topPx - scroll) }
                .filter { item -> item.bottomPx > -laidOutMargin && item.topPx < VIEWPORT + laidOutMargin }

        fun estimate(scroll: Int, laidOutMargin: Int = 0): ScrollEstimation =
            checkNotNull(estimateScroll(getItems(scroll, laidOutMargin), items.size, VIEWPORT))
    }
}

private const val VIEWPORT = 1000
private const val DELTA = 0.0001f
