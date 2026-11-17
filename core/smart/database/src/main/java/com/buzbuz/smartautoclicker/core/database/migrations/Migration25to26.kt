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
package com.buzbuz.smartautoclicker.core.database.migrations

import android.content.ContentValues
import android.content.Context
import androidx.room.ForeignKey
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.buzbuz.smartautoclicker.core.base.migrations.SQLiteColumn
import com.buzbuz.smartautoclicker.core.base.migrations.SQLiteTable
import com.buzbuz.smartautoclicker.core.base.migrations.copyColumn
import com.buzbuz.smartautoclicker.core.base.migrations.forEachRow
import com.buzbuz.smartautoclicker.core.base.migrations.getSQLiteTableReference
import com.buzbuz.smartautoclicker.core.database.ACTION_TABLE
import com.buzbuz.smartautoclicker.core.database.EVENT_GROUP_TABLE
import com.buzbuz.smartautoclicker.core.database.EVENT_TABLE
import com.buzbuz.smartautoclicker.core.database.EVENT_TOGGLE_TABLE
import com.buzbuz.smartautoclicker.core.database.R
import com.buzbuz.smartautoclicker.core.database.SCENARIO_TABLE

/**
 * Migration from database v25 to v26.
 *
 * Changes:
 * * introduces the event groups, between the scenario and its events.
 * * removes the event type: screen and trigger events are now the same, and can mix both kinds of conditions.
 * * event toggles can now target an event or an event group: `toggle_event_id` becomes nullable, and the nullable
 *   `toggle_event_group_id` column is added, with a foreign key on the event group table. All existing toggles target
 *   an event.
 *
 * For each scenario, the former trigger events are moved into a "Triggers" group, and the former screen events into a
 * "Screen" group. A group is only created if the scenario has events of that kind, and group priorities start at 0 in
 * that order: the screen group has priority 1 after a trigger group, or 0 if it is the only group. Group names are
 * localized, matching the names the former trigger/screen events tabs had in the user's language.
 *
 * Former trigger events are now evaluated in the same loop as screen events, so to keep their previous behaviour:
 * * they keep detecting, otherwise a fulfilled trigger would stop the evaluation of the screen events for the frame.
 * * they have no cooldown.
 * * they are ordered by name, as they were before, instead of the -1 priority they all shared.
 */
internal class Migration25to26(private val context: Context) : Migration(25, 26) {

    private companion object {
        private const val LEGACY_TYPE_TRIGGER_EVENT = "TRIGGER_EVENT"
        private const val LEGACY_TRIGGER_EVENT_CLAUSE = "`type` = \"$LEGACY_TYPE_TRIGGER_EVENT\""
        private const val LEGACY_SCREEN_EVENT_CLAUSE = "`type` != \"$LEGACY_TYPE_TRIGGER_EVENT\""

        private const val FIRST_GROUP_PRIORITY = 0

        private val legacyEventScenarioIdColumn = SQLiteColumn.Long("scenario_id")
        /** Added to the legacy event table to fill it before recreating the table with the foreign key on the group. */
        private val legacyEventGroupIdColumn = SQLiteColumn.Long("group_id", isNotNull = false)
    }

    override fun migrate(db: SupportSQLiteDatabase) {
        db.getSQLiteTableReference(EVENT_GROUP_TABLE, EventGroupTableColumns.id).apply {
            createTable(columns = EventGroupTableColumns.allColumns())
            createIndex(EventGroupTableColumns.scenarioId)
        }

        val eventTable = db.getSQLiteTableReference(EVENT_TABLE).apply {
            alterTableAddColumn(legacyEventGroupIdColumn)
        }
        val scenariosWithTriggerGroup = eventTable.moveTriggerEventsToGroups(db)
        eventTable.moveScreenEventsToGroups(db, scenariosWithTriggerGroup)
        eventTable.recreateEventTableWithGroups(db)

        db.getSQLiteTableReference(EVENT_TOGGLE_TABLE).recreateEventToggleTableWithTargets(db)
    }

