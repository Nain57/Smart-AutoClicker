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
import android.os.Build

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry

import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.entity.ConditionTargetType
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationConditionPositionType
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationValueType
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.database.utils.assertColumnEquals
import com.buzbuz.smartautoclicker.core.database.utils.assertColumnNull
import com.buzbuz.smartautoclicker.core.database.utils.assertCountEquals
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Scenario
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26EventGroup
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV28ChangeCounter
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV28Event
import com.buzbuz.smartautoclicker.core.database.utils.getV29Action
import com.buzbuz.smartautoclicker.core.database.utils.getV29Event

import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Tests the [Migration28to29]. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class Migration28to29Tests {

    private companion object {
        private const val OLD_DB_VERSION = 28
        private const val NEW_DB_VERSION = 29

        private const val GROUP_ID = 1L
        private const val EVENT_ID = 10L

        private const val EXECUTION_FLOW_COLUMN = "execution_flow"
        private const val LEGACY_KEEP_DETECTING_COLUMN = "keep_detecting"

        private const val CONDITION_ID = 42L
        private const val COUNTER_CONDITION_TARGET_TYPE_COLUMN = "counter_operation_condition_target_type"
        private const val COUNTER_CONDITION_ID_COLUMN = "counter_operation_condition_id"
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
    fun migrate_keepDetectingFalse_breakFrame() =
        assertExecutionFlow(EventExecutionFlowType.BREAK_FRAME, keepDetecting = false)

    @Test
    fun migrate_keepDetectingNull_breakFrame() =
        assertExecutionFlow(EventExecutionFlowType.BREAK_FRAME, keepDetecting = null)

    @Test
    fun migrate_keepDetectingTrue_continue() =
        assertExecutionFlow(EventExecutionFlowType.CONTINUE, keepDetecting = true)

    @Test
    fun migrate_keepDetectingColumnDropped() {
        createV28Database { execSQL(getInsertV28Event(EVENT_ID, GROUP_ID, "event", keepDetecting = true)) }

        migrate().use { dbV29 ->
            dbV29.query(getV29Event(EVENT_ID)).use { cursor ->
                assertEquals(-1, cursor.getColumnIndex(LEGACY_KEEP_DETECTING_COLUMN))
            }
        }
    }

    @Test
    fun migrate_otherValuesKept() {
        createV28Database { execSQL(getInsertV28Event(EVENT_ID, GROUP_ID, "event", keepDetecting = true, priority = 3)) }

        migrate().use { dbV29 ->
            dbV29.query(getV29Event(EVENT_ID)).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                cursor.assertColumnEquals(GROUP_ID, "group_id")
                cursor.assertColumnEquals("event", "name")
                cursor.assertColumnEquals(3, "priority")
                cursor.assertColumnEquals(false, "enabled_on_start")
                cursor.assertColumnEquals(1500L, "detecetion_cooldown_ms")
            }
        }
    }

    @Test
    fun migrate_severalEvents_eachConverted() {
        createV28Database {
            execSQL(getInsertV28Event(1L, GROUP_ID, "event 1", keepDetecting = true, priority = 0))
            execSQL(getInsertV28Event(2L, GROUP_ID, "event 2", keepDetecting = false, priority = 1))
            execSQL(getInsertV28Event(3L, GROUP_ID, "event 3", keepDetecting = true, priority = 2))
        }

        migrate().use { dbV29 ->
            listOf(
                1L to EventExecutionFlowType.CONTINUE,
                2L to EventExecutionFlowType.BREAK_FRAME,
                3L to EventExecutionFlowType.CONTINUE,
            ).forEach { (eventId, expectedFlow) ->
                dbV29.query(getV29Event(eventId)).use { cursor ->
                    cursor.moveToFirst()
                    cursor.assertColumnEquals(expectedFlow, EXECUTION_FLOW_COLUMN)
                }
            }
        }
    }

    @Test
    fun migrate_changeCounterOnCondition_specificTarget() {
        createV28Database {
            execSQL(getInsertV28Event(EVENT_ID, GROUP_ID, "event", keepDetecting = false))
            execSQL(
                getInsertV28ChangeCounter(
                    id = 1L,
                    eventId = EVENT_ID,
                    counterOperationValueType = CounterOperationValueType.CONDITION.name,
                    counterOperationConditionId = CONDITION_ID,
                    counterOperationConditionPositionType = CounterOperationConditionPositionType.CONDITION_TOP.name,
                )
            )
        }

        migrate().use { dbV29 ->
            dbV29.query(getV29Action(1L)).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                cursor.assertColumnEquals(ConditionTargetType.SPECIFIC.name, COUNTER_CONDITION_TARGET_TYPE_COLUMN)
                cursor.assertColumnEquals(CONDITION_ID, COUNTER_CONDITION_ID_COLUMN)
                cursor.assertColumnEquals(
                    CounterOperationConditionPositionType.CONDITION_TOP.name,
                    "counter_operation_condition_position_type",
                )
            }
        }
    }

    @Test
    fun migrate_changeCounterNotOnCondition_noTarget() {
        createV28Database {
            execSQL(getInsertV28Event(EVENT_ID, GROUP_ID, "event", keepDetecting = false))
            execSQL(
                getInsertV28ChangeCounter(
                    id = 1L,
                    eventId = EVENT_ID,
                    counterOperationValueType = CounterOperationValueType.NUMBER.name,
                    counterOperationValue = 3.0,
                )
            )
            execSQL(
                getInsertV28ChangeCounter(
                    id = 2L,
                    eventId = EVENT_ID,
                    counterOperationValueType = CounterOperationValueType.CONDITION.name,
                    counterOperationConditionId = null,
                )
            )
        }

        migrate().use { dbV29 ->
            listOf(1L, 2L).forEach { actionId ->
                dbV29.query(getV29Action(actionId)).use { cursor ->
                    cursor.assertCountEquals(1)
                    cursor.moveToFirst()
                    cursor.assertColumnNull(COUNTER_CONDITION_TARGET_TYPE_COLUMN)
                }
            }
        }
    }

    private fun assertExecutionFlow(expectedFlow: EventExecutionFlowType, keepDetecting: Boolean?) {
        createV28Database { execSQL(getInsertV28Event(EVENT_ID, GROUP_ID, "event", keepDetecting)) }

        migrate().use { dbV29 ->
            dbV29.query(getV29Event(EVENT_ID)).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                cursor.assertColumnEquals(expectedFlow, EXECUTION_FLOW_COLUMN)
            }
        }
    }

    private fun createV28Database(content: SupportSQLiteDatabase.() -> Unit) {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV26EventGroup(GROUP_ID, 1L, "group"))
            content()
            close()
        }
    }

    private fun migrate(): SupportSQLiteDatabase =
        helper.runMigrationsAndValidate(dbPath, NEW_DB_VERSION, true, Migration28to29)
}
