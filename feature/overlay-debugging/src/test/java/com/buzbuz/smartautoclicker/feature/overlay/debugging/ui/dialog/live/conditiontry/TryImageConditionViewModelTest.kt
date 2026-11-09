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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.conditiontry

import android.content.Context
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.TryElementUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TryImageConditionViewModelTest {

    private val mockTryElement: TryElementUseCase = mockk(relaxed = true)
    private val mockScenario: Scenario = mockk()

    private val results = MutableStateFlow<DebugLiveEventOccurrence?>(null)

    private lateinit var context: Context
    private lateinit var viewModel: TryImageConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockTryElement.results(any()) } returns results
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `the condition is tried once created`() = runTest {
        val condition = imageCondition(threshold = 5)
        createViewModel(condition)

        coVerify(exactly = 1) { mockTryElement.tryScreenCondition(context, mockScenario, condition) }
    }

    @Test
    fun `initial threshold is the condition one`() = runTest {
        createViewModel(imageCondition(threshold = 5))

        val uiState = viewModel.uiState.value
        assertEquals(5, uiState.threshold)
        assertEquals("95.00 % ", uiState.thresholdText)
        assertNull(uiState.result)
        assertTrue(uiState.isOverlayVisible)
        assertEquals(5, viewModel.getSelectedThreshold())
    }

    @Test
    fun `initial threshold is kept in the selectable range`() = runTest {
        createViewModel(imageCondition(threshold = 50))

        assertEquals(MAX_THRESHOLD, viewModel.uiState.value.threshold)
    }

    @Test
    fun `set threshold updates the threshold text`() = runTest {
        createViewModel(imageCondition(threshold = 5))
        collectUiState()

        viewModel.setThreshold(10)

        assertEquals(10, viewModel.uiState.value.threshold)
        assertEquals("90.00 % ", viewModel.uiState.value.thresholdText)
        assertEquals(10, viewModel.getSelectedThreshold())
    }

    @Test
    fun `set threshold is kept in the selectable range`() = runTest {
        createViewModel(imageCondition(threshold = 5))

        viewModel.setThreshold(-1)
        assertEquals(MIN_THRESHOLD, viewModel.getSelectedThreshold())

        viewModel.setThreshold(MAX_THRESHOLD + 1)
        assertEquals(MAX_THRESHOLD, viewModel.getSelectedThreshold())
    }

    @Test
    fun `result is displayed`() = runTest {
        createViewModel(imageCondition(threshold = 10))
        collectUiState()

        results.value = occurrence(screenResult(isFulfilled = true, confidenceRate = 0.95, area = Rect(1, 2, 3, 4)))

        assertEquals(
            ScreenConditionResultUiState(
                positive = true,
                coordinates = Rect(1, 2, 3, 4),
                confidenceRate = 0.95,
                resultText = "95.00 % ",
            ),
            viewModel.uiState.value.result,
        )
    }

    @Test
    fun `image result is evaluated with the user threshold`() = runTest {
        createViewModel(imageCondition(threshold = 2))
        collectUiState()

        results.value = occurrence(screenResult(isFulfilled = true, confidenceRate = 0.95))
        assertFalse(viewModel.uiState.value.result!!.positive)

        viewModel.setThreshold(10)
        assertTrue(viewModel.uiState.value.result!!.positive)
    }

    @Test
    fun `number result ignores the user threshold`() = runTest {
        createViewModel(mockk<ScreenCondition.Number> { every { threshold } returns 2 })
        collectUiState()

        results.value = occurrence(screenResult(isFulfilled = true, confidenceRate = 0.5))
        assertTrue(viewModel.uiState.value.result!!.positive)

        results.value = occurrence(screenResult(isFulfilled = false, confidenceRate = 0.99))
        assertFalse(viewModel.uiState.value.result!!.positive)
    }

    @Test
    fun `no result without condition results`() = runTest {
        createViewModel(imageCondition())
        collectUiState()

        results.value = occurrence(result = null)

        assertNull(viewModel.uiState.value.result)
    }

    @Test
    fun `toggle overlay visibility`() = runTest {
        createViewModel(imageCondition())
        collectUiState()

        viewModel.toggleOverlayVisibility()
        assertFalse(viewModel.uiState.value.isOverlayVisible)

        viewModel.toggleOverlayVisibility()
        assertTrue(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun `stop try stops the detection`() = runTest {
        createViewModel(imageCondition())

        viewModel.stopTry()

        verify(exactly = 1) { mockTryElement.stop() }
    }

    private fun createViewModel(condition: ScreenCondition) {
        viewModel = TryImageConditionViewModel(
            context = context,
            destination = TryImageConditionDestination(mockScenario, condition, onNewThresholdSelected = {}),
            tryElement = mockTryElement,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun imageCondition(threshold: Int = 5): ScreenCondition.Image =
        mockk { every { this@mockk.threshold } returns threshold }

    private fun occurrence(result: DebugLiveEventConditionResult.Screen?): DebugLiveEventOccurrence =
        DebugLiveEventOccurrence.Screen(
            event = mockk<ScreenEvent>(),
            fulfilled = result?.isFulfilled ?: false,
            fulfilledCount = 1,
            processingDurationMs = 42,
            timestamp = 0,
            conditionsResults = listOfNotNull(result),
        )

    private fun screenResult(
        isFulfilled: Boolean = true,
        confidenceRate: Double = 0.9,
        area: Rect? = Rect(0, 0, 10, 10),
    ): DebugLiveEventConditionResult.Screen =
        DebugLiveEventConditionResult.Screen(
            condition = mockk<ScreenCondition>(),
            isFulfilled = isFulfilled,
            isDetected = area != null,
            confidenceRate = confidenceRate,
            detectionArea = area,
        )
}
