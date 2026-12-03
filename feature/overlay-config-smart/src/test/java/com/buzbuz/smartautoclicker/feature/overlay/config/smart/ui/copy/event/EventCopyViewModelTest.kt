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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.event

import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.EventsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetEventsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class EventCopyViewModelTest {

    private val eventsFlow = MutableStateFlow<EventsForCopy?>(null)

    private val mockGetEventsForCopyUseCase: GetEventsForCopyUseCase = mockk()
    private val mockIsEventRelatedToUnreachableItemUseCase: IsEventRelatedToUnreachableItemUseCase = mockk()
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: EventCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetEventsForCopyUseCase() } returns eventsFlow.filterNotNull()
        every { mockIsEventRelatedToUnreachableItemUseCase(any(), any()) } returns false
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditedItemsBuilder.createNewEventsFrom(any(), any()) } answers {
            firstArg<List<Event>>().map { event -> event.copy(id = copyId(event.id), groupId = secondArg()) }
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while loading`() = runTest {
        createViewModel()
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `no events displays an empty list`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = emptyList(), otherScenario = emptyList())

        assertTrue(uiState().items.isEmpty())
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `events are displayed by sections, sorted by name`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(
            thisScenario = listOf(event(1L, "b"), event(2L, "a")),
            otherScenario = listOf(event(3L, "d"), event(4L, "c")),
        )

        assertEquals(
            listOf(
                EventCopyItem.Header(R.string.list_header_copy_event_this),
                eventItem(2L, "a"),
                eventItem(1L, "b"),
                EventCopyItem.Header(R.string.list_header_copy_event_all),
                eventItem(4L, "c"),
                eventItem(3L, "d"),
            ),
            uiState().items,
        )
    }

    @Test
    fun `sections without events are not displayed`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = emptyList(), otherScenario = listOf(event(1L, "a")))

        assertEquals(
            listOf(EventCopyItem.Header(R.string.list_header_copy_event_all), eventItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `search displays the matching events without sections`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(
            thisScenario = listOf(event(1L, "Close ad"), event(2L, "Collect reward")),
            otherScenario = listOf(event(3L, "Ad skip")),
        )

        viewModel.updateSearchQuery("ad")

        assertEquals(listOf(eventItem(1L, "Close ad"), eventItem(3L, "Ad skip")), uiState().items)
    }

    @Test
    fun `clearing the search displays the sections again`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = listOf(event(1L, "a")), otherScenario = emptyList())

        viewModel.updateSearchQuery("z")
        viewModel.updateSearchQuery("")

        assertEquals(
            listOf(EventCopyItem.Header(R.string.list_header_copy_event_this), eventItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `toggling an event checks it and allows the copy`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = listOf(event(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(event(1L, "a"))

        assertEquals(eventItem(1L, "a", checked = true), uiState().items[1])
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `toggling a checked event unchecks it`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = listOf(event(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(event(1L, "a"))
        viewModel.toggleCheckedForCopy(event(1L, "a"))

        assertEquals(eventItem(1L, "a", checked = false), uiState().items[1])
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `copy is allowed when a checked event is hidden by the search`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = listOf(event(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(event(1L, "a"))
        viewModel.updateSearchQuery("z")

        assertTrue(uiState().items.isEmpty())
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `events copy contains a copy of the checked events, in the displayed order`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(
            thisScenario = listOf(event(1L, "b"), event(2L, "a")),
            otherScenario = listOf(event(3L, "c")),
        )

        viewModel.toggleCheckedForCopy(event(3L, "c"))
        viewModel.toggleCheckedForCopy(event(1L, "b"))

        assertEquals(
            listOf(
                event(1L, "b").copy(id = copyId(eventId(1L)), groupId = DESTINATION_GROUP_ID),
                event(3L, "c").copy(id = copyId(eventId(3L)), groupId = DESTINATION_GROUP_ID),
            ),
            viewModel.getEventsCopy(),
        )
    }

    @Test
    fun `events copy are created in the destination group`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = emptyList(), otherScenario = listOf(event(1L, "a")))

        viewModel.toggleCheckedForCopy(event(1L, "a"))

        assertEquals(listOf(DESTINATION_GROUP_ID), viewModel.getEventsCopy().map { it.groupId })
        verify { mockEditedItemsBuilder.createNewEventsFrom(listOf(event(1L, "a")), DESTINATION_GROUP_ID) }
    }

    @Test
    fun `events copy contains the checked events hidden by the search`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(
            thisScenario = listOf(event(1L, "a"), event(2L, "b")),
            otherScenario = emptyList(),
        )

        viewModel.toggleCheckedForCopy(event(1L, "a"))
        viewModel.toggleCheckedForCopy(event(2L, "b"))
        viewModel.updateSearchQuery("b")

        assertEquals(listOf(copyId(eventId(1L)), copyId(eventId(2L))), viewModel.getEventsCopy().map { it.id })
    }

    @Test
    fun `events copy is empty when no events are checked`() = runTest {
        createViewModel()
        collectUiState()
        eventsFlow.value = EventsForCopy(thisScenario = listOf(event(1L, "a")), otherScenario = emptyList())

        assertTrue(viewModel.getEventsCopy().isEmpty())
    }

    @Test
    fun `user is warned when a copied event is related to an unreachable item`() {
        createViewModel()
        val copies = listOf(event(1L, "a"), event(2L, "b"))
        every { mockIsEventRelatedToUnreachableItemUseCase(copies[1], copies) } returns true

        assertTrue(viewModel.eventsCopyShouldWarnUser(copies))
    }

    @Test
    fun `user is not warned when no copied events are related to an unreachable item`() {
        createViewModel()

        assertFalse(viewModel.eventsCopyShouldWarnUser(listOf(event(1L, "a"), event(2L, "b"))))
    }

    @Test
    fun `saving the copies adds each of them to the scenario, then stops the event edition`() {
        createViewModel()
        val copies = listOf(event(1L, "a"), event(2L, "b"))

        viewModel.saveCopyEvents(copies)

        verifyOrder {
            mockEditionRepository.startEventEdition(copies[0])
            mockEditionRepository.upsertEditedEvent()
            mockEditionRepository.startEventEdition(copies[1])
            mockEditionRepository.upsertEditedEvent()
            mockEditionRepository.stopEventEdition()
        }
    }

    @Test
    fun `saving no copies doesn't touch the edition`() {
        createViewModel()

        viewModel.saveCopyEvents(emptyList())

        verify(exactly = 0) { mockEditionRepository.startEventEdition(any()) }
        verify(exactly = 0) { mockEditionRepository.stopEventEdition() }
    }

    private fun createViewModel() {
        viewModel = EventCopyViewModel(
            destination = EventCopyDestination(groupId = DESTINATION_GROUP_ID, onEventsSelected = {}),
            getEventsForCopyUseCase = mockGetEventsForCopyUseCase,
            getCopyListEntries = GetCopyListEntriesUseCase(),
            isEventRelatedToUnreachableItemUseCase = mockIsEventRelatedToUnreachableItemUseCase,
            editionRepository = mockEditionRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): EventCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun eventId(id: Long): Identifier = Identifier(databaseId = id)

    private fun copyId(id: Identifier): Identifier = Identifier(id = id.databaseId + COPY_ID_OFFSET, asTemporary = true)

    private fun event(id: Long, name: String): Event =
        Event(
            id = eventId(id),
            groupId = SOURCE_GROUP_ID,
            name = name,
            enabledOnStart = true,
            actions = emptyList(),
            conditions = emptyList(),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0,
            priority = 0,
        )

    private fun eventItem(id: Long, name: String, checked: Boolean = false): EventCopyItem.EventItem =
        event(id, name).let { event ->
            EventCopyItem.EventItem(
                uiEvent = event.toUiEvent(inError = !event.isComplete()),
                checked = checked,
            )
        }
}

private val SOURCE_GROUP_ID = Identifier(databaseId = 1L)
private val DESTINATION_GROUP_ID = Identifier(databaseId = 2L)
private const val COPY_ID_OFFSET = 100L
