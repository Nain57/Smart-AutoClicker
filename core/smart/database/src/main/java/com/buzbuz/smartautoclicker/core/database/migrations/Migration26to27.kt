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
import com.buzbuz.smartautoclicker.core.database.EVENT_TABLE
import com.buzbuz.smartautoclicker.core.database.GESTURE_FINGER_MOTION_TABLE
import com.buzbuz.smartautoclicker.core.database.GESTURE_FINGER_TABLE
import com.buzbuz.smartautoclicker.core.database.entity.ConditionTargetType
import com.buzbuz.smartautoclicker.core.database.entity.CoordinatesType

/**
 * Migration from database v26 to v27.
 *
 * Replaces the event condition operator, applied between all conditions of an event, by a condition expression stored
 * on each condition: an operator joining the previous condition, and the opening/closing parentheses around it.
 * * each condition operator takes its event operator, parentheses start at 0.
 * * the event `operator` column is dropped.
 * * motions on a condition get an explicit target type: on OR events, they were on the first detected condition, so
 *   they become [ConditionTargetType.FIRST_DETECTED] and lose their condition id. On AND events, they keep their
 *   condition as [ConditionTargetType.SPECIFIC] (or [ConditionTargetType.FIRST_DETECTED] if they had none, the only
 *   target that can be represented without a condition).
 *
 * The same conversion is applied to older backups, see `LegacyConditionOperator.kt`.
 */
internal object Migration26to27 : Migration(26, 27) {

    private const val LEGACY_OPERATOR_OR = 2

    private val conditionOperatorColumn = SQLiteColumn.Int("operator", defaultValue = "1")
    private val conditionOpeningParenthesesColumn = SQLiteColumn.Int("opening_parentheses", defaultValue = "0")
    private val conditionClosingParenthesesColumn = SQLiteColumn.Int("closing_parentheses", defaultValue = "0")

    private val motionConditionTargetTypeColumn = SQLiteColumn.Text("condition_target_type", isNotNull = false)

    private const val LEGACY_EVENT_OPERATOR_COLUMN = "operator"

    override fun migrate(db: SupportSQLiteDatabase) {
        db.getSQLiteTableReference(CONDITION_TABLE).apply {
            alterTableAddColumns(
                setOf(conditionOperatorColumn, conditionOpeningParenthesesColumn, conditionClosingParenthesesColumn)
            )
            execSQLite(
                """
                    UPDATE `$CONDITION_TABLE` SET `${conditionOperatorColumn.name}` = COALESCE(
                        (SELECT `event`.`$LEGACY_EVENT_OPERATOR_COLUMN` FROM `$EVENT_TABLE` AS `event`
                         WHERE `event`.`id` = `$CONDITION_TABLE`.`eventId`),
                        ${conditionOperatorColumn.defaultValue}
                    )
                """.trimIndent()
            )
        }

        db.getSQLiteTableReference(GESTURE_FINGER_MOTION_TABLE).apply {
            alterTableAddColumn(motionConditionTargetTypeColumn)
            execSQLite(
                """
                    UPDATE `$GESTURE_FINGER_MOTION_TABLE` SET `${motionConditionTargetTypeColumn.name}` = CASE
                        WHEN `condition_id` IS NULL OR (
                            SELECT `event`.`$LEGACY_EVENT_OPERATOR_COLUMN`
                            FROM `$GESTURE_FINGER_TABLE` AS `finger`
                            INNER JOIN `$ACTION_TABLE` AS `action` ON `action`.`id` = `finger`.`action_id`
                            INNER JOIN `$EVENT_TABLE` AS `event` ON `event`.`id` = `action`.`eventId`
                            WHERE `finger`.`id` = `$GESTURE_FINGER_MOTION_TABLE`.`finger_id`
                        ) = $LEGACY_OPERATOR_OR
                        THEN '${ConditionTargetType.FIRST_DETECTED.name}'
                        ELSE '${ConditionTargetType.SPECIFIC.name}'
                    END
                    WHERE `x_coordinate_type` = '${CoordinatesType.CONDITION.name}'
                        AND `y_coordinate_type` = '${CoordinatesType.CONDITION.name}'
                """.trimIndent()
            )
            execSQLite(
                """
                    UPDATE `$GESTURE_FINGER_MOTION_TABLE` SET `condition_id` = NULL
                    WHERE `${motionConditionTargetTypeColumn.name}` IS NULL
                        OR `${motionConditionTargetTypeColumn.name}` = '${ConditionTargetType.FIRST_DETECTED.name}'
                """.trimIndent()
            )
        }

        db.getSQLiteTableReference(EVENT_TABLE).alterTableDropColumn(setOf(LEGACY_EVENT_OPERATOR_COLUMN))
    }
}