    /** @return the ids of the scenarios a trigger group has been created for. */
    private fun SQLiteTable.moveTriggerEventsToGroups(db: SupportSQLiteDatabase): Set<Long> =
        getScenarioIdsWithEvents(LEGACY_TRIGGER_EVENT_CLAUSE).onEach { scenarioId ->
            val groupId = db.insertEventGroup(
                scenarioId = scenarioId,
                name = context.getString(R.string.migration_event_group_name_trigger),
                priority = FIRST_GROUP_PRIORITY,
            )

            getEventIds("WHERE `scenario_id` = $scenarioId AND $LEGACY_TRIGGER_EVENT_CLAUSE ORDER BY `name`, `id`")
                .forEachIndexed { index, eventId ->
                    update(
                        extraClause = "WHERE `id` = $eventId",
                        contentValues = ContentValues().apply {
                            put(legacyEventGroupIdColumn.name, groupId)
                            put(EventTableColumns.priority.name, index)
                            put(EventTableColumns.keepDetecting.name, 1)
                            put(EventTableColumns.detectionCooldownMs.name, 0L)
                        },
                    )
                }
        }.toSet()

    private fun SQLiteTable.moveScreenEventsToGroups(db: SupportSQLiteDatabase, scenariosWithTriggerGroup: Set<Long>) {
        getScenarioIdsWithEvents(LEGACY_SCREEN_EVENT_CLAUSE).forEach { scenarioId ->
            val groupId = db.insertEventGroup(
                scenarioId = scenarioId,
                name = context.getString(R.string.migration_event_group_name_screen),
                priority =
                    if (scenarioId in scenariosWithTriggerGroup) FIRST_GROUP_PRIORITY + 1
                    else FIRST_GROUP_PRIORITY,
            )

            update(
                extraClause = "WHERE `scenario_id` = $scenarioId AND $LEGACY_SCREEN_EVENT_CLAUSE",
                contentValues = ContentValues().apply {
                    put(legacyEventGroupIdColumn.name, groupId)
                },
            )
        }
    }

    private fun SupportSQLiteDatabase.insertEventGroup(scenarioId: Long, name: String, priority: Int): Long =
        getSQLiteTableReference(EVENT_GROUP_TABLE, EventGroupTableColumns.id).insertIntoValues(
            ContentValues().apply {
                put(EventGroupTableColumns.scenarioId.name, scenarioId)
                put(EventGroupTableColumns.name.name, name)
                put(EventGroupTableColumns.enabledOnStart.name, 1)
                put(EventGroupTableColumns.priority.name, priority)
            }
        )

    /**
     * SQLite can't add a foreign key to an existing table, so the event table is recreated. Event ids are kept, so the
     * actions, conditions and event toggles referencing them stay valid.
     */
    private fun SQLiteTable.recreateEventTableWithGroups(db: SupportSQLiteDatabase) {
        val newEventTable = db.getSQLiteTableReference("${EVENT_TABLE}_new", EventTableColumns.id).apply {
            createTable(columns = EventTableColumns.allColumns())
            insertIntoSelect(
                fromTableName = this@recreateEventTableWithGroups.tableName,
                columnsToFromColumns = (EventTableColumns.allColumns() + EventTableColumns.id)
                    .map { column -> copyColumn(column.name) }
                    .toTypedArray(),
            )
        }

        dropTable()
        newEventTable.alterTableRename(EVENT_TABLE)
        newEventTable.createIndex(EventTableColumns.groupId)
    }

