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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.toggleevent

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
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

@OptIn(ExperimentalCoroutinesApi::class)
class ToggleEventViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ToggleEventViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingAction } returns flowOf(true)
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionRepository.updateEditedAction(any()) } answers {
            editedActionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no action is edited`() = runTest {
        createViewModel(editedAction = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited action is not a toggle event`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `toggle event with manual toggles is displayed`() = runTest {
        createViewModel(
            toggleEvent(
                eventToggles = listOf(
                    eventToggle(1L, ToggleEvent.ToggleType.ENABLE),
                    eventToggle(2L, ToggleEvent.ToggleType.ENABLE),
                    eventToggle(3L, ToggleEvent.ToggleType.TOGGLE),
                    eventToggle(4L, ToggleEvent.ToggleType.DISABLE),
                ),
            ),
            canBeSaved = true,
        )
        collectUiState()

        assertEquals(
            ToggleEventUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                toggleAllType = null,
                eventToggles = EventTogglesSummary(isEnabled = true, enableCount = 2, toggleCount = 1, disableCount = 1),
            ),
            viewModel.uiState.value,
        )
        assertEquals(4, uiState().eventToggles.totalCount)
    }

    @Test
    fun `toggle all disables the events toggles selection`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.DISABLE))
        collectUiState()

        assertEquals(ToggleEvent.ToggleType.DISABLE, uiState().toggleAllType)
        assertFalse(uiState().eventToggles.isEnabled)
    }

    @Test
    fun `toggle all type is ignored when toggle all is not set`() = runTest {
        createViewModel(toggleEvent(toggleAll = false, toggleAllType = ToggleEvent.ToggleType.ENABLE))
        collectUiState()

        assertNull(uiState().toggleAllType)
        assertTrue(uiState().eventToggles.isEnabled)
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(toggleEvent().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(toggleEvent())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `toggle all type is set`() = runTest {
        createViewModel(toggleEvent())
        collectUiState()

        viewModel.setToggleAllType(ToggleEvent.ToggleType.TOGGLE)

        assertTrue(editedAction().toggleAll)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, editedAction().toggleAllType)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, uiState().toggleAllType)
    }

    @Test
    fun `toggle all is removed with a null type`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))

        viewModel.setToggleAllType(null)

        assertFalse(editedAction().toggleAll)
        assertNull(editedAction().toggleAllType)
    }

    @Test
    fun `same toggle all type does not modify the action`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))

        viewModel.setToggleAllType(ToggleEvent.ToggleType.ENABLE)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
        assertFalse(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `new events toggles reset the toggle all`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))
        val toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.DISABLE))

        viewModel.setEventToggles(toggles)

        assertFalse(editedAction().toggleAll)
        assertNull(editedAction().toggleAllType)
        assertEquals(toggles, editedAction().eventToggles)
    }

    @Test
    fun `events toggles of the edited action are provided`() = runTest {
        val toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.ENABLE))
        createViewModel(toggleEvent(eventToggles = toggles))

        assertEquals(toggles, viewModel.getEventToggles())
    }

    @Test
    fun `no events toggles are provided when the edited action is not a toggle event`() = runTest {
        createViewModel(systemAction())

        assertNull(viewModel.getEventToggles())
    }

    @Test
    fun `scenario events are provided`() = runTest {
        val events = listOf(triggerEvent())
        every { mockEditionState.getAllEditedEvents() } returns events
        createViewModel(toggleEvent())

        assertEquals(events, viewModel.getScenarioEvents())
    }

    @Test
    fun `toggle event fields are not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setToggleAllType(ToggleEvent.ToggleType.ENABLE)
        viewModel.setEventToggles(emptyList())

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(toggleEvent())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setToggleAllType(ToggleEvent.ToggleType.DISABLE)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(toggleEvent())

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = ToggleEventViewModel(
            editAction = EditActionUseCase(mockEditionRepository),
            editionRepository = mockEditionRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ToggleEventUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): ToggleEvent =
        editedActionStateFlow.value.value as ToggleEvent

    private fun toggleEvent(
        toggleAll: Boolean = false,
        toggleAllType: ToggleEvent.ToggleType? = null,
        eventToggles: List<EventToggle> = emptyList(),
    ) = ToggleEvent(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        toggleAll = toggleAll,
        toggleAllType = toggleAllType,
        eventToggles = eventToggles,
    )

    private fun eventToggle(toggleTargetId: Long, type: ToggleEvent.ToggleType) = EventToggle(
        id = Identifier(id = toggleTargetId + 100L),
        actionId = ACTION_ID,
        toggleTarget = ToggleTarget.EVENT,
        toggleTargetId = Identifier(id = toggleTargetId),
        toggleType = type,
    )

    private fun systemAction() = SystemAction(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        type = SystemAction.Type.BACK,
    )

    private fun triggerEvent() = testEvent(
        id = Identifier(id = 5L),
        name = "Trigger",
        conditionOperator = AND,
    )
}

private val ACTION_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 2L)
private const val ACTION_NAME = "Action"
