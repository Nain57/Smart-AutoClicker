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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.copy.condition

import android.graphics.Bitmap

import com.buzbuz.smartautoclicker.core.base.copy.GetCopyListEntriesUseCase
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditedItemsBuilder
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetScreenConditionsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.GetTriggerConditionsForCopyUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.copy.ConditionsForCopy
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.unreachable.IsConditionRelatedToUnreachableItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetTriggerConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionUiItem
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.ScreenConditionVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.condition.TriggerConditionUiItem

import io.mockk.coEvery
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ConditionCopyViewModelTest {

    private val screenConditionsFlow = MutableStateFlow<ConditionsForCopy<ScreenCondition>?>(null)
    private val triggerConditionsFlow = MutableStateFlow<ConditionsForCopy<TriggerCondition>?>(null)

    private val mockGetScreenConditionsForCopyUseCase: GetScreenConditionsForCopyUseCase = mockk()
    private val mockGetTriggerConditionsForCopyUseCase: GetTriggerConditionsForCopyUseCase = mockk()
    private val mockGetScreenConditionUiItem: GetScreenConditionUiItemUseCase = mockk()
    private val mockGetTriggerConditionUiItem: GetTriggerConditionUiItemUseCase = mockk()
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()
    private val mockIsConditionRelatedToUnreachableItemUseCase: IsConditionRelatedToUnreachableItemUseCase = mockk()
    private val mockEditedItemsBuilder: EditedItemsBuilder = mockk(relaxed = true)
    private val mockEditionRepository: EditionRepository = mockk(relaxed = true)

    private lateinit var viewModel: ConditionCopyViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockGetScreenConditionsForCopyUseCase() } returns screenConditionsFlow.filterNotNull()
        every { mockGetTriggerConditionsForCopyUseCase() } returns triggerConditionsFlow.filterNotNull()
        every { mockGetScreenConditionUiItem(any(), any()) } answers { screenUiItemOf(firstArg()) }
        every { mockGetTriggerConditionUiItem(any(), any()) } answers { triggerUiItemOf(firstArg()) }
        every { mockIsConditionRelatedToUnreachableItemUseCase(any()) } returns false
        every { mockEditionRepository.editedItemsBuilder } returns mockEditedItemsBuilder
        every { mockEditedItemsBuilder.createNewTriggerConditionFrom(any(), any()) } answers {
            firstArg<TriggerCondition.OnTimerReached>().copy(id = copyId(firstArg<TriggerCondition>().id))
        }
        every { mockEditedItemsBuilder.createNewScreenConditionFrom(any(), any()) } answers {
            val condition = firstArg<ScreenCondition>()
            screenCondition(copyId(condition.id), condition.name)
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
    fun `no conditions displays an empty list`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions()

        assertTrue(uiState().items.isEmpty())
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `ui state is null until both screen and trigger conditions are loaded`() = runTest {
        createViewModel()
        collectUiState()
        triggerConditionsFlow.value = ConditionsForCopy(emptyList(), emptyList(), emptyList())

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `screen and trigger conditions are displayed together, sorted by name`() = runTest {
        val condition = screenCondition(conditionId(1L), "b")
        createViewModel()
        collectUiState()
        setScreenConditions(thisEvent = listOf(condition))
        setTriggerConditions(thisEvent = listOf(timer(2L, "c"), timer(3L, "a")))

        assertEquals(
            listOf(
                ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_this),
                triggerItem(3L, "a"),
                ConditionCopyItem.ConditionItem.Screen(uiCondition = screenUiItemOf(condition), checked = false),
                triggerItem(2L, "c"),
            ),
            uiState().items,
        )
    }

    @Test
    fun `conditions are displayed by sections, sorted by name`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(
            thisEvent = listOf(timer(1L, "b"), timer(2L, "a")),
            thisScenario = listOf(timer(3L, "d"), timer(4L, "c")),
            otherScenario = listOf(timer(5L, "f"), timer(6L, "e")),
        )

        assertEquals(
            listOf(
                ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_this),
                triggerItem(2L, "a"),
                triggerItem(1L, "b"),
                ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_this_scenario),
                triggerItem(4L, "c"),
                triggerItem(3L, "d"),
                ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_all),
                triggerItem(6L, "e"),
                triggerItem(5L, "f"),
            ),
            uiState().items,
        )
    }

    @Test
    fun `sections without conditions are not displayed`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(otherScenario = listOf(timer(1L, "a")))

        assertEquals(
            listOf(ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_all), triggerItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `search displays the matching conditions without sections`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(
            thisEvent = listOf(timer(1L, "Reward popup"), timer(2L, "Victory")),
            otherScenario = listOf(timer(3L, "Popup close")),
        )

        viewModel.updateSearchQuery("popup")

        assertEquals(listOf(triggerItem(1L, "Reward popup"), triggerItem(3L, "Popup close")), uiState().items)
    }

    @Test
    fun `clearing the search displays the sections again`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a")))

        viewModel.updateSearchQuery("z")
        viewModel.updateSearchQuery("")

        assertEquals(
            listOf(ConditionCopyItem.HeaderItem(R.string.list_header_copy_conditions_this), triggerItem(1L, "a")),
            uiState().items,
        )
    }

    @Test
    fun `toggling a condition checks it and allows the copy`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a")))

        viewModel.toggleCheckedForCopy(conditionId(1L))

        assertEquals(triggerItem(1L, "a", checked = true), uiState().items[1])
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `toggling a checked condition unchecks it`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a")))

        viewModel.toggleCheckedForCopy(conditionId(1L))
        viewModel.toggleCheckedForCopy(conditionId(1L))

        assertEquals(triggerItem(1L, "a", checked = false), uiState().items[1])
        assertFalse(uiState().canBeCopied)
    }

    @Test
    fun `copy is allowed when a checked condition is hidden by the search`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a")))

        viewModel.toggleCheckedForCopy(conditionId(1L))
        viewModel.updateSearchQuery("z")

        assertTrue(uiState().items.isEmpty())
        assertTrue(uiState().canBeCopied)
    }

    @Test
    fun `copy is not allowed when the checked condition is no longer available`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a")))

        viewModel.toggleCheckedForCopy(conditionId(1L))
        setTriggerConditions(thisEvent = listOf(timer(2L, "b")))

        assertFalse(uiState().canBeCopied)
        assertTrue(viewModel.getConditionsCopy().isEmpty())
    }

    @Test
    fun `conditions copy contains a copy of the checked conditions, in the displayed order`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(
            thisEvent = listOf(timer(1L, "b"), timer(2L, "a")),
            otherScenario = listOf(timer(3L, "c")),
        )

        viewModel.toggleCheckedForCopy(conditionId(3L))
        viewModel.toggleCheckedForCopy(conditionId(1L))
        viewModel.toggleCheckedForCopy(conditionId(2L))

        assertEquals(
            listOf(
                timer(2L, "a").copy(id = copyId(conditionId(2L))),
                timer(1L, "b").copy(id = copyId(conditionId(1L))),
                timer(3L, "c").copy(id = copyId(conditionId(3L))),
            ),
            viewModel.getConditionsCopy(),
        )
    }

    @Test
    fun `screen conditions copy contains a screen condition copy`() = runTest {
        createViewModel()
        collectUiState()
        setScreenConditions(thisEvent = listOf(screenCondition(conditionId(1L), "a")))

        viewModel.toggleCheckedForCopy(conditionId(1L))

        assertEquals(listOf(copyId(conditionId(1L))), viewModel.getConditionsCopy().map { it.id })
        verify(exactly = 0) { mockEditedItemsBuilder.createNewTriggerConditionFrom(any(), any()) }
    }

    @Test
    fun `conditions copy contains the checked conditions hidden by the search`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a"), timer(2L, "b")))

        viewModel.toggleCheckedForCopy(conditionId(1L))
        viewModel.toggleCheckedForCopy(conditionId(2L))
        viewModel.updateSearchQuery("b")

        assertEquals(
            listOf(copyId(conditionId(1L)), copyId(conditionId(2L))),
            viewModel.getConditionsCopy().map { it.id },
        )
    }

    @Test
    fun `conditions copy is empty when no conditions are checked`() = runTest {
        createViewModel()
        collectUiState()
        setTriggerConditions(thisEvent = listOf(timer(1L, "a")))

        assertTrue(viewModel.getConditionsCopy().isEmpty())
    }

    @Test
    fun `condition bitmap is loaded by the use case`() = runTest {
        val condition: ScreenCondition.Image = mockk()
        val bitmap: Bitmap = mockk()
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap
        createViewModel()

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    @Test
    fun `user is warned when a copied condition is related to an unreachable item`() {
        createViewModel()
        val copies = listOf(timer(1L, "a"), timer(2L, "b"))
        every { mockIsConditionRelatedToUnreachableItemUseCase(copies[1]) } returns true

        assertTrue(viewModel.conditionsCopyShouldWarnUser(copies))
    }

    @Test
    fun `user is not warned when no copied conditions are related to an unreachable item`() {
        createViewModel()

        assertFalse(viewModel.conditionsCopyShouldWarnUser(listOf(timer(1L, "a"), timer(2L, "b"))))
    }

    @Test
    fun `saving the copies adds each of them to the edited event`() {
        createViewModel()
        val copies = listOf(timer(1L, "a"), timer(2L, "b"))

        viewModel.saveCopyConditions(copies)

        verifyOrder {
            mockEditionRepository.startConditionEdition(copies[0])
            mockEditionRepository.upsertEditedCondition()
            mockEditionRepository.startConditionEdition(copies[1])
            mockEditionRepository.upsertEditedCondition()
        }
    }

    @Test
    fun `copies are inserted one after the other from the insertion index`() {
        createViewModel()
        val copies = listOf(timer(1L, "a"), timer(2L, "b"))

        viewModel.saveCopyConditions(copies, insertionIndex = 2)

        verifyOrder {
            mockEditionRepository.startConditionEdition(copies[0], 2)
            mockEditionRepository.upsertEditedCondition()
            mockEditionRepository.startConditionEdition(copies[1], 3)
            mockEditionRepository.upsertEditedCondition()
        }
    }

    @Test
    fun `saving no copies doesn't touch the edition`() {
        createViewModel()

        viewModel.saveCopyConditions(emptyList())

        verify(exactly = 0) { mockEditionRepository.startConditionEdition(any()) }
        verify(exactly = 0) { mockEditionRepository.upsertEditedCondition() }
    }

    private fun createViewModel() {
        viewModel = ConditionCopyViewModel(
            getScreenConditionsForCopyUseCase = mockGetScreenConditionsForCopyUseCase,
            getTriggerConditionsForCopyUseCase = mockGetTriggerConditionsForCopyUseCase,
            getCopyListEntries = GetCopyListEntriesUseCase(),
            getScreenConditionUiItem = mockGetScreenConditionUiItem,
            getTriggerConditionUiItem = mockGetTriggerConditionUiItem,
            getImageConditionBitmap = mockGetImageConditionBitmap,
            isConditionRelatedToUnreachableItemUseCase = mockIsConditionRelatedToUnreachableItemUseCase,
            editionRepository = mockEditionRepository,
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun uiState(): ConditionCopyUiState {
        val state = viewModel.uiState.value
        assertNotNull(state)
        return state!!
    }

    private fun setTriggerConditions(
        thisEvent: List<TriggerCondition> = emptyList(),
        thisScenario: List<TriggerCondition> = emptyList(),
        otherScenario: List<TriggerCondition> = emptyList(),
    ) {
        if (screenConditionsFlow.value == null) screenConditionsFlow.value = ConditionsForCopy(emptyList(), emptyList(), emptyList())
        triggerConditionsFlow.value = ConditionsForCopy(thisEvent, thisScenario, otherScenario)
    }

    private fun setScreenConditions(
        thisEvent: List<ScreenCondition> = emptyList(),
        thisScenario: List<ScreenCondition> = emptyList(),
        otherScenario: List<ScreenCondition> = emptyList(),
    ) {
        if (triggerConditionsFlow.value == null) triggerConditionsFlow.value = ConditionsForCopy(emptyList(), emptyList(), emptyList())
        screenConditionsFlow.value = ConditionsForCopy(thisEvent, thisScenario, otherScenario)
    }

    private fun conditionId(id: Long): Identifier = Identifier(databaseId = id)

    private fun copyId(id: Identifier): Identifier = Identifier(id = id.databaseId + COPY_ID_OFFSET, asTemporary = true)

    private fun timer(id: Long, name: String): TriggerCondition.OnTimerReached =
        TriggerCondition.OnTimerReached(
            id = conditionId(id),
            eventId = EVENT_ID,
            name = name,
            durationMs = 1_000L,
            restartWhenReached = false,
            priority = 0,
        )

    /** A mocked screen condition: the real ones are holding an android Rect, unavailable in local tests. */
    private fun screenCondition(id: Identifier, name: String): ScreenCondition.Color =
        mockk {
            every { this@mockk.id } returns id
            every { this@mockk.name } returns name
            every { isComplete() } returns true
            every { copyWithLink(any()) } returns this@mockk
        }

    private fun screenUiItemOf(condition: ScreenCondition): ScreenConditionUiItem =
        ScreenConditionUiItem(
            id = condition.id,
            name = condition.name,
            shouldBeDetectedIcon = 0,
            detectionTypeIcon = null,
            thresholdText = "",
            visualization = ScreenConditionVisualization.Text(condition.name),
            isInError = false,
        )

    private fun triggerUiItemOf(condition: Condition): TriggerConditionUiItem =
        TriggerConditionUiItem(
            id = condition.id,
            name = condition.name,
            description = "",
            icon = 0,
            isInError = false,
        )

    private fun triggerItem(id: Long, name: String, checked: Boolean = false): ConditionCopyItem.ConditionItem.Trigger =
        ConditionCopyItem.ConditionItem.Trigger(uiCondition = triggerUiItemOf(timer(id, name)), checked = checked)
}

private val EVENT_ID = Identifier(databaseId = 10L)
private const val COPY_ID_OFFSET = 1_000L
