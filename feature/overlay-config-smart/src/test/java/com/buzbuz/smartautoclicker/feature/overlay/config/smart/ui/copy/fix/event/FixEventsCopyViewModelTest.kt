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
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsEventRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiImageEvent
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.event.toUiTriggerEvent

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
        createViewModel(triggerEvent(1L, "a"))

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `events are displayed in their copy order`() = runTest {
        createViewModel(triggerEvent(2L, "b"), triggerEvent(1L, "a"))
        collectUiState()

        assertEquals(
            listOf(triggerItem(triggerEvent(2L, "b"), isValid = true), triggerItem(triggerEvent(1L, "a"), isValid = true)),
            uiState().items,
        )
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `screen events are displayed as image items`() = runTest {
        createViewModel(screenEvent(1L, "a"), triggerEvent(2L, "b"))
        collectUiState()

        assertEquals(
            listOf(screenItem(screenEvent(1L, "a"), isValid = false), triggerItem(triggerEvent(2L, "b"), isValid = true)),
            uiState().items,
        )
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `incomplete events can't be copied`() = runTest {
        val incomplete = triggerEvent(1L, "a", complete = false)
        createViewModel(incomplete, triggerEvent(2L, "b"))
        collectUiState()

        assertEquals(
            listOf(triggerItem(incomplete, isValid = false), triggerItem(triggerEvent(2L, "b"), isValid = true)),
            uiState().items,
        )
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `events related to unreachable items can't be copied`() = runTest {
        val unreachable = triggerEvent(1L, "a")
        unreachableEvents.add(unreachable)
        createViewModel(unreachable, triggerEvent(2L, "b"))
        collectUiState()

        assertFalse(uiState().items[0].isValidForCopy)
        assertTrue(uiState().items[1].isValidForCopy)
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `reachability is checked against the copies and the scenario events`() = runTest {
        val copies = listOf(triggerEvent(1L, "a"), triggerEvent(2L, "b"))
        scenarioEvents = listOf(triggerEvent(10L, "scenario"))
        createViewModel(*copies.toTypedArray())
        collectUiState()

        verify { mockIsEventRelatedToUnreachableItem(copies[0], copies + scenarioEvents) }
        verify { mockIsEventRelatedToUnreachableItem(copies[1], copies + scenarioEvents) }
        assertEquals(copies + scenarioEvents, viewModel.getResultingEventList())
    }

    @Test
    fun `event update fixes the event`() = runTest {
        val incomplete = triggerEvent(1L, "a", complete = false)
        val fixed = triggerEvent(1L, "fixed")
        createViewModel(incomplete, triggerEvent(2L, "b"))
        collectUiState()

        viewModel.updateEvent(fixed)

        assertEquals(
            listOf(triggerItem(fixed, isValid = true), triggerItem(triggerEvent(2L, "b"), isValid = true)),
            uiState().items,
        )
        assertTrue(uiState().canBeCopied)
        assertEquals(listOf(fixed, triggerEvent(2L, "b")), viewModel.getFixedEventsToCopy())
    }

    @Test
    fun `update of an unknown event is ignored`() {
        val event = triggerEvent(1L, "a")
        createViewModel(event)

        viewModel.updateEvent(triggerEvent(42L, "unknown"))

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

    /** A complete trigger event, or one without actions. */
    private fun triggerEvent(id: Long, name: String, complete: Boolean = true): TriggerEvent {
        val eventId = Identifier(databaseId = id)
        return TriggerEvent(
            id = eventId,
            scenarioId = SCENARIO_ID,
            name = name,
            conditionOperator = 1,
            actions = if (complete) listOf(pause(eventId)) else emptyList(),
            conditions = listOf(
                TriggerCondition.OnTimerReached(
                    id = Identifier(databaseId = id * 100),
                    eventId = eventId,
                    name = "timer",
                    durationMs = 500L,
                    restartWhenReached = false,
                ),
            ),
        )
    }

    /** A screen event without conditions, so always incomplete. */
    private fun screenEvent(id: Long, name: String): ScreenEvent =
        ScreenEvent(
            id = Identifier(databaseId = id),
            scenarioId = SCENARIO_ID,
            name = name,
            conditionOperator = 1,
            priority = 0,
            keepDetecting = false,
            cooldownMs = 0,
        )

    private fun pause(eventId: Identifier): Pause =
        Pause(
            id = Identifier(databaseId = eventId.databaseId * 100 + 1),
            eventId = eventId,
            name = "pause",
            priority = 0,
            pauseDuration = 100L,
        )

    private fun triggerItem(event: TriggerEvent, isValid: Boolean): FixEventCopyItem.Trigger =
        FixEventCopyItem.Trigger(uiEvent = event.toUiTriggerEvent(inError = false), isValidForCopy = isValid)

    private fun screenItem(event: ScreenEvent, isValid: Boolean): FixEventCopyItem.Image =
        FixEventCopyItem.Image(uiEvent = event.toUiImageEvent(inError = false), isValidForCopy = isValid)
}

private val SCENARIO_ID = Identifier(databaseId = 1L)
