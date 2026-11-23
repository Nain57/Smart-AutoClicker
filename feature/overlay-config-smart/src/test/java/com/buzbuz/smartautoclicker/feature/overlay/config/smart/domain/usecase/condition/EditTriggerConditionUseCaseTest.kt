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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditTriggerConditionUseCaseTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<TriggerCondition>(null, hasChanged = false, canBeSaved = false))
    private val isEditingConditionFlow = MutableStateFlow(true)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var useCase: EditTriggerConditionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns isEditingConditionFlow
        every { mockEditionState.editedTriggerConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<TriggerCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionRepository.updateEditedCondition(any()) } answers {
            editedConditionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }

        useCase = EditTriggerConditionUseCase(mockEditionRepository)
    }

    @Test
    fun `edited condition state is the one of the edition`() {
        assertSame(editedConditionStateFlow, useCase.editedConditionState)
    }

    @Test
    fun `edition end is notified after a delay`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase.isEditingCondition.toList(values) }

        advanceTimeBy(1_001)
        isEditingConditionFlow.value = false
        advanceTimeBy(500)
        assertEquals(listOf(true), values)

        advanceTimeBy(501)
        assertEquals(listOf(true, false), values)
    }

    @Test
    fun `short edition interruption is ignored`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase.isEditingCondition.toList(values) }

        advanceTimeBy(1_001)
        isEditingConditionFlow.value = false
        advanceTimeBy(100)
        isEditingConditionFlow.value = true
        advanceTimeBy(2_000)

        assertFalse(false in values)
    }

    @Test
    fun `edited condition is the one of the edition`() {
        assertNull(useCase.getEditedCondition())

        val condition = timerCondition()
        setEditedCondition(condition)

        assertSame(condition, useCase.getEditedCondition())
    }

    @Test
    fun `edited condition of the requested type is updated`() {
        val condition = timerCondition()
        setEditedCondition(condition)

        useCase.updateEditedCondition<TriggerCondition.OnTimerReached> { it.copy(durationMs = 42) }

        verify { mockEditionRepository.updateEditedCondition(condition.copy(durationMs = 42)) }
    }

    @Test
    fun `edited condition of another type is not updated`() {
        setEditedCondition(timerCondition())

        useCase.updateEditedCondition<TriggerCondition.OnBroadcastReceived> { it.copy(intentAction = "action") }

        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `nothing is updated without an edited condition`() {
        useCase.updateEditedCondition<TriggerCondition.OnTimerReached> { it.copy(durationMs = 42) }
        useCase.setName("New name")

        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `name is set for each condition type`() {
        allConditionTypes().forEach { condition ->
            setEditedCondition(condition)

            useCase.setName("New name")

            assertEquals("New name", editedConditionStateFlow.value.value?.name)
        }
    }

    @Test
    fun `save, delete and discard end the edition`() {
        useCase.saveEditedCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        useCase.deleteEditedCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        useCase.discardEditedCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    private fun setEditedCondition(condition: TriggerCondition) {
        editedConditionStateFlow.value = EditedElementState(condition, hasChanged = false, canBeSaved = true)
    }

    private fun timerCondition() = TriggerCondition.OnTimerReached(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        priority = 0,
        name = "Timer",
        durationMs = 1_000,
        restartWhenReached = false,
    )

    private fun allConditionTypes(): List<TriggerCondition> = listOf(
        timerCondition(),
        TriggerCondition.OnBroadcastReceived(
            id = Identifier(id = 3L),
            eventId = EVENT_ID,
            priority = 0,
            name = "Broadcast",
            source = BroadcastSource.SYSTEM,
            intentAction = "android.intent.action.SCREEN_ON",
        ),
        TriggerCondition.OnCounterCountReached(
            id = Identifier(id = 4L),
            eventId = EVENT_ID,
            priority = 0,
            name = "Counter",
            counterName = "Score",
            comparisonOperation = ComparisonOperation.EQUALS,
            counterValue = CounterOperationValue.Number(1.0),
        ),
    )
}

private val EVENT_ID = Identifier(id = 2L)
