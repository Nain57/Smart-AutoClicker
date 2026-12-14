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

import android.graphics.Rect
import android.os.Build

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase

import io.mockk.mockk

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
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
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

    @Test
    fun `reference is unknown without condition`() = runTest {
        createViewModel(offset(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)))
        collectUiState()

        assertEquals(GestureOffsetReference.Unknown, viewModel.uiState.value.reference)
    }

    @Test
    fun `image reference has the size of the image`() = runTest {
        val condition = ScreenCondition.Image(
            id = CONDITION_ID,
            eventId = EVENT_ID,
            name = "image",
            threshold = 10,
            shouldBeDetected = true,
            priority = 0,
            path = "path",
            area = Rect(10, 20, 110, 70),
            detectionType = EXACT,
        )
        createViewModel(offset(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)), condition)
        collectUiState()

        assertEquals(GestureOffsetReference.Image(condition, IntSize(100, 50)), viewModel.uiState.value.reference)
    }

    @Test
    fun `color reference has its color`() = runTest {
        val condition = ScreenCondition.Color(
            id = CONDITION_ID,
            eventId = EVENT_ID,
            name = "color",
            threshold = 10,
            shouldBeDetected = true,
            priority = 0,
            color = 0xFF00FF,
            detectionArea = Rect(0, 0, 4, 2),
        )
        createViewModel(offset(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)), condition)
        collectUiState()

        assertEquals(GestureOffsetReference.Color(0xFF00FF), viewModel.uiState.value.reference)
    }

    @Test
    fun `text reference displays its text in its detection area`() = runTest {
        val condition = ScreenCondition.Text(
            id = CONDITION_ID,
            eventId = EVENT_ID,
            name = "text",
            threshold = 10,
            shouldBeDetected = true,
            priority = 0,
            text = "Victory",
            detectionArea = Rect(0, 0, 300, 100),
            alphabet = OCRAlphabet.LATIN,
        )
        createViewModel(offset(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)), condition)
        collectUiState()

        assertEquals(GestureOffsetReference.Text("Victory", IntSize(300, 100)), viewModel.uiState.value.reference)
    }

    @Test
    fun `number reference displays a sample number in its detection area`() = runTest {
        val condition = ScreenCondition.Number(
            id = CONDITION_ID,
            eventId = EVENT_ID,
            name = "number",
            threshold = 10,
            shouldBeDetected = true,
            priority = 0,
            detectionArea = Rect(0, 0, 200, 80),
            comparisonOperation = ComparisonOperation.EQUALS,
            counterValue = CounterOperationValue.Number(5.0),
        )
        createViewModel(offset(CoordinatesValue.Literal(0), CoordinatesValue.Literal(0)), condition)
        collectUiState()

        assertEquals(GestureOffsetReference.Text("123", IntSize(200, 80)), viewModel.uiState.value.reference)
    }

    private fun createViewModel(currentOffset: Position.Coordinates, condition: ScreenCondition? = null) {
        viewModel = GestureOffsetViewModel(
            destination = GestureOffsetDestination(
                currentOffset = currentOffset,
                condition = condition,
                onNewOffset = {},
            ),
            getImageConditionBitmap = mockk(),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun offset(x: CoordinatesValue, y: CoordinatesValue) =
        Position.Coordinates(x = x, y = y)

    private companion object {
        val CONDITION_ID = Identifier(databaseId = 1L)
        val EVENT_ID = Identifier(databaseId = 10L)
    }
}
