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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditTriggerConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.BroadcastReceivedConditionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.broadcast.BroadcastReceivedConditionViewModel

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
class BroadcastReceivedConditionViewModelTest {

    private val editedConditionStateFlow =
        MutableStateFlow(EditedElementState<TriggerCondition>(null, hasChanged = false, canBeSaved = false))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: BroadcastReceivedConditionViewModel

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
    fun `ui state is null when the edited condition is not a broadcast`() = runTest {
        createViewModel(timerCondition())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `broadcast condition is displayed`() = runTest {
        createViewModel(broadcastCondition(), canBeSaved = true)
        collectUiState()

        assertEquals(
            BroadcastReceivedConditionUiState(
                canBeSaved = true,
                name = CONDITION_NAME,
                nameError = false,
                intentAction = INTENT_ACTION,
                intentActionError = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `empty name is in error`() = runTest {
        createViewModel(broadcastCondition())
        collectUiState()

        viewModel.setName("")

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.setName("New name")

        assertEquals("New name", editedCondition().name)
    }

    @Test
    fun `empty intent action is in error`() = runTest {
        createViewModel(broadcastCondition())
        collectUiState()

        viewModel.setIntentAction("")

        assertEquals("", uiState().intentAction)
        assertTrue(uiState().intentActionError)
    }

    @Test
    fun `intent action is updated`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.setIntentAction("android.intent.action.BATTERY_LOW")

        assertEquals("android.intent.action.BATTERY_LOW", editedCondition().intentAction)
    }

    @Test
    fun `curated intent action has the system source`() = runTest {
        createViewModel(broadcastCondition().copy(source = BroadcastSource.RAW))

        viewModel.setIntentAction("android.intent.action.BATTERY_LOW")

        assertEquals(BroadcastSource.SYSTEM, editedCondition().source)
    }

    @Test
    fun `other intent action has the raw source`() = runTest {
        createViewModel(broadcastCondition())

        viewModel.setIntentAction("com.example.ACTION")

        assertEquals(BroadcastSource.RAW, editedCondition().source)
    }

    @Test
    fun `intent action of the edited condition is provided`() = runTest {
        createViewModel(broadcastCondition())

        assertEquals(INTENT_ACTION, viewModel.getIntentAction())
    }

    @Test
    fun `no intent action is provided when the edited condition is not a broadcast`() = runTest {
        createViewModel(timerCondition())

        assertNull(viewModel.getIntentAction())
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(broadcastCondition())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setIntentAction("android.intent.action.BATTERY_LOW")

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the condition edition`() = runTest {
        createViewModel(broadcastCondition())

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
        viewModel = BroadcastReceivedConditionViewModel(
            editTriggerCondition = EditTriggerConditionUseCase(mockEditionRepository),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): BroadcastReceivedConditionUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedCondition(): TriggerCondition.OnBroadcastReceived =
        editedConditionStateFlow.value.value as TriggerCondition.OnBroadcastReceived

    private fun broadcastCondition() = TriggerCondition.OnBroadcastReceived(
        id = Identifier(id = 1L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        source = BroadcastSource.SYSTEM,
        intentAction = INTENT_ACTION,
    )

    private fun timerCondition() = TriggerCondition.OnTimerReached(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        priority = 0,
        name = CONDITION_NAME,
        durationMs = 1_000,
        restartWhenReached = false,
    )
}

private val EVENT_ID = Identifier(id = 2L)
private const val CONDITION_NAME = "Condition"
private const val INTENT_ACTION = "android.intent.action.SCREEN_ON"
