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
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.SystemAction
import com.buzbuz.smartautoclicker.core.domain.model.action.ToggleEvent
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.EventToggle
import com.buzbuz.smartautoclicker.core.domain.model.action.toggleevent.ToggleTarget
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.ScenarioEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.data.events.EventsEditor
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.IEditionState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.testEvent

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ToggleEventViewModelTest {

    private val editedActionStateFlow =
        MutableStateFlow(EditedElementState<Action>(null, hasChanged = false, canBeSaved = false))
    private val allEditedEventGroupsFlow = MutableStateFlow<List<EventGroup>>(emptyList())
    private val allEditedEventsFlow = MutableStateFlow<List<Event>>(emptyList())

    private val mockEditionState: IEditionState = mockk(relaxed = true)
    private val mockScenarioEditor: ScenarioEditor = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ToggleEventViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockEditionRepository.editionState } returns mockEditionState
        every { mockEditionRepository.isEditingAction } returns flowOf(true)
        every { mockEditionState.editedActionState } returns editedActionStateFlow
        every { mockEditionState.allEditedEventGroupsFlow } returns allEditedEventGroupsFlow
        every { mockEditionState.allEditedEventsFlow } returns allEditedEventsFlow
        every { mockEditionState.getEditedAction<Action>() } answers { editedActionStateFlow.value.value }
        every { mockEditionRepository.updateEditedAction(any()) } answers {
            editedActionStateFlow.value = EditedElementState(firstArg(), hasChanged = true, canBeSaved = true)
        }

        // The builder generates the identifiers of the new toggles, it can't be mocked.
        val editedAction: Action = mockk { every { id } returns ACTION_ID }
        val eventsEditor: EventsEditor = mockk(relaxed = true) {
            every { actionsEditor.editedItem } returns MutableStateFlow(editedAction)
        }
        every { mockScenarioEditor.currentEventEditor } returns MutableStateFlow(eventsEditor)
        every { mockEditionRepository.editedItemsBuilder } returns EditedItemsBuilder(
            displayConfigManager = mockk(relaxed = true),
            bitmapRepository = mockk(relaxed = true),
            thirdPartyRepository = mockk(relaxed = true),
            editor = mockScenarioEditor,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while no action is edited`() = runTest {
        createViewModel(editedAction = null)
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `ui state is null when the edited action is not a toggle event`() = runTest {
        createViewModel(systemAction())
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `groups are displayed with their events and picks`() = runTest {
        mockScenario()
        createViewModel(
            toggleEvent(
                eventToggles = listOf(
                    groupToggle(GROUP_1, ToggleEvent.ToggleType.DISABLE),
                    eventToggle(EVENT_2_A, ToggleEvent.ToggleType.ENABLE),
                    eventToggle(EVENT_2_B, ToggleEvent.ToggleType.TOGGLE),
                ),
            ),
            canBeSaved = true,
        )
        collectUiState()

        val groups = uiState().groups
        assertEquals(listOf(GROUP_1, GROUP_2), groups.map { it.groupId })
        assertEquals(ToggleEvent.ToggleType.DISABLE, groups[0].toggleType)
        assertNull(groups[1].toggleType)
        assertEquals(listOf(EVENT_1_A), groups[0].events.map { it.eventId })
        assertEquals(
            listOf(ToggleEvent.ToggleType.ENABLE, ToggleEvent.ToggleType.TOGGLE),
            groups[1].events.map { it.toggleType },
        )
        assertEquals(3, uiState().changesCount)
        assertTrue(uiState().canBeSaved)
        assertFalse(uiState().isListLocked)
    }

    @Test
    fun `groups are collapsed by default`() = runTest {
        mockScenario()
        createViewModel(toggleEvent())
        collectUiState()

        assertTrue(uiState().groups.none { it.isExpanded })
    }

    @Test
    fun `single group is expanded by default`() = runTest {
        allEditedEventGroupsFlow.value = listOf(eventGroup(GROUP_1))
        allEditedEventsFlow.value = listOf(testEvent(id = EVENT_1_A, groupId = GROUP_1))
        createViewModel(toggleEvent())
        collectUiState()

        assertTrue(uiState().groups.single().isExpanded)
    }

    @Test
    fun `group is expanded and collapsed`() = runTest {
        mockScenario()
        createViewModel(toggleEvent())
        collectUiState()

        viewModel.setGroupExpanded(GROUP_2, expanded = true)
        assertEquals(listOf(false, true), uiState().groups.map { it.isExpanded })

        viewModel.setGroupExpanded(GROUP_2, expanded = false)
        assertEquals(listOf(false, false), uiState().groups.map { it.isExpanded })
    }

    @Test
    fun `collapsed group counts its hidden changed events`() = runTest {
        mockScenario()
        createViewModel(
            toggleEvent(
                eventToggles = listOf(
                    groupToggle(GROUP_2, ToggleEvent.ToggleType.ENABLE),
                    eventToggle(EVENT_2_A, ToggleEvent.ToggleType.ENABLE),
                ),
            ),
        )
        collectUiState()

        assertEquals(1, uiState().groups[1].hiddenChangesCount)

        viewModel.setGroupExpanded(GROUP_2, expanded = true)

        assertEquals(0, uiState().groups[1].hiddenChangesCount)
    }

    @Test
    fun `toggle all locks the list and displays its type on every row`() = runTest {
        mockScenario()
        createViewModel(
            toggleEvent(
                toggleAll = true,
                toggleAllType = ToggleEvent.ToggleType.ENABLE,
                eventToggles = listOf(eventToggle(EVENT_2_A, ToggleEvent.ToggleType.DISABLE)),
            ),
        )
        collectUiState()

        assertTrue(uiState().isListLocked)
        assertEquals(ToggleEvent.ToggleType.ENABLE, uiState().toggleAllType)
        uiState().groups.forEach { group ->
            assertEquals(ToggleEvent.ToggleType.ENABLE, group.toggleType)
            assertEquals(0, group.hiddenChangesCount)
            group.events.forEach { event -> assertEquals(ToggleEvent.ToggleType.ENABLE, event.toggleType) }
        }
    }

    @Test
    fun `toggle all type is ignored when toggle all is not set`() = runTest {
        mockScenario()
        createViewModel(toggleEvent(toggleAll = false, toggleAllType = ToggleEvent.ToggleType.ENABLE))
        collectUiState()

        assertNull(uiState().toggleAllType)
        assertFalse(uiState().isListLocked)
    }

    @Test
    fun `action without any change can't be saved`() = runTest {
        mockScenario()
        createViewModel(toggleEvent(), canBeSaved = true)
        collectUiState()

        assertEquals(0, uiState().changesCount)
        assertFalse(uiState().canBeSaved)
    }

    @Test
    fun `action with toggle all can be saved without picks`() = runTest {
        mockScenario()
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.TOGGLE), canBeSaved = true)
        collectUiState()

        assertTrue(uiState().canBeSaved)
    }

    @Test
    fun `toggles targeting removed groups or events are not counted`() = runTest {
        mockScenario()
        createViewModel(
            toggleEvent(
                eventToggles = listOf(
                    groupToggle(Identifier(id = 99L), ToggleEvent.ToggleType.ENABLE),
                    eventToggle(Identifier(id = 98L), ToggleEvent.ToggleType.ENABLE),
                ),
            ),
            canBeSaved = true,
        )
        collectUiState()

        assertEquals(0, uiState().changesCount)
        assertFalse(uiState().canBeSaved)
    }

    @Test
    fun `event and group with the same identifier value are picked independently`() = runTest {
        val sharedId = Identifier(id = 7L)
        allEditedEventGroupsFlow.value = listOf(eventGroup(sharedId))
        allEditedEventsFlow.value = listOf(testEvent(id = sharedId, groupId = sharedId))
        createViewModel(toggleEvent(eventToggles = listOf(groupToggle(sharedId, ToggleEvent.ToggleType.DISABLE))))
        collectUiState()

        val group = uiState().groups.single()
        assertEquals(ToggleEvent.ToggleType.DISABLE, group.toggleType)
        assertNull(group.events.single().toggleType)
    }

    @Test
    fun `null name is displayed empty and in error`() = runTest {
        createViewModel(toggleEvent().copy(name = null))
        collectUiState()

        assertEquals("", uiState().name)
        assertTrue(uiState().nameError)
    }

    @Test
    fun `name is updated`() = runTest {
        createViewModel(toggleEvent())

        viewModel.setName("New name")

        assertEquals("New name", editedAction().name)
    }

    @Test
    fun `toggle all type is set and picks are kept`() = runTest {
        val toggles = listOf(eventToggle(EVENT_1_A, ToggleEvent.ToggleType.DISABLE))
        createViewModel(toggleEvent(eventToggles = toggles))
        collectUiState()

        viewModel.setToggleAllType(ToggleEvent.ToggleType.TOGGLE)

        assertTrue(editedAction().toggleAll)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, editedAction().toggleAllType)
        assertEquals(toggles, editedAction().eventToggles)
        assertEquals(ToggleEvent.ToggleType.TOGGLE, uiState().toggleAllType)
    }

    @Test
    fun `toggle all is removed with a null type`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))

        viewModel.setToggleAllType(null)

        assertFalse(editedAction().toggleAll)
        assertNull(editedAction().toggleAllType)
    }

    @Test
    fun `same toggle all type does not modify the action`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))

        viewModel.setToggleAllType(ToggleEvent.ToggleType.ENABLE)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
        assertFalse(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `event pick creates an event toggle`() = runTest {
        createViewModel(toggleEvent())

        viewModel.setEventToggleType(EVENT_1_A, ToggleEvent.ToggleType.ENABLE)

        val toggle = editedAction().eventToggles.single()
        assertEquals(ToggleTarget.EVENT, toggle.toggleTarget)
        assertEquals(EVENT_1_A, toggle.toggleTargetId)
        assertEquals(ToggleEvent.ToggleType.ENABLE, toggle.toggleType)
        assertEquals(ACTION_ID, toggle.actionId)
    }

    @Test
    fun `group pick creates a group toggle without changing its events`() = runTest {
        mockScenario()
        createViewModel(toggleEvent())

        viewModel.setGroupToggleType(GROUP_1, ToggleEvent.ToggleType.DISABLE)

        val toggle = editedAction().eventToggles.single()
        assertEquals(ToggleTarget.EVENT_GROUP, toggle.toggleTarget)
        assertEquals(GROUP_1, toggle.toggleTargetId)
        assertEquals(ToggleEvent.ToggleType.DISABLE, toggle.toggleType)
    }

    @Test
    fun `changing a pick keeps the existing toggle`() = runTest {
        val existing = groupToggle(GROUP_1, ToggleEvent.ToggleType.ENABLE)
        createViewModel(toggleEvent(eventToggles = listOf(existing)))

        viewModel.setGroupToggleType(GROUP_1, ToggleEvent.ToggleType.TOGGLE)

        assertEquals(listOf(existing.copy(toggleType = ToggleEvent.ToggleType.TOGGLE)), editedAction().eventToggles)
    }

    @Test
    fun `clearing a pick removes only its toggle`() = runTest {
        val sharedId = Identifier(id = 7L)
        val groupToggle = groupToggle(sharedId, ToggleEvent.ToggleType.ENABLE)
        val eventToggle = eventToggle(sharedId, ToggleEvent.ToggleType.ENABLE)
        createViewModel(toggleEvent(eventToggles = listOf(groupToggle, eventToggle)))

        viewModel.setEventToggleType(sharedId, null)

        assertEquals(listOf(groupToggle), editedAction().eventToggles)
    }

    @Test
    fun `clearing a missing pick does not modify the action`() = runTest {
        createViewModel(toggleEvent())

        viewModel.setEventToggleType(EVENT_1_A, null)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `picks are ignored while the list is locked`() = runTest {
        createViewModel(toggleEvent(toggleAll = true, toggleAllType = ToggleEvent.ToggleType.ENABLE))

        viewModel.setEventToggleType(EVENT_1_A, ToggleEvent.ToggleType.DISABLE)
        viewModel.setGroupToggleType(GROUP_1, ToggleEvent.ToggleType.DISABLE)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `new picks get distinct identifiers`() = runTest {
        createViewModel(toggleEvent())

        viewModel.setEventToggleType(EVENT_1_A, ToggleEvent.ToggleType.ENABLE)
        viewModel.setGroupToggleType(GROUP_1, ToggleEvent.ToggleType.ENABLE)

        val (first, second) = editedAction().eventToggles
        assertNotEquals(first.id, second.id)
    }

    @Test
    fun `toggle event fields are not set on another action type`() = runTest {
        createViewModel(systemAction())

        viewModel.setToggleAllType(ToggleEvent.ToggleType.ENABLE)
        viewModel.setEventToggleType(EVENT_1_A, ToggleEvent.ToggleType.ENABLE)
        viewModel.setGroupToggleType(GROUP_1, ToggleEvent.ToggleType.ENABLE)

        verify(exactly = 0) { mockEditionRepository.updateEditedAction(any()) }
    }

    @Test
    fun `unsaved modifications are detected`() = runTest {
        createViewModel(toggleEvent())
        assertFalse(viewModel.hasUnsavedModifications())

        viewModel.setToggleAllType(ToggleEvent.ToggleType.DISABLE)

        assertTrue(viewModel.hasUnsavedModifications())
    }

    @Test
    fun `save, delete and discard end the action edition`() = runTest {
        createViewModel(toggleEvent())

        viewModel.saveAction()
        verify { mockEditionRepository.upsertEditedAction() }

        viewModel.deleteAction()
        verify { mockEditionRepository.deleteEditedAction() }

        viewModel.discardAction()
        verify { mockEditionRepository.stopActionEdition() }
    }

    private fun createViewModel(editedAction: Action?, canBeSaved: Boolean = false) {
        editedActionStateFlow.value = EditedElementState(editedAction, hasChanged = false, canBeSaved = canBeSaved)
        viewModel = ToggleEventViewModel(
            editAction = EditActionUseCase(mockEditionRepository),
            editionRepository = mockEditionRepository,
        )
    }

    /** Group 1 contains one event, group 2 contains two. */
    private fun mockScenario() {
        allEditedEventGroupsFlow.value = listOf(eventGroup(GROUP_1), eventGroup(GROUP_2))
        allEditedEventsFlow.value = listOf(
            testEvent(id = EVENT_1_A, groupId = GROUP_1),
            testEvent(id = EVENT_2_A, groupId = GROUP_2),
            testEvent(id = EVENT_2_B, groupId = GROUP_2),
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ToggleEventUiState =
        checkNotNull(viewModel.uiState.value)

    private fun editedAction(): ToggleEvent =
        editedActionStateFlow.value.value as ToggleEvent

    private fun toggleEvent(
        toggleAll: Boolean = false,
        toggleAllType: ToggleEvent.ToggleType? = null,
        eventToggles: List<EventToggle> = emptyList(),
    ) = ToggleEvent(
        id = ACTION_ID,
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        toggleAll = toggleAll,
        toggleAllType = toggleAllType,
        eventToggles = eventToggles,
    )

    private fun eventToggle(targetId: Identifier, type: ToggleEvent.ToggleType) =
        toggle(ToggleTarget.EVENT, targetId, type)

    private fun groupToggle(targetId: Identifier, type: ToggleEvent.ToggleType) =
        toggle(ToggleTarget.EVENT_GROUP, targetId, type)

    private fun toggle(target: ToggleTarget, targetId: Identifier, type: ToggleEvent.ToggleType) = EventToggle(
        id = Identifier(databaseId = targetId.databaseId + if (target == ToggleTarget.EVENT) 100L else 200L),
        actionId = ACTION_ID,
        toggleTarget = target,
        toggleTargetId = targetId,
        toggleType = type,
    )

    private fun eventGroup(id: Identifier) = EventGroup(
        id = id,
        scenarioId = Identifier(id = 1L),
        name = "Group ${id.databaseId}",
        enabledOnStart = true,
        priority = 0,
        events = emptyList(),
    )

    private fun systemAction() = SystemAction(
        id = Identifier(id = 3L),
        eventId = EVENT_ID,
        name = ACTION_NAME,
        priority = 0,
        type = SystemAction.Type.BACK,
    )
}

private val ACTION_ID = Identifier(id = 1L)
private val EVENT_ID = Identifier(id = 2L)
private val GROUP_1 = Identifier(id = 10L)
private val GROUP_2 = Identifier(id = 11L)
private val EVENT_1_A = Identifier(id = 20L)
private val EVENT_2_A = Identifier(id = 21L)
private val EVENT_2_B = Identifier(id = 22L)
private const val ACTION_NAME = "Action"
