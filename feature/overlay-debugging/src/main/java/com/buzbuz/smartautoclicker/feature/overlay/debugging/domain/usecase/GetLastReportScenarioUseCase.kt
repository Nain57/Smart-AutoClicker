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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase

import com.buzbuz.smartautoclicker.core.domain.IRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

import javax.inject.Inject

/**
 * The scenario referenced by the last debug report, and its events.
 * All flows emit null when there is no report, or when its scenario doesn't exist anymore.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class GetLastReportScenarioUseCase @Inject constructor(
    private val debuggingRepository: DebuggingRepository,
    private val smartRepository: IRepository,
) {

    fun scenario(): Flow<Scenario?> =
        debuggingRepository.getLastReportOverview().map { overview ->
            overview?.scenarioId?.let { id -> smartRepository.getScenario(id) }
        }

    fun screenEvents(): Flow<List<ScreenEvent>?> =
        scenario().flatMapLatest { scenario ->
            scenario?.id?.databaseId?.let { dbId -> smartRepository.getScreenEventsFlow(dbId) } ?: flowOf(null)
        }

    fun triggerEvents(): Flow<List<TriggerEvent>?> =
        scenario().flatMapLatest { scenario ->
            scenario?.id?.databaseId?.let { dbId -> smartRepository.getTriggerEventsFlow(dbId) } ?: flowOf(null)
        }
}
