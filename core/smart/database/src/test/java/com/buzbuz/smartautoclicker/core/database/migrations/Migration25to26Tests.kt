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

import android.content.Context
import android.database.Cursor
import android.os.Build

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry

import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.utils.assertColumnEquals
import com.buzbuz.smartautoclicker.core.database.utils.assertColumnNull
import com.buzbuz.smartautoclicker.core.database.utils.assertCountEquals
import com.buzbuz.smartautoclicker.core.database.utils.getForeignKeyViolations
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Action
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Condition
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Event
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25EventToggle
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Scenario
import com.buzbuz.smartautoclicker.core.database.utils.getV26Actions
import com.buzbuz.smartautoclicker.core.database.utils.getV26Conditions
import com.buzbuz.smartautoclicker.core.database.utils.getV26Event
import com.buzbuz.smartautoclicker.core.database.utils.getV26EventGroups
import com.buzbuz.smartautoclicker.core.database.utils.getV26EventGroupsForScenario
import com.buzbuz.smartautoclicker.core.database.utils.getV26EventToggles
import com.buzbuz.smartautoclicker.core.database.utils.getV26Events
import com.buzbuz.smartautoclicker.core.database.utils.getV26EventsForGroup

import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Tests the [Migration25to26]. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class Migration25to26Tests {

    private companion object {
        private const val OLD_DB_VERSION = 25
        private const val NEW_DB_VERSION = 26

        private const val TYPE_SCREEN = "IMAGE_EVENT"
        private const val TYPE_TRIGGER = "TRIGGER_EVENT"

        private const val ID_COLUMN = "id"
        private const val NAME_COLUMN = "name"
        private const val PRIORITY_COLUMN = "priority"
        private const val ENABLED_ON_START_COLUMN = "enabled_on_start"
        private const val GROUP_SCENARIO_ID_COLUMN = "scenario_id"
        private const val EVENT_GROUP_ID_COLUMN = "group_id"
        private const val EVENT_KEEP_DETECTING_COLUMN = "keep_detecting"
        private const val EVENT_COOLDOWN_COLUMN = "detecetion_cooldown_ms"
        private const val CHILD_EVENT_ID_COLUMN = "eventId"
        private const val TOGGLE_ACTION_ID_COLUMN = "action_id"
        private const val TOGGLE_TYPE_COLUMN = "toggle_type"
        private const val TOGGLE_EVENT_ID_COLUMN = "toggle_event_id"
        private const val TOGGLE_EVENT_GROUP_ID_COLUMN = "toggle_event_group_id"
    }

    @get:Rule
    val helper: MigrationTestHelper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ClickDatabase::class.java,
    )

    private lateinit var dbPath: String

    @Before
    fun setUp() {
        dbPath = ApplicationProvider
            .getApplicationContext<Context>()
            .getDatabasePath("migration-test").path
    }

    @Test
    fun migrate_noEvents_noGroups() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventGroups()).use { cursor -> cursor.assertCountEquals(0) }
        dbV26.close()
    }

    @Test
    fun migrate_screenAndTriggerEvents_twoGroupsCreated() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false, cooldownMs = 0L))
            execSQL(getInsertV25Event(2L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventGroupsForScenario(1L)).use { cursor ->
            cursor.assertCountEquals(2)
            cursor.moveToFirst()
            cursor.assertColumnEquals(1L, GROUP_SCENARIO_ID_COLUMN)
            cursor.assertColumnEquals("Triggers", NAME_COLUMN)
            cursor.assertColumnEquals(0, PRIORITY_COLUMN)
            cursor.assertColumnEquals(true, ENABLED_ON_START_COLUMN)
            cursor.moveToNext()
            cursor.assertColumnEquals(1L, GROUP_SCENARIO_ID_COLUMN)
            cursor.assertColumnEquals("Screen", NAME_COLUMN)
            cursor.assertColumnEquals(1, PRIORITY_COLUMN)
            cursor.assertColumnEquals(true, ENABLED_ON_START_COLUMN)
        }
        dbV26.close()
    }

    @Test
    @Config(qualifiers = "fr")
    fun migrate_frenchLocale_localizedGroupNames() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false, cooldownMs = 0L))
            execSQL(getInsertV25Event(2L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventGroupsForScenario(1L)).use { cursor ->
            cursor.assertCountEquals(2)
            cursor.moveToFirst()
            cursor.assertColumnEquals("Déclencheurs", NAME_COLUMN)
            cursor.moveToNext()
            cursor.assertColumnEquals("Écran", NAME_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_onlyScreenEvents_onlyScreenGroupCreatedWithFirstPriority() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false, cooldownMs = 0L))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventGroupsForScenario(1L)).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals("Screen", NAME_COLUMN)
            cursor.assertColumnEquals(0, PRIORITY_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_onlyTriggerEvents_onlyTriggerGroupCreatedWithFirstPriority() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventGroupsForScenario(1L)).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals("Triggers", NAME_COLUMN)
            cursor.assertColumnEquals(0, PRIORITY_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_severalScenarios_eventsMovedToTheirScenarioGroups() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario 1"))
            execSQL(getInsertV25Scenario(2L, "scenario 2"))
            execSQL(getInsertV25Event(10L, 1L, "screen 1", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Event(20L, 2L, "screen 2", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Event(21L, 2L, "trigger 2", TYPE_TRIGGER, priority = -1))
            close()
        }

        val dbV26 = migrate()

        val scenario1ScreenGroup = dbV26.getGroupId(scenarioId = 1L, priority = 0)
        val scenario2TriggerGroup = dbV26.getGroupId(scenarioId = 2L, priority = 0)
        val scenario2ScreenGroup = dbV26.getGroupId(scenarioId = 2L, priority = 1)

        dbV26.assertEventGroup(eventId = 10L, expectedGroupId = scenario1ScreenGroup)
        dbV26.assertEventGroup(eventId = 20L, expectedGroupId = scenario2ScreenGroup)
        dbV26.assertEventGroup(eventId = 21L, expectedGroupId = scenario2TriggerGroup)
        dbV26.close()
    }

    @Test
    fun migrate_screenEvent_valuesKept() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 3, enabledOnStart = false,
                keepDetecting = false, cooldownMs = 1500L))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26Event(1L)).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals("screen", NAME_COLUMN)
            cursor.assertColumnEquals(3, PRIORITY_COLUMN)
            cursor.assertColumnEquals(false, ENABLED_ON_START_COLUMN)
            cursor.assertColumnEquals(false, EVENT_KEEP_DETECTING_COLUMN)
            cursor.assertColumnEquals(1500L, EVENT_COOLDOWN_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_screenEvent_nullValuesKept() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26Event(1L)).use { cursor ->
            cursor.moveToFirst()
            cursor.assertColumnNull(EVENT_KEEP_DETECTING_COLUMN)
            cursor.assertColumnNull(EVENT_COOLDOWN_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_triggerEvent_keepDetectingWithoutCooldown() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26Event(1L)).use { cursor ->
            cursor.moveToFirst()
            cursor.assertColumnEquals(true, EVENT_KEEP_DETECTING_COLUMN)
            cursor.assertColumnEquals(0L, EVENT_COOLDOWN_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_triggerEvent_enabledOnStartKept() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "enabled", TYPE_TRIGGER, priority = -1, enabledOnStart = true))
            execSQL(getInsertV25Event(2L, 1L, "disabled", TYPE_TRIGGER, priority = -1, enabledOnStart = false))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26Event(1L)).use { cursor ->
            cursor.moveToFirst()
            cursor.assertColumnEquals(true, ENABLED_ON_START_COLUMN)
        }
        dbV26.query(getV26Event(2L)).use { cursor ->
            cursor.moveToFirst()
            cursor.assertColumnEquals(false, ENABLED_ON_START_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_triggerEvents_priorityFollowsNameOrder() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "c", TYPE_TRIGGER, priority = -1))
            execSQL(getInsertV25Event(2L, 1L, "a", TYPE_TRIGGER, priority = -1))
            execSQL(getInsertV25Event(3L, 1L, "b", TYPE_TRIGGER, priority = -1))
            execSQL(getInsertV25Event(4L, 1L, "a", TYPE_TRIGGER, priority = -1))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventsForGroup(dbV26.getGroupId(scenarioId = 1L, priority = 0))).use { cursor ->
            cursor.assertCountEquals(4)
            listOf(2L to 0, 4L to 1, 3L to 2, 1L to 3).forEach { (expectedId, expectedPriority) ->
                cursor.moveToNext()
                cursor.assertColumnEquals(expectedId, ID_COLUMN)
                cursor.assertColumnEquals(expectedPriority, PRIORITY_COLUMN)
            }
        }
        dbV26.close()
    }

    @Test
    fun migrate_eventChildren_keptOnTheirEvent() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false, cooldownMs = 0L))
            execSQL(getInsertV25Event(2L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            execSQL(getInsertV25Condition(10L, 1L, "image", "ON_IMAGE_DETECTED"))
            execSQL(getInsertV25Condition(20L, 2L, "broadcast", "ON_BROADCAST_RECEIVED"))
            execSQL(getInsertV25Action(11L, 1L, "pause", "PAUSE"))
            execSQL(getInsertV25Action(21L, 2L, "toggle", "TOGGLE_EVENT"))
            execSQL(getInsertV25EventToggle(30L, actionId = 21L, toggleType = "ENABLE", toggleEventId = 1L))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26Conditions()).use { cursor ->
            cursor.assertCountEquals(2)
            listOf(10L to 1L, 20L to 2L).forEach { (conditionId, eventId) ->
                cursor.moveToNext()
                cursor.assertColumnEquals(conditionId, ID_COLUMN)
                cursor.assertColumnEquals(eventId, CHILD_EVENT_ID_COLUMN)
            }
        }
        dbV26.query(getV26Actions()).use { cursor ->
            cursor.assertCountEquals(2)
            listOf(11L to 1L, 21L to 2L).forEach { (actionId, eventId) ->
                cursor.moveToNext()
                cursor.assertColumnEquals(actionId, ID_COLUMN)
                cursor.assertColumnEquals(eventId, CHILD_EVENT_ID_COLUMN)
            }
        }
        dbV26.query(getV26EventToggles()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(21L, TOGGLE_ACTION_ID_COLUMN)
            cursor.assertColumnEquals(1L, TOGGLE_EVENT_ID_COLUMN)
            cursor.assertColumnNull(TOGGLE_EVENT_GROUP_ID_COLUMN)
        }
        dbV26.query(getForeignKeyViolations()).use { cursor -> cursor.assertCountEquals(0) }
        dbV26.close()
    }

    @Test
    fun migrate_eventToggles_targetEvents() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen1", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Event(2L, 1L, "screen2", TYPE_SCREEN, priority = 1, keepDetecting = false))
            execSQL(getInsertV25Action(10L, 1L, "toggle", "TOGGLE_EVENT"))
            execSQL(getInsertV25EventToggle(20L, actionId = 10L, toggleType = "ENABLE", toggleEventId = 1L))
            execSQL(getInsertV25EventToggle(21L, actionId = 10L, toggleType = "DISABLE", toggleEventId = 2L))
            execSQL(getInsertV25EventToggle(22L, actionId = 10L, toggleType = "TOGGLE", toggleEventId = 2L))
            close()
        }

        val dbV26 = migrate()

        dbV26.query(getV26EventToggles()).use { cursor ->
            cursor.assertCountEquals(3)
            listOf(
                Triple(20L, "ENABLE", 1L),
                Triple(21L, "DISABLE", 2L),
                Triple(22L, "TOGGLE", 2L),
            ).forEach { (toggleId, toggleType, targetId) ->
                cursor.moveToNext()
                cursor.assertColumnEquals(toggleId, ID_COLUMN)
                cursor.assertColumnEquals(10L, TOGGLE_ACTION_ID_COLUMN)
                cursor.assertColumnEquals(toggleType, TOGGLE_TYPE_COLUMN)
                cursor.assertColumnEquals(targetId, TOGGLE_EVENT_ID_COLUMN)
                cursor.assertColumnNull(TOGGLE_EVENT_GROUP_ID_COLUMN)
            }
        }
        dbV26.close()
    }

    @Test
    fun migrate_eventToggles_cascadeDeletedWithAction() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Action(10L, 1L, "toggle", "TOGGLE_EVENT"))
            execSQL(getInsertV25EventToggle(20L, actionId = 10L, toggleType = "ENABLE", toggleEventId = 1L))
            close()
        }

        val dbV26 = migrate()
        dbV26.execSQL("PRAGMA foreign_keys = ON")
        dbV26.execSQL("DELETE FROM action_table WHERE id = 10")

        dbV26.query(getV26EventToggles()).use { cursor -> cursor.assertCountEquals(0) }
        dbV26.close()
    }

    @Test
    fun migrate_eventToggles_cascadeDeletedWithTargetEvent() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen1", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Event(2L, 1L, "screen2", TYPE_SCREEN, priority = 1, keepDetecting = false))
            execSQL(getInsertV25Action(10L, 1L, "toggle", "TOGGLE_EVENT"))
            execSQL(getInsertV25EventToggle(20L, actionId = 10L, toggleType = "ENABLE", toggleEventId = 1L))
            execSQL(getInsertV25EventToggle(21L, actionId = 10L, toggleType = "DISABLE", toggleEventId = 2L))
            close()
        }

        val dbV26 = migrate()
        dbV26.execSQL("PRAGMA foreign_keys = ON")
        dbV26.execSQL("DELETE FROM event_table WHERE id = 2")

        dbV26.query(getV26EventToggles()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(20L, ID_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_eventToggles_eventGroupTargetInsertable() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Action(10L, 1L, "toggle", "TOGGLE_EVENT"))
            close()
        }

        val dbV26 = migrate()
        dbV26.execSQL("PRAGMA foreign_keys = ON")
        val groupId = dbV26.getGroupId(scenarioId = 1L, priority = 0)
        dbV26.execSQL(
            """
                INSERT INTO event_toggle_table (action_id, toggle_type, toggle_event_id, toggle_event_group_id)
                VALUES (10, "ENABLE", NULL, $groupId)
            """.trimIndent()
        )

        dbV26.query(getV26EventToggles()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnNull(TOGGLE_EVENT_ID_COLUMN)
            cursor.assertColumnEquals(groupId, TOGGLE_EVENT_GROUP_ID_COLUMN)
        }
        dbV26.query(getForeignKeyViolations()).use { cursor -> cursor.assertCountEquals(0) }
        dbV26.close()
    }

    @Test
    fun migrate_eventToggles_cascadeDeletedWithTargetEventGroup() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Event(2L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            execSQL(getInsertV25Action(10L, 1L, "toggle", "TOGGLE_EVENT"))
            close()
        }

        val dbV26 = migrate()
        dbV26.execSQL("PRAGMA foreign_keys = ON")
        val triggerGroupId = dbV26.getGroupId(scenarioId = 1L, priority = 0)
        val screenGroupId = dbV26.getGroupId(scenarioId = 1L, priority = 1)
        dbV26.execSQL(
            """
                INSERT INTO event_toggle_table (id, action_id, toggle_type, toggle_event_id, toggle_event_group_id)
                VALUES (20, 10, "ENABLE", NULL, $triggerGroupId), (21, 10, "DISABLE", NULL, $screenGroupId)
            """.trimIndent()
        )
        dbV26.execSQL("DELETE FROM event_group_table WHERE id = $triggerGroupId")

        dbV26.query(getV26EventToggles()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(21L, ID_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_scenarioDeleted_groupsAndEventsCascadeDeleted() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "deleted"))
            execSQL(getInsertV25Scenario(2L, "kept"))
            execSQL(getInsertV25Event(1L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Event(2L, 1L, "trigger", TYPE_TRIGGER, priority = -1))
            execSQL(getInsertV25Event(3L, 2L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false))
            execSQL(getInsertV25Condition(10L, 1L, "image", "ON_IMAGE_DETECTED"))
            execSQL(getInsertV25Action(11L, 1L, "pause", "PAUSE"))
            execSQL(getInsertV25Condition(30L, 3L, "image", "ON_IMAGE_DETECTED"))
            execSQL(getInsertV25Action(31L, 3L, "pause", "PAUSE"))
            close()
        }

        val dbV26 = migrate()
        dbV26.execSQL("PRAGMA foreign_keys = ON")
        dbV26.execSQL("DELETE FROM scenario_table WHERE id = 1")

        dbV26.query(getV26EventGroups()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(2L, GROUP_SCENARIO_ID_COLUMN)
        }
        dbV26.query(getV26Events()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(3L, ID_COLUMN)
        }
        dbV26.query(getV26Conditions()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(30L, ID_COLUMN)
        }
        dbV26.query(getV26Actions()).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(31L, ID_COLUMN)
        }
        dbV26.close()
    }

    @Test
    fun migrate_newEvent_idAfterMigratedEvents() {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV25Event(5L, 1L, "screen", TYPE_SCREEN, priority = 0, keepDetecting = false))
            close()
        }

        val dbV26 = migrate()
        val groupId = dbV26.getGroupId(scenarioId = 1L, priority = 0)
        dbV26.execSQL(
            "INSERT INTO event_table (group_id, name, operator, priority) VALUES ($groupId, \"new\", 1, 1)"
        )

        dbV26.query(getV26EventsForGroup(groupId)).use { cursor ->
            cursor.assertCountEquals(2)
            cursor.moveToLast()
            cursor.assertColumnEquals(6L, ID_COLUMN)
            cursor.assertColumnEquals(true, ENABLED_ON_START_COLUMN)
        }
        dbV26.close()
    }

    private fun migrate(): SupportSQLiteDatabase =
        helper.runMigrationsAndValidate(
            dbPath, NEW_DB_VERSION, true, Migration25to26(ApplicationProvider.getApplicationContext()),
        )

    private fun SupportSQLiteDatabase.getGroupId(scenarioId: Long, priority: Int): Long =
        query(getV26EventGroupsForScenario(scenarioId)).use { cursor ->
            while (cursor.moveToNext()) {
                if (cursor.getInt(PRIORITY_COLUMN) == priority) return@use cursor.getLong(ID_COLUMN)
            }
            throw AssertionError("No group with priority $priority for scenario $scenarioId")
        }

    private fun SupportSQLiteDatabase.assertEventGroup(eventId: Long, expectedGroupId: Long) =
        query(getV26Event(eventId)).use { cursor ->
            cursor.assertCountEquals(1)
            cursor.moveToFirst()
            cursor.assertColumnEquals(expectedGroupId, EVENT_GROUP_ID_COLUMN)
        }

    private fun Cursor.getInt(column: String): Int = getInt(getColumnIndexOrThrow(column))
    private fun Cursor.getLong(column: String): Long = getLong(getColumnIndexOrThrow(column))
}
