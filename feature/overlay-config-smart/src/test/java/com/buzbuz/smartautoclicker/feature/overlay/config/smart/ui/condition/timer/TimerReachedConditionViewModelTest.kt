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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer.TimerReachedConditionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.timer.TimerReachedConditionViewModel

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
class TimerReachedConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<TriggerCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: TimerReachedConditionViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingCondition } returns flowOf(true)
        every { mockEditionState.editedTriggerConditionState } returns editedConditionStateFlow
        every { mockEditionState.getEditedCondition<TriggerCondition>() } answers { editedConditionStateFlow.value.value }
        every { mockEditionRepository.updateEditedCondition(any()) } answers {
            editedConditionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no condition is edited`() = runTest {
        createViewModel(editedCondition = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited condition is not a timer`() = runTest {
        createViewModel(broadcastCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `timer condition is displayed in the largest unit of its duration`() = runTest {
        createViewModel(timerCondition(durationMs = 120_000, restartWhenReached = true), canBeSaved = true)
        collectUiState()

        assertEquals(
            TimerReachedConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                duration = "2",
                durationError = false,
                unit = TimeUnitDropdownItem.Minutes,
                restartWhenReached = true,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `missing duration is in error`() = runTest {
        createViewModel(timerCondition(durationMs = -1))
        collectUiState()

        assertEquals("", uiState().duration)
        assertTrue(uiState().durationError)
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(timerCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(timerCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `duration is set in the selected unit`() = runTest {
        createViewModel(timerCondition(durationMs = 1_000))

        viewModel.setTimeUnit(TimeUnitDropdownItem.Minutes)
        viewModel.setDuration("3")

        assertEquals(180_000L, editedCondition().durationMs)
    }

    @Test
    fun `selected unit converts the displayed duration`() = runTest {
        createViewModel(timerCondition(durationMs = 120_000))
        collectUiState()

        viewModel.setTimeUnit(TimeUnitDropdownItem.Seconds)

        assertEquals(TimeUnitDropdownItem.Seconds, uiState().unit)
        assertEquals("120", uiState().duration)
        assertEquals(120_000L, editedCondition().durationMs)
    }

    @Test
    fun `empty duration removes the duration`() = runTest {
        createViewModel(timerCondition(durationMs = 1_000))

        viewModel.setDuration("")

        assertTrue(editedCondition().durationMs <= 0)
    }

    @Test
    fun `duration that is not a number is ignored`() = runTest {
        createViewModel(timerCondition(durationMs = 1_000))

        viewModel.setDuration("1a")

        assertEquals(1_000L, editedCondition().durationMs)
        verify(exactly = 0) { mockEditionRepository.updateEditedCondition(any()) }
    }

    @Test
    fun `restart when reached is toggled`() = runTest {
        createViewModel(timerCondition(restartWhenReached = false))

        viewModel.toggleRestartWhenReached()
        assertTrue(editedCondition().restartWhenReached)

        viewModel.toggleRestartWhenReached()
        assertFalse(editedCondition().restartWhenReached)
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(timerCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.toggleRestartWhenReached()

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(timerCondition())

        viewModel.saveCondition()
        verify { mockEditionRepository.upsertEditedCondition() }

        viewModel.deleteCondition()
        verify { mockEditionRepository.deleteEditedCondition() }

        viewModel.discardCondition()
        verify { mockEditionRepository.stopConditionEdition() }
    }

    private fun createViewModel(editedCondition: TriggerCondition?, canBeSaved: Boolean = false) {
        editedConditionStateFlow.value =
            EditedElementState(editedCondition, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = TimerReachedConditionViewModel(
            editTriggerCondition = EditTriggerConditionUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): TimerReachedConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): TriggerCondition.OnTimerReached =
        editedConditionStateFlow.value.value as TriggerCondition.OnTimerReached

    private fun timerCondition(durationMs: Long = 10_000, restartWhenReached: Boolean = false) =
        TriggerCondition.OnTimerReached(
            id = Identifier(id = 1L),
            eventId = EVENT_ID,
            priority = 0,
            name = CONDITION_NAME,
            durationMs = durationMs,
            restartWhenReached = restartWhenReached,
        )

    private fun broadcastCondition() = TriggerCondition.OnBroadcastReceived(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        source = BroadcastSource.SYSTEM,
        intentAction = "android.intent.action.SCREEN_ON",
    )
}

private val EVENT_ID = Identifier(id = 2L)
private const val CONDITION_NAME = "Condition"
