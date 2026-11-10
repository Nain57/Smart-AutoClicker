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
package com.buzbuz.smartautoclicker.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

import com.buzbuz.smartautoclicker.core.database.EVENT_GROUP_TABLE
import com.buzbuz.smartautoclicker.core.database.EVENT_TABLE
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity

import kotlinx.coroutines.flow.Flow

private const val JOIN_GROUP = "INNER JOIN $EVENT_GROUP_TABLE ON $EVENT_TABLE.group_id = $EVENT_GROUP_TABLE.id"
private const val ORDER_BY_GROUP_THEN_EVENT = "ORDER BY $EVENT_GROUP_TABLE.priority, $EVENT_TABLE.priority"

/** Allows to access and edit the events in the database. */
@Dao
internal abstract class EventDao {

    /**
     * Get the list of event identifier for a given scenario.
     *
     * @param scenarioId the identifier of the scenario to get the events from.
     * @return the flow on the list of events id.
     */
    @Transaction
    @Query("SELECT $EVENT_TABLE.id FROM $EVENT_TABLE $JOIN_GROUP WHERE $EVENT_GROUP_TABLE.scenario_id=:scenarioId")
    abstract suspend fun getEventsIds(scenarioId: Long): List<Long>

    /**
     * Get the list of events for a scenario ordered by group priority, then by event priority.
     *
     * @param scenarioId the identifier of the scenario to get the events from.
     * @return the list of events.
     */
    @Query("SELECT $EVENT_TABLE.* FROM $EVENT_TABLE $JOIN_GROUP WHERE $EVENT_GROUP_TABLE.scenario_id=:scenarioId $ORDER_BY_GROUP_THEN_EVENT")
    abstract suspend fun getEvents(scenarioId: Long): List<EventEntity>

    /**
     * Get the list of events from all scenarios, ordered by name.
     * @return the flow on the list of events.
     */
    @Transaction
    @Query("SELECT * FROM $EVENT_TABLE ORDER BY name")
    abstract fun getAllEventsFlow(): Flow<List<CompleteEventEntity>>

    /**
     * Get the list of complete events for a scenario ordered by group priority, then by event priority.
     *
     * @param scenarioId the identifier of the scenario to get the events from.
     * @return the list of complete events.
     */
    @Transaction
    @Query("SELECT $EVENT_TABLE.* FROM $EVENT_TABLE $JOIN_GROUP WHERE $EVENT_GROUP_TABLE.scenario_id=:scenarioId $ORDER_BY_GROUP_THEN_EVENT")
    abstract suspend fun getCompleteEvents(scenarioId: Long): List<CompleteEventEntity>

    /**
     * Get the list of complete events for a scenario ordered by group priority, then by event priority.
     *
     * @param scenarioId the identifier of the scenario to get the events from.
     * @return the flow on the list of complete events.
     */
    @Transaction
    @Query("SELECT $EVENT_TABLE.* FROM $EVENT_TABLE $JOIN_GROUP WHERE $EVENT_GROUP_TABLE.scenario_id=:scenarioId $ORDER_BY_GROUP_THEN_EVENT")
    abstract fun getCompleteEventsFlow(scenarioId: Long): Flow<List<CompleteEventEntity>>

    /** @return the flow on the count of events from all scenarios. */
    @Query("SELECT COUNT(*) FROM $EVENT_TABLE")
    abstract fun getEventsCount(): Flow<Int>

    /**
     * Get the name of an event by its identifier.
     *
     * @param eventId the identifier of the event.
     * @return the name of the event, or null if not found.
     */
    @Query("SELECT name FROM $EVENT_TABLE WHERE id=:eventId")
    abstract suspend fun getEventName(eventId: Long): String?

    /**
     * Add a list of events to the database.
     * @param events the events to be added.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    abstract suspend fun addEvents(events: List<EventEntity>): List<Long>

    /**
     * Update a list of events in the database.
     * @param events the events to be updated.
     */
    @Update
    abstract suspend fun updateEvent(events: List<EventEntity>)

    /**
     * Delete an event list from the database.
     * Actions and conditions of this event will be deleted as well due to the CASCADE action on event deletion.
     *
     * @param events the events to be deleted
     */
    @Delete
    abstract suspend fun deleteEvents(events: List<EventEntity>)
}