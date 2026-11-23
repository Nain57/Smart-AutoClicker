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

import com.buzbuz.smartautoclicker.core.common.intents.broadcasts.SystemBroadcast
import com.buzbuz.smartautoclicker.core.database.ClickDatabase
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.IntentTargetType
import com.buzbuz.smartautoclicker.core.database.utils.assertColumnEquals
import com.buzbuz.smartautoclicker.core.database.utils.assertColumnNull
import com.buzbuz.smartautoclicker.core.database.utils.assertCountEquals
import com.buzbuz.smartautoclicker.core.database.utils.getForeignKeyViolations
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Action
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Condition
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV25Scenario
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV26EventGroup
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV27BroadcastReceived
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV27Event
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV27Intent
import com.buzbuz.smartautoclicker.core.database.utils.getInsertV27IntentExtra
import com.buzbuz.smartautoclicker.core.database.utils.getV28Action
import com.buzbuz.smartautoclicker.core.database.utils.getV28Actions
import com.buzbuz.smartautoclicker.core.database.utils.getV28Conditions
import com.buzbuz.smartautoclicker.core.database.utils.getV28IntentExtras

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

import org.robolectric.annotation.Config

/** Tests the [Migration27to28]. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class Migration27to28Tests {

    private companion object {
        private const val OLD_DB_VERSION = 27
        private const val NEW_DB_VERSION = 28

        private const val EVENT_ID = 1L
        private const val COMPONENT = "com.toto/com.toto.Activity"

        private const val ID_COLUMN = "id"
        private const val INTENT_TARGET_COLUMN = "intent_target"
        private const val INTENT_APP_MESSAGE_COLUMN = "intent_app_message"
        private const val INTENT_LEGACY_IS_ADVANCED_COLUMN = "isAdvanced"
        private const val BROADCAST_SOURCE_COLUMN = "broadcast_source"
        private const val BROADCAST_ACTION_COLUMN = "broadcast_action"
        private const val BROADCAST_APP_MESSAGE_COLUMN = "broadcast_app_message"
        private const val BROADCAST_CLEAR_COLUMN = "broadcast_clear_when_verified"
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
    fun migrate_simpleIntent_startActivityWithComponent_startApp() =
        assertIntentTarget(IntentTargetType.START_APP, isAdvanced = false, isBroadcast = false, COMPONENT)

    @Test
    fun migrate_nullAdvancedIntent_startActivityWithComponent_startApp() =
        assertIntentTarget(IntentTargetType.START_APP, isAdvanced = null, isBroadcast = false, COMPONENT)

    @Test
    fun migrate_nullAdvancedIntent_nullBroadcastWithComponent_startApp() =
        assertIntentTarget(IntentTargetType.START_APP, isAdvanced = null, isBroadcast = null, COMPONENT)

    @Test
    fun migrate_nullAdvancedIntent_withoutComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, isAdvanced = null, isBroadcast = null, componentName = null)

    @Test
    fun migrate_simpleIntent_withoutComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, isAdvanced = false, isBroadcast = false, componentName = null)

    @Test
    fun migrate_simpleIntent_broadcast_raw() =
        assertIntentTarget(IntentTargetType.RAW, isAdvanced = false, isBroadcast = true, COMPONENT)

    @Test
    fun migrate_advancedIntent_startActivityWithComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, isAdvanced = true, isBroadcast = false, COMPONENT)

    @Test
    fun migrate_advancedIntent_broadcastWithoutComponent_raw() =
        assertIntentTarget(IntentTargetType.RAW, isAdvanced = true, isBroadcast = true, componentName = null)

    @Test
    fun migrate_intent_isAdvancedDroppedAndValuesKept() {
        createV27Database {
            execSQL(getInsertV27Intent(10L, EVENT_ID, isAdvanced = true, isBroadcast = true, COMPONENT))
            execSQL(getInsertV27IntentExtra(100L, actionId = 10L, key = "key", value = "value"))
        }

        migrate().use { dbV28 ->
            dbV28.query(getV28Action(10L)).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                assertFalse(
                    "Action isAdvanced column should be dropped",
                    cursor.columnNames.contains(INTENT_LEGACY_IS_ADVANCED_COLUMN),
                )
                cursor.assertColumnEquals(EVENT_ID, "eventId")
                cursor.assertColumnEquals("intent 10", "name")
                cursor.assertColumnEquals(true, "isBroadcast")
                cursor.assertColumnEquals("org.action", "intent_action")
                cursor.assertColumnEquals(COMPONENT, "component_name")
                cursor.assertColumnEquals(42, "flags")
            }
            dbV28.query(getV28IntentExtras()).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                cursor.assertColumnEquals(10L, "action_id")
                cursor.assertColumnEquals("key", "key")
                cursor.assertColumnEquals("value", "value")
            }
            dbV28.query(getForeignKeyViolations()).use { cursor -> cursor.assertCountEquals(0) }
        }
    }

    @Test
    fun migrate_otherActions_nullTarget() {
        val otherTypes = ActionType.entries - ActionType.INTENT
        createV27Database {
            otherTypes.forEachIndexed { index, type ->
                execSQL(getInsertV25Action(index + 1L, EVENT_ID, "action", type.name))
            }
        }

        migrate().use { dbV28 ->
            dbV28.query(getV28Actions()).use { cursor ->
                cursor.assertCountEquals(otherTypes.size)
                while (cursor.moveToNext()) {
                    cursor.assertColumnNull(INTENT_TARGET_COLUMN)
                    cursor.assertColumnNull(INTENT_APP_MESSAGE_COLUMN)
                }
            }
        }
    }

    @Test
    fun migrate_curatedBroadcasts_system() {
        val broadcasts = LEGACY_SYSTEM_BROADCASTS.toList()
        createV27Database {
            broadcasts.forEachIndexed { index, action ->
                execSQL(getInsertV27BroadcastReceived(index + 1L, EVENT_ID, action))
            }
        }

        migrate().use { dbV28 ->
            dbV28.query(getV28Conditions()).use { cursor ->
                cursor.assertCountEquals(broadcasts.size)
                while (cursor.moveToNext()) {
                    cursor.assertBroadcastReceived(BroadcastSourceType.SYSTEM, broadcasts[cursor.position])
                }
            }
        }
    }

    @Test
    fun migrate_notCuratedBroadcasts_raw() {
        val broadcasts = listOf(
            "com.toto.ACTION",
            "",
            "android.intent.action.screen_on",
            "android.intent.action.SCREEN_ON ",
            "android.bluetooth.adapter.action.STATE_CHANGED",
        )
        createV27Database {
            broadcasts.forEachIndexed { index, action ->
                execSQL(getInsertV27BroadcastReceived(index + 1L, EVENT_ID, action))
            }
        }

        migrate().use { dbV28 ->
            dbV28.query(getV28Conditions()).use { cursor ->
                cursor.assertCountEquals(broadcasts.size)
                while (cursor.moveToNext()) {
                    cursor.assertBroadcastReceived(BroadcastSourceType.RAW, broadcasts[cursor.position])
                }
            }
        }
    }

    @Test
    fun migrate_broadcastCondition_linkKept() {
        createV27Database { execSQL(getInsertV27BroadcastReceived(10L, EVENT_ID, "com.toto.ACTION")) }

        migrate().use { dbV28 ->
            dbV28.query(getV28Conditions()).use { cursor ->
                cursor.moveToFirst()
                cursor.assertColumnEquals(10L, ID_COLUMN)
                cursor.assertColumnEquals("condition 10", "name")
                cursor.assertColumnEquals(2, "operator")
                cursor.assertColumnEquals(1, "opening_parentheses")
                cursor.assertColumnEquals(0, "closing_parentheses")
            }
            dbV28.query(getForeignKeyViolations()).use { cursor -> cursor.assertCountEquals(0) }
        }
    }

    @Test
    fun migrate_otherConditions_nullSource() {
        val otherTypes = ConditionType.entries - ConditionType.ON_BROADCAST_RECEIVED
        createV27Database {
            otherTypes.forEachIndexed { index, type ->
                execSQL(getInsertV25Condition(index + 1L, EVENT_ID, "condition", type.name))
            }
        }

        migrate().use { dbV28 ->
            dbV28.query(getV28Conditions()).use { cursor ->
                cursor.assertCountEquals(otherTypes.size)
                while (cursor.moveToNext()) {
                    cursor.assertColumnNull(BROADCAST_SOURCE_COLUMN)
                    cursor.assertColumnNull(BROADCAST_APP_MESSAGE_COLUMN)
                    cursor.assertColumnEquals(true, BROADCAST_CLEAR_COLUMN)
                }
            }
        }
    }

    /** The migration list is frozen, but no curated broadcast should ever be removed: it would become unknown. */
    @Test
    fun legacyBroadcasts_allInCuratedList() {
        assertEquals(emptyList<String>(), LEGACY_SYSTEM_BROADCASTS.filter { SystemBroadcast.fromAction(it) == null })
    }

    private fun assertIntentTarget(
        expectedTarget: IntentTargetType,
        isAdvanced: Boolean?,
        isBroadcast: Boolean?,
        componentName: String?,
    ) {
        createV27Database { execSQL(getInsertV27Intent(10L, EVENT_ID, isAdvanced, isBroadcast, componentName)) }

        migrate().use { dbV28 ->
            dbV28.query(getV28Action(10L)).use { cursor ->
                cursor.assertCountEquals(1)
                cursor.moveToFirst()
                cursor.assertColumnEquals(expectedTarget, INTENT_TARGET_COLUMN)
                cursor.assertColumnNull(INTENT_APP_MESSAGE_COLUMN)
            }
        }
    }

    private fun Cursor.assertBroadcastReceived(expectedSource: BroadcastSourceType, expectedAction: String) {
        assertColumnEquals(expectedSource, BROADCAST_SOURCE_COLUMN)
        assertColumnEquals(expectedAction, BROADCAST_ACTION_COLUMN)
        assertColumnNull(BROADCAST_APP_MESSAGE_COLUMN)
        assertColumnEquals(true, BROADCAST_CLEAR_COLUMN)
    }

    private fun createV27Database(content: SupportSQLiteDatabase.() -> Unit) {
        helper.createDatabase(dbPath, OLD_DB_VERSION).apply {
            execSQL(getInsertV25Scenario(1L, "scenario"))
            execSQL(getInsertV26EventGroup(1L, 1L, "group"))
            execSQL(getInsertV27Event(EVENT_ID, groupId = 1L, name = "event"))
            content()
            close()
        }
    }

    private fun migrate(): SupportSQLiteDatabase =
        helper.runMigrationsAndValidate(dbPath, NEW_DB_VERSION, true, Migration27to28)
}
