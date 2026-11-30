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
package com.buzbuz.smartautoclicker.feature.backup.domain

import com.buzbuz.smartautoclicker.core.common.backup.domain.model.ScenarioKey
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.dumb.domain.IDumbRepository
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbScenario
import com.buzbuz.smartautoclicker.core.settings.domain.SettingsRepository
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortSettings
import com.buzbuz.smartautoclicker.core.settings.domain.model.ScenarioSortType

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

import javax.inject.Inject

/** A scenario that can be part of a backup: it isn't empty. */
sealed interface ExportableScenario {

    val key: ScenarioKey
    val name: String
    /** Timestamp of the last start of the scenario, 0 if it was never started. */
    val lastStartTimestamp: Long
    val startCount: Long

    data class Smart(
        override val key: ScenarioKey,
        override val name: String,
        override val lastStartTimestamp: Long,
        override val startCount: Long,
        val eventCount: Int,
        val groupCount: Int,
    ) : ExportableScenario

    /** @param repeatCount the number of times the actions are executed, null if infinite. */
    data class Dumb(
        override val key: ScenarioKey,
        override val name: String,
        override val lastStartTimestamp: Long,
        override val startCount: Long,
        val actionCount: Int,
        val repeatCount: Int?,
    ) : ExportableScenario
}

/**
 * @param sortSettings the sort and filters applied to [scenarios], shared with the scenario list. Null when the user
 *   has disabled the filters in the settings: the scenarios are then neither filtered nor sorted.
 * @param scenarios the exportable scenarios matching the filters, sorted.
 * @param exportableCount the number of exportable scenarios, before the filters.
 */
data class ExportableScenarios(
    val sortSettings: ScenarioSortSettings?,
    val scenarios: List<ExportableScenario>,
    val exportableCount: Int,
)

/** The scenarios that can be exported, filtered and sorted as the scenario list. Empty scenarios are left out. */
class GetExportableScenariosUseCase @Inject constructor(
    private val dumbRepository: IDumbRepository,
    private val smartRepository: SmartRepository,
    private val settingsRepository: SettingsRepository,
) {

    operator fun invoke(): Flow<ExportableScenarios> =
        combine(
            dumbRepository.dumbScenarios,
            smartRepository.scenarios,
            settingsRepository.scenarioSortSettings,
            settingsRepository.isFilterScenarioUiEnabledFlow,
        ) { dumbScenarios, smartScenarios, sortSettings, filtersEnabled ->
            val exportable =
                dumbScenarios.mapNotNull { it.toExportable() } + smartScenarios.mapNotNull { it.toExportable() }

            ExportableScenarios(
                sortSettings = sortSettings.takeIf { filtersEnabled },
                scenarios = if (filtersEnabled) exportable.sortAndFilter(sortSettings) else exportable,
                exportableCount = exportable.size,
            )
        }

    private fun Scenario.toExportable(): ExportableScenario.Smart? =
        if (eventCount == 0) null
        else ExportableScenario.Smart(
            key = ScenarioKey(ScenarioKey.Type.SMART, id.databaseId),
            name = name,
            lastStartTimestamp = stats?.lastStartTimestampMs ?: 0,
            startCount = stats?.startCount ?: 0,
            eventCount = eventCount,
            groupCount = eventGroups.size,
        )

    private fun DumbScenario.toExportable(): ExportableScenario.Dumb? =
        if (dumbActions.isEmpty()) null
        else ExportableScenario.Dumb(
            key = ScenarioKey(ScenarioKey.Type.DUMB, id.databaseId),
            name = name,
            lastStartTimestamp = stats?.lastStartTimestampMs ?: 0,
            startCount = stats?.startCount ?: 0,
            actionCount = dumbActions.size,
            repeatCount = if (isRepeatInfinite) null else repeatCount,
        )
}

/** Same order as the scenario list. */
private fun List<ExportableScenario>.sortAndFilter(sortSettings: ScenarioSortSettings): List<ExportableScenario> {
    val filtered = filter { scenario ->
        when (scenario) {
            is ExportableScenario.Smart -> sortSettings.showSmartScenario
            is ExportableScenario.Dumb -> sortSettings.showDumbScenario
        }
    }

    return when (sortSettings.type) {
        ScenarioSortType.NAME -> {
            val comparator = compareBy(String.CASE_INSENSITIVE_ORDER) { scenario: ExportableScenario -> scenario.name }
            filtered.sortedWith(if (sortSettings.inverted) comparator.reversed() else comparator)
        }

        ScenarioSortType.RECENT ->
            if (sortSettings.inverted) filtered.sortedBy { it.lastStartTimestamp }
            else filtered.sortedByDescending { it.lastStartTimestamp }

        ScenarioSortType.MOST_USED ->
            if (sortSettings.inverted) filtered.sortedBy { it.startCount }
            else filtered.sortedByDescending { it.startCount }
    }
}
