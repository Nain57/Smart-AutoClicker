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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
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
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EditActionUseCaseTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))
    private val isEditingActionFlow = MutableStateFlow(true)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var useCase: EditActionUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingAction } returns isEditingActionFlow
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionRepository.updateEditedAction(any()) } answers {
            editedActionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }

        useCase = EditActionUseCase(mockEditionRepository)
    }

    @Test
    fun `edited action state is the one of the edition`() {
        assertSame(editedActionStateFlow, useCase.editedActionState)
    }

    @Test
    fun `edition end is notified after a delay`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase.isEditingAction.toList(values) }

        advanceTimeBy(1_001)
        isEditingActionFlow.value = false
        advanceTimeBy(500)
        assertEquals(listOf(true), values)

        advanceTimeBy(501)
        assertEquals(listOf(true, false), values)
    }

    @Test
    fun `short edition interruption is ignored`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { useCase.isEditingAction.toList(values) }

        advanceTimeBy(1_001)
        isEditingActionFlow.value = false
        advanceTimeBy(100)
        isEditingActionFlow.value = true
        advanceTimeBy(2_000)

        assertFalse(false in values)
    }

    @Test
    fun `edited action is the one of the edition`() {
        val action = pause()
        setEditedAction(action)

        assertSame(action, useCase.getEditedAction())
    }

    @Test
    fun `edited action of the requested type is updated`() {
        val action = systemAction()
        setEditedAction(action)

        useCase.updateEditedAction<SystemAction> { it.copy(type = SystemAction.Type.HOME) }

        verify { mockEditionRepository.updateEditedAction(action.copy(type = SystemAction.Type.HOME)) }
    }

    @Test
    fun `edited action of another type is not updated`() {
        setEditedAction(systemAction())

        useCase.updateEditedAction<Pause> { it.copy(pauseDuration = 42) }

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `nothing is updated without an edited action`() {
        useCase.updateEditedAction<SystemAction> { it.copy(type = SystemAction.Type.HOME) }
        useCase.setName("New name")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `name is set for any action type`() {
        listOf(systemAction(), pause()).forEach { action ->
            setEditedAction(action)

            useCase.setName("New name")

            assertEquals("New name", editedActionStateFlow.value.value?.name)
        }
    }

    @Test
    fun `save, delete and discard end the edition`() {
        useCase.saveEditedAction()
        verify { mockEditionRepository.upsertEditedAction() }

        useCase.deleteEditedAction()
        verify { mockEditionRepository.deleteEditedAction() }

        useCase.discardEditedAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun setEditedAction(action: Action) {
        editedActionStateFlow.value = EditedElementState(action, hasChanged = false, canBeSaved = true)
    }

    private fun systemAction() = SystemAction(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = "System",
        priority = 0,
        type = SystemAction.Type.BACK,
    )

    private fun pause() = Pause(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = "Pause",
        priority = 1,
        pauseDuration = 500L,
    )
}

private val EVENT_ID = Identifier(id = 2L)
