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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsTriggerConditionCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.trigger.selection.TriggerConditionType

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
import org.junit.Assert.assertSame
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
class TriggerConditionListViewModelTest {

    private val conditionsStateFlow = MutableStateFlow(conditionsState(null))
    private val isCopyAvailableFlow = MutableStateFlow(false)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockIsCopyAvailable: IsTriggerConditionCopyAvailableUseCase = mockk()

    private lateinit var context: Context
    private lateinit var getTriggerConditionUiItem: GetTriggerConditionUiItemUseCase
    private lateinit var viewModel: TriggerConditionListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        context = RuntimeEnvironment.getApplication()
        getTriggerConditionUiItem = GetTriggerConditionUiItemUseCase(context)

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedEventTriggerConditionsState } returns conditionsStateFlow
        every { mockEditionState.getEditedEventConditions<TriggerCondition>() } answers { conditionsStateFlow.value.value }
        every { mockIsCopyAvailable() } returns isCopyAvailableFlow

        viewModel = TriggerConditionListViewModel(
            isTriggerConditionCopyAvailableUseCase = mockIsCopyAvailable,
            editionRepository = mockEditionRepository,
            getTriggerConditionUiItem = getTriggerConditionUiItem,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while the conditions are loading`() = runTest {
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `conditions of the edited event are displayed`() = runTest {
        val conditions = listOf(timerCondition(id = 1), broadcastCondition(id = 2))
        collectUiState()
        conditionsStateFlow.value = conditionsState(conditions)

        assertEquals(conditions.map { getTriggerConditionUiItem(it) }, uiState().conditions)
    }

    @Test
    fun `incomplete conditions are in error`() = runTest {
        collectUiState()
        conditionsStateFlow.value = conditionsState(listOf(timerCondition(id = 1).copy(durationMs = 0)))

        assertTrue(uiState().conditions.single().isInError)
    }

    @Test
    fun `empty condition list is displayed`() = runTest {
        collectUiState()
        conditionsStateFlow.value = conditionsState(emptyList())

        assertTrue(uiState().conditions.isEmpty())
    }

    @Test
    fun `copy is visible when there are conditions to copy`() = runTest {
        collectUiState()
        conditionsStateFlow.value = conditionsState(emptyList())
        assertFalse(uiState().isCopyVisible)

        isCopyAvailableFlow.value = true
        assertTrue(uiState().isCopyVisible)
    }

    @Test
    fun `condition is found by its identifier`() {
        val condition = broadcastCondition(id = 2)
        conditionsStateFlow.value = conditionsState(listOf(timerCondition(id = 1), condition))

        assertSame(condition, viewModel.getCondition(Identifier(id = 2L)))
        assertNull(viewModel.getCondition(Identifier(id = 3L)))
    }

    @Test
    fun `new condition is created with the builder for its type`() {
        val timer = timerCondition(id = 1)
        val broadcast = broadcastCondition(id = 2)
        val counter = counterCondition(id = 3)
        every { mockEditionRepository.editedItemsBuilder.createNewOnTimerReached(context) } returns timer
        every { mockEditionRepository.editedItemsBuilder.createNewOnBroadcastReceived(context) } returns broadcast
        every { mockEditionRepository.editedItemsBuilder.createNewOnCounterReached(context) } returns counter

        assertSame(timer, viewModel.createNewTriggerCondition(context, TriggerConditionType.ON_TIMER_REACHED))
        assertSame(broadcast, viewModel.createNewTriggerCondition(context, TriggerConditionType.ON_BROADCAST_RECEIVED))
        assertSame(counter, viewModel.createNewTriggerCondition(context, TriggerConditionType.ON_COUNTER_REACHED))
    }

    @Test
    fun `condition edition is started in the repository`() {
        val condition = timerCondition(id = 1)

        viewModel.startConditionEdition(condition)

        verify { mockEditionRepository.startConditionEdition(condition) }
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): TriggerConditionListUiState =
        requireNotNull(viewModel.uiState.value)

    private fun conditionsState(conditions: List<TriggerCondition>?) = EditedListState(
        value = conditions,
        itemValidity = conditions.orEmpty().map { it.isComplete() },
        hasChanged = false,
        canBeSaved = true,
    )

    private fun timerCondition(id: Long) = TriggerCondition.OnTimerReached(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Timer $id",
        durationMs = 1000L,
        restartWhenReached = false,
    )

    private fun broadcastCondition(id: Long) = TriggerCondition.OnBroadcastReceived(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Broadcast $id",
        intentAction = "android.intent.action.SCREEN_ON",
    )

    private fun counterCondition(id: Long) = TriggerCondition.OnCounterCountReached(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Counter $id",
        counterName = "Lives",
        comparisonOperation = ComparisonOperation.EQUALS,
        counterValue = CounterOperationValue.Number(1.0),
    )
}

private val EVENT_ID = Identifier(id = 10L)
