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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.condition

import android.content.Context
import android.graphics.Rect
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.bitmaps.BitmapRepository
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.ui.utils.formatDuration
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetOccurrenceEventUseCase
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.details.DebugReportEventOccurrenceDetailsDestination

import io.mockk.coEvery
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DebugConditionContentViewModelTest {

    private val mockGetOccurrenceEvent: GetOccurrenceEventUseCase = mockk()
    private val mockBitmapRepository: BitmapRepository = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: DebugConditionContentViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading before the event is read`() {
        createViewModel(testEventOccurrence(eventId = EVENT_ID), event = null)

        assertEquals(DebugConditionContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `loading when the event doesn't exist anymore`() = runTest {
        createViewModel(testEventOccurrence(eventId = EVENT_ID), event = null)
        collectUiState()

        assertEquals(DebugConditionContentUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `expression header first, with its implicit parentheses`() = runTest {
        val conditions = listOf(
            colorCondition(id = 1L),
            colorCondition(id = 2L),
            colorCondition(id = 3L, link = ConditionLink(operator = OR)),
        )
        createViewModel(testEventOccurrence(eventId = EVENT_ID), event = event(conditions = conditions))
        collectUiState()

        assertEquals(
            EventOccurrenceItem.Header("(Condition 1 AND Condition 2) OR Condition 3"),
            availableItems().first(),
        )
    }

    @Test
    fun `screen conditions results sorted by condition priority`() = runTest {
        val first = colorCondition(id = 1L, priority = 1, threshold = 5, shouldBeDetected = true)
        val second = colorCondition(id = 2L, priority = 0, threshold = 10, shouldBeDetected = false)
        val occurrence = testEventOccurrence(
            eventId = EVENT_ID,
            conditionsResults = listOf(
                DebugReportConditionResult.ScreenCondition(1L, isFulFilled = true, detectionDurationMs = 42L, confidenceRate = 0.98),
                DebugReportConditionResult.ScreenCondition(2L, isFulFilled = false, detectionDurationMs = 0L, confidenceRate = 0.5),
            )
        )
        createViewModel(occurrence, event = event(conditions = listOf(first, second)))
        collectUiState()

        assertEquals(
            listOf(
                EventOccurrenceItem.Header("Condition 1 AND Condition 2"),
                EventOccurrenceItem.Screen(
                    id = 2L,
                    conditionName = second.name,
                    durationText = "< 1ms",
                    condition = second,
                    confidenceText = context.getString(R.string.item_event_occurrence_details_image_confidence, 50.0, 90.0),
                    confidenceValid = false,
                    shouldDetectedValue = false,
                    isFulfilledValue = false,
                ),
                EventOccurrenceItem.Screen(
                    id = 1L,
                    conditionName = first.name,
                    durationText = "0.042s",
                    condition = first,
                    confidenceText = context.getString(R.string.item_event_occurrence_details_image_confidence, 98.0, 95.0),
                    confidenceValid = true,
                    shouldDetectedValue = true,
                    isFulfilledValue = true,
                ),
            ),
            availableItems(),
        )
    }

    @Test
    fun `conditions without results are displayed as not evaluated`() = runTest {
        val timer = TriggerCondition.OnTimerReached(
            id = Identifier(id = 3L),
            eventId = Identifier(id = EVENT_ID),
            name = "Timer",
            durationMs = 1_000L,
            restartWhenReached = false,
            priority = 2,
            link = ConditionLink(operator = OR),
        )
        val occurrence = testEventOccurrence(
            eventId = EVENT_ID,
            conditionsResults = listOf(DebugReportConditionResult.ScreenCondition(1L, isFulFilled = true, detectionDurationMs = 1L, confidenceRate = 1.0))
        )
        createViewModel(
            occurrence,
            event = event(conditions = listOf(
                colorCondition(id = 1L, priority = 0),
                colorCondition(id = 2L, priority = 1, link = ConditionLink(operator = OR)),
                timer,
            )),
        )
        collectUiState()

        val items = availableItems().drop(1)
        assertEquals(listOf(1L), items.filterIsInstance<EventOccurrenceItem.Screen>().map { it.id })
        assertEquals(
            listOf(
                EventOccurrenceItem.NotEvaluated(id = 2L, conditionName = "Condition 2", iconRes = R.drawable.ic_condition_color),
                EventOccurrenceItem.NotEvaluated(id = 3L, conditionName = "Timer", iconRes = R.drawable.ic_condition_timer_reached),
            ),
            items.filterIsInstance<EventOccurrenceItem.NotEvaluated>(),
        )
    }

    @Test
    fun `trigger conditions results with their description`() = runTest {
        val timer = TriggerCondition.OnTimerReached(
            id = Identifier(id = 1L),
            eventId = Identifier(id = EVENT_ID),
            name = "Timer",
            durationMs = 60_000L,
            restartWhenReached = false,
            priority = 0,
        )
        val broadcast = TriggerCondition.OnBroadcastReceived(
            id = Identifier(id = 2L),
            eventId = Identifier(id = EVENT_ID),
            name = "Broadcast",
            source = BroadcastSource.SYSTEM,
            intentAction = "android.intent.action.SCREEN_ON",
            priority = 1,
        )
        val counter = TriggerCondition.OnCounterCountReached(
            id = Identifier(id = 3L),
            eventId = Identifier(id = EVENT_ID),
            name = "Counter",
            counterName = "Rewards",
            comparisonOperation = ComparisonOperation.GREATER_OR_EQUALS,
            counterValue = CounterOperationValue.Number(5.0),
            priority = 2,
        )
        val occurrence = testEventOccurrence(
            eventId = EVENT_ID,
            conditionsResults = listOf(1L, 2L, 3L).map { id -> DebugReportConditionResult.TriggerCondition(id, true) },
        )
        createViewModel(occurrence, event = event(conditions = listOf(timer, broadcast, counter)))
        collectUiState()

        assertEquals(
            listOf(
                EventOccurrenceItem.Trigger(
                    id = 1L,
                    conditionName = "Timer",
                    iconRes = R.drawable.ic_condition_timer_reached,
                    description = context.getString(
                        R.string.item_event_occurrence_details_trigger_desc_timer,
                        formatDuration(60_000L),
                    ),
                ),
                EventOccurrenceItem.Trigger(
                    id = 2L,
                    conditionName = "Broadcast",
                    iconRes = R.drawable.ic_condition_broadcast_received,
                    description = context.getString(R.string.item_event_occurrence_details_trigger_desc_broadcast, "SCREEN_ON"),
                ),
                EventOccurrenceItem.Trigger(
                    id = 3L,
                    conditionName = "Counter",
                    iconRes = R.drawable.ic_condition_counter_reached,
                    description = context.getString(
                        R.string.item_event_occurrence_details_trigger_desc_counter,
                        "Rewards",
                        context.getString(R.string.comparison_operator_greater_or_equals),
                        "5",
                    ),
                ),
            ),
            availableItems().drop(1),
        )
    }

    @Test
    fun `screen and trigger conditions results mixed in condition priority order`() = runTest {
        val timer = TriggerCondition.OnTimerReached(
            id = Identifier(id = 1L),
            eventId = Identifier(id = EVENT_ID),
            name = "Timer",
            durationMs = 1_000L,
            restartWhenReached = false,
            priority = 1,
        )
        val color = colorCondition(id = 2L, priority = 0)
        val occurrence = testEventOccurrence(
            eventId = EVENT_ID,
            conditionsResults = listOf(
                DebugReportConditionResult.TriggerCondition(1L, isFulFilled = true),
                DebugReportConditionResult.ScreenCondition(2L, isFulFilled = true, detectionDurationMs = 1L, confidenceRate = 1.0),
            ),
        )
        createViewModel(occurrence, event = event(conditions = listOf(timer, color)))
        collectUiState()

        assertEquals(
            listOf(2L to EventOccurrenceItem.Screen::class, 1L to EventOccurrenceItem.Trigger::class),
            availableItems().drop(1).map { item ->
                when (item) {
                    is EventOccurrenceItem.Screen -> item.id to item::class
                    is EventOccurrenceItem.Trigger -> item.id to item::class
                    is EventOccurrenceItem.Header -> error("Unexpected header")
                    is EventOccurrenceItem.NotEvaluated -> error("Unexpected not evaluated condition")
                }
            },
        )
    }

    private fun createViewModel(occurrence: DebugReportEventOccurrence, event: Event?) {
        coEvery { mockGetOccurrenceEvent(SCENARIO_ID, occurrence) } returns event

        viewModel = DebugConditionContentViewModel(
            context = context,
            ioDispatcher = UnconfinedTestDispatcher(),
            destination = DebugReportEventOccurrenceDetailsDestination(scenarioId = SCENARIO_ID, occurrence = occurrence),
            getOccurrenceEvent = mockGetOccurrenceEvent,
            bitmapRepository = mockBitmapRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun availableItems(): List<EventOccurrenceItem> =
        (viewModel.uiState.value as DebugConditionContentUiState.Available).items

    private fun event(conditions: List<Condition> = emptyList()) =
        testEvent(id = EVENT_ID, conditions = conditions)

    private fun colorCondition(
        id: Long,
        priority: Int = 0,
        threshold: Int = 5,
        shouldBeDetected: Boolean = true,
        link: ConditionLink = ConditionLink(),
    ) = ScreenCondition.Color(
        id = Identifier(id = id),
        eventId = Identifier(id = EVENT_ID),
        name = "Condition $id",
        threshold = threshold,
        shouldBeDetected = shouldBeDetected,
        priority = priority,
        color = 0xFF0000,
        detectionArea = Rect(0, 0, 10, 10),
        link = link,
    )
}

private const val SCENARIO_ID = 10L
private const val EVENT_ID = 1L
