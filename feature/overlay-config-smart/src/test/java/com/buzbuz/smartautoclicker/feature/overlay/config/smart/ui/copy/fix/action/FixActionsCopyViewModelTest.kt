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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.fix.action

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ItemWithMissingReferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.MissingCopyReference
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.GetActionMissingReferencesUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingCounterReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingEventToggleReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.references.ReplaceMissingScreenConditionReferenceUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetFixActionCopyItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase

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
class FixActionsCopyViewModelTest {

    /** Missing references returned for each action, none for the actions that are not in it. */
    private val missingReferences = mutableMapOf<Action, List<MissingCopyReference>>()

    private val mockGetActionMissingReferences: GetActionMissingReferencesUseCase = mockk()
    private val mockGetActionUiItem: GetActionUiItemUseCase = mockk()
    private val mockReplaceCounter: ReplaceMissingCounterReferenceUseCase = mockk()
    private val mockReplaceEventToggle: ReplaceMissingEventToggleReferenceUseCase = mockk()
    private val mockReplaceScreenCondition: ReplaceMissingScreenConditionReferenceUseCase = mockk()
    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private val editedEvent: Event = mockk()

    private lateinit var viewModel: FixActionsCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        coEvery { mockGetActionMissingReferences(any(), any()) } answers {
            val action = firstArg<Action>()
            ItemWithMissingReferences.ActionItem(action, missingReferences[action] ?: emptyList())
        }
        every { mockGetActionUiItem(any(), any(), any()) } answers { uiItemOf(firstArg(), thirdArg()) }
        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionState.getEditedEvent() } returns editedEvent
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null until collected`() {
        createViewModel(pause(1L, "a"))

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `actions are displayed in their copy order`() = runTest {
        createViewModel(pause(2L, "b"), pause(1L, "a"))
        collectUiState()

        assertEquals(
            listOf(fixItem(pause(2L, "b")), fixItem(pause(1L, "a"))),
            uiState().items,
        )
    }

    @Test
    fun `actions with missing references are in error and can't be copied`() = runTest {
        val action = pause(1L, "a")
        missingReferences[action] = listOf(COUNTER_REF)
        createViewModel(action, pause(2L, "b"))
        collectUiState()

        assertEquals(
            listOf(fixItem(action, listOf(COUNTER_REF)), fixItem(pause(2L, "b"))),
            uiState().items,
        )
        assertFalse(uiState().items[0].isValidForCopy)
        assertTrue(uiState().items[1].isValidForCopy)
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `actions without missing references can be copied`() = runTest {
        createViewModel(pause(1L, "a"), pause(2L, "b"))
        collectUiState()

        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `references are resolved against the edited event`() = runTest {
        val action = pause(1L, "a")
        createViewModel(action)
        collectUiState()

        coVerify { mockGetActionMissingReferences(action, listOf(editedEvent)) }
    }

    @Test
    fun `references are resolved against no events without edited event`() = runTest {
        every { mockEditionState.getEditedEvent() } returns null
        val action = pause(1L, "a")
        createViewModel(action)
        collectUiState()

        coVerify { mockGetActionMissingReferences(action, emptyList()) }
    }

    @Test
    fun `counter replacement fixes the action`() = runTest {
        val action = pause(1L, "a")
        val fixed = pause(1L, "fixed")
        missingReferences[action] = listOf(COUNTER_REF)
        every { mockReplaceCounter(action, COUNTER_REF, "counter") } returns fixed
        createViewModel(action, pause(2L, "b"))
        collectUiState()

        viewModel.updateCounter(action.id, COUNTER_REF, "counter")

        assertEquals(listOf(fixItem(fixed), fixItem(pause(2L, "b"))), uiState().items)
        assertTrue(uiState().canBeCopied)
        assertEquals(listOf(fixed, pause(2L, "b")), viewModel.getFixedActionsToCopy())
    }

    @Test
    fun `failed counter replacement keeps the action`() = runTest {
        val action = pause(1L, "a")
        missingReferences[action] = listOf(COUNTER_REF)
        every { mockReplaceCounter(action, COUNTER_REF, "counter") } returns null
        createViewModel(action)
        collectUiState()

        viewModel.updateCounter(action.id, COUNTER_REF, "counter")

        assertEquals(listOf(action), viewModel.getFixedActionsToCopy())
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `replacement of an unknown action is ignored`() = runTest {
        val action = pause(1L, "a")
        createViewModel(action)

        viewModel.updateCounter(Identifier(databaseId = 42L), COUNTER_REF, "counter")

        verify(exactly = 0) { mockReplaceCounter(any<Action>(), any(), any()) }
        assertEquals(listOf(action), viewModel.getFixedActionsToCopy())
    }

    @Test
    fun `screen condition replacement fixes the action`() = runTest {
        val action = pause(1L, "a")
        val fixed = pause(1L, "fixed")
        val replacement: ScreenCondition = mockk()
        missingReferences[action] = listOf(SCREEN_CONDITION_REF)
        every { mockReplaceScreenCondition(action, SCREEN_CONDITION_REF, replacement) } returns fixed
        createViewModel(action)
        collectUiState()

        viewModel.updateScreenCondition(action.id, SCREEN_CONDITION_REF, replacement)

        assertEquals(listOf(fixItem(fixed)), uiState().items)
        assertEquals(listOf(fixed), viewModel.getFixedActionsToCopy())
    }

    @Test
    fun `screen condition candidates are the edited event ones`() {
        val conditions: List<ScreenCondition> = listOf(mockk(), mockk())
        every { mockEditionState.getEditedEventScreenConditions() } returns conditions
        createViewModel(pause(1L, "a"))

        assertEquals(conditions, viewModel.getScreenConditionReplacementCandidates())
    }

    @Test
    fun `no screen condition candidates without edited screen event`() {
        every { mockEditionState.getEditedEventScreenConditions() } returns null
        createViewModel(pause(1L, "a"))

        assertTrue(viewModel.getScreenConditionReplacementCandidates().isEmpty())
    }

    @Test
    fun `scenario groups are the edited ones`() {
        val groups: List<EventGroup> = listOf(mockk(), mockk())
        every { mockEditionState.getAllEditedEventGroups() } returns groups
        createViewModel(pause(1L, "a"))

        assertEquals(groups, viewModel.getScenarioGroups())
    }

    @Test
    fun `scenario events are the edited ones`() {
        val events: List<Event> = listOf(mockk(), mockk())
        every { mockEditionState.getAllEditedEvents() } returns events
        createViewModel(pause(1L, "a"))

        assertEquals(events, viewModel.getScenarioEvents())
    }

    @Test
    fun `event toggles edition starts the toggle event action edition`() {
        val action = toggleEvent(1L)
        createViewModel(action)

        assertSame(action, viewModel.startEventTogglesEdition(action.id))
        verify { mockEditionRepository.startActionEdition(action) }
    }

    @Test
    fun `event toggles edition is not started for another action type`() {
        val action = pause(1L, "a")
        createViewModel(action)

        assertNull(viewModel.startEventTogglesEdition(action.id))
        verify(exactly = 0) { mockEditionRepository.startActionEdition(any()) }
    }

    @Test
    fun `event toggles edition is not started for an unknown action`() {
        createViewModel(toggleEvent(1L))

        assertNull(viewModel.startEventTogglesEdition(Identifier(databaseId = 42L)))
        verify(exactly = 0) { mockEditionRepository.startActionEdition(any()) }
    }

    @Test
    fun `cancelling the event toggles edition stops the action edition`() {
        createViewModel(toggleEvent(1L))

        viewModel.cancelEventTogglesEdition()

        verify { mockEditionRepository.stopActionEdition() }
    }

    @Test
    fun `event toggles replacement stops the action edition and fixes the action`() = runTest {
        val action = toggleEvent(1L)
        val toggles = listOf(EventToggle(Identifier(databaseId = 5L), action.id, ToggleTarget.EVENT, EVENT_ID, ToggleEvent.ToggleType.ENABLE))
        val fixed = action.copy(eventToggles = toggles)
        missingReferences[action] = listOf(EVENT_TOGGLE_REF)
        every { mockReplaceEventToggle(action, toggles) } returns fixed
        createViewModel(action)
        collectUiState()

        viewModel.startEventTogglesEdition(action.id)
        viewModel.updateEventToggles(action.id, toggles)

        verifyOrder {
            mockEditionRepository.startActionEdition(action)
            mockEditionRepository.stopActionEdition()
        }
        assertEquals(listOf(fixItem(fixed)), uiState().items)
        assertEquals(listOf(fixed), viewModel.getFixedActionsToCopy())
    }

    private fun createViewModel(vararg actions: Action) {
        viewModel = FixActionsCopyViewModel(
            destination = FixActionsCopyDestination(actionsToCopy = actions.toList(), onFixConfirmed = {}),
            getFixActionCopyItem = GetFixActionCopyItemUseCase(mockGetActionMissingReferences, mockGetActionUiItem),
            replaceMissingCounterReferenceUseCase = mockReplaceCounter,
            replaceMissingEventToggleReferenceUseCase = mockReplaceEventToggle,
            replaceMissingScreenConditionReferenceUseCase = mockReplaceScreenCondition,
            editionRepository = mockEditionRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): FixActionsCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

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

    private fun uiItemOf(action: Action, isInError: Boolean): ActionUiItem =
        ActionUiItem(
            id = action.id,
            icon = 0,
            name = action.name.orEmpty(),
            description = "",
            isInError = isInError,
        )

    private fun fixItem(action: Action, missing: List<MissingCopyReference> = emptyList()): FixActionCopyItem =
        FixActionCopyItem(uiAction = uiItemOf(action, isInError = missing.isNotEmpty()), missingReferences = missing)
}

private val EVENT_ID = Identifier(databaseId = 10L)
private val COUNTER_REF = MissingCopyReference.CounterReference(name = "counter")
private val EVENT_TOGGLE_REF = MissingCopyReference.EventToggleReference(name = "event")
private val SCREEN_CONDITION_REF = MissingCopyReference.ScreenConditionReference(
    name = "condition",
    conditionId = Identifier(databaseId = 20L),
)
