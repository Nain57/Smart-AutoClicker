/*
 * Copyright (C) 2023 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.database.utils

import android.graphics.Rect
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleType


internal fun Boolean?.toSqlite(): String =
    when (this) {
        true -> "1"
        false -> "0"
        null -> "NULL"
    }

internal fun Rect?.toSqlite(): String =
    if (this != null) "$left, $top, $right, $bottom"
    else "NULL, NULL, NULL, NULL"

// ----- Utils for Database V3 -----

fun getInsertV3Scenario(id: Long, name: String) =
    """
        INSERT INTO scenario_table (id, name) 
        VALUES ($id, "$name")
    """.trimIndent()


fun getInsertV3Click(id: Long, scenarioId: Long, name: String, type: Int, fromX: Int, fromY: Int, toX: Int, toY: Int,
                     operator: Int, delayAfter: Long, stopAfter: Int, priority: Int
) =
    """
        INSERT INTO click_table (clickId, scenario_id, name, type, from_X, from_y, to_x, to_y, operator, delay_after, stop_after, priority) 
        VALUES ($id, $scenarioId, "$name", $type, $fromX, $fromY, $toX, $toY, $operator, $delayAfter, $stopAfter, $priority)
    """.trimIndent()


fun getInsertV3Condition(path: String, left: Int, top: Int, right: Int, bottom: Int, width: Int, height: Int, threshold: Int) =
    """
        INSERT INTO condition_table (path, area_left, area_top, area_right, area_bottom, width, height, threshold) 
        VALUES ("$path", $left, $top, $right, $bottom, $width, $height, $threshold)
    """.trimIndent()


fun getInsertV3ConditionCrossRef(clickId: Long, path: String) =
    """
        INSERT INTO ClickConditionCrossRef (clickId, path) 
        VALUES ($clickId, "$path")
    """.trimIndent()


// ----- Utils for Database V4 -----

fun getV4Scenarios() = "SELECT * FROM scenario_table"
fun getV4Events() = "SELECT * FROM event_table"
fun getV4Conditions() = "SELECT * FROM condition_table"
fun getV4Actions() = "SELECT * FROM action_table"

fun getInsertV4Condition(id: Long, eventId: Long, path: String, left: Int, top: Int, right: Int, bottom: Int,
                         threshold: Int
) =
    """
        INSERT INTO condition_table (id, eventId, path, area_left, area_top, area_right, area_bottom, threshold) 
        VALUES ($id, $eventId, "$path", $left, $top, $right, $bottom, $threshold)
    """.trimIndent()


// ----- Utils for Database V5 -----

fun getV5Conditions() = "SELECT * FROM condition_table"

fun getInsertV5Click(id: Long, eventId: Long, name: String, type: String, x: Int, y: Int, pressDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, x, y, pressDuration) 
        VALUES ($id, $eventId, $priority, "$name", "$type", $x, $y, $pressDuration)
    """.trimIndent()

fun getInsertV5Swipe(id: Long, eventId: Long, name: String, type: String, fromX: Int, fromY: Int, toX: Int, toY: Int, swipeDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, fromX, fromY, toX, toY, swipeDuration) 
        VALUES ($id, $eventId, $priority, "$name", "$type", $fromX, $fromY, $toX, $toY, $swipeDuration)
    """.trimIndent()

fun getInsertV5Pause(id: Long, eventId: Long, name: String, type: String, pauseDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, pauseDuration) 
        VALUES ($id, $eventId, $priority, "$name", "$type", $pauseDuration)
    """.trimIndent()

fun getInsertV5Condition(id: Long, eventId: Long, name: String, path: String, left: Int, top: Int, right: Int, bottom: Int,
                         threshold: Int, detectionType: Int
) =
    """
        INSERT INTO condition_table (id, eventId, name, path, area_left, area_top, area_right, area_bottom, threshold, detection_type) 
        VALUES ($id, $eventId, "$name","$path", $left, $top, $right, $bottom, $threshold, $detectionType)
    """.trimIndent()


// ----- Utils for Database V6 -----

fun getV6Actions() = "SELECT * FROM action_table"
fun getV6Conditions() = "SELECT * FROM condition_table"

fun getInsertV6Scenario(id: Long, name: String) =
    """
        INSERT INTO scenario_table (id, name) 
        VALUES ($id, "$name")
    """.trimIndent()

fun getInsertV6Event(
    id: Long,
    scenarioId: Long,
    name: String,
    conditionOperator: Int,
    stopAfter: Int?,
    priority: Int,
) =
    """
        INSERT INTO event_table (id, scenario_id, name, operator, priority, stop_after) 
        VALUES ($id, $scenarioId, "$name", $conditionOperator, $priority, $stopAfter)
    """.trimIndent()


// ----- Utils for Database V7 -----

fun getV7Scenario() = "SELECT * FROM scenario_table"
fun getV7EndCondition() = "SELECT * FROM end_condition_table"


// ----- Utils for Database V8 -----

fun getInsertV8Scenario(id: Long, name: String, detectionQuality: Int, endConditionOperator: Int) =
    """
        INSERT INTO scenario_table (id, name, detection_quality, end_condition_operator) 
        VALUES ($id, "$name", $detectionQuality, $endConditionOperator)
    """.trimIndent()

fun getInsertV8Event(
    id: Long,
    scenarioId: Long,
    name: String,
    conditionOperator: Int,
    stopAfter: Int?,
    priority: Int,
) =
    """
        INSERT INTO event_table (id, scenario_id, name, operator, priority, stop_after) 
        VALUES ($id, $scenarioId, "$name", $conditionOperator, $priority, $stopAfter)
    """.trimIndent()

// ----- Utils for Database V9 -----

fun getV9Scenario() = "SELECT * FROM scenario_table"
fun getV9Events() = "SELECT * FROM event_table"

fun getInsertV9Click(id: Long, eventId: Long, name: String, type: String, x: Int?, y: Int?, clickOnCondition: Int?, pressDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, x, y, clickOnCondition, pressDuration) 
        VALUES ($id, $eventId, $priority, "$name", "$type", $x, $y, $clickOnCondition, $pressDuration)
    """.trimIndent()

fun getInsertV9Swipe(id: Long, eventId: Long, name: String, type: String, fromX: Int, fromY: Int, toX: Int, toY: Int, swipeDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, fromX, fromY, toX, toY, swipeDuration) 
        VALUES ($id, $eventId, $priority, "$name", "$type", $fromX, $fromY, $toX, $toY, $swipeDuration)
    """.trimIndent()

fun getInsertV9EmptyAction(id: Long, eventId: Long, name: String, type: String, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type) 
        VALUES ($id, $eventId, $priority, "$name", "$type")
    """.trimIndent()


// ----- Utils for Database V10 -----

fun getInsertV10Scenario(id: Long, detectionQuality: Int) =
    """
        INSERT INTO scenario_table (id, name, detection_quality, end_condition_operator) 
        VALUES ($id, "toto", $detectionQuality, 1)
    """.trimIndent()

fun getV10Actions() = "SELECT * FROM action_table"

fun getInsertV10Swipe(id: Long, eventId: Long, name: String, fromX: Int, fromY: Int, toX: Int, toY: Int, swipeDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, fromX, fromY, toX, toY, swipeDuration) 
        VALUES ($id, $eventId, $priority, "$name", "SWIPE", $fromX, $fromY, $toX, $toY, $swipeDuration)
    """.trimIndent()

fun getInsertV10Pause(id: Long, eventId: Long, name: String, pauseDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, pauseDuration) 
        VALUES ($id, $eventId, $priority, "$name", "PAUSE", $pauseDuration)
    """.trimIndent()

fun getInsertV10Intent(id: Long, eventId: Long, name: String, advanced: Boolean, broadcast: Boolean, action: String, comp: String, flags: Int, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, isAdvanced, isBroadcast, intent_action, component_name, flags) 
        VALUES ($id, $eventId, $priority, "$name", "INTENT", ${advanced.toSqlite()}, ${broadcast.toSqlite()}, "$action", "$comp", $flags)
    """.trimIndent()

internal fun getInsertV10ToggleEvent(id: Long, eventId: Long, name: String, toggleEventId: Long, toggleType: EventToggleType, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, toggle_event_id, toggle_type) 
        VALUES ($id, $eventId, $priority, "$name", "TOGGLE_EVENT", $toggleEventId, "$toggleType")
    """.trimIndent()

fun getInsertV10Click(id: Long, eventId: Long, name: String, x: Int?, y: Int?, clickOnCondition: Boolean?, pressDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, x, y, clickOnCondition, pressDuration) 
        VALUES ($id, $eventId, $priority, "$name", "CLICK", $x, $y, ${clickOnCondition.toSqlite()}, $pressDuration)
    """.trimIndent()

fun getInsertV10Condition(id: Long, eventId: Long, name: String, path: String, left: Int, top: Int, right: Int, bottom: Int,
                          threshold: Int, detectionType: Int, shouldBeDetected: Boolean) =
    """
        INSERT INTO condition_table (id, eventId, name, path, area_left, area_top, area_right, area_bottom, threshold, detection_type, shouldBeDetected) 
        VALUES ($id, $eventId, "$name","$path", $left, $top, $right, $bottom, $threshold, $detectionType, ${shouldBeDetected.toSqlite()})
    """.trimIndent()


// ----- Utils for Database V11 -----

fun getV11Scenarios() = "SELECT * FROM scenario_table"
fun getV11Actions() = "SELECT * FROM action_table"


// ----- Utils for Database V23 -----

fun getV23Actions() = "SELECT * FROM action_table"

fun getInsertV23Swipe(id: Long, eventId: Long, name: String, fromX: Int, fromY: Int, toX: Int, toY: Int, swipeDuration: Long, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, fromX, fromY, toX, toY, swipeDuration)
        VALUES ($id, $eventId, $priority, "$name", "SWIPE", $fromX, $fromY, $toX, $toY, $swipeDuration)
    """.trimIndent()

fun getInsertV23EmptyAction(id: Long, eventId: Long, name: String, type: String, priority: Int) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type)
        VALUES ($id, $eventId, $priority, "$name", "$type")
    """.trimIndent()

fun getInsertV23Click(
    id: Long,
    eventId: Long,
    name: String,
    priority: Int,
    clickPositionType: String,
    pressDuration: Long?,
    x: Int? = null,
    y: Int? = null,
    clickOnConditionId: Long? = null,
    clickOffsetX: Int? = null,
    clickOffsetY: Int? = null,
) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, clickPositionType, x, y, clickOnConditionId,
            pressDuration, clickOffsetX, clickOffsetY)
        VALUES ($id, $eventId, $priority, "$name", "CLICK", "$clickPositionType", ${x.orNull()}, ${y.orNull()},
            ${clickOnConditionId.orNull()}, ${pressDuration.orNull()}, ${clickOffsetX.orNull()},
            ${clickOffsetY.orNull()})
    """.trimIndent()

private fun Any?.orNull(): String = this?.toString() ?: "NULL"


// ----- Utils for Database V24 -----

fun getV24Actions() = "SELECT * FROM action_table"
fun getV24GestureFingers() = "SELECT * FROM gesture_finger_table ORDER BY id"
fun getV24GestureFingerMotions() = "SELECT * FROM gesture_finger_motion_table ORDER BY id"
fun getV24GestureFingersForAction(actionId: Long) = "SELECT * FROM gesture_finger_table WHERE action_id = $actionId ORDER BY `index`"
fun getV24GestureFingerMotionsForFinger(fingerId: Long) = "SELECT * FROM gesture_finger_motion_table WHERE finger_id = $fingerId ORDER BY `index`"


fun getInsertV24ChangeCounter(
    id: Long,
    eventId: Long,
    name: String,
    priority: Int,
    counterName: String,
    counterOperation: String,
    counterOperationValueType: String,
    counterOperationValue: Double?,
    counterOperationCounterName: String?,
) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, counter_name, counter_operation, 
            counter_operation_value_type, counter_operation_value, counter_operation_counter_name)
        VALUES ($id, $eventId, $priority, "$name", "CHANGE_COUNTER", "$counterName", "$counterOperation", 
            "$counterOperationValueType", $counterOperationValue, ${counterOperationCounterName?.let { "\"$it\"" }})
    """.trimIndent()

fun getV25Actions() = "SELECT * FROM action_table ORDER BY id"


// ----- Utils for Database V25 -----

fun getInsertV25Scenario(id: Long, name: String) =
    """
        INSERT INTO scenario_table (id, name, detection_quality) 
        VALUES ($id, "$name", 1200)
    """.trimIndent()

fun getInsertV25Event(
    id: Long,
    scenarioId: Long,
    name: String,
    type: String,
    priority: Int,
    enabledOnStart: Boolean = true,
    keepDetecting: Boolean? = null,
    cooldownMs: Long? = null,
) =
    """
        INSERT INTO event_table (id, scenario_id, name, operator, priority, enabled_on_start, type, keep_detecting, 
            detecetion_cooldown_ms)
        VALUES ($id, $scenarioId, "$name", 1, $priority, ${if (enabledOnStart) 1 else 0}, "$type", 
            ${keepDetecting?.let { if (it) 1 else 0 }.orNull()}, ${cooldownMs.orNull()})
    """.trimIndent()

fun getInsertV25Condition(id: Long, eventId: Long, name: String, type: String) =
    """
        INSERT INTO condition_table (id, eventId, name, type)
        VALUES ($id, $eventId, "$name", "$type")
    """.trimIndent()

fun getInsertV25Action(id: Long, eventId: Long, name: String, type: String, priority: Int = 0) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type)
        VALUES ($id, $eventId, $priority, "$name", "$type")
    """.trimIndent()

fun getInsertV25EventToggle(id: Long, actionId: Long, toggleType: String, toggleEventId: Long) =
    """
        INSERT INTO event_toggle_table (id, action_id, toggle_type, toggle_event_id)
        VALUES ($id, $actionId, "$toggleType", $toggleEventId)
    """.trimIndent()


// ----- Utils for Database V26 -----

fun getV26EventGroups() = "SELECT * FROM event_group_table ORDER BY scenario_id, priority"
fun getV26EventGroupsForScenario(scenarioId: Long) =
    "SELECT * FROM event_group_table WHERE scenario_id = $scenarioId ORDER BY priority"
fun getV26Events() = "SELECT * FROM event_table ORDER BY id"
fun getV26EventsForGroup(groupId: Long) = "SELECT * FROM event_table WHERE group_id = $groupId ORDER BY priority"
fun getV26Event(eventId: Long) = "SELECT * FROM event_table WHERE id = $eventId"
fun getV26Conditions() = "SELECT * FROM condition_table ORDER BY id"
fun getV26Actions() = "SELECT * FROM action_table ORDER BY id"
fun getV26EventToggles() = "SELECT * FROM event_toggle_table ORDER BY id"
fun getForeignKeyViolations() = "PRAGMA foreign_key_check"

fun getInsertV26EventGroup(id: Long, scenarioId: Long, name: String, priority: Int = 0) =
    """
        INSERT INTO event_group_table (id, scenario_id, name, enabled_on_start, priority)
        VALUES ($id, $scenarioId, "$name", 1, $priority)
    """.trimIndent()

fun getInsertV26Event(id: Long, groupId: Long, name: String, operator: Int, priority: Int = 0) =
    """
        INSERT INTO event_table (id, group_id, name, operator, priority, enabled_on_start, keep_detecting,
            detecetion_cooldown_ms)
        VALUES ($id, $groupId, "$name", $operator, $priority, 1, 0, 0)
    """.trimIndent()

fun getInsertV26GestureFinger(id: Long, actionId: Long, index: Int = 0) =
    """
        INSERT INTO gesture_finger_table (id, action_id, `index`, start_time_ms)
        VALUES ($id, $actionId, $index, 0)
    """.trimIndent()

fun getInsertV26PressOnCondition(id: Long, fingerId: Long, conditionId: Long?, index: Int = 0) =
    """
        INSERT INTO gesture_finger_motion_table (id, finger_id, `index`, motion_type, x_coordinate_type,
            y_coordinate_type, condition_id)
        VALUES ($id, $fingerId, $index, "PRESS", "CONDITION", "CONDITION", ${conditionId.orNull()})
    """.trimIndent()

fun getInsertV26PressOnLiteral(id: Long, fingerId: Long, x: Int, y: Int, index: Int = 0) =
    """
        INSERT INTO gesture_finger_motion_table (id, finger_id, `index`, motion_type, x_coordinate_type,
            y_coordinate_type, x_literal, y_literal)
        VALUES ($id, $fingerId, $index, "PRESS", "LITERAL", "LITERAL", $x, $y)
    """.trimIndent()


// ----- Utils for Database V27 -----

fun getV27Conditions() = "SELECT * FROM condition_table ORDER BY id"
fun getV27Events() = "SELECT * FROM event_table ORDER BY id"
fun getV27GestureFingerMotion(motionId: Long) = "SELECT * FROM gesture_finger_motion_table WHERE id = $motionId"

fun getInsertV27Event(id: Long, groupId: Long, name: String, priority: Int = 0) =
    """
        INSERT INTO event_table (id, group_id, name, priority, enabled_on_start, keep_detecting, detecetion_cooldown_ms)
        VALUES ($id, $groupId, "$name", $priority, 1, 0, 0)
    """.trimIndent()

fun getInsertV27Intent(
    id: Long,
    eventId: Long,
    isAdvanced: Boolean?,
    isBroadcast: Boolean?,
    componentName: String?,
) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, isAdvanced, isBroadcast, intent_action,
            component_name, flags)
        VALUES ($id, $eventId, 0, "intent $id", "INTENT", ${isAdvanced.toSqlite()}, ${isBroadcast.toSqlite()},
            "org.action", ${componentName?.let { "\"$it\"" }.orNull()}, 42)
    """.trimIndent()

fun getInsertV27IntentExtra(id: Long, actionId: Long, key: String, value: String) =
    """
        INSERT INTO intent_extra_table (id, action_id, type, `key`, value)
        VALUES ($id, $actionId, "STRING", "$key", "$value")
    """.trimIndent()

fun getInsertV27BroadcastReceived(id: Long, eventId: Long, broadcastAction: String) =
    """
        INSERT INTO condition_table (id, eventId, name, type, broadcast_action, operator, opening_parentheses)
        VALUES ($id, $eventId, "condition $id", "ON_BROADCAST_RECEIVED", "$broadcastAction", 2, 1)
    """.trimIndent()


// ----- Utils for Database V28 -----

fun getV28Actions() = "SELECT * FROM action_table ORDER BY id"
fun getV28Action(actionId: Long) = "SELECT * FROM action_table WHERE id = $actionId"
fun getV28Conditions() = "SELECT * FROM condition_table ORDER BY id"
fun getV28IntentExtras() = "SELECT * FROM intent_extra_table ORDER BY id"

fun getInsertV28Event(id: Long, groupId: Long, name: String, keepDetecting: Boolean?, priority: Int = 0) =
    """
        INSERT INTO event_table (id, group_id, name, priority, enabled_on_start, keep_detecting, detecetion_cooldown_ms)
        VALUES ($id, $groupId, "$name", $priority, 0, ${keepDetecting.toSqlite()}, 1500)
    """.trimIndent()

fun getInsertV28ChangeCounter(
    id: Long,
    eventId: Long,
    counterOperationValueType: String,
    counterOperationValue: Double? = null,
    counterOperationConditionId: Long? = null,
    counterOperationConditionPositionType: String? = null,
) =
    """
        INSERT INTO action_table (id, eventId, priority, name, type, counter_name, counter_operation,
            counter_operation_value_type, counter_operation_value, counter_operation_condition_id,
            counter_operation_condition_position_type)
        VALUES ($id, $eventId, 0, "action $id", "CHANGE_COUNTER", "counter", "SET", "$counterOperationValueType",
            $counterOperationValue, $counterOperationConditionId,
            ${counterOperationConditionPositionType?.let { "\"$it\"" }})
    """.trimIndent()


// ----- Utils for Database V29 -----

fun getV29Event(eventId: Long) = "SELECT * FROM event_table WHERE id = $eventId"
fun getV29Action(actionId: Long) = "SELECT * FROM action_table WHERE id = $actionId"
