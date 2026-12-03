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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.scenario.events

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsEventCopyAvailableUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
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
class EventsViewModelTest {

    private val allEditedEventGroupsFlow = MutableStateFlow<List<EventGroup>>(emptyList())
    private val isCopyAvailableFlow = MutableStateFlow(false)

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)
    private val mockIsEventCopyAvailableUseCase: IsEventCopyAvailableUseCase = mockk()

    private lateinit var viewModel: EventsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.allEditedEventGroupsFlow } returns allEditedEventGroupsFlow
        every { mockIsEventCopyAvailableUseCase() } returns isCopyAvailableFlow

        viewModel = EventsViewModel(mockIsEventCopyAvailableUseCase, mockEditionRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `groups are listed with their events summary`() = runTest {
        allEditedEventGroupsFlow.value = listOf(
            group(id = 1, events = listOf(event(id = 10, groupId = 1), event(id = 11, groupId = 1, enabled = false))),
            group(id = 2, events = emptyList(), enabled = false),
        )

        val state = collectState()

        assertEquals(2, state.groups.size)
        assertEquals(2, state.groups[0].eventsCount)
        assertTrue(state.groups[0].isEnabledOnStart)
        assertEquals(0, state.groups[1].eventsCount)
        assertFalse(state.groups[1].isEnabledOnStart)
        assertTrue(state.scenarioHasEvents)
        assertNull(state.selectedGroup)
    }

    @Test
    fun `scenario without events in any group`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()))

        assertFalse(collectState().scenarioHasEvents)
    }

    @Test
    fun `selected group is displayed and follows the scenario updates`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()), group(id = 2, events = emptyList()))
        viewModel.selectGroup(collectState().groups[1])

        allEditedEventGroupsFlow.value = listOf(
            group(id = 1, events = emptyList()),
            group(id = 2, events = listOf(event(id = 20, groupId = 2))),
        )

        val selected = collectState().selectedGroup
        assertEquals(Identifier(id = 2), selected?.group?.id)
        assertEquals(1, selected?.eventsCount)
    }

    @Test
    fun `deleted selected group is no longer selected`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()))
        viewModel.selectGroup(collectState().groups[0])

        allEditedEventGroupsFlow.value = emptyList()

        assertNull(collectState().selectedGroup)
    }

    @Test
    fun `unselecting a group goes back to the groups list`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()))
        viewModel.selectGroup(collectState().groups[0])

        viewModel.selectGroup(null)

        assertNull(collectState().selectedGroup)
    }

    @Test
    fun `single group is selected on first display`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()))

        assertEquals(Identifier(id = 1), collectState().selectedGroup?.group?.id)
    }

    @Test
    fun `no group is selected on first display when there are several`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()), group(id = 2, events = emptyList()))

        assertNull(collectState().selectedGroup)
    }

    @Test
    fun `single group is not selected again after going back to the groups list`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()))
        collectState()

        viewModel.selectGroup(null)
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = listOf(event(id = 10, groupId = 1))))

        assertNull(collectState().selectedGroup)
    }

    @Test
    fun `group created in an empty scenario is not selected`() = runTest {
        collectState()

        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()))

        assertNull(collectState().selectedGroup)
    }

    @Test
    fun `copy visibility follows the use case`() = runTest {
        isCopyAvailableFlow.value = true

        assertTrue(collectState().isCopyVisible)
    }

    @Test
    fun `reordered groups are sent to the repository`() = runTest {
        val groups = listOf(group(id = 1, events = emptyList()), group(id = 2, events = emptyList()))
        allEditedEventGroupsFlow.value = groups

        viewModel.updateGroupsPriority(collectState().groups.reversed())

        verify(exactly = 1) { mockEditionRepository.updateEventGroupsOrder(groups.reversed()) }
    }

    @Test
    fun `reordered events are sent to the repository for their group`() = runTest {
        val events = listOf(event(id = 10, groupId = 1), event(id = 11, groupId = 1))
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = events))
        val uiGroup = collectState().groups[0]

        viewModel.updateEventsPriority(uiGroup, uiGroup.events.reversed())

        verify(exactly = 1) { mockEditionRepository.updateGroupEventsOrder(Identifier(id = 1), events.reversed()) }
    }

    @Test
    fun `events move is not started by default`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = listOf(event(id = 10, groupId = 1))))

        assertFalse(collectState().isMovingEvents)
    }

    @Test
    fun `events move starts with no event checked`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = listOf(event(id = 10, groupId = 1))))
        collectState()

        viewModel.startEventsMove()

        assertEquals(emptySet<Identifier>(), collectState().eventsMoveSelection)
    }

    @Test
    fun `toggling an event checks then unchecks it`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = listOf(event(id = 10, groupId = 1))))
        val uiEvent = collectState().selectedGroup!!.events[0]
        viewModel.startEventsMove()

        viewModel.toggleEventMoveSelection(uiEvent)
        assertEquals(setOf(Identifier(id = 10)), collectState().eventsMoveSelection)

        viewModel.toggleEventMoveSelection(uiEvent)
        assertEquals(emptySet<Identifier>(), collectState().eventsMoveSelection)
    }

    @Test
    fun `toggling an event without move started does nothing`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = listOf(event(id = 10, groupId = 1))))

        viewModel.toggleEventMoveSelection(collectState().selectedGroup!!.events[0])

        assertNull(collectState().eventsMoveSelection)
    }

    @Test
    fun `stopping the events move discards the selection`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = listOf(event(id = 10, groupId = 1))))
        val uiEvent = collectState().selectedGroup!!.events[0]
        viewModel.startEventsMove()
        viewModel.toggleEventMoveSelection(uiEvent)

        viewModel.stopEventsMove()

        assertFalse(collectState().isMovingEvents)
    }

    @Test
    fun `selecting another group stops the events move`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()), group(id = 2, events = emptyList()))
        val groups = collectState().groups
        viewModel.selectGroup(groups[0])
        viewModel.startEventsMove()

        viewModel.selectGroup(groups[1])

        assertFalse(collectState().isMovingEvents)
    }

    @Test
    fun `going back to the groups list stops the events move`() = runTest {
        allEditedEventGroupsFlow.value = listOf(group(id = 1, events = emptyList()), group(id = 2, events = emptyList()))
        viewModel.selectGroup(collectState().groups[0])
        viewModel.startEventsMove()

        viewModel.selectGroup(null)
        viewModel.selectGroup(collectState().groups[0])

        assertFalse(collectState().isMovingEvents)
    }

    /** The ui state is shared while subscribed: keep a subscriber to get the up to date value. */
    private suspend fun TestScope.collectState(): EventsUiState {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel.uiState.filterNotNull().first()
    }

    private fun group(id: Long, events: List<Event>, enabled: Boolean = true): EventGroup =
        EventGroup(
            id = Identifier(id = id),
            scenarioId = Identifier(id = 1),
            name = "Group $id",
            enabledOnStart = enabled,
            priority = id.toInt(),
            events = events,
        )

    private fun event(id: Long, groupId: Long, enabled: Boolean = true): Event =
        Event(
            id = Identifier(id = id),
            groupId = Identifier(id = groupId),
            name = "Event $id",
            enabledOnStart = enabled,
            actions = emptyList(),
            conditions = emptyList(),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0,
            priority = id.toInt(),
        )
}
