/*
 * Copyright (C) 2025 Kevin Buzeau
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

import com.buzbuz.smartautoclicker.core.database.serialization.BroadcastSourceTypeSerializer
import com.buzbuz.smartautoclicker.core.database.serialization.IntentTargetTypeSerializer

import kotlinx.serialization.Serializable

// /!\
// Enums used in the database. Do not rename without a proper migration, as values names are used in Db.
// /!\

/**
 * Type of [ActionEntity].
 * For each type there is a set of values that will be available in the database, all others will always be null. Refers
 * to the [ActionEntity] documentation for values/type association.
 */
internal enum class ActionType {
    /** A single tap on the screen. */
    CLICK,
    /** A complex gesture to execute on the screen. */
    GESTURE,
    /** A pause, waiting before the next action. */
    PAUSE,
    /** An Android Intent, allowing to interact with other applications. */
    INTENT,
    /** Toggle the enabled state of an event. */
    TOGGLE_EVENT,
    /** Change the value of a counter. */
    CHANGE_COUNTER,
    /** Send a notification. */
    NOTIFICATION,
    /** Interact with the system. */
    SYSTEM,
    /** Set the text of a focused view on the screen. */
    TEXT,
}


internal enum class GestureFingerMotionType {
    MOVE,
    PRESS,
    RELEASE,
    WAIT,
}

/** How long the finger of a [GestureFingerMotionType.RELEASE] stays pressed once its gesture is over. */
internal enum class GestureReleaseHoldType {
    /** Until the conditions of the event are no longer fulfilled. */
    UNTIL_UNFULFILLED,
    /** Until all the actions of the event have been executed. */
    UNTIL_ACTIONS_END,
    /**
     * For a custom duration defined by the user, starting once the gesture is over. The duration is stored in
     * [GestureFingerMotionEntity.holdDurationMs].
     */
    FOR_DURATION,
}

internal enum class CoordinatesType {
    CONDITION,
    COUNTER,
    LITERAL,
}

/**
 * The condition used by a motion with [CoordinatesType.CONDITION] coordinates, or by a change counter action with a
 * [CounterOperationValueType.CONDITION] operand.
 */
internal enum class ConditionTargetType {
    /** The first screen condition of the event, in list order, evaluated and detected. */
    FIRST_DETECTED,
    /** The condition referenced by the motion, or change counter action, condition id. */
    SPECIFIC,
}

/**
 * Type of [ConditionEntity].
 * For each type there is a set of values that will be available in the database, all others will always be null. Refers
 * to the [ConditionEntity] documentation for values/type association.
 */
internal enum class ConditionType {
    /** Condition fulfilled upon broadcast reception. */
    ON_BROADCAST_RECEIVED,
    /** Condition fulfilled upon color detected. */
    ON_COLOR_DETECTED,
    /** Condition fulfilled upon counter value. */
    ON_COUNTER_REACHED,
    /** Condition fulfilled upon image detected. */
    ON_IMAGE_DETECTED,
    /** Condition fulfilled upon detection of a number matching a predicate. */
    ON_NUMBER_DETECTED,
    /** Condition fulfilled upon text detected. */
    ON_TEXT_DETECTED,
    /** Toggle the enabled state of an event. */
    ON_TIMER_REACHED,
}


/** Types of counter change of a [ActionType.CHANGE_COUNTER].  */
internal enum class ChangeCounterOperationType {
    /** Add to the current counter value. */
    ADD,
    /** Remove from the current counter value. */
    MINUS,
    /** Set the counter to a specific value. */
    SET;
}


/**
 * Type of counter comparison for [ConditionEntity] of type [ConditionType.ON_COUNTER_REACHED].
 * For each type there is a set of values that will be available in the database, all others will always be null. Refers
 * to the [CounterComparisonOperation] documentation for values/type association.
 */
internal enum class CounterComparisonOperation {
    /** The counter value is strictly equals to the value. */
    EQUALS,
    /** The counter value is strictly lower than the value. */
    LOWER,
    /** The counter value is lower or equals to the value */
    LOWER_OR_EQUALS,
    /** The counter value is strictly greater than the value. */
    GREATER,
    /** The counter value is greater or equals to the value. */
    GREATER_OR_EQUALS,
}

/**
 * Type of counter value to apply to the [CounterComparisonOperation] or [ChangeCounterOperationType].
 * This allows to perform either an operation or a comparison with a numeral value or the value contained in another counter.
 */
