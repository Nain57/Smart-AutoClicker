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

import android.graphics.Bitmap

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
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
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioListViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val listItemsFlow = MutableStateFlow<List<Item>>(emptyList())
    private val legacyConditionsCountFlow = MutableStateFlow(0)

    private val mockFilteredScenarioListUseCase: FilteredScenarioListUseCase = mockk()
    private val mockGetImageConditionBitmap: GetImageConditionBitmapUseCase = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk(relaxed = true)
    private val mockSmartRepository: SmartRepository = mockk()
    private val mockDumbRepository: IDumbRepository = mockk()

    private lateinit var viewModel: ScenarioListViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // Mimics the search of the use case: a null query means no search.
        every { mockFilteredScenarioListUseCase(any()) } answers {
            combine(listItemsFlow, firstArg<Flow<String?>>()) { items, query ->
                if (query == null) items
                else items.filter { it is Item.ScenarioItem && it.displayName.contains(query, ignoreCase = true) }
            }
        }
        every { mockSmartRepository.legacyConditionsCount } returns legacyConditionsCountFlow
        coEvery { mockSmartRepository.deleteScenario(any()) } just runs
        coEvery { mockDumbRepository.deleteDumbScenario(any()) } just runs

        viewModel = ScenarioListViewModel(
            ioDispatcher = testDispatcher,
            filteredScenarioListUseCase = mockFilteredScenarioListUseCase,
            getImageConditionBitmap = mockGetImageConditionBitmap,
            settingsRepository = mockSettingsRepository,
            smartRepository = mockSmartRepository,
            dumbRepository = mockDumbRepository,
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
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1))

        val state = currentState()
        assertEquals(ScenarioListUiState.Type.SELECTION, state.type)
        assertEquals(listOf(SORT_ITEM, smartItem(id = 1)), state.listContent)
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
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha"))

        viewModel.startSearch()
        viewModel.updateSearchQuery("zzz")
        viewModel.stopSearch()

        val state = currentState()
        assertEquals(ScenarioListUiState.Type.SELECTION, state.type)
        assertEquals(listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha")), state.listContent)
    }

    // endregion

    // region expand/collapse

    @Test
    fun `expandCollapseItem toggles the expanded state of a smart scenario`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), smartItem(id = 2))

        viewModel.expandCollapseItem(smartItem(id = 1))
        assertEquals(
            listOf(smartItem(id = 1).copy(expanded = true), smartItem(id = 2)),
            currentState().listContent,
        )

        viewModel.expandCollapseItem(smartItem(id = 1))
        assertEquals(listOf(smartItem(id = 1), smartItem(id = 2)), currentState().listContent)
    }

    @Test
    fun `expandCollapseItem distinguishes dumb and smart scenarios with the same id`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 1))

        viewModel.expandCollapseItem(dumbItem(id = 1))

        assertEquals(
            listOf(smartItem(id = 1), dumbItem(id = 1).copy(expanded = true)),
            currentState().listContent,
        )
    }

    @Test
    fun `expandCollapseItem ignores empty scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(emptySmartItem(id = 1))

        viewModel.expandCollapseItem(emptySmartItem(id = 1))

        assertEquals(listOf(emptySmartItem(id = 1)), currentState().listContent)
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
    fun `onExportSelected shows only valid scenarios with their export checkbox`() = runTest {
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
                smartItem(id = 1).copy(showExportCheckbox = true),
                dumbItem(id = 3).copy(showExportCheckbox = true),
            ),
            state.listContent,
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
                smartItem(id = 1).copy(showExportCheckbox = true, checkedForExport = true),
                dumbItem(id = 2).copy(showExportCheckbox = true),
            ),
            state.listContent,
        )
    }

    @Test
    fun `toggleAllScenarioSelectionForBackup selects then unselects all scenarios`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 2))
        viewModel.onExportSelected()

        viewModel.toggleAllScenarioSelectionForBackup()
        assertTrue(currentState().listContent.all { (it as Item.ScenarioItem.Valid).checkedForExport })

        viewModel.toggleAllScenarioSelectionForBackup()
        assertTrue(currentState().listContent.none { (it as Item.ScenarioItem.Valid).checkedForExport })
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

    @Test
    fun `getConditionBitmap loads the bitmap with the use case`() = runTest {
        val condition: ScreenCondition.Image = mockk()
        val bitmap: Bitmap = mockk()
        coEvery { mockGetImageConditionBitmap(condition) } returns bitmap

        assertSame(bitmap, viewModel.getConditionBitmap(condition))
    }

    // endregion

    // region helpers

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun currentState(): ScenarioListUiState =
        requireNotNull(viewModel.uiState.value)

    private fun smartItem(id: Long, name: String = "Smart $id"): Item.ScenarioItem.Valid.Smart =
        Item.ScenarioItem.Valid.Smart(
            scenario = Scenario(id = Identifier(databaseId = id), name = name, detectionQuality = 1200, eventCount = 1),
            lastStartTimestamp = 0,
            startCount = 0,
            eventsItems = emptyList(),
            eventCount = 0,
            detectionQuality = 1200,
        )

    private fun emptySmartItem(id: Long): Item.ScenarioItem.Empty.Smart =
        Item.ScenarioItem.Empty.Smart(
            scenario = Scenario(id = Identifier(databaseId = id), name = "Empty $id", detectionQuality = 1200),
            lastStartTimestamp = 0,
            startCount = 0,
        )

    private fun dumbItem(id: Long, name: String = "Dumb $id"): Item.ScenarioItem.Valid.Dumb =
        Item.ScenarioItem.Valid.Dumb(
            scenario = DumbScenario(
                id = Identifier(databaseId = id),
                name = name,
                dumbActions = listOf(DUMB_ACTION),
                repeatCount = 1,
                isRepeatInfinite = false,
                maxDurationMin = 1,
                isDurationInfinite = true,
                randomize = false,
            ),
            lastStartTimestamp = 0,
            startCount = 0,
            clickCount = 1,
            gestureCount = 0,
            pauseCount = 0,
            repeatText = "",
            maxDurationText = "",
        )

    // endregion
}

private val SORT_ITEM = Item.SortItem(
    sortType = ScenarioSortType.NAME,
    smartVisible = true,
    dumbVisible = true,
    changeOrderChecked = false,
)

/** Dumb actions can't be created in local tests, they contain a [android.graphics.Point]. */
private val DUMB_ACTION: DumbAction = mockk()