    /** SQLite can't drop the NOT NULL constraint of `toggle_event_id` in place, so the event toggle table is recreated. */
    private fun SQLiteTable.recreateEventToggleTableWithTargets(db: SupportSQLiteDatabase) {
        val newEventToggleTable = db.getSQLiteTableReference(
            tableName = "${EVENT_TOGGLE_TABLE}_new",
            primaryKey = EventToggleTableColumns.id,
        ).apply {
            createTable(columns = EventToggleTableColumns.allColumns())
            insertIntoSelect(
                fromTableName = this@recreateEventToggleTableWithTargets.tableName,
                columnsToFromColumns = arrayOf(
                    copyColumn(EventToggleTableColumns.id.name),
                    copyColumn(EventToggleTableColumns.actionId.name),
                    copyColumn(EventToggleTableColumns.toggleType.name),
                    copyColumn(EventToggleTableColumns.toggleEventId.name),
                    EventToggleTableColumns.toggleEventGroupId.name to "NULL",
                ),
            )
        }

        dropTable()
        newEventToggleTable.alterTableRename(EVENT_TOGGLE_TABLE)
        newEventToggleTable.createIndex(EventToggleTableColumns.actionId)
        newEventToggleTable.createIndex(EventToggleTableColumns.toggleEventId)
        newEventToggleTable.createIndex(EventToggleTableColumns.toggleEventGroupId)
    }

    private fun SQLiteTable.getScenarioIdsWithEvents(eventClause: String): List<Long> = buildList {
        forEachRow(
            extraClause = "WHERE $eventClause",
            distinct = true,
            columnA = legacyEventScenarioIdColumn,
        ) { scenarioId -> if (scenarioId != null) add(scenarioId) }
    }

    private fun SQLiteTable.getEventIds(extraClause: String): List<Long> = buildList {
        forEachRow(
            extraClause = extraClause,
            columnA = EventTableColumns.id,
        ) { eventId -> if (eventId != null) add(eventId) }
    }
}

private object EventGroupTableColumns {

    val id = SQLiteColumn.PrimaryKey("id")
    val scenarioId = SQLiteColumn.ForeignKey(
        name = "scenario_id",
        referencedTable = SCENARIO_TABLE,
        referencedColumn = "id",
        deleteAction = ForeignKey.CASCADE,
    )

    val name = SQLiteColumn.Text("name")
    val enabledOnStart = SQLiteColumn.Boolean("enabled_on_start")
    val priority = SQLiteColumn.Int("priority")

    fun allColumns(): Set<SQLiteColumn<*>> =
        setOf(scenarioId, name, enabledOnStart, priority)
}

private object EventTableColumns {

    val id = SQLiteColumn.PrimaryKey("id")
    val groupId = SQLiteColumn.ForeignKey(
        name = "group_id",
        referencedTable = EVENT_GROUP_TABLE,
        referencedColumn = "id",
        deleteAction = ForeignKey.CASCADE,
    )

    val name = SQLiteColumn.Text("name")
    val operator = SQLiteColumn.Int("operator")
    val priority = SQLiteColumn.Int("priority")
    val enabledOnStart = SQLiteColumn.Boolean("enabled_on_start", defaultValue = "1")
    val keepDetecting = SQLiteColumn.Boolean("keep_detecting", isNotNull = false)
    val detectionCooldownMs = SQLiteColumn.Long("detecetion_cooldown_ms", isNotNull = false)

    fun allColumns(): Set<SQLiteColumn<*>> =
        setOf(groupId, name, operator, priority, enabledOnStart, keepDetecting, detectionCooldownMs)
}

private object EventToggleTableColumns {

    val id = SQLiteColumn.PrimaryKey("id")
    val actionId = SQLiteColumn.ForeignKey(
        name = "action_id",
        referencedTable = ACTION_TABLE,
        referencedColumn = "id",
        deleteAction = ForeignKey.CASCADE,
    )

    val toggleType = SQLiteColumn.Text("toggle_type")
    val toggleEventId = SQLiteColumn.ForeignKey(
        name = "toggle_event_id",
        isNotNull = false,
        referencedTable = EVENT_TABLE,
        referencedColumn = "id",
        deleteAction = ForeignKey.CASCADE,
    )
    val toggleEventGroupId = SQLiteColumn.ForeignKey(
        name = "toggle_event_group_id",
        isNotNull = false,
        referencedTable = EVENT_GROUP_TABLE,
        referencedColumn = "id",
        deleteAction = ForeignKey.CASCADE,
    )

    fun allColumns(): Set<SQLiteColumn<*>> =
        setOf(actionId, toggleType, toggleEventId, toggleEventGroupId)
}
