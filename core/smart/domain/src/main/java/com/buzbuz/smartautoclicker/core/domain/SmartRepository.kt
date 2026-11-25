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
package com.buzbuz.smartautoclicker.core.domain

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.core.domain.model.event.EventGroup
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.domain.model.scenario.ScenarioContent

import kotlinx.coroutines.flow.Flow

/**
 * Repository storing the information about the scenarios and their events.
 * Provide the access to the scenario, events, actions and conditions from the database and the conditions bitmap from
 * the application data folder.
 */
interface SmartRepository {

    /** The list of scenarios. */
    val scenarios: Flow<List<Scenario>>
    /** All image events from all scenarios.  */
    val allEvents: Flow<List<Event>>
    /** All event groups from all scenarios, with their events. */
    val allEventGroups: Flow<List<EventGroup>>
    /** All conditions from all events. */
    val allConditions: Flow<List<Condition>>
    /** All actions from all events. */
    val allActions: Flow<List<Action>>

    /** The total number of screen events */
    val eventsCount: Flow<Int>
    /** The total number of screen conditions. */
    val conditionsCount: Flow<Int>
    /** The total number of actions */
    val actionsCount: Flow<Int>

    /** Tells if there is image conditions that uses the legacy image format. */
    val legacyConditionsCount: Flow<Int>

    /**
     * Add a new scenario.
     *
     * @param scenario the scenario to add.
     * @return the identifier for the newly add scenario.
     */
    suspend fun addScenario(scenario: Scenario): Long

    /**
     * Create a copy of a scenario and insert it in the database.
     *
     * @param content the scenario to copy. Its identifiers must be temporary ones.
     *
     * @return the database id of the copy, or null if the copy has encountered an error.
     */
    suspend fun addScenarioCopy(content: ScenarioContent): Long?

    /**
     * Create a copy of a scenario and insert it in the database.
     *
     * @param scenarioId the identifier of scenario to copy.
     * @param copyName the name for the copy.
     *
     * @return true if the copy is successful, false if the scenario to copy can't be found or the copy has failed.
     */
    suspend fun addScenarioCopy(scenarioId: Long, copyName: String): Boolean

    /**
     * Update a scenario.
     *
     * @param scenario the scenario to update.
     * @param eventGroups the list of event groups for the scenario, with their events.
     * @param counters the list of counters for the scenario.
     */
    suspend fun updateScenario(scenario: Scenario, eventGroups: List<EventGroup>, counters: List<Counter>): Boolean

    /**
     * Rename a scenario, without changing its content.
     * Does nothing if the scenario can't be found.
     *
     * @param scenarioId the identifier of the scenario to rename.
     * @param name the new name of the scenario.
     */
    suspend fun renameScenario(scenarioId: Long, name: String)

    /**
     * Delete a scenario.
     * This will delete all of its actions and conditions as well. All associated bitmaps will be removed in unused.
     *
     * @param scenarioId the identifier of the scenario to delete.
     */
    suspend fun deleteScenario(scenarioId: Identifier)

    /**
     * Mark a scenario as used.
     * This will update the ScenarioStats for this scenario.
     *
     * @param scenarioId the identifier of the scenario to update the usage stats of.
     */
    suspend fun markAsUsed(scenarioId: Identifier)

    /**
     * Get the requested scenario.
     *
     * @param scenarioId the identifier of the scenario.
     * @return the scenario.
     */
    suspend fun getScenario(scenarioId: Long): Scenario?

    /**
     * Get the flow on th requested scenario.
     *
     * @param scenarioId the identifier of the scenario.
     * @return the scenario.
     */
    fun getScenarioFlow(scenarioId: Long): Flow<Scenario?>

    /**
     * Get the list of events for a given scenario.
     *
     * @param scenarioId the identifier of the scenario.
     * @return the list of events.
     */
    fun getEventsFlow(scenarioId: Long): Flow<List<Event>>

    /**
     * Get the list of events for a given scenario.
     *
     * @param scenarioId the identifier of the scenario.
     * @return the list of events.
     */
    suspend fun getEvents(scenarioId: Long): List<Event>

    /**
     * Get the list of event groups for a given scenario.
     *
     * @param scenarioId the identifier of the scenario.
     * @return the list of event groups with their events, ordered by priority.
     */
    suspend fun getEventGroups(scenarioId: Long): List<EventGroup>

    /**
     * Get the list of event groups for a given scenario.
     *
     * @param scenarioId the identifier of the scenario.
     * @return the list of event groups with their events, ordered by priority.
     */
    fun getEventGroupsFlow(scenarioId: Long): Flow<List<EventGroup>>

    /**
     * Get the list of counters for a given scenario.
     *
     * @param scenarioId the identifier of the scenario to ge the counters from.
     * @return the list of counters.
     */
    suspend fun getCounters(scenarioId: Long): List<Counter>

    /**
     * Get the list of counters for a given scenario.
     *
     * @param scenarioId the identifier of the scenario to ge the counters from.
     * @return the list of counters.
     */
    fun getCountersFlow(scenarioId: Long): Flow<List<Counter>>

    suspend fun migrateLegacyImageConditions(): Boolean

    /**
     * Get the name of a condition by its identifier.
     *
     * @param conditionId the identifier of the condition.
     * @return the name of the condition, or null if not found.
     */
    suspend fun getConditionName(conditionId: Identifier): String?

    /**
     * Get the name of an event by its identifier.
     *
     * @param eventId the identifier of the event.
     * @return the name of the event, or null if not found.
     */
    suspend fun getEventName(eventId: Identifier): String?

    /**
     * Get the name of an event group by its identifier.
     *
     * @param groupId the identifier of the event group.
     * @return the name of the event group, or null if not found.
     */
    suspend fun getEventGroupName(groupId: Identifier): String?
}
