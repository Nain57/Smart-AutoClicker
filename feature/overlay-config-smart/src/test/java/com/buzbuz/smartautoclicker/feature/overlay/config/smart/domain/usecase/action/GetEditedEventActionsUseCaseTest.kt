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

import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedListState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class GetEditedEventActionsUseCaseTest {

    private val eventStateFlow = MutableStateFlow(EditedElementState<Event>(null, hasChanged = false, canBeSaved = true))
    private val actionsStateFlow = MutableStateFlow(actionsState(null))

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockGetActionUiItem: GetActionUiItemUseCase = mockk()

    private lateinit var useCase: GetEditedEventActionsUseCase

    @Before
    fun setUp() {
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.editedEventState } returns eventStateFlow
        every { mockEditionState.editedEventActionsState } returns actionsStateFlow
        every { mockGetActionUiItem(any(), any(), any()) } answers { uiItemOf(firstArg(), thirdArg()) }

        useCase = GetEditedEventActionsUseCase(mockEditionRepository, mockGetActionUiItem)
    }

    @Test
    fun `no actions when no event is edited`() = runTest {
        val editedActions = useCase().first()

        assertTrue(editedActions.actions.isEmpty())
        assertTrue(editedActions.items.isEmpty())
    }

    @Test
    fun `actions of the edited event are returned with their items`() = runTest {
        val actions = listOf(pause(id = 1), pause(id = 2))
        actionsStateFlow.value = actionsState(actions)

        val editedActions = useCase().first()

        assertEquals(actions, editedActions.actions)
        assertEquals(actions.map { uiItemOf(it, isInError = false) }, editedActions.items)
    }

    @Test
    fun `invalid actions are in error`() = runTest {
        actionsStateFlow.value = actionsState(
            actions = listOf(pause(id = 1), pause(id = 2)),
            itemValidity = listOf(true, false),
        )

        assertEquals(listOf(false, true), useCase().first().items.map { it.isInError })
    }

    @Test
    fun `actions without validity are not in error`() = runTest {
        actionsStateFlow.value = actionsState(actions = listOf(pause(id = 1)), itemValidity = emptyList())

        assertEquals(listOf(false), useCase().first().items.map { it.isInError })
    }

    @Test
    fun `actions are described with the edited event`() = runTest {
        val event = triggerEvent()
        val action = pause(id = 1)
        eventStateFlow.value = EditedElementState(event, hasChanged = false, canBeSaved = true)
        actionsStateFlow.value = actionsState(listOf(action))

        useCase().first()

        verify { mockGetActionUiItem(action, event, false) }
    }

    @Test
    fun `items are updated with the actions`() = runTest {
        val flow = useCase()
        actionsStateFlow.value = actionsState(listOf(pause(id = 1)))
        assertEquals(1, flow.first().items.size)

        actionsStateFlow.value = actionsState(listOf(pause(id = 1), pause(id = 2)))
        assertEquals(2, flow.first().items.size)
    }

    private fun uiItemOf(action: Action, isInError: Boolean) = ActionUiItem(
        id = action.id,
        icon = 0,
        name = action.name.orEmpty(),
        description = "",
        isInError = isInError,
    )

    private fun actionsState(
        actions: List<Action>?,
        itemValidity: List<Boolean> = actions.orEmpty().map { true },
    ) = EditedListState(value = actions, itemValidity = itemValidity, hasChanged = false, canBeSaved = true)

    private fun pause(id: Long) = Pause(
        id = Identifier(id = id),
        eventId = EVENT_ID,
        name = "Pause $id",
        priority = 0,
        pauseDuration = 500L,
    )

    private fun triggerEvent() = TriggerEvent(
        id = EVENT_ID,
        scenarioId = Identifier(id = 1L),
        name = "Event",
        conditionOperator = 1,
    )
}

private val EVENT_ID = Identifier(id = 10L)
