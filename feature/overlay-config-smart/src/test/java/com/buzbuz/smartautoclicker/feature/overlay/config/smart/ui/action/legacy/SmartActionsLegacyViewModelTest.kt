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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.legacy

import android.content.Context
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsActionCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.CreateNewActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditedEventActions
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetEditedEventActionsUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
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
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class SmartActionsLegacyViewModelTest {

    private val editedActionsFlow = MutableSharedFlow<EditedEventActions>(replay = 1)
    private val isCopyAvailableFlow = MutableStateFlow(false)
    private var editedActions: List<Action>? = null

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockIsCopyAvailable: IsActionCopyAvailableUseCase = mockk()
    private val mockGetEditedEventActions: GetEditedEventActionsUseCase = mockk()
    private val mockCreateNewAction: CreateNewActionUseCase = mockk()

    private lateinit var viewModel: SmartActionsLegacyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getEditedEventActions<Action>() } answers { editedActions }
        every { mockIsCopyAvailable() } returns isCopyAvailableFlow
        every { mockGetEditedEventActions() } returns editedActionsFlow

        viewModel = SmartActionsLegacyViewModel(
            isActionCopyAvailableUseCase = mockIsCopyAvailable,
            getEditedEventActions = mockGetEditedEventActions,
            editionRepository = mockEditionRepository,
            createNewActionUseCase = mockCreateNewAction,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while the actions are loading`() = runTest {
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `actions of the edited event are displayed`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2))
        collectUiState()
        setEditedActions(actions)

        assertEquals(actions.map(::uiItemOf), uiState().actions)
    }

    @Test
    fun `empty action list is displayed`() = runTest {
        collectUiState()
        setEditedActions(emptyList())

        assertTrue(uiState().actions.isEmpty())
    }

    @Test
    fun `copy is visible when there are actions to copy`() = runTest {
        collectUiState()
        setEditedActions(emptyList())
        assertFalse(uiState().isCopyVisible)

        isCopyAvailableFlow.value = true
        assertTrue(uiState().isCopyVisible)
    }

    @Test
    fun `action is found by its identifier`() {
        val action = pause(id = 2)
        editedActions = listOf(pause(id = 1), action)

        assertSame(action, viewModel.getAction(Identifier(id = 2L)))
        assertNull(viewModel.getAction(Identifier(id = 3L)))
    }

    @Test
    fun `no action is found when no event is edited`() {
        assertNull(viewModel.getAction(Identifier(id = 1L)))
    }

    @Test
    fun `action edition is started`() {
        val action = pause(id = 1)

        viewModel.startActionEdition(action)

        verify { mockEditionRepository.startActionEdition(action) }
    }

    @Test
    fun `new action is created with the selected type`() {
        val context: Context = mockk()
        val newAction = pause(id = 1)
        every { mockCreateNewAction(context, ActionType.PAUSE) } returns newAction

        assertSame(newAction, viewModel.createNewAction(context, ActionType.PAUSE))
    }

    @Test
    fun `actions are reordered as the items`() {
        val actions = listOf(pause(id = 1), pause(id = 2), pause(id = 3))
        editedActions = actions

        viewModel.updateActionsOrder(listOf(actions[2], actions[0], actions[1]).map(::uiItemOf))

        verify { mockEditionRepository.updateActionsOrder(listOf(actions[2], actions[0], actions[1])) }
    }

    @Test
    fun `actions are not reordered when an action was removed meanwhile`() {
        val actions = listOf(pause(id = 1), pause(id = 2))
        editedActions = listOf(actions[0])

        viewModel.updateActionsOrder(listOf(actions[1], actions[0]).map(::uiItemOf))

        verify(exactly = 0) { mockEditionRepository.updateActionsOrder(any()) }
    }

    @Test
    fun `actions are not reordered when an action was added meanwhile`() {
        val actions = listOf(pause(id = 1), pause(id = 2), pause(id = 3))
        editedActions = actions

        viewModel.updateActionsOrder(listOf(actions[1], actions[0]).map(::uiItemOf))

        verify(exactly = 0) { mockEditionRepository.updateActionsOrder(any()) }
    }

    @Test
    fun `actions are not reordered with duplicated items`() {
        val actions = listOf(pause(id = 1), pause(id = 2))
        editedActions = actions

        viewModel.updateActionsOrder(listOf(actions[0], actions[0]).map(::uiItemOf))

        verify(exactly = 0) { mockEditionRepository.updateActionsOrder(any()) }
    }

    @Test
    fun `actions are not reordered when no event is edited`() {
        viewModel.updateActionsOrder(listOf(uiItemOf(pause(id = 1))))

        verify(exactly = 0) { mockEditionRepository.updateActionsOrder(any()) }
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): SmartActionsLegacyUiState =
        requireNotNull(viewModel.uiState.value)

    private suspend fun setEditedActions(actions: List<Action>) {
        editedActions = actions
        editedActionsFlow.emit(EditedEventActions(actions = actions, items = actions.map(::uiItemOf)))
    }

    private fun uiItemOf(action: Action) = ActionUiItem(
        id = action.id,
        icon = 0,
        name = action.name.orEmpty(),
        description = "",
        isInError = false,
    )

    private fun pause(id: Long) = Pause(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Pause $id",
        priority = 0,
        pauseDuration = 500L,
    )
}

private val EVENT_ID = Identifier(id = 10L)
