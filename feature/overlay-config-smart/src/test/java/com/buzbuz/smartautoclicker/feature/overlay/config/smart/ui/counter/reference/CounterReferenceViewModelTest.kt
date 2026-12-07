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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.counter.reference

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.ChangeCounter
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.counter.GetReferencedCountersUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.CounterReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.counter.ReferencedCounter
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.TestAndroidApplicationsRepository

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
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
class CounterReferenceViewModelTest {

    private val referencedCountersFlow = MutableSharedFlow<List<ReferencedCounter>>(replay = 1)

    private val mockGetReferencedCounters: GetReferencedCountersUseCase = mockk()

    private lateinit var context: Context
    private lateinit var viewModel: CounterReferenceViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()

        every { mockGetReferencedCounters() } returns referencedCountersFlow
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while loading`() = runTest {
        createViewModel(COUNTER_A, CounterReferencesType.WRITE)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `write type displays the actions changing the counter`() = runTest {
        createViewModel(COUNTER_A, CounterReferencesType.WRITE)
        collectUiState()
        referencedCountersFlow.emit(listOf(referencedCounterA()))

        val getActionUiItem = GetActionUiItemUseCase(context, TestAndroidApplicationsRepository())
        val item = getActionUiItem(changeCounterAction(COUNTER_A), event)
        assertEquals(
            listOf(
                CounterReferenceUiItem(
                    elementIconRes = item.icon,
                    elementName = item.name,
                    eventIconRes = R.drawable.ic_condition,
                    eventName = EVENT_NAME,
                    referenceDesc = item.description,
                ),
            ),
            uiState().references,
        )
    }

    @Test
    fun `read type displays the conditions reading the counter`() = runTest {
        createViewModel(COUNTER_A, CounterReferencesType.READ)
        collectUiState()
        referencedCountersFlow.emit(listOf(referencedCounterA()))

        val condition = counterReachedCondition(COUNTER_A)
        val item = GetTriggerConditionUiItemUseCase(context)(condition)
        assertEquals(
            listOf(
                CounterReferenceUiItem(
                    elementIconRes = item.icon,
                    elementName = item.name,
                    eventIconRes = R.drawable.ic_condition,
                    eventName = EVENT_NAME,
                    referenceDesc = item.description,
                ),
            ),
            uiState().references,
        )
    }

    @Test
    fun `only the references of the requested counter are displayed`() = runTest {
        createViewModel(COUNTER_B, CounterReferencesType.WRITE)
        collectUiState()
        referencedCountersFlow.emit(
            listOf(
                referencedCounterA(),
                ReferencedCounter(
                    counter = counter(COUNTER_B),
                    readReferences = emptySet(),
                    writeReferences = setOf(CounterReference.ActionElement(event, changeCounterAction(COUNTER_B))),
                ),
            )
        )

        assertEquals(listOf("Change $COUNTER_B"), uiState().references.map { it.elementName })
    }

    @Test
    fun `unknown counter displays no references`() = runTest {
        createViewModel(COUNTER_B, CounterReferencesType.READ)
        collectUiState()
        referencedCountersFlow.emit(listOf(referencedCounterA()))

        assertTrue(uiState().references.isEmpty())
    }

    @Test
    fun `references are updated when the scenario changes`() = runTest {
        createViewModel(COUNTER_A, CounterReferencesType.WRITE)
        collectUiState()
        referencedCountersFlow.emit(listOf(referencedCounterA()))

        referencedCountersFlow.emit(
            listOf(ReferencedCounter(counter(COUNTER_A), readReferences = emptySet(), writeReferences = emptySet()))
        )

        assertTrue(uiState().references.isEmpty())
    }

    private fun createViewModel(counterName: String, type: CounterReferencesType) {
        viewModel = CounterReferenceViewModel(
            destination = CounterReferenceDestination(counterName, type),
            getReferencedCountersUseCase = mockGetReferencedCounters,
            getActionUiItem = GetActionUiItemUseCase(context, TestAndroidApplicationsRepository()),
            getScreenConditionUiItem = GetScreenConditionUiItemUseCase(context),
            getTriggerConditionUiItem = GetTriggerConditionUiItemUseCase(context),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): CounterReferenceUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private val event: Event = testEvent(
        id = Identifier(databaseId = 1L),
        name = EVENT_NAME,
    )

    private fun referencedCounterA(): ReferencedCounter =
        ReferencedCounter(
            counter = counter(COUNTER_A),
            readReferences = setOf(CounterReference.ConditionElement(event, counterReachedCondition(COUNTER_A))),
            writeReferences = setOf(CounterReference.ActionElement(event, changeCounterAction(COUNTER_A))),
        )

    private fun counter(name: String): Counter =
        Counter(counterName = name, defaultValue = 0.0, scenarioId = SCENARIO_ID)

    private fun changeCounterAction(counterName: String): ChangeCounter =
        ChangeCounter(
            id = Identifier(databaseId = 1L),
            eventId = event.id,
            name = "Change $counterName",
            priority = 0,
            counterName = counterName,
            operation = ChangeCounter.OperationType.ADD,
            operationValue = CounterOperationValue.Number(1.0),
        )

    private fun counterReachedCondition(counterName: String): TriggerCondition.OnCounterCountReached =
        TriggerCondition.OnCounterCountReached(
            id = Identifier(databaseId = 2L),
            eventId = event.id,
            priority = 0,
            name = "Reached $counterName",
            counterName = counterName,
            comparisonOperation = ComparisonOperation.EQUALS,
            counterValue = CounterOperationValue.Number(10.0),
        )

    private companion object {
        val SCENARIO_ID = Identifier(databaseId = 1L)
        const val EVENT_NAME = "Trigger event"
        const val COUNTER_A = "counterA"
        const val COUNTER_B = "counterB"
    }
}
