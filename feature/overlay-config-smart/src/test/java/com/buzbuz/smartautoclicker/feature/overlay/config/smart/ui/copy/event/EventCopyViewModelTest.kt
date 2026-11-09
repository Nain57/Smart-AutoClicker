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
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetScreenEventsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetTriggerEventsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.EventsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiImageEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiTriggerEvent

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

    private val screenEventsFlow = MutableStateFlow<EventsForCopy<ScreenEvent>?>(null)
    private val triggerEventsFlow = MutableStateFlow<EventsForCopy<TriggerEvent>?>(null)

    private val mockGetScreenEventsForCopyUseCase: GetScreenEventsForCopyUseCase = mockk()
    private val mockGetTriggerEventsForCopyUseCase: GetTriggerEventsForCopyUseCase = mockk()
    private val mockIsEventRelatedToUnreachableItemUseCase: IsEventRelatedToUnreachableItemUseCase = mockk()
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: EventCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetScreenEventsForCopyUseCase() } returns screenEventsFlow.filterNotNull()
        every { mockGetTriggerEventsForCopyUseCase() } returns triggerEventsFlow.filterNotNull()
        every { mockIsEventRelatedToUnreachableItemUseCase(any(), any()) } returns false
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditedItemsBuilder.createNewImageEventFrom(any(), any()) } answers {
            firstArg<ScreenEvent>().copy(id = copyId(firstArg<ScreenEvent>().id))
        }
        every { mockEditedItemsBuilder.createNewTriggerEventFrom(any(), any()) } answers {
            firstArg<TriggerEvent>().copy(id = copyId(firstArg<TriggerEvent>().id))
        }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while loading`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `no events displays an empty list`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = emptyList(), otherScenario = emptyList())

        assertTrue(uiState().items.isEmpty())
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `screen events are requested when not requesting trigger events`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = listOf(screenEvent(1L, "a")), otherScenario = emptyList())

        assertEquals(listOf(screenEventItem(1L, "a")), uiState().items.drop(1))
        verify(exactly = 0) { mockGetTriggerEventsForCopyUseCase() }
    }

    @Test
    fun `trigger events are requested when requesting trigger events`() = runTest {
        createViewModel(requestTriggerEvents = true)
        collectUiState()
        triggerEventsFlow.value =
            EventsForCopy(thisScenario = listOf(triggerEvent(1L, "a")), otherScenario = emptyList())

        assertEquals(listOf(triggerEventItem(1L, "a")), uiState().items.drop(1))
        verify(exactly = 0) { mockGetScreenEventsForCopyUseCase() }
    }

    @Test
    fun `events are displayed by sections, sorted by name`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(
            thisScenario = listOf(screenEvent(1L, "b"), screenEvent(2L, "a")),
            otherScenario = listOf(screenEvent(3L, "d"), screenEvent(4L, "c")),
        )

        assertEquals(
            listOf(
                EventCopyItem.Header(R.string.list_header_copy_event_this),
                screenEventItem(2L, "a"),
                screenEventItem(1L, "b"),
                EventCopyItem.Header(R.string.list_header_copy_event_all),
                screenEventItem(4L, "c"),
                screenEventItem(3L, "d"),
            ),
            uiState().items,
        )
    }

    @Test
    fun `sections without events are not displayed`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = emptyList(), otherScenario = listOf(screenEvent(1L, "a")))

        assertEquals(
            listOf(EventCopyItem.Header(R.string.list_header_copy_event_all), screenEventItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `search displays the matching events without sections`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(
            thisScenario = listOf(screenEvent(1L, "Close ad"), screenEvent(2L, "Collect reward")),
            otherScenario = listOf(screenEvent(3L, "Ad skip")),
        )

        viewModel.updateSearchQuery("ad")

        assertEquals(listOf(screenEventItem(1L, "Close ad"), screenEventItem(3L, "Ad skip")), uiState().items)
    }

    @Test
    fun `clearing the search displays the sections again`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = listOf(screenEvent(1L, "a")), otherScenario = emptyList())

        viewModel.updateSearchQuery("z")
        viewModel.updateSearchQuery("")

        assertEquals(
            listOf(EventCopyItem.Header(R.string.list_header_copy_event_this), screenEventItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `toggling an event checks it and allows the copy`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = listOf(screenEvent(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(screenEvent(1L, "a"))

        assertEquals(screenEventItem(1L, "a", checked = true), uiState().items[1])
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `toggling a checked event unchecks it`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = listOf(screenEvent(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(screenEvent(1L, "a"))
        viewModel.toggleCheckedForCopy(screenEvent(1L, "a"))

        assertEquals(screenEventItem(1L, "a", checked = false), uiState().items[1])
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `copy is allowed when a checked event is hidden by the search`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = listOf(screenEvent(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(screenEvent(1L, "a"))
        viewModel.updateSearchQuery("z")

        assertTrue(uiState().items.isEmpty())
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `events copy contains a copy of the checked events, in the displayed order`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(
            thisScenario = listOf(screenEvent(1L, "b"), screenEvent(2L, "a")),
            otherScenario = listOf(screenEvent(3L, "c")),
        )

        viewModel.toggleCheckedForCopy(screenEvent(3L, "c"))
        viewModel.toggleCheckedForCopy(screenEvent(1L, "b"))

        assertEquals(
            listOf(
                screenEvent(1L, "b").copy(id = copyId(eventId(1L))),
                screenEvent(3L, "c").copy(id = copyId(eventId(3L))),
            ),
            viewModel.getEventsCopy(),
        )
    }

    @Test
    fun `events copy contains the checked events hidden by the search`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(
            thisScenario = listOf(screenEvent(1L, "a"), screenEvent(2L, "b")),
            otherScenario = emptyList(),
        )

        viewModel.toggleCheckedForCopy(screenEvent(1L, "a"))
        viewModel.toggleCheckedForCopy(screenEvent(2L, "b"))
        viewModel.updateSearchQuery("b")

        assertEquals(listOf(copyId(eventId(1L)), copyId(eventId(2L))), viewModel.getEventsCopy().map { it.id })
    }

    @Test
    fun `trigger events copy is created as trigger events`() = runTest {
        createViewModel(requestTriggerEvents = true)
        collectUiState()
        triggerEventsFlow.value =
            EventsForCopy(thisScenario = listOf(triggerEvent(1L, "a")), otherScenario = emptyList())

        viewModel.toggleCheckedForCopy(triggerEvent(1L, "a"))

        assertEquals(listOf(triggerEvent(1L, "a").copy(id = copyId(eventId(1L)))), viewModel.getEventsCopy())
    }

    @Test
    fun `events copy is empty when no events are checked`() = runTest {
        createViewModel(requestTriggerEvents = false)
        collectUiState()
        screenEventsFlow.value = EventsForCopy(thisScenario = listOf(screenEvent(1L, "a")), otherScenario = emptyList())

        assertTrue(viewModel.getEventsCopy().isEmpty())
    }

    @Test
    fun `user is warned when a copied event is related to an unreachable item`() {
        createViewModel(requestTriggerEvents = false)
        val copies = listOf(screenEvent(1L, "a"), screenEvent(2L, "b"))
        every { mockIsEventRelatedToUnreachableItemUseCase(copies[1], copies) } returns true

        assertTrue(viewModel.eventsCopyShouldWarnUser(copies))
    }

    @Test
    fun `user is not warned when no copied events are related to an unreachable item`() {
        createViewModel(requestTriggerEvents = false)

        assertFalse(viewModel.eventsCopyShouldWarnUser(listOf(screenEvent(1L, "a"), screenEvent(2L, "b"))))
    }

    @Test
    fun `saving the copies adds each of them to the scenario, then stops the event edition`() {
        createViewModel(requestTriggerEvents = false)
        val copies = listOf(screenEvent(1L, "a"), screenEvent(2L, "b"))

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
        createViewModel(requestTriggerEvents = false)

        viewModel.saveCopyEvents(emptyList())

        verify(exactly = 0) { mockEditionRepository.startEventEdition(any()) }
        verify(exactly = 0) { mockEditionRepository.stopEventEdition() }
    }

    private fun createViewModel(requestTriggerEvents: Boolean) {
        viewModel = EventCopyViewModel(
            destination = EventCopyDestination(requestTriggerEvents = requestTriggerEvents, onEventsSelected = {}),
            getScreenEventsForCopyUseCase = mockGetScreenEventsForCopyUseCase,
            getTriggerEventsForCopyUseCase = mockGetTriggerEventsForCopyUseCase,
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

    private fun screenEvent(id: Long, name: String): ScreenEvent =
        ScreenEvent(
            id = eventId(id),
            scenarioId = SCENARIO_ID,
            name = name,
            conditionOperator = 1,
            priority = 0,
            keepDetecting = false,
            cooldownMs = 0,
        )

    private fun triggerEvent(id: Long, name: String): TriggerEvent =
        TriggerEvent(
            id = eventId(id),
            scenarioId = SCENARIO_ID,
            name = name,
            conditionOperator = 1,
        )

    private fun screenEventItem(id: Long, name: String, checked: Boolean = false): EventCopyItem.EventItem.Image =
        screenEvent(id, name).let { event ->
            EventCopyItem.EventItem.Image(
                uiEvent = event.toUiImageEvent(inError = !event.isComplete()),
                checked = checked,
            )
        }

    private fun triggerEventItem(id: Long, name: String, checked: Boolean = false): EventCopyItem.EventItem.Trigger =
        triggerEvent(id, name).let { event ->
            EventCopyItem.EventItem.Trigger(
                uiEvent = event.toUiTriggerEvent(inError = !event.isComplete()),
                checked = checked,
            )
        }
}

private val SCENARIO_ID = Identifier(databaseId = 1L)
private const val COPY_ID_OFFSET = 100L
