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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.system

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase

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
class SystemActionViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: SystemActionViewModel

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
    fun `ui state is null when the edited action is not a system action`() = runTest {
        createViewModel(pause())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `system action is displayed`() = runTest {
        createViewModel(systemAction(), canBeSaved = true)
        collectUiState()

        assertEquals(
            SystemActionUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                type = SystemActionTypeItem.Back,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(systemAction().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(systemAction())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `each type item is mapped to its system action type`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        mapOf(
            SystemActionTypeItem.Home to SystemAction.Type.HOME,
            SystemActionTypeItem.RecentApps to SystemAction.Type.RECENT_APPS,
            SystemActionTypeItem.Back to SystemAction.Type.BACK,
        ).forEach { (item, type) ->
            viewModel.setType(item)

            assertEquals(type, editedAction().type)
            assertEquals(item, uiState().type)
        }
    }

    @Test
    fun `type is not set on another action type`() = runTest {
        createViewModel(pause())

        viewModel.setType(SystemActionTypeItem.Home)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(systemAction())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setType(SystemActionTypeItem.Home)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(systemAction())

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = SystemActionViewModel(
            editAction = EditActionUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): SystemActionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): SystemAction =
        editedActionStateFlow.value.value as SystemAction

    private fun systemAction() = SystemAction(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        type = SystemAction.Type.BACK,
    )

    private fun pause() = Pause(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        pauseDuration = 500L,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private const val ACTION_NAME = "Action"
