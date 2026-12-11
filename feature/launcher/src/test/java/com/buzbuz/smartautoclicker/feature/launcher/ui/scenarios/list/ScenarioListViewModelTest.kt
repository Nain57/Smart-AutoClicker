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
package com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.backup.ImportedScenariosHolder
import com.buzbuz.smartautoclicker.core.common.backup.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.IRevenueRepository
import com.buzbuz.smartautoclicker.core.common.revenue.domain.model.ProStatus
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioList
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ProGraceReminderUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val listItemsFlow = MutableStateFlow<List<Item>>(emptyList())
    private val legacyConditionsCountFlow = MutableStateFlow(0)
    private val importedScenariosFlow = MutableStateFlow<Set<ScenarioKey>>(emptySet())
    private val proStatusFlow = MutableStateFlow<ProStatus>(ProStatus.NotPurchased(price = "4,99 €"))
    private val proGraceReminderDismissedAtFlow = MutableStateFlow(0L)
    /** The number of scenarios hidden by the filters. */
    private var hiddenScenarioCount = 0

    private val mockFilteredScenarioListUseCase: FilteredScenarioListUseCase = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk(relaxed = true)
    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()
    private val mockQSTileRepository: QSTileRepository = mockk()
    private val mockImportedScenariosHolder: ImportedScenariosHolder = mockk()
    private val mockRevenueRepository: IRevenueRepository = mockk()

    private lateinit var viewModel: ScenarioListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // Mimics the search of the use case: a null query means no search.
        every { mockFilteredScenarioListUseCase(any()) } answers {
            combine(listItemsFlow, firstArg<Flow<String?>>()) { items, query ->
                FilteredScenarioList(
                    items =
                        if (query == null) items
                        else items.filter { it is Item.ScenarioItem && it.displayName.contains(query, true) },
                    totalCount = hiddenScenarioCount + items.count { it is Item.ScenarioItem },
                )
            }
        }
        every { mockSmartRepository.legacyConditionsCount } returns legacyConditionsCountFlow
        coEvery { mockSmartRepository.deleteScenario(any()) } just runs
        coEvery { mockDumbRepository.deleteDumbScenario(any()) } just runs
        coEvery { mockQSTileRepository.unbindScenarioTile(any(), any()) } just runs
        every { mockImportedScenariosHolder.importedScenarios } returns importedScenariosFlow
        every { mockImportedScenariosHolder.clear() } answers { importedScenariosFlow.value = emptySet() }
        every { mockRevenueRepository.proStatus } returns proStatusFlow
        every { mockSettingsRepository.proGraceReminderDismissedAtMs } returns proGraceReminderDismissedAtFlow
        every { mockSettingsRepository.setProGraceReminderDismissedAt(any()) } answers {
            proGraceReminderDismissedAtFlow.value = firstArg()
        }

        viewModel = ScenarioListViewModel(
            ioDispatcher = testDispatcher,
            filteredScenarioListUseCase = mockFilteredScenarioListUseCase,
            settingsRepository = mockSettingsRepository,
            smartRepository = mockSmartRepository,
            dumbRepository = mockDumbRepository,
            qsTileRepository = mockQSTileRepository,
            importedScenariosHolder = mockImportedScenariosHolder,
            revenueRepository = mockRevenueRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // region list content

    @Test
    fun `uiState is null until subscribed`() {
        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `initial state is selection without dialog`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1), dumbItem(id = 2))

        val state = currentState()
        assertEquals(ScenarioListUiState.Type.SELECTION, state.type)
        assertEquals(listOf(SORT_ITEM, smartItem(id = 1), dumbItem(id = 2)), state.listContent)
        assertNull(state.dialog)
    }

    @Test
    fun `empty list in selection is empty and can't be searched`() = runTest {
        collectUiState()
        listItemsFlow.value = emptyList()

        val state = currentState()
        assertTrue(state.isEmpty)
        assertFalse(state.isSearchAvailable)
    }

    @Test
    fun `non empty list can be searched`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(emptySmartItem(id = 1))

        val state = currentState()
        assertFalse(state.isEmpty)
        assertTrue(state.isSearchAvailable)
    }

    @Test
    fun `needsConditionMigration reflects the legacy conditions count`() = runTest {
        collectUiState()

        legacyConditionsCountFlow.value = 0
        assertFalse(currentState().needsConditionMigration)

        legacyConditionsCountFlow.value = 3
        assertTrue(currentState().needsConditionMigration)
    }

    // endregion

    // region search

    @Test
    fun `startSearch switches to search type and lists all scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha"), dumbItem(id = 2, name = "Bravo"))

        viewModel.startSearch()

        val state = currentState()
        assertEquals(ScenarioListUiState.Type.SEARCH, state.type)
        assertEquals(listOf(smartItem(id = 1, name = "Alpha"), dumbItem(id = 2, name = "Bravo")), state.listContent)
    }

    @Test
    fun `updateSearchQuery filters the list while searching`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1, name = "Alpha"), dumbItem(id = 2, name = "Bravo"))

        viewModel.startSearch()
        viewModel.updateSearchQuery("bra")

        assertEquals(listOf(dumbItem(id = 2, name = "Bravo")), currentState().listContent)
    }

    @Test
    fun `updateSearchQuery is ignored when not searching`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1, name = "Alpha"), dumbItem(id = 2, name = "Bravo"))

        viewModel.updateSearchQuery("bra")

        assertEquals(2, currentState().listContent.size)
    }

    @Test
    fun `stopSearch restores the selection list`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha"), dumbItem(id = 2))

        viewModel.startSearch()
        viewModel.updateSearchQuery("zzz")
        viewModel.stopSearch()

        val state = currentState()
        assertEquals(ScenarioListUiState.Type.SELECTION, state.type)
        assertEquals(listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha"), dumbItem(id = 2)), state.listContent)
    }

    // endregion

    // region expand/collapse

    @Test
    fun `scenario alone is expanded by default`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1))

        assertEquals(listOf("smart/1"), expandedKeys())
    }

    @Test
    fun `empty scenario alone is expanded by default`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(emptySmartItem(id = 1))

        assertEquals(listOf("smart/1"), expandedKeys())
    }

    @Test
    fun `two scenarios are collapsed by default`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 1))

        assertEquals(emptyList<String>(), expandedKeys())
    }

    @Test
    fun `scenario alone because of the filters is collapsed by default`() = runTest {
        hiddenScenarioCount = 1
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1))

        assertEquals(emptyList<String>(), expandedKeys())
    }

    @Test
    fun `scenario alone because of the search is collapsed by default`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1, name = "Alpha"), smartItem(id = 2, name = "Bravo"))

        viewModel.startSearch()
        viewModel.updateSearchQuery("alpha")

        assertEquals(1, currentState().listContent.size)
        assertEquals(emptyList<String>(), expandedKeys())
    }

    @Test
    fun `default expansion follows the number of scenarios`() = runTest {
        collectUiState()

        listItemsFlow.value = listOf(smartItem(id = 1))
        assertEquals(listOf("smart/1"), expandedKeys())

        listItemsFlow.value = listOf(smartItem(id = 1), smartItem(id = 2))
        assertEquals(emptyList<String>(), expandedKeys())

        listItemsFlow.value = listOf(smartItem(id = 2))
        assertEquals(listOf("smart/2"), expandedKeys())
    }

    @Test
    fun `expandCollapseItem toggles the expanded state of a scenario`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), smartItem(id = 2))

        viewModel.expandCollapseItem(scenarioItem("smart/1"))
        assertEquals(listOf("smart/1"), expandedKeys())

        viewModel.expandCollapseItem(scenarioItem("smart/2"))
        assertEquals(listOf("smart/1", "smart/2"), expandedKeys())

        viewModel.expandCollapseItem(scenarioItem("smart/1"))
        assertEquals(listOf("smart/2"), expandedKeys())
    }

    @Test
    fun `expandCollapseItem distinguishes dumb and smart scenarios with the same id`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 1))

        viewModel.expandCollapseItem(scenarioItem("dumb/1"))

        assertEquals(listOf("dumb/1"), expandedKeys())
    }

    @Test
    fun `expandCollapseItem expands empty scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(emptySmartItem(id = 1), smartItem(id = 2))

        viewModel.expandCollapseItem(scenarioItem("smart/1"))

        assertEquals(listOf("smart/1"), expandedKeys())
    }

    @Test
    fun `expandCollapseItem overrides the default state, whatever the number of scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))

        viewModel.expandCollapseItem(scenarioItem("smart/1"))
        assertEquals(emptyList<String>(), expandedKeys())

        listItemsFlow.value = listOf(smartItem(id = 1), smartItem(id = 2))
        viewModel.expandCollapseItem(scenarioItem("smart/1"))
        assertEquals(listOf("smart/1"), expandedKeys())

        listItemsFlow.value = listOf(smartItem(id = 1))
        assertEquals(listOf("smart/1"), expandedKeys())
    }

    // endregion

    // region import highlight

    @Test
    fun `no scenario is highlighted without import`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1), dumbItem(id = 2))

        assertEquals(emptyList<String>(), highlightedKeys())
    }

    @Test
    fun `imported scenarios are highlighted`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1), smartItem(id = 2), dumbItem(id = 3))

        importedScenariosFlow.value = setOf(
            ScenarioKey(ScenarioKey.Type.SMART, 2),
            ScenarioKey(ScenarioKey.Type.DUMB, 3),
        )

        assertEquals(listOf("smart/2", "dumb/3"), highlightedKeys())
    }

    @Test
    fun `import highlight distinguishes dumb and smart scenarios with the same id`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 1))

        importedScenariosFlow.value = setOf(ScenarioKey(ScenarioKey.Type.DUMB, 1))

        assertEquals(listOf("dumb/1"), highlightedKeys())
    }

    @Test
    fun `clearImportHighlight clears the holder and the highlight`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))
        importedScenariosFlow.value = setOf(ScenarioKey(ScenarioKey.Type.SMART, 1))

        viewModel.clearImportHighlight()

        verify { mockImportedScenariosHolder.clear() }
        assertEquals(emptyList<String>(), highlightedKeys())
    }

    // endregion

    // region deletion

    @Test
    fun `requestScenarioDeletion shows the delete dialog for the scenario`() = runTest {
        collectUiState()

        viewModel.requestScenarioDeletion(smartItem(id = 1))

        assertEquals(ScenarioListUiState.Dialog.DeleteScenario(smartItem(id = 1)), currentState().dialog)
    }

    @Test
    fun `confirmScenarioDeletion deletes the smart scenario and dismisses the dialog`() = runTest {
        collectUiState()
        val item = smartItem(id = 1)
        viewModel.requestScenarioDeletion(item)

        viewModel.confirmScenarioDeletion()

        coVerify(exactly = 1) { mockSmartRepository.deleteScenario(item.scenario.id) }
        assertNull(currentState().dialog)
    }

    @Test
    fun `confirmScenarioDeletion deletes the dumb scenario`() = runTest {
        collectUiState()
        val item = dumbItem(id = 2)
        viewModel.requestScenarioDeletion(item)

        viewModel.confirmScenarioDeletion()

        coVerify(exactly = 1) { mockDumbRepository.deleteDumbScenario(item.scenario) }
    }

    @Test
    fun `confirmScenarioDeletion without delete dialog deletes nothing`() = runTest {
        collectUiState()

        viewModel.confirmScenarioDeletion()

        coVerify(exactly = 0) { mockSmartRepository.deleteScenario(any()) }
        coVerify(exactly = 0) { mockDumbRepository.deleteDumbScenario(any()) }
        coVerify(exactly = 0) { mockQSTileRepository.unbindScenarioTile(any(), any()) }
    }

    @Test
    fun `confirmScenarioDeletion unbinds the tile of the smart scenario`() = runTest {
        collectUiState()
        viewModel.requestScenarioDeletion(smartItem(id = 1))

        viewModel.confirmScenarioDeletion()

        coVerify(exactly = 1) { mockQSTileRepository.unbindScenarioTile(1, true) }
    }

    @Test
    fun `confirmScenarioDeletion unbinds the tile of the dumb scenario`() = runTest {
        collectUiState()
        viewModel.requestScenarioDeletion(dumbItem(id = 2))

        viewModel.confirmScenarioDeletion()

        coVerify(exactly = 1) { mockQSTileRepository.unbindScenarioTile(2, false) }
    }

    @Test
    fun `dismissDialog removes the dialog`() = runTest {
        collectUiState()
        viewModel.requestScenarioDeletion(smartItem(id = 1))

        viewModel.dismissDialog()

        assertNull(currentState().dialog)
    }

    // endregion

    // region delegation

    @Test
    fun `sort and filter updates are saved in the settings`() {
        viewModel.updateSortType(ScenarioSortType.MOST_USED)
        viewModel.updateSortOrder(true)
        viewModel.updateSmartVisible(false)
        viewModel.updateDumbVisible(true)

        verify(exactly = 1) { mockSettingsRepository.setScenarioSortType(ScenarioSortType.MOST_USED) }
        verify(exactly = 1) { mockSettingsRepository.setScenarioSortOrder(true) }
        verify(exactly = 1) { mockSettingsRepository.setScenarioSortShowSmart(false) }
        verify(exactly = 1) { mockSettingsRepository.setScenarioSortShowDumb(true) }
    }

    // endregion

    // region pro grace reminder

    @Test
    fun `no grace reminder when Pro is fine`() = runTest {
        collectUiState()
        proStatusFlow.value = ProStatus.Verified(purchase = null)

        assertNull(currentState().proGraceReminder)
    }

    @Test
    fun `no grace reminder before the last days of the grace period`() = runTest {
        collectUiState()
        proStatusFlow.value = gracePeriod(graceEndMs = System.currentTimeMillis() + 8.days.inWholeMilliseconds)

        assertNull(currentState().proGraceReminder)
    }

    @Test
    fun `grace reminder during the last days of the grace period`() = runTest {
        val graceEndMs = System.currentTimeMillis() + 3.days.inWholeMilliseconds
        collectUiState()
        proStatusFlow.value = gracePeriod(graceEndMs)

        assertEquals(ProGraceReminderUiState(graceEndMs), currentState().proGraceReminder)
    }

    @Test
    fun `dismissed grace reminder is hidden`() = runTest {
        collectUiState()
        proStatusFlow.value = gracePeriod(graceEndMs = System.currentTimeMillis() + 3.days.inWholeMilliseconds)

        viewModel.dismissProGraceReminder()

        assertNull(currentState().proGraceReminder)
        verify { mockSettingsRepository.setProGraceReminderDismissedAt(any()) }
    }

    @Test
    fun `grace reminder dismissed more than a day ago is displayed`() = runTest {
        val nowMs = System.currentTimeMillis()
        proGraceReminderDismissedAtFlow.value = nowMs - 25.hours.inWholeMilliseconds
        collectUiState()
        proStatusFlow.value = gracePeriod(graceEndMs = nowMs + 3.days.inWholeMilliseconds)

        assertEquals(ProGraceReminderUiState(nowMs + 3.days.inWholeMilliseconds), currentState().proGraceReminder)
    }

    // endregion

    // region helpers

    private fun gracePeriod(graceEndMs: Long): ProStatus.GracePeriod =
        ProStatus.GracePeriod(
            purchase = null,
            lastVerifiedMs = null,
            missingSinceMs = graceEndMs - 30.days.inWholeMilliseconds,
            graceEndMs = graceEndMs,
            isInstalledFromPlay = true,
        )

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun currentState(): ScenarioListUiState =
        requireNotNull(viewModel.uiState.value)

    private fun scenarioItems(): List<Item.ScenarioItem> =
        currentState().listContent.filterIsInstance<Item.ScenarioItem>()

    private fun scenarioItem(key: String): Item.ScenarioItem =
        scenarioItems().first { it.key == key }

    private fun expandedKeys(): List<String> =
        scenarioItems().filter { it.expanded }.map { it.key }

    private fun highlightedKeys(): List<String> =
        scenarioItems().filter { it.highlighted }.map { it.key }

    private fun smartItem(id: Long, name: String = "Smart $id"): Item.ScenarioItem.Smart =
        Item.ScenarioItem.Smart(
            scenario = Scenario(id = Identifier(databaseId = id), name = name, detectionQuality = 1200),
            lastStartTimestamp = 0,
            startCount = 0,
            groups = listOf(EventGroupSummary(id = Identifier(databaseId = 1), name = "Group", eventCount = 1)),
            eventCount = 1,
        )

    private fun emptySmartItem(id: Long): Item.ScenarioItem.Smart =
        smartItem(id = id, name = "Empty $id").copy(groups = emptyList(), eventCount = 0)

    private fun dumbItem(id: Long, name: String = "Dumb $id"): Item.ScenarioItem.Dumb =
        Item.ScenarioItem.Dumb(
            scenario = DumbScenario(
                id = Identifier(databaseId = id),
                name = name,
                repeatCount = 1,
                isRepeatInfinite = false,
                maxDurationMin = 1,
                isDurationInfinite = true,
                randomize = false,
            ),
            lastStartTimestamp = 0,
            startCount = 0,
            clickCount = 1,
            swipeCount = 0,
            pauseCount = 0,
            repeatCount = 1,
            maxDurationMin = null,
        )

    // endregion
}

private val SORT_ITEM = Item.SortItem(
    sortType = ScenarioSortType.NAME,
    smartVisible = true,
    dumbVisible = true,
    changeOrderChecked = false,
)
