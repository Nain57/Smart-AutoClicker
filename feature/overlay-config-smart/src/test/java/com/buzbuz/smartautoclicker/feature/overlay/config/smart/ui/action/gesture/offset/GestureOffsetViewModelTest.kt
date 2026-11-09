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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.offset

import androidx.compose.ui.unit.IntOffset

import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class GestureOffsetViewModelTest {

    private lateinit var viewModel: GestureOffsetViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `current literal offset is displayed and previewed`() = runTest {
        createViewModel(offset(CoordinatesValue.Literal(-5), CoordinatesValue.Literal(12)))
        collectUiState()

        assertEquals(
            GestureOffsetUiState(x = "-5", y = "12", previewOffset = IntOffset(-5, 12)),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `counter offset is displayed as a reference and not previewed`() = runTest {
        createViewModel(offset(CoordinatesValue.Counter("dx"), CoordinatesValue.Literal(12)))
        collectUiState()

        assertEquals("{dx}", viewModel.uiState.value.x)
        assertNull(viewModel.uiState.value.previewOffset)
    }

    @Test
    fun `literal offsets are updated`() = runTest {
        createViewModel(offset(CoordinatesValue.Counter("dx"), CoordinatesValue.Counter("dy")))
        collectUiState()

        viewModel.setX("-20")
        viewModel.setY("30")

        assertEquals(offset(CoordinatesValue.Literal(-20), CoordinatesValue.Literal(30)), viewModel.getOffset())
        assertEquals(IntOffset(-20, 30), viewModel.uiState.value.previewOffset)
    }

    @Test
    fun `invalid literal offsets are at 0`() = runTest {
        createViewModel(offset(CoordinatesValue.Literal(5), CoordinatesValue.Literal(5)))

        viewModel.setX("-")
        viewModel.setY("")

        assertEquals(offset(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)), viewModel.getOffset())
    }

    @Test
    fun `counter offsets are updated`() = runTest {
        createViewModel(offset(CoordinatesValue.Literal(5), CoordinatesValue.Literal(5)))
        collectUiState()

        viewModel.setXCounter("dx")
        viewModel.setYCounter("dy")

        assertEquals(offset(CoordinatesValue.Counter("dx"), CoordinatesValue.Counter("dy")), viewModel.getOffset())
        assertEquals(GestureOffsetUiState(x = "{dx}", y = "{dy}", previewOffset = null), viewModel.uiState.value)
    }

    @Test
    fun `preview offset replaces both coordinates`() = runTest {
        createViewModel(offset(CoordinatesValue.Counter("dx"), CoordinatesValue.Literal(5)))
        collectUiState()

        viewModel.setPreviewOffset(IntOffset(40, -25))

        assertEquals(offset(CoordinatesValue.Literal(40), CoordinatesValue.Literal(-25)), viewModel.getOffset())
        assertEquals(
            GestureOffsetUiState(x = "40", y = "-25", previewOffset = IntOffset(40, -25)),
            viewModel.uiState.value,
        )
    }

    private fun createViewModel(currentOffset: Position.Coordinates) {
        viewModel = GestureOffsetViewModel(
            destination = GestureOffsetDestination(currentOffset = currentOffset, onNewOffset = {}),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun offset(x: CoordinatesValue, y: CoordinatesValue) =
        Position.Coordinates(x = x, y = y)
}
