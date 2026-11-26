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
import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioList
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.BackupRequest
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

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val listItemsFlow = MutableStateFlow<List<Item>>(emptyList())
    private val legacyConditionsCountFlow = MutableStateFlow(0)
    /** The number of scenarios hidden by the filters. */
    private var hiddenScenarioCount = 0

    private val mockFilteredScenarioListUseCase: FilteredScenarioListUseCase = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk(relaxed = true)
    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()
    private val mockQSTileRepository: QSTileRepository = mockk()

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
        coEvery { mockQSTileRepository.getTileBinding(any()) } returns null
        coEvery { mockQSTileRepository.bindTile(any()) } just runs
        coEvery { mockQSTileRepository.unbindTile(any()) } just runs
        coEvery { mockQSTileRepository.unbindScenarioTile(any(), any()) } just runs

        viewModel = ScenarioListViewModel(
            ioDispatcher = testDispatcher,
            filteredScenarioListUseCase = mockFilteredScenarioListUseCase,
            settingsRepository = mockSettingsRepository,
            smartRepository = mockSmartRepository,
            dumbRepository = mockDumbRepository,
            qsTileRepository = mockQSTileRepository,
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
        assertFalse(state.canExport)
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

    @Test
    fun `expanded state is restored after the backup selection`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), smartItem(id = 2))
        viewModel.expandCollapseItem(scenarioItem("smart/1"))

        viewModel.onExportSelected()
        assertEquals(emptyList<String>(), expandedKeys())

        viewModel.cancelExport()
        assertEquals(listOf("smart/1"), expandedKeys())
    }

    // endregion

    // region import/export

    @Test
    fun `onImportExportClicked without valid scenario requests an import`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(emptySmartItem(id = 1))

        assertEquals(BackupRequest.Import, viewModel.onImportExportClicked())
        assertNull(currentState().dialog)
    }

    @Test
    fun `onImportExportClicked with valid scenarios shows the import export dialog`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))

        assertNull(viewModel.onImportExportClicked())
        assertEquals(ScenarioListUiState.Dialog.ImportExport, currentState().dialog)
    }

    @Test
    fun `onImportSelected requests an import and dismisses the dialog`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))
        viewModel.onImportExportClicked()

        assertEquals(BackupRequest.Import, viewModel.onImportSelected())
        assertNull(currentState().dialog)
    }

    @Test
    fun `onExportSelected shows the hint and only the non empty scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1), emptySmartItem(id = 2), dumbItem(id = 3))
        viewModel.onImportExportClicked()

        viewModel.onExportSelected()

        val state = currentState()
        assertEquals(ScenarioListUiState.Type.EXPORT, state.type)
        assertNull(state.dialog)
        assertEquals(
            listOf(
                SORT_ITEM,
                Item.BackupHint,
                smartItem(id = 1).copy(backupSelection = false),
                dumbItem(id = 3).copy(backupSelection = false),
            ),
            state.listContent,
        )
    }

    @Test
    fun `onExportSelected shows the hint first when the filters are disabled`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))

        viewModel.onExportSelected()

        assertEquals(
            listOf(Item.BackupHint, smartItem(id = 1).copy(backupSelection = false)),
            currentState().listContent,
        )
    }

    @Test
    fun `toggleScenarioSelectionForBackup checks the scenario and allows the export`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 2))
        viewModel.onExportSelected()

        viewModel.toggleScenarioSelectionForBackup(smartItem(id = 1))

        val state = currentState()
        assertTrue(state.canExport)
        assertEquals(
            listOf(
                Item.BackupHint,
                smartItem(id = 1).copy(backupSelection = true),
                dumbItem(id = 2).copy(backupSelection = false),
            ),
            state.listContent,
        )
    }

    @Test
    fun `toggleScenarioSelectionForBackup ignores the empty scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(emptySmartItem(id = 1), dumbItem(id = 2))
        viewModel.onExportSelected()

        viewModel.toggleScenarioSelectionForBackup(emptySmartItem(id = 1))

        assertFalse(currentState().canExport)
    }

    @Test
    fun `toggleAllScenarioSelectionForBackup selects then unselects all scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 2))
        viewModel.onExportSelected()

        viewModel.toggleAllScenarioSelectionForBackup()
        assertTrue(scenarioItems().all { it.backupSelection == true })

        viewModel.toggleAllScenarioSelectionForBackup()
        assertTrue(scenarioItems().all { it.backupSelection == false })
        assertFalse(currentState().canExport)
    }

    @Test
    fun `onImportExportClicked while exporting requests the export of the selection`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 2), smartItem(id = 3))
        viewModel.onExportSelected()
        viewModel.toggleScenarioSelectionForBackup(smartItem(id = 1))
        viewModel.toggleScenarioSelectionForBackup(dumbItem(id = 2))

        val request = viewModel.onImportExportClicked()

        assertEquals(BackupRequest.Export(smartScenarioIds = listOf(1L), dumbScenarioIds = listOf(2L)), request)
        val state = currentState()
        assertEquals(ScenarioListUiState.Type.SELECTION, state.type)
        assertFalse(state.canExport)
    }

    @Test
    fun `onImportExportClicked while exporting without selection does nothing`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))
        viewModel.onExportSelected()

        assertNull(viewModel.onImportExportClicked())
        assertEquals(ScenarioListUiState.Type.EXPORT, currentState().type)
    }

    @Test
    fun `cancelExport restores the selection and clears the backup selection`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1))
        viewModel.onExportSelected()
        viewModel.toggleScenarioSelectionForBackup(smartItem(id = 1))

        viewModel.cancelExport()
        viewModel.onExportSelected()

        assertFalse(currentState().canExport)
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
    fun `confirmScenarioDeletion drops the pending undo of its tile`() = runTest {
        collectUiState()
        val binding = tileBinding(slot = 2, scenarioId = 1, isSmart = true)
        coEvery { mockQSTileRepository.getTileBinding(2) } returns binding
        viewModel.unbindTile(smartItem(id = 1).copy(tileSlot = 2))

        viewModel.requestScenarioDeletion(smartItem(id = 1))
        viewModel.confirmScenarioDeletion()

        assertNull(currentState().unboundTile)
    }

    // endregion

    // region tile

    @Test
    fun `unbindTile unbinds the slot and keeps the binding for the undo`() = runTest {
        collectUiState()
        val binding = tileBinding(slot = 3, scenarioId = 1, isSmart = true, autoStart = true, hideOverlay = true)
        coEvery { mockQSTileRepository.getTileBinding(3) } returns binding

        viewModel.unbindTile(smartItem(id = 1).copy(tileSlot = 3))

        coVerify(exactly = 1) { mockQSTileRepository.unbindTile(3) }
        assertEquals(binding, currentState().unboundTile)
    }

    @Test
    fun `unbindTile without tile slot does nothing`() = runTest {
        collectUiState()

        viewModel.unbindTile(smartItem(id = 1))

        coVerify(exactly = 0) { mockQSTileRepository.unbindTile(any()) }
        assertNull(currentState().unboundTile)
    }

    @Test
    fun `unbindTile of a slot bound to another scenario does nothing`() = runTest {
        collectUiState()
        coEvery { mockQSTileRepository.getTileBinding(1) } returns tileBinding(slot = 1, scenarioId = 1, isSmart = false)

        viewModel.unbindTile(smartItem(id = 1).copy(tileSlot = 1))

        coVerify(exactly = 0) { mockQSTileRepository.unbindTile(any()) }
        assertNull(currentState().unboundTile)
    }

    @Test
    fun `undoTileUnbind restores the binding with its options`() = runTest {
        collectUiState()
        val binding = tileBinding(slot = 2, scenarioId = 4, isSmart = false, autoStart = true, hideOverlay = true)
        coEvery { mockQSTileRepository.getTileBinding(2) } returns binding
        viewModel.unbindTile(dumbItem(id = 4).copy(tileSlot = 2))

        viewModel.undoTileUnbind(binding)

        coVerify(exactly = 1) { mockQSTileRepository.bindTile(binding) }
        assertNull(currentState().unboundTile)
    }

    @Test
    fun `undoTileUnbind of a replaced removal does nothing`() = runTest {
        collectUiState()
        val first = tileBinding(slot = 1, scenarioId = 1, isSmart = true)
        val second = tileBinding(slot = 2, scenarioId = 2, isSmart = true)
        coEvery { mockQSTileRepository.getTileBinding(1) } returns first
        coEvery { mockQSTileRepository.getTileBinding(2) } returns second
        viewModel.unbindTile(smartItem(id = 1).copy(tileSlot = 1))
        viewModel.unbindTile(smartItem(id = 2).copy(tileSlot = 2))

        viewModel.undoTileUnbind(first)

        coVerify(exactly = 0) { mockQSTileRepository.bindTile(any()) }
        assertEquals(second, currentState().unboundTile)
    }

    @Test
    fun `dismissTileUnbind keeps the tile unbound`() = runTest {
        collectUiState()
        val binding = tileBinding(slot = 1, scenarioId = 1, isSmart = true)
        coEvery { mockQSTileRepository.getTileBinding(1) } returns binding
        viewModel.unbindTile(smartItem(id = 1).copy(tileSlot = 1))

        viewModel.dismissTileUnbind(binding)
        viewModel.undoTileUnbind(binding)

        assertNull(currentState().unboundTile)
        coVerify(exactly = 0) { mockQSTileRepository.bindTile(any()) }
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

    // region helpers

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

    private fun smartItem(id: Long, name: String = "Smart $id"): Item.ScenarioItem.Smart =
        Item.ScenarioItem.Smart(
            scenario = Scenario(id = Identifier(databaseId = id), name = name, detectionQuality = 1200),
            lastStartTimestamp = 0,
            startCount = 0,
            groups = listOf(EventGroupSummary(id = Identifier(databaseId = 1), name = "Group", eventCount = 1)),
            eventCount = 1,
        )

    private fun tileBinding(
        slot: Int,
        scenarioId: Long,
        isSmart: Boolean,
        autoStart: Boolean = false,
        hideOverlay: Boolean = false,
    ): TileBinding =
        TileBinding(slot, scenarioId, isSmart, autoStart, hideOverlay)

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
