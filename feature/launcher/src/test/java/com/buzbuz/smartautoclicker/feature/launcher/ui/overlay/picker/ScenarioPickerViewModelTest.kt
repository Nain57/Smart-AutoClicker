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
package com.buzbuz.smartautoclicker.feature.launcher.ui.overlay.picker

import com.buzbuz.smartautoclicker.core.base.ScenarioRef
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioList
import com.buzbuz.smartautoclicker.feature.launcher.domain.usecase.FilteredScenarioListUseCase
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item

import io.mockk.every
import io.mockk.mockk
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
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScenarioPickerViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val listItemsFlow = MutableStateFlow<List<Item>>(emptyList())
    /** The last search query given to the use case. */
    private var lastQuery: String? = null

    private val mockFilteredScenarioListUseCase: FilteredScenarioListUseCase = mockk()
    private val mockSettingsRepository: SettingsRepository = mockk(relaxed = true)

    private lateinit var viewModel: ScenarioPickerViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        // Mimics the search of the use case: a null query means no search, the sort row is kept.
        every { mockFilteredScenarioListUseCase(any()) } answers {
            combine(listItemsFlow, firstArg<Flow<String?>>()) { items, query ->
                lastQuery = query
                FilteredScenarioList(
                    items =
                        if (query == null) items
                        else items.filter { it is Item.ScenarioItem && it.displayName.contains(query, true) },
                    totalCount = items.count { it is Item.ScenarioItem },
                )
            }
        }

        viewModel = ScenarioPickerViewModel(
            filteredScenarioListUseCase = mockFilteredScenarioListUseCase,
            settingsRepository = mockSettingsRepository,
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // region list content

    @Test
    fun `uiState is null until the current scenario is set`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1))

        assertNull(viewModel.uiState.value)
    }

    @Test
    fun `list content is the use case one, with the sort row`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1), dumbItem(id = 2))
        viewModel.setCurrentScenario(ScenarioRef.Smart(id = 1))

        assertEquals(listOf("sort", "smart/1", "dumb/2"), currentState().listContent.map { it.key })
    }

    @Test
    fun `rows are never expanded`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1).copy(expanded = true), dumbItem(id = 2).copy(expanded = true))
        viewModel.setCurrentScenario(ScenarioRef.Smart(id = 1))

        assertEquals(emptyList<String>(), scenarioItems().filter { it.expanded }.map { it.key })
    }

    // endregion

    // region current highlight

    @Test
    fun `current smart scenario is the only highlighted one`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 1), smartItem(id = 2))
        viewModel.setCurrentScenario(ScenarioRef.Smart(id = 1))

        assertEquals(listOf("smart/1"), highlightedKeys())
    }

    @Test
    fun `current dumb scenario is highlighted, not the smart one with the same id`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 1))
        viewModel.setCurrentScenario(ScenarioRef.Dumb(id = 1))

        assertEquals(listOf("dumb/1"), highlightedKeys())
    }

    @Test
    fun `nothing is highlighted when the current scenario isn't listed`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 2))
        viewModel.setCurrentScenario(ScenarioRef.Dumb(id = 5))

        assertEquals(emptyList<String>(), highlightedKeys())
    }

    @Test
    fun `highlight follows a list update`() = runTest {
        collectUiState()
        viewModel.setCurrentScenario(ScenarioRef.Dumb(id = 2))
        listItemsFlow.value = listOf(smartItem(id = 1))
        listItemsFlow.value = listOf(smartItem(id = 1), dumbItem(id = 2))

        assertEquals(listOf("dumb/2"), highlightedKeys())
    }

    // endregion

    // region search

    @Test
    fun `no search by default`() = runTest {
        collectUiState()
        viewModel.setCurrentScenario(ScenarioRef.Smart(id = 1))

        assertNull(lastQuery)
    }

    @Test
    fun `search query filters the list and keeps the highlight`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha"), dumbItem(id = 2, name = "Bravo"))
        viewModel.setCurrentScenario(ScenarioRef.Dumb(id = 2))

        viewModel.updateSearchQuery("bra")

        assertEquals(listOf("dumb/2"), currentState().listContent.map { it.key })
        assertEquals(listOf("dumb/2"), highlightedKeys())
    }

    @Test
    fun `empty search query means no search, the sort row is back`() = runTest {
        collectUiState()
        listItemsFlow.value = listOf(SORT_ITEM, smartItem(id = 1, name = "Alpha"), dumbItem(id = 2, name = "Bravo"))
        viewModel.setCurrentScenario(ScenarioRef.Smart(id = 1))

        viewModel.updateSearchQuery("alp")
        viewModel.updateSearchQuery("")

        assertNull(lastQuery)
        assertEquals(listOf("sort", "smart/1", "dumb/2"), currentState().listContent.map { it.key })
    }

    // endregion

    // region sort and filters

    @Test
    fun `sort and filter changes are saved in the settings`() {
        viewModel.updateSortType(ScenarioSortType.MOST_USED)
        viewModel.updateSortOrder(true)
        viewModel.updateSmartVisible(false)
        viewModel.updateDumbVisible(false)

        verify { mockSettingsRepository.setScenarioSortType(ScenarioSortType.MOST_USED) }
        verify { mockSettingsRepository.setScenarioSortOrder(true) }
        verify { mockSettingsRepository.setScenarioSortShowSmart(false) }
        verify { mockSettingsRepository.setScenarioSortShowDumb(false) }
    }

    // endregion

    // region pick

    @Test
    fun `picking another smart scenario returns it`() {
        viewModel.setCurrentScenario(ScenarioRef.Dumb(id = 1))

        assertEquals(
            ScenarioPickResult.Picked(ScenarioRef.Smart(id = 1)),
            viewModel.getPickResult(smartItem(id = 1)),
        )
    }

    @Test
    fun `picking another dumb scenario returns it`() {
        viewModel.setCurrentScenario(ScenarioRef.Dumb(id = 1))

        assertEquals(
            ScenarioPickResult.Picked(ScenarioRef.Dumb(id = 3)),
            viewModel.getPickResult(dumbItem(id = 3)),
        )
    }

    @Test
    fun `picking the current scenario dismisses`() {
        viewModel.setCurrentScenario(ScenarioRef.Smart(id = 4))

        assertEquals(ScenarioPickResult.Dismissed, viewModel.getPickResult(smartItem(id = 4)))
    }

    // endregion

    // region helpers

    private fun TestScope.collectUiState() {
        backgroundScope.launch(testDispatcher) { viewModel.uiState.collect {} }
    }

    private fun currentState(): ScenarioPickerUiState =
        requireNotNull(viewModel.uiState.value)

    private fun scenarioItems(): List<Item.ScenarioItem> =
        currentState().listContent.filterIsInstance<Item.ScenarioItem>()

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
