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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.settext

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.SetText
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
class SetTextViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: SetTextViewModel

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
    fun `ui state is null when the edited action is not a set text`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `set text is displayed`() = runTest {
        createViewModel(setText(), canBeSaved = true)
        collectUiState()

        assertEquals(
            SetTextUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                textToWrite = TEXT,
                validateInput = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(setText().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(setText())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `text to write is updated`() = runTest {
        createViewModel(setText())
        collectUiState()

        viewModel.setTextToWrite("New text")

        assertEquals("New text", editedAction().text)
        assertEquals("New text", uiState().textToWrite)
    }

    @Test
    fun `counter reference is inserted at the cursor position`() = runTest {
        createViewModel(setText(text = "Score points"))

        viewModel.insertCounterReference("score", atIndex = 6)

        assertEquals("Score {score}points", editedAction().text)
    }

    @Test
    fun `counter reference is appended when the cursor is at the end of the text`() = runTest {
        createViewModel(setText(text = "Score: "))

        viewModel.insertCounterReference("score", atIndex = 7)

        assertEquals("Score: {score}", editedAction().text)
    }

    @Test
    fun `counter reference is the text when it is empty`() = runTest {
        createViewModel(setText(text = ""))

        viewModel.insertCounterReference("score", atIndex = 0)

        assertEquals("{score}", editedAction().text)
    }

    @Test
    fun `validate input is updated`() = runTest {
        createViewModel(setText(validateInput = false))
        collectUiState()

        viewModel.setValidateInput(true)
        assertTrue(editedAction().validateInput)
        assertTrue(uiState().validateInput)

        viewModel.setValidateInput(false)
        assertFalse(editedAction().validateInput)
        assertFalse(uiState().validateInput)
    }

    @Test
    fun `set text fields are not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setTextToWrite("Text")
        viewModel.insertCounterReference("score", atIndex = 0)
        viewModel.setValidateInput(true)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(setText())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setTextToWrite("Changed")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(setText())

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = SetTextViewModel(editAction = EditActionUseCase(mockEditionRepository))
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): SetTextUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): SetText =
        editedActionStateFlow.value.value as SetText

    private fun setText(
        text: String = TEXT,
        validateInput: Boolean = true,
    ) = SetText(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        text = text,
        validateInput = validateInput,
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
private const val TEXT = "Hello"
