/*
 * Copyright (C) 2025 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.launcher.domain.usecase

import com.buzbuz.smartautoclicker.core.common.qstile.domain.QSTileRepository
import com.buzbuz.smartautoclicker.core.common.qstile.domain.model.TileBinding
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortSettings
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item
import com.buzbuz.smartautoclicker.feature.launcher.ui.scenarios.list.model.ScenarioListUiState.Item.ScenarioItem

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

/**
 * @param items the items matching the search query or the filters.
 * @param totalCount the number of scenarios, before the search and the filters.
 */
data class FilteredScenarioList(
    val items: List<Item>,
    val totalCount: Int,
)

class FilteredScenarioListUseCase @Inject constructor(
    dumbRepository: IDumbRepository,
    private val settingsRepository: SettingsRepository,
    smartRepository: SmartRepository,
    qsTileRepository: QSTileRepository,
) {

    /** Dumb & Smart scenario together. */
    private val allScenarios: Flow<List<ScenarioItem>> =
        combine(
            dumbRepository.dumbScenarios,
            smartRepository.scenarios,
            qsTileRepository.tileBindings,
        ) { dumbList, smartList, tileBindings ->
            dumbList.map { it.toItem(tileBindings) } + smartList.map { it.toItem(tileBindings) }
        }

    /** Flow upon the list of Dumb & Smart scenarios, filtered with the search query and ordered with the sort config */
    operator fun invoke(searchQuery: Flow<String?>): Flow<FilteredScenarioList> =
        combine(
            allScenarios,
            searchQuery,
            settingsRepository.scenarioSortSettings,
            settingsRepository.isFilterScenarioUiEnabledFlow,
        ) { scenarios, searchQuery, sortConfig, filtersEnabled ->
            FilteredScenarioList(
                items = when {
                    searchQuery != null -> scenarios.filterByName(searchQuery)
                    !filtersEnabled || scenarios.isEmpty() -> scenarios
                    else -> listOf(sortConfig.toItem()) + scenarios.sortAndFilter(sortConfig)
                },
                totalCount = scenarios.size,
            )
        }

    private fun ScenarioSortSettings.toItem(): Item.SortItem =
        Item.SortItem(
            sortType = type,
            smartVisible = showSmartScenario,
            dumbVisible = showDumbScenario,
            changeOrderChecked = inverted,
        )

    private fun Scenario.toItem(tileBindings: List<TileBinding>): ScenarioItem.Smart =
        ScenarioItem.Smart(
            scenario = this,
            lastStartTimestamp = stats?.lastStartTimestampMs ?: 0,
            startCount = stats?.startCount ?: 0,
            tileSlot = tileBindings.find { it.isSmart && it.scenarioId == id.databaseId }?.slot,
            groups = eventGroups,
            eventCount = eventCount,
        )

    private fun DumbScenario.toItem(tileBindings: List<TileBinding>): ScenarioItem.Dumb =
        ScenarioItem.Dumb(
            scenario = this,
            lastStartTimestamp = stats?.lastStartTimestampMs ?: 0,
            startCount = stats?.startCount ?: 0,
            tileSlot = tileBindings.find { !it.isSmart && it.scenarioId == id.databaseId }?.slot,
            clickCount = dumbActions.count { it is DumbAction.DumbClick },
            swipeCount = dumbActions.count { it is DumbAction.DumbGesture },
            pauseCount = dumbActions.count { it is DumbAction.DumbPause },
            repeatCount = if (isRepeatInfinite) null else repeatCount,
            maxDurationMin = if (isDurationInfinite) null else maxDurationMin,
        )
}

private fun List<ScenarioItem>.filterByName(filter: String): List<ScenarioItem> =
    filter { scenario -> scenario.displayName.contains(filter, ignoreCase = true) }

private fun List<ScenarioItem>.sortAndFilter(sortConfig: ScenarioSortSettings): List<ScenarioItem> {
    val filteredList = filter { item ->
        when (item) {
            is ScenarioItem.Smart -> sortConfig.showSmartScenario
            is ScenarioItem.Dumb -> sortConfig.showDumbScenario
        }
    }

    return when (sortConfig.type) {
        ScenarioSortType.NAME -> {
            val comparator = compareBy(String.CASE_INSENSITIVE_ORDER) { item: ScenarioItem -> item.displayName }
            filteredList.sortedWith(if (sortConfig.inverted) comparator.reversed() else comparator)
        }

        ScenarioSortType.RECENT ->
            if (sortConfig.inverted) filteredList.sortedBy { it.lastStartTimestamp }
            else filteredList.sortedByDescending { it.lastStartTimestamp }

        ScenarioSortType.MOST_USED ->
            if (sortConfig.inverted) filteredList.sortedBy { it.startCount }
            else filteredList.sortedByDescending { it.startCount }
    }
}
