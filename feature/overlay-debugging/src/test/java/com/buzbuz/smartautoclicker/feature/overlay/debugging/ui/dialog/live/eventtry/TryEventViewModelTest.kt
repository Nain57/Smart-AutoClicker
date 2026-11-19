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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.eventtry

import android.content.Context
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.TryElementUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.EventResultUiState
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.ScreenConditionResultUiState
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.live.uistate.TryEventActionsItem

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

import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TryEventViewModelTest {

    private val mockTryElement: TryElementUseCase = mockk(relaxed = true)
    private val mockScenario: Scenario = mockk()

    private val results = MutableStateFlow<DebugLiveEventOccurrence?>(null)

    private lateinit var context: Context
    private lateinit var viewModel: TryEventViewModel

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
    fun `the event is tried once created`() = runTest {
        val event = screenEvent()
        createViewModel(event)

        coVerify(exactly = 1) { mockTryElement.tryEvent(context, mockScenario, event) }
        verify { mockTryElement.results(1500.milliseconds) }
    }

    @Test
    fun `no result is displayed before the first processing`() = runTest {
        createViewModel()
        collectUiState()

        assertNull(viewModel.uiState.value.result)
        assertTrue(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun `the last processing is displayed`() = runTest {
        val event = screenEvent(actions = listOf(mockk<Click>(), mockk<Pause>()))
        createViewModel(event)
        collectUiState()

        results.value = occurrence(
            event = event,
            fulfilled = true,
            conditionsResults = listOf(screenResult(isFulfilled = true, confidenceRate = 0.95, area = Rect(1, 2, 3, 4))),
        )

        assertEquals(
            EventResultUiState(
                eventIcon = R.drawable.ic_condition,
                eventName = EVENT_NAME,
                eventFulfilled = true,
                eventConditionExpression = "Timer 1 OR Timer 2",
                eventDuration = "42${context.getString(R.string.dropdown_label_time_unit_ms)}",
                actions = listOf(TryEventActionsItem(R.drawable.ic_action_click), TryEventActionsItem(R.drawable.ic_action_pause)),
                detectionResults = listOf(
                    ScreenConditionResultUiState(
                        positive = true,
                        coordinates = Rect(1, 2, 3, 4),
                        confidenceRate = 0.95,
                        resultText = "95.00 % ",
                    ),
                ),
            ),
            viewModel.uiState.value.result,
        )
    }

    @Test
    fun `the result is removed once the try is stopped`() = runTest {
        createViewModel()
        collectUiState()

        results.value = occurrence()
        results.value = null

        assertNull(viewModel.uiState.value.result)
    }

    @Test
    fun `undetected condition has an empty area`() = runTest {
        createViewModel()
        collectUiState()

        results.value = occurrence(conditionsResults = listOf(screenResult(isFulfilled = false, area = null)))

        assertEquals(Rect(), viewModel.uiState.value.result?.detectionResults?.single()?.coordinates)
    }

    @Test
    fun `trigger condition results are not displayed`() = runTest {
        createViewModel()
        collectUiState()

        val triggerResult = DebugLiveEventConditionResult.Trigger(condition = mockk<TriggerCondition>(), isFulfilled = true)
        results.value = mockk<DebugLiveEventOccurrence> {
            every { event } returns screenEvent()
            every { fulfilled } returns true
            every { processingDurationMs } returns 42
            every { conditionsResults } returns listOf(triggerResult, screenResult())
        }

        assertEquals(1, viewModel.uiState.value.result?.detectionResults?.size)
    }

    @Test
    fun `five actions are all displayed`() = runTest {
        val event = screenEvent(actions = List(5) { mockk<Click>() })
        createViewModel(event)
        collectUiState()

        results.value = occurrence(event = event)

        assertEquals(List(5) { TryEventActionsItem(R.drawable.ic_action_click) }, viewModel.uiState.value.result?.actions)
    }

    @Test
    fun `more than five actions ends with the more icon`() = runTest {
        val event = screenEvent(actions = List(6) { mockk<Click>() })
        createViewModel(event)
        collectUiState()

        results.value = occurrence(event = event)

        assertEquals(
            List(4) { TryEventActionsItem(R.drawable.ic_action_click) } + TryEventActionsItem(R.drawable.ds_ic_more),
            viewModel.uiState.value.result?.actions,
        )
    }

    @Test
    fun `toggle overlay visibility`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.toggleOverlayVisibility()
        assertFalse(viewModel.uiState.value.isOverlayVisible)

        viewModel.toggleOverlayVisibility()
        assertTrue(viewModel.uiState.value.isOverlayVisible)
    }

    @Test
    fun `stop try stops the detection`() = runTest {
        createViewModel()

        viewModel.stopTry()

        verify(exactly = 1) { mockTryElement.stop() }
    }

    private fun createViewModel(event: Event = screenEvent()) {
        viewModel = TryEventViewModel(context, TryEventDestination(mockScenario, event), mockTryElement)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun screenEvent(actions: List<Action> = emptyList()): Event =
        mockk {
            every { name } returns EVENT_NAME
            every { conditions } returns listOf(timerCondition(1L), timerCondition(2L, ConditionLink(operator = OR)))
            every { this@mockk.actions } returns actions
        }

    private fun timerCondition(id: Long, link: ConditionLink = ConditionLink()) =
        TriggerCondition.OnTimerReached(
            id = Identifier(id = id),
            eventId = Identifier(id = 1L),
            name = "Timer $id",
            priority = 0,
            durationMs = 1_000L,
            restartWhenReached = false,
            link = link,
        )

    private fun occurrence(
        event: Event = screenEvent(),
        fulfilled: Boolean = false,
        conditionsResults: List<DebugLiveEventConditionResult.Screen> = emptyList(),
    ): DebugLiveEventOccurrence =
        DebugLiveEventOccurrence(
            event = event,
            fulfilled = fulfilled,
            fulfilledCount = 1,
            processingDurationMs = 42,
            timestamp = 0,
            conditionsResults = conditionsResults,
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

private const val EVENT_NAME = "Collect the daily reward"
