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
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Scenario
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26Event
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26EventGroup
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26GestureFinger
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26PressOnCondition
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26PressOnLiteral
import com.buzbuz.smartautoclicker.core.database.utils.getV27Conditions
import com.buzbuz.smartautoclicker.core.database.utils.getV27Events
import com.buzbuz.smartautoclicker.core.database.utils.getV27GestureFingerMotion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Tests the [Migration26to27]. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class Migration26to27Tests {

    private companion object {
        private const val OLD_DB_VERSION = 26
        private const val NEW_DB_VERSION = 27

        private const val OPERATOR_AND = 1
        private const val OPERATOR_OR = 2

        private const val CONDITION_TYPE_IMAGE = "ON_IMAGE_DETECTED"
        private const val ACTION_TYPE_CLICK = "CLICK"
        private const val ACTION_TYPE_GESTURE = "GESTURE"

        private const val TARGET_FIRST_DETECTED = "FIRST_DETECTED"
        private const val TARGET_SPECIFIC = "SPECIFIC"

        private const val ID_COLUMN = "id"
        private const val NAME_COLUMN = "name"
        private const val GROUP_ID_COLUMN = "group_id"
        private const val PRIORITY_COLUMN = "priority"
        private const val CONDITION_OPERATOR_COLUMN = "operator"
        private const val CONDITION_OPENING_PARENTHESES_COLUMN = "opening_parentheses"
        private const val CONDITION_CLOSING_PARENTHESES_COLUMN = "closing_parentheses"
        private const val MOTION_CONDITION_ID_COLUMN = "condition_id"
        private const val MOTION_CONDITION_TARGET_TYPE_COLUMN = "condition_target_type"
        private const val MOTION_X_COORDINATE_TYPE_COLUMN = "x_coordinate_type"
        private const val MOTION_X_LITERAL_COLUMN = "x_literal"
        private const val MOTION_Y_LITERAL_COLUMN = "y_literal"
        private const val EVENT_LEGACY_OPERATOR_COLUMN = "operator"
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
    fun migrate_andEvent_conditionsOperatorAndWithoutParentheses() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_AND)
            execSQL(getInsertV25Condition(10L, 1L, "condition 1", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Condition(11L, 1L, "condition 2", CONDITION_TYPE_IMAGE))
        }

        migrate().use { dbV27 ->
            dbV27.query(getV27Conditions()).use { cursor ->
                cursor.assertCountEquals(2)
                while (cursor.moveToNext()) cursor.assertConditionLink(OPERATOR_AND)
            }
        }
    }

    @Test
    fun migrate_orEvent_conditionsOperatorOrWithoutParentheses() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_OR)
            execSQL(getInsertV25Condition(10L, 1L, "condition 1", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Condition(11L, 1L, "condition 2", CONDITION_TYPE_IMAGE))
        }

        migrate().use { dbV27 ->
            dbV27.query(getV27Conditions()).use { cursor ->
                cursor.assertCountEquals(2)
                while (cursor.moveToNext()) cursor.assertConditionLink(OPERATOR_OR)
            }
        }
    }

    @Test
    fun migrate_andAndOrEvents_conditionsTakeTheirEventOperator() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_AND)
            insertEvent(eventId = 2L, operator = OPERATOR_OR, priority = 1)
            execSQL(getInsertV25Condition(10L, 1L, "and condition", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Condition(20L, 2L, "or condition", CONDITION_TYPE_IMAGE))
        }

        migrate().use { dbV27 ->
            dbV27.query(getV27Conditions()).use { cursor ->
                cursor.assertCountEquals(2)
                cursor.moveToFirst()
                cursor.assertColumnEquals(10L, ID_COLUMN)
                cursor.assertConditionLink(OPERATOR_AND)
                cursor.moveToNext()
                cursor.assertColumnEquals(20L, ID_COLUMN)
                cursor.assertConditionLink(OPERATOR_OR)
            }
        }
    }

    @Test
    fun migrate_andEvent_clickOnCondition_specificTarget() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_AND)
            execSQL(getInsertV25Condition(10L, 1L, "condition", CONDITION_TYPE_IMAGE))
            insertActionWithPresses(actionId = 100L, eventId = 1L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnCondition(1000L, fingerId, conditionId = 10L))
            }
        }

        migrate().use { dbV27 -> dbV27.assertMotionTarget(1000L, TARGET_SPECIFIC, expectedConditionId = 10L) }
    }

    @Test
    fun migrate_andEvent_clickOnConditionWithoutId_firstDetectedTarget() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_AND)
            execSQL(getInsertV25Condition(10L, 1L, "condition", CONDITION_TYPE_IMAGE))
            insertActionWithPresses(actionId = 100L, eventId = 1L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnCondition(1000L, fingerId, conditionId = null))
            }
        }

        migrate().use { dbV27 -> dbV27.assertMotionTarget(1000L, TARGET_FIRST_DETECTED, expectedConditionId = null) }
    }

    @Test
    fun migrate_orEvent_clickOnCondition_firstDetectedTarget() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_OR)
            execSQL(getInsertV25Condition(10L, 1L, "condition", CONDITION_TYPE_IMAGE))
            insertActionWithPresses(actionId = 100L, eventId = 1L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnCondition(1000L, fingerId, conditionId = null))
            }
        }

        migrate().use { dbV27 -> dbV27.assertMotionTarget(1000L, TARGET_FIRST_DETECTED, expectedConditionId = null) }
    }

    @Test
    fun migrate_orEvent_clickOnConditionWithId_firstDetectedTargetWithoutId() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_OR)
            execSQL(getInsertV25Condition(10L, 1L, "condition", CONDITION_TYPE_IMAGE))
            insertActionWithPresses(actionId = 100L, eventId = 1L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnCondition(1000L, fingerId, conditionId = 10L))
            }
        }

        migrate().use { dbV27 -> dbV27.assertMotionTarget(1000L, TARGET_FIRST_DETECTED, expectedConditionId = null) }
    }

    @Test
    fun migrate_andEvent_gestureOnConditions_specificTargets() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_AND)
            execSQL(getInsertV25Condition(10L, 1L, "condition 1", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Condition(11L, 1L, "condition 2", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Action(100L, 1L, "gesture", ACTION_TYPE_GESTURE))
            execSQL(getInsertV26GestureFinger(500L, 100L, index = 0))
            execSQL(getInsertV26GestureFinger(501L, 100L, index = 1))
            execSQL(getInsertV26PressOnCondition(1000L, 500L, conditionId = 10L))
            execSQL(getInsertV26PressOnCondition(1001L, 501L, conditionId = 11L))
        }

        migrate().use { dbV27 ->
            dbV27.assertMotionTarget(1000L, TARGET_SPECIFIC, expectedConditionId = 10L)
            dbV27.assertMotionTarget(1001L, TARGET_SPECIFIC, expectedConditionId = 11L)
        }
    }

    @Test
    fun migrate_orEvent_gestureOnConditions_firstDetectedTargets() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_OR)
            execSQL(getInsertV25Condition(10L, 1L, "condition 1", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Action(100L, 1L, "gesture", ACTION_TYPE_GESTURE))
            execSQL(getInsertV26GestureFinger(500L, 100L, index = 0))
            execSQL(getInsertV26GestureFinger(501L, 100L, index = 1))
            execSQL(getInsertV26PressOnCondition(1000L, 500L, conditionId = 10L))
            execSQL(getInsertV26PressOnCondition(1001L, 501L, conditionId = null))
        }

        migrate().use { dbV27 ->
            dbV27.assertMotionTarget(1000L, TARGET_FIRST_DETECTED, expectedConditionId = null)
            dbV27.assertMotionTarget(1001L, TARGET_FIRST_DETECTED, expectedConditionId = null)
        }
    }

    @Test
    fun migrate_andAndOrEvents_motionsTargetsFollowTheirEvent() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_AND)
            insertEvent(eventId = 2L, operator = OPERATOR_OR, priority = 1)
            execSQL(getInsertV25Condition(10L, 1L, "and condition", CONDITION_TYPE_IMAGE))
            execSQL(getInsertV25Condition(20L, 2L, "or condition", CONDITION_TYPE_IMAGE))
            insertActionWithPresses(actionId = 100L, eventId = 1L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnCondition(1000L, fingerId, conditionId = 10L))
            }
            insertActionWithPresses(actionId = 200L, eventId = 2L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnCondition(2000L, fingerId, conditionId = 20L))
            }
        }

        migrate().use { dbV27 ->
            dbV27.assertMotionTarget(1000L, TARGET_SPECIFIC, expectedConditionId = 10L)
            dbV27.assertMotionTarget(2000L, TARGET_FIRST_DETECTED, expectedConditionId = null)
        }
    }

    @Test
    fun migrate_motionOnCoordinates_noTarget() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_OR)
            execSQL(getInsertV25Condition(10L, 1L, "condition", CONDITION_TYPE_IMAGE))
            insertActionWithPresses(actionId = 100L, eventId = 1L, type = ACTION_TYPE_CLICK) { fingerId ->
                execSQL(getInsertV26PressOnLiteral(1000L, fingerId, x = 12, y = 34))
            }
        }

        migrate().use { dbV27 ->
            dbV27.query(getV27GestureFingerMotion(1000L)).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                cursor.assertColumnNull(MOTION_CONDITION_TARGET_TYPE_COLUMN)
                cursor.assertColumnNull(MOTION_CONDITION_ID_COLUMN)
                cursor.assertColumnEquals("LITERAL", MOTION_X_COORDINATE_TYPE_COLUMN)
                cursor.assertColumnEquals(12, MOTION_X_LITERAL_COLUMN)
                cursor.assertColumnEquals(34, MOTION_Y_LITERAL_COLUMN)
            }
        }
    }

    @Test
    fun migrate_events_operatorColumnDroppedAndValuesKept() {
        createV26Database {
            insertEvent(eventId = 1L, operator = OPERATOR_OR, priority = 3)
            execSQL(getInsertV25Condition(10L, 1L, "condition", CONDITION_TYPE_IMAGE))
        }

        migrate().use { dbV27 ->
            dbV27.query(getV27Events()).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                assertFalse(
                    "Event operator column should be dropped",
                    cursor.columnNames.contains(EVENT_LEGACY_OPERATOR_COLUMN),
                )
                cursor.assertColumnEquals(1L, ID_COLUMN)
                cursor.assertColumnEquals("event 1", NAME_COLUMN)
                cursor.assertColumnEquals(1L, GROUP_ID_COLUMN)
                cursor.assertColumnEquals(3, PRIORITY_COLUMN)
            }
            dbV27.query(getForeignKeyViolations()).use { cursor -> cursor.assertCountEquals(0) }
        }
    }

    private fun createV26Database(content: SupportSQLiteDatabase.() -> Unit) {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV26EventGroup(1L, 1L, "group"))
            content()
            close()
        }
    }

    private fun SupportSQLiteDatabase.insertEvent(eventId: Long, operator: Int, priority: Int = 0) =
        execSQL(getInsertV26Event(eventId, groupId = 1L, name = "event $eventId", operator, priority))

    private fun SupportSQLiteDatabase.insertActionWithPresses(
        actionId: Long,
        eventId: Long,
        type: String,
        presses: SupportSQLiteDatabase.(fingerId: Long) -> Unit,
    ) {
        val fingerId = actionId * 10
        execSQL(getInsertV25Action(actionId, eventId, "action $actionId", type))
        execSQL(getInsertV26GestureFinger(fingerId, actionId))
        presses(fingerId)
    }

    private fun migrate(): SupportSQLiteDatabase =
        helper.runMigrationsAndValidate(dbPath, NEW_DB_VERSION, true, Migration26to27)

    private fun Cursor.assertConditionLink(expectedOperator: Int) {
        assertColumnEquals(expectedOperator, CONDITION_OPERATOR_COLUMN)
        assertColumnEquals(0, CONDITION_OPENING_PARENTHESES_COLUMN)
        assertColumnEquals(0, CONDITION_CLOSING_PARENTHESES_COLUMN)
    }

    private fun SupportSQLiteDatabase.assertMotionTarget(
        motionId: Long,
        expectedTargetType: String,
        expectedConditionId: Long?,
    ) = query(getV27GestureFingerMotion(motionId)).use { cursor ->
        cursor.assertCountEquals(1)
        cursor.moveToFirst()
        assertEquals(
            "Invalid target type for motion $motionId",
            expectedTargetType,
            cursor.getString(cursor.getColumnIndexOrThrow(MOTION_CONDITION_TARGET_TYPE_COLUMN)),
        )
        if (expectedConditionId == null) cursor.assertColumnNull(MOTION_CONDITION_ID_COLUMN)
        else cursor.assertColumnEquals(expectedConditionId, MOTION_CONDITION_ID_COLUMN)
    }
}
