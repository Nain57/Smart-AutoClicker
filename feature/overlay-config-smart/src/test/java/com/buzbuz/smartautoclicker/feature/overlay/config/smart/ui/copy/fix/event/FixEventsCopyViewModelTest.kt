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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.event

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
class FixEventsCopyViewModelTest {

    /** Events related to an unreachable item, whatever the resulting event list. */
    private val unreachableEvents = mutableSetOf<Event>()
    private var scenarioEvents: List<Event> = emptyList()

    private val mockIsEventRelatedToUnreachableItem: IsEventRelatedToUnreachableItemUseCase = mockk()
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: FixEventsCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockIsEventRelatedToUnreachableItem(any(), any()) } answers { firstArg<Event>() in unreachableEvents }
        every { mockEditionRepository.editionState.getAllEditedEvents() } answers { scenarioEvents }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null until collected`() {
        createViewModel(event(1L, "a"))

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `events are displayed in their copy order`() = runTest {
        createViewModel(event(2L, "b"), event(1L, "a"))
        collectUiState()

        assertEquals(
            listOf(item(event(2L, "b"), isValid = true), item(event(1L, "a"), isValid = true)),
            uiState().items,
        )
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `incomplete events can't be copied`() = runTest {
        val incomplete = event(1L, "a", complete = false)
        createViewModel(incomplete, event(2L, "b"))
        collectUiState()

        assertEquals(
            listOf(item(incomplete, isValid = false), item(event(2L, "b"), isValid = true)),
            uiState().items,
        )
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `events related to unreachable items can't be copied`() = runTest {
        val unreachable = event(1L, "a")
        unreachableEvents.add(unreachable)
        createViewModel(unreachable, event(2L, "b"))
        collectUiState()

        assertFalse(uiState().items[0].isValidForCopy)
        assertTrue(uiState().items[1].isValidForCopy)
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `reachability is checked against the copies and the scenario events`() = runTest {
        val copies = listOf(event(1L, "a"), event(2L, "b"))
        scenarioEvents = listOf(event(10L, "scenario"))
        createViewModel(*copies.toTypedArray())
        collectUiState()

        verify { mockIsEventRelatedToUnreachableItem(copies[0], copies + scenarioEvents) }
        verify { mockIsEventRelatedToUnreachableItem(copies[1], copies + scenarioEvents) }
        assertEquals(copies + scenarioEvents, viewModel.getResultingEventList())
    }

    @Test
    fun `event update fixes the event`() = runTest {
        val incomplete = event(1L, "a", complete = false)
        val fixed = event(1L, "fixed")
        createViewModel(incomplete, event(2L, "b"))
        collectUiState()

        viewModel.updateEvent(fixed)

        assertEquals(
            listOf(item(fixed, isValid = true), item(event(2L, "b"), isValid = true)),
            uiState().items,
        )
        assertTrue(uiState().canBeCopied)
        assertEquals(listOf(fixed, event(2L, "b")), viewModel.getFixedEventsToCopy())
    }

    @Test
    fun `update of an unknown event is ignored`() {
        val event = event(1L, "a")
        createViewModel(event)

        viewModel.updateEvent(event(42L, "unknown"))

        assertEquals(listOf(event), viewModel.getFixedEventsToCopy())
    }

    private fun createViewModel(vararg events: Event) {
        viewModel = FixEventsCopyViewModel(
            destination = FixEventsCopyDestination(eventsToCopy = events.toList(), onFixConfirmed = {}),
            editionRepository = mockEditionRepository,
            isEventRelatedToUnreachableItemUseCase = mockIsEventRelatedToUnreachableItem,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): FixEventsCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    /** A complete event, or one without actions. */
    private fun event(id: Long, name: String, complete: Boolean = true): Event {
        val eventId = Identifier(databaseId = id)
        return Event(
            id = eventId,
            groupId = GROUP_ID,
            name = name,
            enabledOnStart = true,
            actions = if (complete) listOf(pause(eventId)) else emptyList(),
            conditions = listOf(
                TriggerCondition.OnTimerReached(
                    id = Identifier(databaseId = id * 100),
                    eventId = eventId,
                    name = "timer",
                    priority = 0,
                    durationMs = 500L,
                    restartWhenReached = false,
                ),
            ),
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0L,
            priority = 0,
        )
    }

    private fun pause(eventId: Identifier): Pause =
        Pause(
            id = Identifier(databaseId = eventId.databaseId * 100 + 1),
            eventId = eventId,
            name = "pause",
            priority = 0,
            pauseDuration = 100L,
        )

    private fun item(event: Event, isValid: Boolean): FixEventCopyItem =
        FixEventCopyItem(uiEvent = event.toUiEvent(inError = false), isValidForCopy = isValid)
}

private val GROUP_ID = Identifier(databaseId = 1L)
