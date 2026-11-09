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
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ScenarioEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events.EventsEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState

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
        val eventsEditor: EventsEditor<Event, Condition> = mockk(relaxed = true) {
            every { actionsEditor.editedItem } returns MutableStateFlow(editedAction)
        }
        every { mockScenarioEditor.currentEventEditor } returns MutableStateFlow(eventsEditor)

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.editedItemsBuilder } returns EditedItemsBuilder(
            displayConfigManager = mockk(relaxed = true),
            bitmapRepository = mockk(relaxed = true),
            editor = mockScenarioEditor,
        )
        every { mockEditionState.getEditedEvent() } returns null
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `screen events are sorted by priority, before the trigger events`() = runTest {
        createViewModel(
            events = listOf(triggerEvent(1L), screenEvent(2L, priority = 1), screenEvent(3L, priority = 0)),
        )
        collectUiState()

        assertEquals(listOf(R.string.list_header_image_events, R.string.list_header_trigger_events), sectionTitles())
        assertEquals(listOf(eventId(3L), eventId(2L)), uiState().sections[0].items.map { it.eventId })
        assertEquals(listOf(eventId(1L)), uiState().sections[1].items.map { it.eventId })
    }

    @Test
    fun `trigger events are displayed first when editing a trigger event`() = runTest {
        every { mockEditionState.getEditedEvent() } returns triggerEvent(1L)
        createViewModel(events = listOf(screenEvent(2L), triggerEvent(1L)))
        collectUiState()

        assertEquals(listOf(R.string.list_header_trigger_events, R.string.list_header_image_events), sectionTitles())
    }

    @Test
    fun `sections without events are not displayed`() = runTest {
        createViewModel(events = listOf(screenEvent(1L)))
        collectUiState()

        assertEquals(listOf(R.string.list_header_image_events), sectionTitles())
    }

    @Test
    fun `no sections without events`() = runTest {
        createViewModel(events = emptyList())
        collectUiState()

        assertTrue(uiState().sections.isEmpty())
    }

    @Test
    fun `event item is displayed with its current toggle`() = runTest {
        createViewModel(
            events = listOf(screenEvent(1L, conditionsCount = 2, actionsCount = 3), triggerEvent(2L)),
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
            uiState().sections[0].items.single(),
        )
        assertNull(uiState().sections[1].items.single().toggleType)
        assertEquals(R.drawable.ic_trigger_condition, uiState().sections[1].items.single().conditionIcon)
    }

    @Test
    fun `toggle type is changed`() = runTest {
        createViewModel(events = listOf(screenEvent(1L)))
        collectUiState()

        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.DISABLE)
        assertEquals(ToggleEvent.ToggleType.DISABLE, uiState().sections[0].items.single().toggleType)

        viewModel.setEventToggleType(eventId(1L), null)
        assertNull(uiState().sections[0].items.single().toggleType)
    }

    @Test
    fun `toggle type of an unknown event is ignored`() = runTest {
        createViewModel(events = listOf(screenEvent(1L)))

        viewModel.setEventToggleType(eventId(42L), ToggleEvent.ToggleType.ENABLE)

        assertTrue(viewModel.getEventToggles().isEmpty())
    }

    @Test
    fun `existing toggles keep their identifier`() = runTest {
        val existingToggle = eventToggle(1L, ToggleEvent.ToggleType.ENABLE)
        createViewModel(events = listOf(screenEvent(1L)), toggles = listOf(existingToggle))

        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.DISABLE)

        assertEquals(
            listOf(existingToggle.copy(toggleType = ToggleEvent.ToggleType.DISABLE)),
            viewModel.getEventToggles(),
        )
    }

    @Test
    fun `new toggles are created for the edited action`() = runTest {
        createViewModel(events = listOf(screenEvent(1L)))

        viewModel.setEventToggleType(eventId(1L), ToggleEvent.ToggleType.TOGGLE)

        val newToggle = viewModel.getEventToggles().single()
        assertEquals(ACTION_ID, newToggle.actionId)
        assertEquals(eventId(1L), newToggle.targetEventId)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, newToggle.toggleType)
        assertNotNull(newToggle.id.tempId)
    }

    @Test
    fun `events without toggle type are not in the toggles`() = runTest {
        createViewModel(
            events = listOf(screenEvent(1L), screenEvent(2L)),
            toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.ENABLE), eventToggle(2L, ToggleEvent.ToggleType.ENABLE)),
        )

        viewModel.setEventToggleType(eventId(1L), null)

        assertEquals(listOf(eventId(2L)), viewModel.getEventToggles().map { it.targetEventId })
    }

    @Test
    fun `toggles of events that are not in the scenario anymore are dropped`() = runTest {
        createViewModel(
            events = listOf(screenEvent(1L)),
            toggles = listOf(eventToggle(1L, ToggleEvent.ToggleType.ENABLE), eventToggle(2L, ToggleEvent.ToggleType.ENABLE)),
        )

        assertEquals(listOf(eventId(1L)), viewModel.getEventToggles().map { it.targetEventId })
    }

    private fun createViewModel(events: List<Event>, toggles: List<EventToggle> = emptyList()) {
        viewModel = EventTogglesViewModel(
            destination = EventTogglesDestination(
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

    private fun sectionTitles(): List<Int> =
        uiState().sections.map { it.title }

    private fun eventId(id: Long) = Identifier(id = id)

    private fun eventToggle(targetEventId: Long, type: ToggleEvent.ToggleType) = EventToggle(
        id = Identifier(id = targetEventId + 100L),
        actionId = ACTION_ID,
        targetEventId = eventId(targetEventId),
        toggleType = type,
    )

    private fun screenEvent(id: Long, priority: Int = 0, conditionsCount: Int = 0, actionsCount: Int = 0) =
        ScreenEvent(
            id = eventId(id),
            scenarioId = SCENARIO_ID,
            name = "Event $id",
            conditionOperator = AND,
            priority = priority,
            keepDetecting = false,
            cooldownMs = 0L,
            conditions = List(conditionsCount) { mockk(relaxed = true) },
            actions = List(actionsCount) { mockk(relaxed = true) },
        )

    private fun triggerEvent(id: Long) = TriggerEvent(
        id = eventId(id),
        scenarioId = SCENARIO_ID,
        name = "Event $id",
        conditionOperator = AND,
    )
}

private val ACTION_ID = Identifier(id = 1000L)
private val SCENARIO_ID = Identifier(id = 2000L)