internal enum class CounterOperationValueType {
    /** The operand is a numeral value. */
    NUMBER,
    /** The operand is a value reference by another counter. */
    COUNTER,
    /**
     * The operand is a coordinate of a screen condition detected in the same event.
     * Only valid for [ChangeCounterOperationType].
     */
    CONDITION,
}

/**
 * The coordinate of a detected screen condition to use as operand when the [CounterOperationValueType] is
 * [CounterOperationValueType.CONDITION]. All values are in pixels, relative to the screen.
 */
internal enum class CounterOperationConditionPositionType {
    /** The bottom edge of the detected condition area. */
    CONDITION_BOTTOM,
    /** The horizontal center of the detected condition area. */
    CONDITION_CENTER_X,
    /** The vertical center of the detected condition area. */
    CONDITION_CENTER_Y,
    /** The left edge of the detected condition area. */
    CONDITION_LEFT,
    /** The right edge of the detected condition area. */
    CONDITION_RIGHT,
    /** The top edge of the detected condition area. */
    CONDITION_TOP,
}


/** The type of manipulation to apply to an event with a [EventToggleEntity]. */
internal enum class EventToggleType {
    /** Enable the event. Has no effect if the event is already enabled. */
    ENABLE,
    /** Disable the event. Has no effect if the event is already disabled. */
    DISABLE,
    /** Enable the event if it is disabled, disable it if it is enabled. */
    TOGGLE,
}


/** What the processor does once an [EventEntity] is fulfilled and its actions are executed. */
internal enum class EventExecutionFlowType {
    /** Stop processing this frame. The next frame restarts from the first event of the list. */
    BREAK_FRAME,
    /** Skip the remaining events of this event's group, and continue with the next group on the same frame. */
    BREAK_GROUP,
    /** Continue with the next event of the list, on the same frame. */
    CONTINUE,
}


/** What an [ActionType.INTENT] interacts with. */
@Serializable(with = IntentTargetTypeSerializer::class)
internal enum class IntentTargetType {
    /** Start an application selected by the user. */
    START_APP,
    /** Send a message to Tasker. */
    TASKER,
    /** Send a message to MacroDroid. */
    MACRODROID,
    /** Send the intent fully defined by the user. */
    RAW,
}

/** Where the broadcast of a [ConditionType.ON_BROADCAST_RECEIVED] comes from. */
@Serializable(with = BroadcastSourceTypeSerializer::class)
internal enum class BroadcastSourceType {
    /** A broadcast sent by the Android system. */
    SYSTEM,
    /** A message sent by Tasker. */
    TASKER,
    /** A message sent by MacroDroid. */
    MACRODROID,
    /** The broadcast with the action typed by the user. */
    RAW,
}


/** The list of supported types for the value of an [IntentExtraEntity]. */
internal enum class IntentExtraType {
    BOOLEAN,
    BYTE,
    CHAR,
    DOUBLE,
    INTEGER,
    FLOAT,
    SHORT,
    STRING
}

/** The list of supported system actions. */
internal enum class SystemActionType {
    /** Execute the Android back action. */
    BACK,
    /** Return to home launcher. */
    HOME,
    /** Open recent apps screen. */
    RECENT_APPS,
}


/** Format used to parse a number detected via OCR. */
internal enum class NumberFormatType {
    /** Automatically detect the format from the number structure. */
    AUTO,
    /** Dot is the decimal separator, comma is the thousands separator (e.g. 1,234.56). */
    DOT_DECIMAL,
    /** Comma is the decimal separator, dot is the thousands separator (e.g. 1.234,56). */
    COMMA_DECIMAL,
}


/** DELETED but kept because referenced in migrations/deserialization. */
internal enum class NotificationMessageType {
    TEXT,
    COUNTER_VALUE;
}

/**
 * DELETED but kept because referenced in migrations/deserialization.
 * The position of a [ActionType.CLICK] is now defined by its press [GestureFingerMotionEntity].
 */
internal enum class ClickPositionType {
    /** The user must manually select a position to be clicked. */
    USER_SELECTED,
    /**
     * Click on the detected condition.
     * When the condition operator is AND, click on the condition specified by the user.
     * When the condition operator is OR, click on the condition detected condition.
     */
    ON_DETECTED_CONDITION,
}
