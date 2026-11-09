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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.notification

import androidx.core.app.NotificationManagerCompat

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Notification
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
class NotificationViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: NotificationViewModel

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
    fun `ui state is null when the edited action is not a notification`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `notification is displayed`() = runTest {
        createViewModel(notification(), canBeSaved = true)
        collectUiState()

        assertEquals(
            NotificationUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                message = MESSAGE,
                messageError = false,
                importance = NotificationImportanceItem.High,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(notification().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `empty message is in error`() = runTest {
        createViewModel(notification(message = ""))
        collectUiState()

        assertTrue(uiState().messageError)
    }

    @Test
    fun `each notification importance is displayed`() = runTest {
        createViewModel(notification(importance = NotificationManagerCompat.IMPORTANCE_LOW))
        collectUiState()
        assertEquals(NotificationImportanceItem.Low, uiState().importance)

        createViewModel(notification(importance = NotificationManagerCompat.IMPORTANCE_DEFAULT))
        collectUiState()
        assertEquals(NotificationImportanceItem.Default, uiState().importance)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(notification())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `message is updated`() = runTest {
        createViewModel(notification())
        collectUiState()

        viewModel.setMessage("New message")

        assertEquals("New message", editedAction().messageText)
        assertEquals("New message", uiState().message)
    }

    @Test
    fun `counter reference is inserted at the cursor position`() = runTest {
        createViewModel(notification(message = "Clicked times"))

        viewModel.insertCounterReference("clicks", atIndex = 8)

        assertEquals("Clicked {clicks}times", editedAction().messageText)
    }

    @Test
    fun `counter reference is appended when the cursor is at the end of the message`() = runTest {
        createViewModel(notification(message = "Count: "))

        viewModel.insertCounterReference("clicks", atIndex = 7)

        assertEquals("Count: {clicks}", editedAction().messageText)
    }

    @Test
    fun `counter reference is the message when it is empty`() = runTest {
        createViewModel(notification(message = ""))

        viewModel.insertCounterReference("clicks", atIndex = 0)

        assertEquals("{clicks}", editedAction().messageText)
    }

    @Test
    fun `importance is updated`() = runTest {
        createViewModel(notification())
        collectUiState()

        viewModel.setImportance(NotificationImportanceItem.Low)

        assertEquals(NotificationManagerCompat.IMPORTANCE_LOW, editedAction().channelImportance)
        assertEquals(NotificationImportanceItem.Low, uiState().importance)
    }

    @Test
    fun `notification fields are not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setMessage("Message")
        viewModel.insertCounterReference("clicks", atIndex = 0)
        viewModel.setImportance(NotificationImportanceItem.Low)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(notification())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setMessage("Changed")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(notification())

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = NotificationViewModel(editAction = EditActionUseCase(mockEditionRepository))
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): NotificationUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): Notification =
        editedActionStateFlow.value.value as Notification

    private fun notification(
        message: String = MESSAGE,
        importance: Int = NotificationManagerCompat.IMPORTANCE_HIGH,
    ) = Notification(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        messageText = message,
        channelImportance = importance,
    )

    private fun systemAction() = SystemAction(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        type = SystemAction.Type.BACK,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private const val ACTION_NAME = "Action"
private const val MESSAGE = "Hello"
