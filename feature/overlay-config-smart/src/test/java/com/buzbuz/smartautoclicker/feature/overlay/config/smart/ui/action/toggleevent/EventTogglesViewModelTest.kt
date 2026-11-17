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
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ScenarioEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events.EventsEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventTogglesViewModelTest {

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockScenarioEditor: ScenarioEditor = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: EventTogglesViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        // The builder generates the identifiers of the new toggles, it can't be mocked.
        val editedAction: Action = mockk { every { id } returns ACTION_ID }
        val eventsEditor: EventsEditor = mockk(relaxed = true) {
            every { actionsEditor.editedItem } returns MutableStateFlow(editedAction)
        }
        every { mockScenarioEditor.currentEventEditor } returns MutableStateFlow(eventsEditor)

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.editedItemsBuilder } returns EditedItemsBuilder(
            displayConfigManager = mockk(relaxed = true),
            bitmapRepository = mockk(relaxed = true),
            editor = mockScenarioEditor,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `groups are displayed in the scenario order with their events`() = runTest {
        createViewModel(
            groups = listOf(group(20L), group(10L)),
            events = listOf(event(1L, groupId = 10L), event(2L, groupId = 20L), event(3L, groupId = 10L)),
        )
        collectUiState()

        assertEquals(listOf(groupId(20L), groupId(10L)), uiState().groups.map { it.groupId })
        assertEquals(listOf(eventId(2L)), uiState().groups[0].events.map { it.eventId })
        assertEquals(listOf(eventId(1L), eventId(3L)), uiState().groups[1].events.map { it.eventId })
    }

    @Test
    fun `no groups`() = runTest {
        createViewModel(groups = emptyList(), events = emptyList())
        collectUiState()

        assertTrue(uiState().groups.isEmpty())
    }

    @Test
    fun `single group is expanded by default`() = runTest {
        createViewModel(groups = listOf(group(10L)), events = listOf(event(1L, groupId = 10L)))
        collectUiState()

        assertTrue(uiState().groups.single().isExpanded)
    }

    @Test
    fun `several groups are collapsed by default`() = runTest {
        createViewModel(groups = listOf(group(10L), group(20L)), events = emptyList())
        collectUiState()

        assertTrue(uiState().groups.none { it.isExpanded })
    }

    @Test
    fun `collapsed group counts its hidden event changes`() = runTest {
        createViewModel(
            groups = listOf(group(10L), group(20L)),
            events = listOf(event(1L, groupId = 10L), event(2L, groupId = 10L)),
            toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.ENABLE)),
        )
        collectUiState()
        assertEquals(1, uiState().groups[0].hiddenChangesCount)

        viewModel.setGroupExpanded(groupId(10L), true)
        assertEquals(0, uiState().groups[0].hiddenChangesCount)
    }

    @Test
    fun `event item is displayed with its current toggle`() = runTest {
        createViewModel(
            groups = listOf(group(10L)),
            events = listOf(event(1L, groupId = 10L, conditionsCount = 2, actionsCount = 3), event(2L, groupId = 10L)),
            toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.TOGGLE)),
        )
        collectUiState()

        assertEquals(
            EventToggleUiItem(
                eventId = eventId(1L),
                name = "Event 1",
                actionsCount = "3",
                conditionsCount = "2",
                conditionIcon = R.drawable.ic_condition,
                toggleType = ToggleEvent.ToggleType.TOGGLE,
            ),
            uiState().groups.single().events[0],
        )
        assertNull(uiState().groups.single().events[1].toggleType)
    }

    @Test
    fun `group is displayed with its current toggle`() = runTest {
        createViewModel(
            groups = listOf(group(10L), group(20L)),
            events = emptyList(),
            toggles = listOf(groupToggle(20L, ToggleEvent.ToggleType.DISABLE)),
        )
        collectUiState()

        assertNull(uiState().groups[0].toggleType)
        assertEquals(ToggleEvent.ToggleType.DISABLE, uiState().groups[1].toggleType)
    }

    @Test
    fun `group and event sharing the same id value are not mixed up`() = runTest {
        createViewModel(
            groups = listOf(group(1L)),
            events = listOf(event(1L, groupId = 1L)),
            toggles = listOf(groupToggle(1L, ToggleEvent.ToggleType.DISABLE)),
        )
        collectUiState()

        assertEquals(ToggleEvent.ToggleType.DISABLE, uiState().groups.single().toggleType)
        assertNull(uiState().groups.single().events.single().toggleType)

        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.ENABLE)

        assertEquals(
            listOf(
                ToggleTarget.EVENT_GROUP to ToggleEvent.ToggleType.DISABLE,
                ToggleTarget.EVENT to ToggleEvent.ToggleType.ENABLE,
            ),
            viewModel.getEventToggles().map { it.toggleTarget to it.toggleType },
        )
    }

    @Test
    fun `event toggle type is changed`() = runTest {
        createViewModel(groups = listOf(group(10L)), events = listOf(event(1L, groupId = 10L)))
        collectUiState()

        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.DISABLE)
        assertEquals(ToggleEvent.ToggleType.DISABLE, uiState().groups.single().events.single().toggleType)

        viewModel.setEventToggleType(eventId(1L), null)
        assertNull(uiState().groups.single().events.single().toggleType)
    }

    @Test
    fun `group toggle type is changed`() = runTest {
        createViewModel(groups = listOf(group(10L)), events = emptyList())
        collectUiState()

        viewModel.setGroupToggleType(groupId(10L), ToggleEvent.ToggleType.TOGGLE)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, uiState().groups.single().toggleType)

        viewModel.setGroupToggleType(groupId(10L), null)
        assertNull(uiState().groups.single().toggleType)
    }

    @Test
    fun `toggle type of an unknown target is ignored`() = runTest {
        createViewModel(groups = listOf(group(10L)), events = listOf(event(1L, groupId = 10L)))

        viewModel.setEventToggleType(eventId(42L), ToggleEvent.ToggleType.ENABLE)
        viewModel.setGroupToggleType(groupId(42L), ToggleEvent.ToggleType.ENABLE)

        assertTrue(viewModel.getEventToggles().isEmpty())
    }

    @Test
    fun `existing toggles keep their identifier`() = runTest {
        val existingEventToggle = eventToggle(1L, ToggleEvent.ToggleType.ENABLE)
        val existingGroupToggle = groupToggle(10L, ToggleEvent.ToggleType.ENABLE)
        createViewModel(
            groups = listOf(group(10L)),
            events = listOf(event(1L, groupId = 10L)),
            toggles = listOf(existingEventToggle, existingGroupToggle),
        )

        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.DISABLE)
        viewModel.setGroupToggleType(groupId(10L), ToggleEvent.ToggleType.TOGGLE)

        assertEquals(
            listOf(
                existingGroupToggle.copy(toggleType = ToggleEvent.ToggleType.TOGGLE),
                existingEventToggle.copy(toggleType = ToggleEvent.ToggleType.DISABLE),
            ),
            viewModel.getEventToggles(),
        )
    }

    @Test
    fun `new toggles are created for the edited action`() = runTest {
        createViewModel(groups = listOf(group(10L)), events = listOf(event(1L, groupId = 10L)))

        viewModel.setGroupToggleType(groupId(10L), ToggleEvent.ToggleType.ENABLE)
        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.TOGGLE)

        val (newGroupToggle, newEventToggle) = viewModel.getEventToggles()
        assertEquals(ACTION_ID, newGroupToggle.actionId)
        assertEquals(ToggleTarget.EVENT_GROUP, newGroupToggle.toggleTarget)
        assertEquals(groupId(10L), newGroupToggle.toggleTargetId)
        assertEquals(ToggleEvent.ToggleType.ENABLE, newGroupToggle.toggleType)
        assertNotNull(newGroupToggle.id.tempId)
        assertEquals(ACTION_ID, newEventToggle.actionId)
        assertEquals(ToggleTarget.EVENT, newEventToggle.toggleTarget)
        assertEquals(eventId(1L), newEventToggle.toggleTargetId)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, newEventToggle.toggleType)
        assertNotNull(newEventToggle.id.tempId)
    }

    @Test
    fun `targets without toggle type are not in the toggles`() = runTest {
        createViewModel(
            groups = listOf(group(10L)),
            events = listOf(event(1L, groupId = 10L), event(2L, groupId = 10L)),
            toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.ENABLE), eventToggle(2L, ToggleEvent.ToggleType.ENABLE)),
        )

        viewModel.setEventToggleType(eventId(1L), null)

        assertEquals(listOf(eventId(2L)), viewModel.getEventToggles().map { it.toggleTargetId })
    }

    @Test
    fun `toggles of groups and events that are not in the scenario anymore are dropped`() = runTest {
        createViewModel(
            groups = listOf(group(10L)),
            events = listOf(event(1L, groupId = 10L)),
            toggles = listOf(
                eventToggle(1L, ToggleEvent.ToggleType.ENABLE),
                eventToggle(2L, ToggleEvent.ToggleType.ENABLE),
                groupToggle(10L, ToggleEvent.ToggleType.ENABLE),
                groupToggle(20L, ToggleEvent.ToggleType.ENABLE),
            ),
        )

        assertEquals(
            listOf(ToggleTarget.EVENT_GROUP to groupId(10L), ToggleTarget.EVENT to eventId(1L)),
            viewModel.getEventToggles().map { it.toggleTarget to it.toggleTargetId },
        )
    }

    private fun createViewModel(
        groups: List<EventGroup>,
        events: List<Event>,
        toggles: List<EventToggle> = emptyList(),
    ) {
        viewModel = EventTogglesViewModel(
            destination = EventTogglesDestination(
                scenarioGroups = groups,
                scenarioEvents = events,
                eventToggles = toggles,
                onConfirmClicked = {},
            ),
            editionRepository = mockEditionRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): EventTogglesUiState =
        checkNotNull(viewModel.uiState.value)

    private fun eventId(id: Long) = Identifier(id = id)

    private fun groupId(id: Long) = Identifier(id = id)

    private fun eventToggle(toggleTargetId: Long, type: ToggleEvent.ToggleType) = EventToggle(
        id = Identifier(id = toggleTargetId + 100L),
        actionId = ACTION_ID,
        toggleTarget = ToggleTarget.EVENT,
        toggleTargetId = eventId(toggleTargetId),
        toggleType = type,
    )

    private fun groupToggle(toggleTargetId: Long, type: ToggleEvent.ToggleType) = EventToggle(
        id = Identifier(id = toggleTargetId + 500L),
        actionId = ACTION_ID,
        toggleTarget = ToggleTarget.EVENT_GROUP,
        toggleTargetId = groupId(toggleTargetId),
        toggleType = type,
    )

    private fun group(id: Long) = EventGroup(
        id = groupId(id),
        scenarioId = Identifier(id = 1L),
        name = "Group $id",
        enabledOnStart = true,
        priority = 0,
        events = emptyList(),
    )

    private fun event(id: Long, groupId: Long, conditionsCount: Int = 0, actionsCount: Int = 0) =
        testEvent(
            id = eventId(id),
            groupId = groupId(groupId),
            name = "Event $id",
            conditionOperator = AND,
            conditions = List(conditionsCount) { mockk(relaxed = true) },
            actions = List(actionsCount) { mockk(relaxed = true) },
        )
}

private val ACTION_ID = Identifier(id = 1000L)
