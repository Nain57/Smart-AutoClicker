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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.eventchildren

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventExecutionFlow
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingCounterReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingEventToggleReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingScreenConditionReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action.FixActionCopyItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixActionCopyItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.condition.FixConditionCopyItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixConditionCopyItemUseCase

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FixEventChildrenCopyViewModelTest {

    /** Missing references returned for each action or condition, none for the ones that are not in it. */
    private val missingReferences = mutableMapOf<Any, List<MissingCopyReference>>()
    private val resultingEvents: List<Event> = listOf(mockk(), mockk())

    private val mockGetFixActionCopyItem: GetFixActionCopyItemUseCase = mockk()
    private val mockGetFixConditionCopyItem: GetFixConditionCopyItemUseCase = mockk()
    private val mockReplaceCounter: ReplaceMissingCounterReferenceUseCase = mockk()
    private val mockReplaceEventToggle: ReplaceMissingEventToggleReferenceUseCase = mockk()
    private val mockReplaceScreenCondition: ReplaceMissingScreenConditionReferenceUseCase = mockk()
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: FixEventChildrenCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        coEvery { mockGetFixActionCopyItem(any(), any(), any()) } answers { actionItemOf(firstArg()) }
        every { mockGetFixConditionCopyItem(any(), any()) } answers { conditionItemOf(firstArg()) }
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null until collected`() {
        createViewModel(event())

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `conditions are displayed before actions`() = runTest {
        val event = event(
            conditions = listOf(timer(1L, "c1"), timer(2L, "c2")),
            actions = listOf(pause(1L, "a1"), pause(2L, "a2")),
        )
        createViewModel(event)
        collectUiState()

        assertEquals(
            listOf(
                conditionItem(timer(1L, "c1")),
                conditionItem(timer(2L, "c2")),
                actionItem(pause(1L, "a1")),
                actionItem(pause(2L, "a2")),
            ),
            uiState().items,
        )
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `references are resolved against the resulting events`() = runTest {
        val condition = timer(1L, "c")
        val action = pause(1L, "a")
        val event = event(conditions = listOf(condition), actions = listOf(action))
        createViewModel(event)
        collectUiState()

        verify { mockGetFixConditionCopyItem(condition, resultingEvents) }
        coVerify { mockGetFixActionCopyItem(action, resultingEvents, event) }
    }

    @Test
    fun `conditions with missing references can't be copied`()= runTest {
        val condition = timer(1L, "c")
        missingReferences[condition] = listOf(COUNTER_REF)
        createViewModel(event(conditions = listOf(condition), actions = listOf(pause(1L, "a"))))
        collectUiState()

        assertFalse(uiState().items[0].isValidForCopy)
        assertTrue(uiState().items[1].isValidForCopy)
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `actions with missing references can't be copied`() = runTest {
        val action = pause(1L, "a")
        missingReferences[action] = listOf(COUNTER_REF)
        createViewModel(event(actions = listOf(action)))
        collectUiState()

        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `action counter replacement fixes the event`() = runTest {
        val action = pause(1L, "a")
        val fixed = pause(1L, "fixed")
        missingReferences[action] = listOf(COUNTER_REF)
        every { mockReplaceCounter(action, COUNTER_REF, "counter") } returns fixed
        createViewModel(event(actions = listOf(action, pause(2L, "b"))))
        collectUiState()

        viewModel.updateActionCounter(action.id, COUNTER_REF, "counter")

        assertEquals(listOf(actionItem(fixed), actionItem(pause(2L, "b"))), uiState().items)
        assertTrue(uiState().canBeCopied)
        assertEquals(listOf(fixed, pause(2L, "b")), viewModel.getFixedEventToCopy().actions)
    }

    @Test
    fun `failed action counter replacement keeps the event`() = runTest {
        val action = pause(1L, "a")
        val event = event(actions = listOf(action))
        every { mockReplaceCounter(action, COUNTER_REF, "counter") } returns null
        createViewModel(event)

        viewModel.updateActionCounter(action.id, COUNTER_REF, "counter")

        assertEquals(event, viewModel.getFixedEventToCopy())
    }

    @Test
    fun `replacement of an unknown action is ignored`() {
        val event = event(actions = listOf(pause(1L, "a")))
        createViewModel(event)

        viewModel.updateActionCounter(Identifier(databaseId = 42L), COUNTER_REF, "counter")

        verify(exactly = 0) { mockReplaceCounter(any<Action>(), any(), any()) }
        assertEquals(event, viewModel.getFixedEventToCopy())
    }

    @Test
    fun `condition counter replacement fixes the event`() = runTest {
        val condition = timer(1L, "c")
        val fixed = timer(1L, "fixed")
        missingReferences[condition] = listOf(COUNTER_REF)
        every { mockReplaceCounter(condition, COUNTER_REF, "counter") } returns fixed
        createViewModel(event(conditions = listOf(condition, timer(2L, "d"))))
        collectUiState()

        viewModel.updateConditionCounter(condition.id, COUNTER_REF, "counter")

        assertEquals(listOf(conditionItem(fixed), conditionItem(timer(2L, "d"))), uiState().items)
        assertTrue(uiState().canBeCopied)
        assertEquals(listOf(fixed, timer(2L, "d")), viewModel.getFixedEventToCopy().conditions)
    }

    @Test
    fun `condition and action with the same id are replaced separately`() = runTest {
        val condition = timer(1L, "c")
        val action = pause(1L, "a")
        val fixed = timer(1L, "fixed")
        every { mockReplaceCounter(condition, COUNTER_REF, "counter") } returns fixed
        createViewModel(event(conditions = listOf(condition), actions = listOf(action)))

        viewModel.updateConditionCounter(condition.id, COUNTER_REF, "counter")

        assertEquals(listOf(fixed), viewModel.getFixedEventToCopy().conditions)
        assertEquals(listOf(action), viewModel.getFixedEventToCopy().actions)
    }

    @Test
    fun `replacement of an unknown condition is ignored`() {
        val event = event(conditions = listOf(timer(1L, "c")))
        createViewModel(event)

        viewModel.updateConditionCounter(Identifier(databaseId = 42L), COUNTER_REF, "counter")

        verify(exactly = 0) { mockReplaceCounter(any<Condition>(), any(), any()) }
        assertEquals(event, viewModel.getFixedEventToCopy())
    }

    @Test
    fun `screen condition replacement fixes the event`() = runTest {
        val action = pause(1L, "a")
        val fixed = pause(1L, "fixed")
        val replacement: ScreenCondition = mockk()
        every { mockReplaceScreenCondition(action, SCREEN_CONDITION_REF, replacement) } returns fixed
        createViewModel(event(actions = listOf(action)))
        collectUiState()

        viewModel.updateScreenCondition(action.id, SCREEN_CONDITION_REF, replacement)

        assertEquals(listOf(actionItem(fixed)), uiState().items)
        assertEquals(listOf(fixed), viewModel.getFixedEventToCopy().actions)
    }

    @Test
    fun `screen condition candidates are the copied event ones`() {
        val conditions: List<ScreenCondition.Image> = listOf(mockk(), mockk())
        createViewModel(event(conditions = conditions))

        assertEquals(conditions, viewModel.getScreenConditionReplacementCandidates())
    }

    @Test
    fun `screen condition candidates ignore the trigger conditions of the copied event`() {
        val screenCondition: ScreenCondition.Image = mockk()
        createViewModel(event(conditions = listOf(timer(1L, "c"), screenCondition)))

        assertEquals(listOf(screenCondition), viewModel.getScreenConditionReplacementCandidates())
    }

    @Test
    fun `no screen condition candidates for an event without screen conditions`() {
        createViewModel(event(conditions = listOf(timer(1L, "c"))))

        assertTrue(viewModel.getScreenConditionReplacementCandidates().isEmpty())
    }

    @Test
    fun `scenario groups are the edited ones`() {
        val groups: List<EventGroup> = listOf(mockk(), mockk())
        every { mockEditionRepository.editionState.getAllEditedEventGroups() } returns groups
        createViewModel(event())

        assertEquals(groups, viewModel.getScenarioGroups())
    }

    @Test
    fun `scenario events are the resulting ones`() {
        createViewModel(event())

        assertEquals(resultingEvents, viewModel.getScenarioEvents())
    }

    @Test
    fun `event toggles edition starts the copied event and action editions`() {
        val action = toggleEvent(1L)
        val event = event(actions = listOf(action))
        createViewModel(event)

        assertSame(action, viewModel.startEventTogglesEdition(action.id))
        verifyOrder {
            mockEditionRepository.startEventEdition(event)
            mockEditionRepository.startActionEdition(action)
        }
    }

    @Test
    fun `event toggles edition is not started for another action type`() {
        val action = pause(1L, "a")
        createViewModel(event(actions = listOf(action)))

        assertNull(viewModel.startEventTogglesEdition(action.id))
        verify(exactly = 0) { mockEditionRepository.startEventEdition(any()) }
        verify(exactly = 0) { mockEditionRepository.startActionEdition(any()) }
    }

    @Test
    fun `event toggles edition is not started for an unknown action`() {
        createViewModel(event(actions = listOf(toggleEvent(1L))))

        assertNull(viewModel.startEventTogglesEdition(Identifier(databaseId = 42L)))
        verify(exactly = 0) { mockEditionRepository.startEventEdition(any()) }
    }

    @Test
    fun `cancelling the event toggles edition stops the action and event editions`() {
        createViewModel(event(actions = listOf(toggleEvent(1L))))

        viewModel.cancelEventTogglesEdition()

        verifyOrder {
            mockEditionRepository.stopActionEdition()
            mockEditionRepository.stopEventEdition()
        }
    }

    @Test
    fun `event toggles replacement stops the editions and fixes the event`() = runTest {
        val action = toggleEvent(1L)
        val toggles = listOf(EventToggle(Identifier(databaseId = 5L), action.id, ToggleTarget.EVENT, EVENT_ID, ToggleEvent.ToggleType.ENABLE))
        val fixed = action.copy(eventToggles = toggles)
        missingReferences[action] = listOf(EVENT_TOGGLE_REF)
        every { mockReplaceEventToggle(action, toggles) } returns fixed
        createViewModel(event(actions = listOf(action)))
        collectUiState()

        viewModel.startEventTogglesEdition(action.id)
        viewModel.updateEventToggles(action.id, toggles)

        verifyOrder {
            mockEditionRepository.startEventEdition(any())
            mockEditionRepository.startActionEdition(action)
            mockEditionRepository.stopActionEdition()
            mockEditionRepository.stopEventEdition()
        }
        assertEquals(listOf(actionItem(fixed)), uiState().items)
        assertEquals(listOf(fixed), viewModel.getFixedEventToCopy().actions)
    }

    private fun createViewModel(event: Event) {
        viewModel = FixEventChildrenCopyViewModel(
            destination = FixEventChildrenCopyDestination(
                resultingEventList = resultingEvents,
                eventToCopy = event,
                onFixConfirmed = {},
            ),
            getFixActionCopyItem = mockGetFixActionCopyItem,
            getFixConditionCopyItem = mockGetFixConditionCopyItem,
            replaceMissingCounterReferenceUseCase = mockReplaceCounter,
            replaceMissingEventToggleReferenceUseCase = mockReplaceEventToggle,
            replaceMissingScreenConditionReferenceUseCase = mockReplaceScreenCondition,
            editionRepository = mockEditionRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): FixEventChildrenCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun event(
        conditions: List<Condition> = emptyList(),
        actions: List<Action> = emptyList(),
    ): Event =
        Event(
            id = EVENT_ID,
            groupId = GROUP_ID,
            name = "event",
            enabledOnStart = true,
            actions = actions,
            conditions = conditions,
            executionFlow = EventExecutionFlow.BREAK_FRAME,
            cooldownMs = 0,
            priority = 0,
        )

    private fun timer(id: Long, name: String): TriggerCondition.OnTimerReached =
        TriggerCondition.OnTimerReached(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = name,
            priority = 0,
            durationMs = 500L,
            restartWhenReached = false,
        )

    private fun pause(id: Long, name: String): Pause =
        Pause(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = name,
            priority = 0,
            pauseDuration = 500L,
        )

    private fun toggleEvent(id: Long): ToggleEvent =
        ToggleEvent(
            id = Identifier(databaseId = id),
            eventId = EVENT_ID,
            name = "toggle",
            priority = 0,
        )

    private fun actionItemOf(action: Action): FixActionCopyItem {
        val missing = missingReferences[action] ?: emptyList()
        return FixActionCopyItem(
            uiAction = ActionUiItem(
                id = action.id,
                icon = 0,
                name = action.name.orEmpty(),
                description = "",
                isInError = missing.isNotEmpty(),
            ),
            missingReferences = missing,
        )
    }

    private fun conditionItemOf(condition: Condition): FixConditionCopyItem =
        FixConditionCopyItem(
            id = condition.id,
            icon = 0,
            name = condition.name,
            missingReferences = missingReferences[condition] ?: emptyList(),
        )

    private fun actionItem(action: Action): FixEventChildCopyItem.Action =
        FixEventChildCopyItem.Action(actionItemOf(action))

    private fun conditionItem(condition: Condition): FixEventChildCopyItem.Condition =
        FixEventChildCopyItem.Condition(conditionItemOf(condition))
}

private val GROUP_ID = Identifier(databaseId = 1L)
private val EVENT_ID = Identifier(databaseId = 10L)
private val COUNTER_REF = MissingCopyReference.CounterReference(name = "counter")
private val EVENT_TOGGLE_REF = MissingCopyReference.EventToggleReference(name = "event")
private val SCREEN_CONDITION_REF = MissingCopyReference.ScreenConditionReference(
    name = "condition",
    conditionId = Identifier(databaseId = 20L),
)
