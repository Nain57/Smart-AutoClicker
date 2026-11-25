/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.database.mapper

import com.buzbuz.smartautoclicker.core.base.ScenarioStats
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroupSummary
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario

internal object ScenarioTestsData {

    /* ------- Scenario Data ------- */

    const val SCENARIO_ID = 42L
    const val SCENARIO_NAME = "ClickScenario"
    const val SCENARIO_DETECTION_QUALITY = 500
    const val SCENARIO_RANDOMIZE = false

    fun getNewScenarioEntity(
        id: Long = SCENARIO_ID,
        name: String = SCENARIO_NAME,
        detectionQuality: Int = SCENARIO_DETECTION_QUALITY,
        randomize: Boolean = SCENARIO_RANDOMIZE,
    ) = ScenarioEntity(id, name, detectionQuality, 0.0, randomize)

    fun getNewScenario(
        id: Long = SCENARIO_ID,
        name: String = SCENARIO_NAME,
        detectionQuality: Int = SCENARIO_DETECTION_QUALITY,
        randomize: Boolean = SCENARIO_RANDOMIZE,
        keepScreenOn: Boolean = false,
        eventCount: Int = 0,
        stats: ScenarioStats? = null,
        eventGroups: List<EventGroupSummary> = emptyList(),
    ) = Scenario(id.asIdentifier(), name, detectionQuality, randomize, keepScreenOn, 0.0, eventCount, stats, eventGroups)

    fun defaultStats(): ScenarioStats =
        ScenarioStats(lastStartTimestampMs=0, startCount=0)
}