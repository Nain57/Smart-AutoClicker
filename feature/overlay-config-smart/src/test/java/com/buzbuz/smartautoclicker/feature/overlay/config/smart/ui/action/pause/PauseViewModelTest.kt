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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.pause

import android.content.Context
import android.content.SharedPreferences

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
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
import io.mockk.verifyOrder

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
class PauseViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockPreferencesEditor: SharedPreferences.Editor = mockk(relaxed = true)
    private val mockPreferences: SharedPreferences = mockk(relaxed = true)
    private val mockContext: Context = mockk(relaxed = true)

    private lateinit var viewModel: PauseViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockContext.getSharedPreferences(any(), any()) } returns mockPreferences
        every { mockPreferences.edit() } returns mockPreferencesEditor
        every { mockPreferencesEditor.putLong(any(), any()) } returns mockPreferencesEditor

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
    fun `ui state is null when the edited action is not a pause`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `pause is displayed`() = runTest {
        createViewModel(pause(durationMs = 1_500L), canBeSaved = true)
        collectUiState()

        assertEquals(
            PauseUiState(
                canBeSaved = true,
                name = ACTION_NAME,
                nameError = false,
                duration = "1500",
                durationError = false,
                unit = TimeUnitDropdownItem.Milliseconds,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `initial unit is the largest one expressing the duration`() = runTest {
        createViewModel(pause(durationMs = 120_000L))
        collectUiState()

        assertEquals(TimeUnitDropdownItem.Minutes, uiState().unit)
        assertEquals("2", uiState().duration)
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(pause().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(pause())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `duration is set in the selected unit`() = runTest {
        createViewModel(pause())
        collectUiState()

        viewModel.setTimeUnit(TimeUnitDropdownItem.Seconds)
        viewModel.setDuration("3")

        assertEquals(3_000L, editedAction().pauseDuration)
        assertEquals("3", uiState().duration)
        assertEquals(TimeUnitDropdownItem.Seconds, uiState().unit)
    }

    @Test
    fun `changing the unit keeps the duration in milliseconds`() = runTest {
        createViewModel(pause(durationMs = 2_000L))
        collectUiState()

        viewModel.setTimeUnit(TimeUnitDropdownItem.Milliseconds)

        assertEquals(2_000L, editedAction().pauseDuration)
        assertEquals("2000", uiState().duration)
    }

    @Test
    fun `empty duration removes the duration and is in error`() = runTest {
        createViewModel(pause())
        collectUiState()

        viewModel.setDuration("")

        assertNull(editedAction().pauseDuration)
        assertEquals("", uiState().duration)
        assertTrue(uiState().durationError)
    }

    @Test
    fun `zero duration is in error`() = runTest {
        createViewModel(pause())
        collectUiState()

        viewModel.setDuration("0")

        assertEquals(0L, editedAction().pauseDuration)
        assertEquals("", uiState().duration)
        assertTrue(uiState().durationError)
    }

    @Test
    fun `invalid duration is ignored`() = runTest {
        createViewModel(pause())

        viewModel.setDuration("abc")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `duration is not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setDuration("10")

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(pause())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setDuration("42")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save keeps the duration as default before ending the action edition`() = runTest {
        createViewModel(pause(durationMs = 750L))

        viewModel.saveAction()

        verifyOrder {
            mockPreferencesEditor.putLong(PREF_LAST_PAUSE_DURATION, 750L)
            mockPreferencesEditor.apply()
            mockEditionRepository.upsertEditedAction()
        }
    }

    @Test
    fun `delete and discard end the action edition without keeping the duration`() = runTest {
        createViewModel(pause())

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }

        verify(exactly = 0) { mockPreferences.edit() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = PauseViewModel(
            context = mockContext,
            editAction = EditActionUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): PauseUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): Pause =
        editedActionStateFlow.value.value as Pause

    private fun pause(durationMs: Long = 1_500L) = Pause(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        pauseDuration = durationMs,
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
private const val PREF_LAST_PAUSE_DURATION = "Last_Pause_Duration"
