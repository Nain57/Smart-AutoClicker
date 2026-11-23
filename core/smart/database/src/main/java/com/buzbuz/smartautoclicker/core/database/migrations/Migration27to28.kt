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

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

import com.buzbuz.smartautoclicker.core.base.migrations.SQLiteColumn
import com.buzbuz.smartautoclicker.core.base.migrations.getSQLiteTableReference
import com.buzbuz.smartautoclicker.core.database.ACTION_TABLE
import com.buzbuz.smartautoclicker.core.database.CONDITION_TABLE
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.IntentTargetType

/**
 * Migration from database v27 to v28.
 *
 * Introduces the explicit target of the intent actions, and the explicit source of the broadcast received conditions.
 * * intent actions starting a component with the simple configuration become [IntentTargetType.START_APP], all others
 *   become [IntentTargetType.RAW]. The `isAdvanced` column is dropped.
 * * broadcast received conditions on one of [LEGACY_SYSTEM_BROADCASTS] become [BroadcastSourceType.SYSTEM], all others
 *   become [BroadcastSourceType.RAW].
 * * a received broadcast is now cleared once its condition is verified, for all conditions.
 *
 * The same conversion is applied to older backups, see `LegacyIntents.kt`.
 */
internal object Migration27to28 : Migration(27, 28) {

    private const val LEGACY_INTENT_IS_ADVANCED_COLUMN = "isAdvanced"

    private val intentTargetColumn = SQLiteColumn.Text("intent_target", isNotNull = false)
    private val intentAppMessageColumn = SQLiteColumn.Text("intent_app_message", isNotNull = false)

    private val broadcastSourceColumn = SQLiteColumn.Text("broadcast_source", isNotNull = false)
    private val broadcastAppMessageColumn = SQLiteColumn.Text("broadcast_app_message", isNotNull = false)
    private val broadcastClearWhenVerifiedColumn =
        SQLiteColumn.Boolean("broadcast_clear_when_verified", defaultValue = "1")

    override fun migrate(db: SupportSQLiteDatabase) {
        db.getSQLiteTableReference(ACTION_TABLE).apply {
            alterTableAddColumns(setOf(intentTargetColumn, intentAppMessageColumn))
            execSQLite(
                """
                    UPDATE `$ACTION_TABLE` SET `${intentTargetColumn.name}` = CASE
                        WHEN COALESCE(`$LEGACY_INTENT_IS_ADVANCED_COLUMN`, 0) = 0
                            AND COALESCE(`isBroadcast`, 0) = 0
                            AND `component_name` IS NOT NULL
                        THEN '${IntentTargetType.START_APP.name}'
                        ELSE '${IntentTargetType.RAW.name}'
                    END
                    WHERE `type` = '${ActionType.INTENT.name}'
                """.trimIndent()
            )
            alterTableDropColumn(setOf(LEGACY_INTENT_IS_ADVANCED_COLUMN))
        }

        db.getSQLiteTableReference(CONDITION_TABLE).apply {
            alterTableAddColumns(
                setOf(broadcastSourceColumn, broadcastAppMessageColumn, broadcastClearWhenVerifiedColumn)
            )
            execSQLite(
                """
                    UPDATE `$CONDITION_TABLE` SET `${broadcastSourceColumn.name}` = CASE
                        WHEN `broadcast_action` IN (${LEGACY_SYSTEM_BROADCASTS.joinToString { "'$it'" }})
                        THEN '${BroadcastSourceType.SYSTEM.name}'
                        ELSE '${BroadcastSourceType.RAW.name}'
                    END
                    WHERE `type` = '${ConditionType.ON_BROADCAST_RECEIVED.name}'
                """.trimIndent()
            )
        }
    }
}
