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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.areaselector

import android.graphics.Point
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.WHOLE_SCREEN
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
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
class ConditionAreaSelectorViewModelTest {

    private val editedConditionFlow = MutableStateFlow(conditionState(null))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockDisplayConfigManager: DisplayConfigManager = mockk()

    private lateinit var viewModel: ConditionAreaSelectorViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedScreenConditionState } returns editedConditionFlow
        every { mockDisplayConfigManager.displayConfig } returns mockk { every { sizePx } returns SCREEN_SIZE }

        viewModel = ConditionAreaSelectorViewModel(mockEditionRepository, mockDisplayConfigManager)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `no edited condition has no ui state`() = runTest {
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `color condition selects its pixel`() = runTest {
        collectUiState()
        setEditedCondition(colorCondition())

        assertEquals(ConditionAreaSelectorUiState(COLOR_AREA, Rect(0, 0, 1, 1)), viewModel.uiState.value)
    }

    @Test
    fun `image condition in area selects its detection area, at least as big as the image`() = runTest {
        collectUiState()
        setEditedCondition(imageCondition(IN_AREA, detectionArea = DETECTION_AREA))

        assertEquals(ConditionAreaSelectorUiState(DETECTION_AREA, IMAGE_AREA), viewModel.uiState.value)
    }

    @Test
    fun `image condition in area without detection area selects the image area`() = runTest {
        collectUiState()
        setEditedCondition(imageCondition(IN_AREA, detectionArea = null))

        assertEquals(ConditionAreaSelectorUiState(IMAGE_AREA, IMAGE_AREA), viewModel.uiState.value)
    }

    @Test
    fun `image condition not detected in an area has no ui state`() = runTest {
        collectUiState()
        setEditedCondition(imageCondition(EXACT, detectionArea = DETECTION_AREA))
        assertNull(viewModel.uiState.value)

        setEditedCondition(imageCondition(WHOLE_SCREEN, detectionArea = DETECTION_AREA))
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `text condition selects its detection area`() = runTest {
        collectUiState()
        setEditedCondition(textCondition(DETECTION_AREA))

        assertEquals(ConditionAreaSelectorUiState(DETECTION_AREA, MIN_TEXT_AREA), viewModel.uiState.value)
    }

    @Test
    fun `text condition without detection area selects the center of the screen`() = runTest {
        collectUiState()
        setEditedCondition(textCondition(Rect()))

        assertEquals(ConditionAreaSelectorUiState(SCREEN_CENTER_AREA, MIN_TEXT_AREA), viewModel.uiState.value)
    }

    @Test
    fun `number condition selects its detection area`() = runTest {
        collectUiState()
        setEditedCondition(numberCondition(DETECTION_AREA))

        assertEquals(ConditionAreaSelectorUiState(DETECTION_AREA, MIN_TEXT_AREA), viewModel.uiState.value)
    }

    @Test
    fun `number condition without detection area selects the center of the screen`() = runTest {
        collectUiState()
        setEditedCondition(numberCondition(Rect()))

        assertEquals(ConditionAreaSelectorUiState(SCREEN_CENTER_AREA, MIN_TEXT_AREA), viewModel.uiState.value)
    }

    @Test
    fun `edition stop removes the ui state`() = runTest {
        collectUiState()
        setEditedCondition(textCondition(DETECTION_AREA))
        setEditedCondition(null)

        assertNull(viewModel.uiState.value)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun setEditedCondition(condition: ScreenCondition?) {
        editedConditionFlow.value = conditionState(condition)
    }

    private fun conditionState(condition: ScreenCondition?) =
        EditedElementState(value = condition, hasChanged = false, canBeSaved = true)

    private fun colorCondition() = ScreenCondition.Color(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = "Color",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        color = 0xFFFF0000.toInt(),
        detectionArea = COLOR_AREA,
    )

    private fun imageCondition(detectionType: Int, detectionArea: Rect?) = ScreenCondition.Image(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = "Image",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        path = "/path/condition.png",
        area = IMAGE_AREA,
        detectionType = detectionType,
        detectionArea = detectionArea,
    )

    private fun textCondition(detectionArea: Rect) = ScreenCondition.Text(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = "Text",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        text = "Victory",
        detectionArea = detectionArea,
        alphabet = OCRAlphabet.LATIN,
    )

    private fun numberCondition(detectionArea: Rect) = ScreenCondition.Number(
        id = CONDITION_ID,
        eventId = EVENT_ID,
        name = "Number",
        threshold = THRESHOLD,
        shouldBeDetected = true,
        priority = 0,
        detectionArea = detectionArea,
        comparisonOperation = ComparisonOperation.EQUALS,
        counterValue = CounterOperationValue.Number(42.0),
    )
}

private val CONDITION_ID = Identifier(id = 10L)
private val EVENT_ID = Identifier(id = 1L)
private val SCREEN_SIZE = Point(1080, 1920)
private val SCREEN_CENTER_AREA = Rect(476, 896, 604, 1024)
private val COLOR_AREA = Rect(50, 60, 51, 61)
private val IMAGE_AREA = Rect(10, 20, 50, 40)
private val DETECTION_AREA = Rect(0, 100, 400, 200)
private val MIN_TEXT_AREA = Rect(0, 0, 128, 64)
private const val THRESHOLD = 4
