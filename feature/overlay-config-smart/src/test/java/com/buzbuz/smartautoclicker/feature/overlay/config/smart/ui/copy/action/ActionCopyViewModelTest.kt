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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.action

import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Pause
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetActionsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ActionsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsActionRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.action.ActionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionUiItemUseCase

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
class ActionCopyViewModelTest {

    private val actionsFlow = MutableStateFlow<ActionsForCopy?>(null)

    private val mockGetActionsForCopyUseCase: GetActionsForCopyUseCase = mockk()
    private val mockGetActionUiItem: GetActionUiItemUseCase = mockk()
    private val mockIsActionRelatedToUnreachableItemUseCase: IsActionRelatedToUnreachableItemUseCase = mockk()
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ActionCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetActionsForCopyUseCase() } returns actionsFlow.filterNotNull()
        every { mockGetActionUiItem(any(), any(), any()) } answers { uiItemOf(firstArg()) }
        every { mockIsActionRelatedToUnreachableItemUseCase(any(), any()) } returns false
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditedItemsBuilder.createNewActionFrom(any(), any()) } answers {
            firstArg<Pause>().copy(id = copyId(firstArg<Pause>().id))
        }

        viewModel = ActionCopyViewModel(
            getActionsForCopyUseCase = mockGetActionsForCopyUseCase,
            getCopyListEntries = GetCopyListEntriesUseCase(),
            getActionUiItem = mockGetActionUiItem,
            isActionRelatedToUnreachableItemUseCase = mockIsActionRelatedToUnreachableItemUseCase,
            editionRepository = mockEditionRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is null while loading`() = runTest {
        collectUiState()

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `no actions displays an empty list`() = runTest {
        collectUiState()
        setActions()

        assertTrue(uiState().items.isEmpty())
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `actions are displayed by sections, sorted by name`() = runTest {
        collectUiState()
        setActions(
            thisEvent = listOf(pause(1L, "b"), pause(2L, "a")),
            thisScenario = listOf(pause(3L, "d"), pause(4L, "c")),
            otherScenario = listOf(pause(5L, "f"), pause(6L, "e")),
        )

        assertEquals(
            listOf(
                ActionCopyItem.HeaderItem(R.string.list_header_copy_action_this),
                actionItem(2L, "a"),
                actionItem(1L, "b"),
                ActionCopyItem.HeaderItem(R.string.list_header_copy_action_this_scenario),
                actionItem(4L, "c"),
                actionItem(3L, "d"),
                ActionCopyItem.HeaderItem(R.string.list_header_copy_action_all),
                actionItem(6L, "e"),
                actionItem(5L, "f"),
            ),
            uiState().items,
        )
    }

    @Test
    fun `sections without actions are not displayed`() = runTest {
        collectUiState()
        setActions(thisScenario = listOf(pause(1L, "a")))

        assertEquals(
            listOf(ActionCopyItem.HeaderItem(R.string.list_header_copy_action_this_scenario), actionItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `actions are displayed without their parent event`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        verify { mockGetActionUiItem(pause(1L, "a"), null, any()) }
    }

    @Test
    fun `search displays the matching actions without sections`() = runTest {
        collectUiState()
        setActions(
            thisEvent = listOf(pause(1L, "Click ad"), pause(2L, "Wait")),
            otherScenario = listOf(pause(3L, "Ad skip")),
        )

        viewModel.updateSearchQuery("ad")

        assertEquals(listOf(actionItem(1L, "Click ad"), actionItem(3L, "Ad skip")), uiState().items)
    }

    @Test
    fun `clearing the search displays the sections again`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        viewModel.updateSearchQuery("z")
        viewModel.updateSearchQuery("")

        assertEquals(
            listOf(ActionCopyItem.HeaderItem(R.string.list_header_copy_action_this), actionItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `toggling an action checks it and allows the copy`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        viewModel.toggleCheckedForCopy(actionId(1L))

        assertEquals(actionItem(1L, "a", checked = true), uiState().items[1])
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `toggling a checked action unchecks it`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        viewModel.toggleCheckedForCopy(actionId(1L))
        viewModel.toggleCheckedForCopy(actionId(1L))

        assertEquals(actionItem(1L, "a", checked = false), uiState().items[1])
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `copy is allowed when a checked action is hidden by the search`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        viewModel.toggleCheckedForCopy(actionId(1L))
        viewModel.updateSearchQuery("z")

        assertTrue(uiState().items.isEmpty())
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `copy is not allowed when the checked action is no longer available`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        viewModel.toggleCheckedForCopy(actionId(1L))
        setActions(thisEvent = listOf(pause(2L, "b")))

        assertFalse(uiState().canBeCopied)
        assertTrue(viewModel.getActionsCopy().isEmpty())
    }

    @Test
    fun `actions copy contains a copy of the checked actions, in the displayed order`() = runTest {
        collectUiState()
        setActions(
            thisEvent = listOf(pause(1L, "b"), pause(2L, "a")),
            otherScenario = listOf(pause(3L, "c")),
        )

        viewModel.toggleCheckedForCopy(actionId(3L))
        viewModel.toggleCheckedForCopy(actionId(1L))
        viewModel.toggleCheckedForCopy(actionId(2L))

        assertEquals(
            listOf(
                pause(2L, "a").copy(id = copyId(actionId(2L))),
                pause(1L, "b").copy(id = copyId(actionId(1L))),
                pause(3L, "c").copy(id = copyId(actionId(3L))),
            ),
            viewModel.getActionsCopy(),
        )
    }

    @Test
    fun `actions copy contains the checked actions hidden by the search`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a"), pause(2L, "b")))

        viewModel.toggleCheckedForCopy(actionId(1L))
        viewModel.toggleCheckedForCopy(actionId(2L))
        viewModel.updateSearchQuery("b")

        assertEquals(listOf(copyId(actionId(1L)), copyId(actionId(2L))), viewModel.getActionsCopy().map { it.id })
    }

    @Test
    fun `actions copy is empty when no actions are checked`() = runTest {
        collectUiState()
        setActions(thisEvent = listOf(pause(1L, "a")))

        assertTrue(viewModel.getActionsCopy().isEmpty())
    }

    @Test
    fun `user is warned when a copied action is related to an unreachable item`() {
        val copies = listOf(pause(1L, "a"), pause(2L, "b"))
        every { mockIsActionRelatedToUnreachableItemUseCase(copies[1], any()) } returns true

        assertTrue(viewModel.actionsCopyShouldWarnUser(copies))
    }

    @Test
    fun `user is not warned when no copied actions are related to an unreachable item`() {
        assertFalse(viewModel.actionsCopyShouldWarnUser(listOf(pause(1L, "a"), pause(2L, "b"))))
    }

    @Test
    fun `saving the copies adds each of them to the edited event`() {
        val copies = listOf(pause(1L, "a"), pause(2L, "b"))

        viewModel.saveCopyActions(copies)

        verifyOrder {
            mockEditionRepository.startActionEdition(copies[0])
            mockEditionRepository.upsertEditedAction()
            mockEditionRepository.startActionEdition(copies[1])
            mockEditionRepository.upsertEditedAction()
        }
    }

    @Test
    fun `saving no copies doesn't touch the edition`() {
        viewModel.saveCopyActions(emptyList())

        verify(exactly = 0) { mockEditionRepository.startActionEdition(any()) }
        verify(exactly = 0) { mockEditionRepository.upsertEditedAction() }
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ActionCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun setActions(
        thisEvent: List<Action> = emptyList(),
        thisScenario: List<Action> = emptyList(),
        otherScenario: List<Action> = emptyList(),
    ) {
        actionsFlow.value = ActionsForCopy(thisEvent, thisScenario, otherScenario)
    }

    private fun actionId(id: Long): Identifier = Identifier(databaseId = id)

    private fun copyId(id: Identifier): Identifier = Identifier(id = id.databaseId + COPY_ID_OFFSET, asTemporary = true)

    private fun pause(id: Long, name: String): Pause =
        Pause(
            id = actionId(id),
            eventId = EVENT_ID,
            name = name,
            priority = 0,
            pauseDuration = 500L,
        )

    private fun uiItemOf(action: Action): ActionUiItem =
        ActionUiItem(
            id = action.id,
            icon = 0,
            name = action.name.orEmpty(),
            description = "",
            isInError = false,
        )

    private fun actionItem(id: Long, name: String, checked: Boolean = false): ActionCopyItem.ActionItem =
        ActionCopyItem.ActionItem(uiAction = uiItemOf(pause(id, name)), checked = checked)
}

private val EVENT_ID = Identifier(databaseId = 10L)
private const val COPY_ID_OFFSET = 1_000L
