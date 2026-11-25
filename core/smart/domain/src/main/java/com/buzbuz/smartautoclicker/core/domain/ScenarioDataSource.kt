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
package com.buzbuz.smartautoclicker.core.domain

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.legacy.LegacyImageCondition
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent

import kotlinx.coroutines.flow.Flow

/**
 * Persistence of the smart scenarios.
 *
 * Implemented by the database module, this is the only entry point the domain uses to read and write scenarios. All
 * values are domain models; storage structures never leave the implementation.
 *
 * This should only be used by the domain [SmartRepository] implementation.
 */
interface ScenarioDataSource {

    fun scenarios(): Flow<List<Scenario>>

    fun allEvents(): Flow<List<Event>>

    fun allEventGroups(): Flow<List<EventGroup>>

    fun getAllConditions(): Flow<List<Condition>>

    fun getAllActions(): Flow<List<Action>>

    fun eventsCount(): Flow<Int>

    fun conditionsCount(): Flow<Int>

    fun actionsCount(): Flow<Int>

    suspend fun getScenario(scenarioId: Long): Scenario?

    fun getScenarioFlow(scenarioId: Long): Flow<Scenario?>

    /**
     * Get a scenario and all of its content, with temporary identifiers.
     * The returned content is ready to be inserted as a new scenario with [addCompleteScenario].
     */
    suspend fun getScenarioContentCopy(scenarioId: Long): ScenarioContent?

    /** @return the events of all groups of the scenario, ordered by group priority, then by event priority. */
    suspend fun getEvents(scenarioId: Long): List<Event>

    /** @return the events of all groups of the scenario, ordered by group priority, then by event priority. */
    fun getEventsFlow(scenarioId: Long): Flow<List<Event>>

    /** @return the event groups of the scenario with their events, ordered by priority. */
    suspend fun getEventGroups(scenarioId: Long): List<EventGroup>

    /** @return the event groups of the scenario with their events, ordered by priority. */
    fun getEventGroupsFlow(scenarioId: Long): Flow<List<EventGroup>>

    suspend fun getCounters(scenarioId: Long): List<Counter>

    fun getCountersFlow(scenarioId: Long): Flow<List<Counter>>

    suspend fun getImageConditionPathUsageCount(path: String): Int

    suspend fun getConditionName(conditionId: Long): String?

    suspend fun getEventName(eventId: Long): String?

    suspend fun getEventGroupName(groupId: Long): String?

    suspend fun addScenario(scenario: Scenario): Long

    suspend fun deleteScenario(scenarioId: Identifier, onImageConditionsRemoved: suspend (List<String>) -> Unit)

    /** @return the database id of the inserted scenario, or null if the insertion has failed. */
    suspend fun addCompleteScenario(
        content: ScenarioContent,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ): Long?

    suspend fun updateScenario(
        scenario: Scenario,
        eventGroups: List<EventGroup>,
        counters: List<Counter>,
        onImageConditionsRemoved: suspend (List<String>) -> Unit,
    ): Boolean

    /** Change the name of a scenario, without changing its content. */
    suspend fun renameScenario(scenarioId: Long, name: String)

    suspend fun markAsUsed(scenarioDbId: Long)

    suspend fun getLegacyImageConditions(): List<LegacyImageCondition>

    fun getLegacyImageConditionsFlow(): Flow<List<LegacyImageCondition>>

    suspend fun updateLegacyImageConditionPath(conditionId: Long, newPath: String)
}
