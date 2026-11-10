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
package com.buzbuz.smartautoclicker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.buzbuz.smartautoclicker.core.base.interfaces.EntityWithId
import com.buzbuz.smartautoclicker.core.database.EVENT_GROUP_TABLE
import kotlinx.serialization.Serializable

/**
 * Entity defining a group of events.
 *
 * A group sits between a scenario and its events: a scenario has a "one to many" relation with its groups, and each
 * group has a "one to many" relation with its [EventEntity].
 *
 * It is always associated to a [ScenarioEntity] via its foreign key [EventGroupEntity.scenarioId]. Deletion of a
 * scenario will lead to the automatic deletion of all groups with the same scenarioId, and of their events.
 *
 * To get the group with its complete events, you can use [CompleteEventGroupEntity].
 *
 * @param id unique identifier for a group. Also the primary key in the table.
 * @param scenarioId identifier of this group's scenario. Reference the key [ScenarioEntity.id] in scenario_table.
 * @param name name of this group.
 * @param enabledOnStart if true, the events of this group will be evaluated while the scenario is playing.
 * @param priority the order in the scenario. Lowest priority group will always be checked first when detecting.
 */
@Entity(
    tableName = EVENT_GROUP_TABLE,
    indices = [Index("scenario_id")],
    foreignKeys = [ForeignKey(
        entity = ScenarioEntity::class,
        parentColumns = ["id"],
        childColumns = ["scenario_id"],
        onDelete = ForeignKey.CASCADE
    )]
)
@Serializable
internal data class EventGroupEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name= "id") override val id: Long,
    @ColumnInfo(name = "scenario_id") val scenarioId: Long,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "enabled_on_start") val enabledOnStart: Boolean,
    @ColumnInfo(name = "priority") val priority: Int,
): EntityWithId

/**
 * Entity embedding a group and its complete events.
 *
 * @param group the group entity.
 * @param events the complete events of this group.
 */
@Serializable
internal data class CompleteEventGroupEntity(
    @Embedded val group: EventGroupEntity,
    @Relation(
        entity = EventEntity::class,
        parentColumn = "id",
        entityColumn = "group_id"
    )
    val events: List<CompleteEventEntity>,
)

/**
 * Entity embedding a group and its events, without their actions and conditions.
 *
 * @param group the group entity.
 * @param events the events of this group.
 */
@Serializable
internal data class EventGroupWithEvents(
    @Embedded val group: EventGroupEntity,
    @Relation(
        entity = EventEntity::class,
        parentColumn = "id",
        entityColumn = "group_id"
    )
    val events: List<EventEntity>,
)