/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.core.database.serialization.compat

import android.util.Log
import androidx.annotation.VisibleForTesting

import com.buzbuz.smartautoclicker.core.base.extensions.getBoolean
import com.buzbuz.smartautoclicker.core.base.extensions.getDouble
import com.buzbuz.smartautoclicker.core.base.extensions.getEnum
import com.buzbuz.smartautoclicker.core.base.extensions.getInt
import com.buzbuz.smartautoclicker.core.base.extensions.getJsonArray
import com.buzbuz.smartautoclicker.core.base.extensions.getJsonObject
import com.buzbuz.smartautoclicker.core.base.extensions.getLong
import com.buzbuz.smartautoclicker.core.base.extensions.getString
import com.buzbuz.smartautoclicker.core.base.extensions.getListOf
import com.buzbuz.smartautoclicker.core.base.extensions.getRect
import com.buzbuz.smartautoclicker.core.base.interfaces.containsId
import com.buzbuz.smartautoclicker.core.database.entity.ActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ActionType
import com.buzbuz.smartautoclicker.core.database.entity.ChangeCounterOperationType
import com.buzbuz.smartautoclicker.core.database.entity.CompleteActionEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteEventEntity
import com.buzbuz.smartautoclicker.core.database.entity.CompleteScenario
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.CounterComparisonOperation
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationConditionPositionType
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationValueType
import com.buzbuz.smartautoclicker.core.database.entity.CountersEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventExecutionFlowType
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleEntity
import com.buzbuz.smartautoclicker.core.database.entity.EventToggleType
import com.buzbuz.smartautoclicker.core.database.entity.CoordinatesType
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionEntity
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerMotionType
import com.buzbuz.smartautoclicker.core.database.entity.GestureReleaseHoldType
import com.buzbuz.smartautoclicker.core.database.entity.GestureFingerWithMotions
import com.buzbuz.smartautoclicker.core.database.entity.IntentExtraEntity
import com.buzbuz.smartautoclicker.core.database.entity.IntentExtraType
import com.buzbuz.smartautoclicker.core.database.entity.NumberFormatType
import com.buzbuz.smartautoclicker.core.database.entity.ScenarioEntity
import com.buzbuz.smartautoclicker.core.database.entity.SystemActionType
import com.buzbuz.smartautoclicker.core.database.serialization.Deserializer

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

/**
 * Deserializer for all JSON object version below the event groups update.
 *
 * Events are deserialized in a flat list, as they were serialized, and are moved into their groups once the whole
 * scenario is deserialized. See [toCompleteScenario].
 */
internal open class CompatDeserializer(
    private val legacyEventGroupNames: LegacyEventGroupNames,
) : Deserializer() {

    protected companion object {
        /** Scenario detection quality lower bound on compat deserialization. */
        const val DETECTION_QUALITY_LOWER_BOUND = 400
        /** Scenario detection quality upper bound on compat deserialization. */
        const val DETECTION_QUALITY_UPPER_BOUND = 10000
        /** Scenario detection quality default value on compat deserialization. */
        const val DETECTION_QUALITY_DEFAULT_VALUE = 1200

        /** Operators lower bound on compat deserialization. */
        const val OPERATOR_LOWER_BOUND = 1
        /** Operators upper bound on compat deserialization. */
        const val OPERATOR_UPPER_BOUND = 2
        /** Operators default value on compat deserialization. */
        const val OPERATOR_DEFAULT_VALUE = OPERATOR_LOWER_BOUND

        /** Detection type lower bound on compat deserialization. */
        const val DETECTION_TYPE_LOWER_BOUND = 1
        /** Detection type upper bound on compat deserialization. */
        const val DETECTION_TYPE_UPPER_BOUND = 3
        /** Detection type default value on compat deserialization. */
        const val DETECTION_TYPE_DEFAULT_VALUE = DETECTION_TYPE_LOWER_BOUND

        /** Condition threshold lower bound on compat deserialization. */
        const val CONDITION_THRESHOLD_LOWER_BOUND = 0
        /** Condition threshold upper bound on compat deserialization. */
        const val CONDITION_THRESHOLD_UPPER_BOUND = 20
        /** Condition threshold default value on compat deserialization. */
        const val CONDITION_THRESHOLD_DEFAULT_VALUE = 4

        /** The minimum value for all durations. */
        const val DURATION_LOWER_BOUND = 1L
        /** The maximum value for all gestures durations. */
        const val DURATION_GESTURE_UPPER_BOUND = 59_999L
        /** Default click duration in ms on compat deserialization. */
        const val DEFAULT_CLICK_DURATION = 1L
        /** Default pause duration in ms on compat deserialization. */
        const val DEFAULT_PAUSE_DURATION = 50L

        /** Tag for logs */
        private const val TAG = "DeserializerCompat"
    }

    /** The condition operator of each deserialized event, by event id. They are converted once the scenario is built. */
    private val legacyConditionOperators: MutableMap<Long, Int> = mutableMapOf()

    final override fun deserialize(jsonCompleteScenario: JsonObject): CompleteScenario {
        legacyConditionOperators.clear()

        return deserializeLegacyScenario(jsonCompleteScenario)
            .toCompleteScenario(legacyEventGroupNames)
            .withLegacyConditionOperators(legacyConditionOperators.toMap())
    }

    protected fun setLegacyConditionOperator(eventId: Long, conditionOperator: Int) {
        legacyConditionOperators[eventId] = conditionOperator
    }

    private fun getLegacyConditionOperator(eventId: Long): Int =
        legacyConditionOperators[eventId] ?: OPERATOR_DEFAULT_VALUE

    protected open fun deserializeLegacyScenario(jsonCompleteScenario: JsonObject): LegacyCompleteScenario {
        val scenarioEntity = jsonCompleteScenario.getJsonObject("scenario")?.let(::deserializeScenario)
            ?: throw IllegalArgumentException("Json CompleteScenario doesn't contains a valid Scenario")

        val jsonCompleteEvents = jsonCompleteScenario.getJsonArray("events")?.let { jsonEvents ->
            deserializeCompleteEvents(jsonEvents)
        } ?: emptyList()


        val counters = jsonCompleteScenario.getJsonArray("counters")?.let { jsonCounters ->
            deserializeCounters(jsonCounters)
        } ?: emptyList()

        return LegacyCompleteScenario(
            scenario = scenarioEntity,
            events = jsonCompleteEvents,
            counters = counters,
        )
    }

    open fun deserializeCounters(jsonCounters: JsonArray): List<CountersEntity> =
        jsonCounters.mapNotNull { jsonCounter ->
            val name = jsonCounter.jsonObject.getString("name")
            if (name.isNullOrEmpty()) return@mapNotNull null

            CountersEntity(
                name = name,
                scenarioId = jsonCounter.jsonObject.getLong("scenarioId") ?: return@mapNotNull null,
                startingValue = jsonCounter.jsonObject.getDouble("startingValue") ?: return@mapNotNull null,
            )
        }

    open fun deserializeCompleteEvents(jsonCompleteEvents: JsonArray): List<CompleteEventEntity> {
        val eventEntityList = mutableListOf<EventEntity>()
        val eventMap = jsonCompleteEvents.mapNotNull { jsonCompleteEvent ->
            jsonCompleteEvent.jsonObject.getJsonObject("event", true)?.let { jsonEvent ->
                jsonEvent.let(::deserializeEvent)?.let { eventEntity ->
                    eventEntityList.add(eventEntity)
                    jsonCompleteEvent.jsonObject to eventEntity
                }
            }
        }

        return eventMap.mapNotNull { (jsonCompleteEvent, eventEntity) ->
            val conditions = jsonCompleteEvent.getJsonArray("conditions")
                ?.getListOf(::deserializeCondition)
            if (conditions.isNullOrEmpty()) {
                Log.w(TAG, "There is no conditions in this event")
                return@mapNotNull null
            }

            val completeActions = jsonCompleteEvent.jsonObject.getJsonArray("actions")
                ?.getListOf { jsonAction -> deserializeCompleteAction(
                    jsonAction,
                    eventEntityList,
                    conditions,
                    getLegacyConditionOperator(eventEntity.id),
                )
            }
            if (completeActions.isNullOrEmpty()) {
                Log.w(TAG, "Can't deserialize this complete event, there is no actions")
                return@mapNotNull null
            }

            CompleteEventEntity(
                event = eventEntity,
                actions = completeActions,
                conditions = conditions,
            )
        }
    }

    open fun deserializeCompleteAction(
        jsonCompleteAction: JsonObject,
        scenarioEvents: List<EventEntity>,
        eventConditions: List<ConditionEntity>,
        conditionsOperator: Int,
    ): CompleteActionEntity? {
        val actionEntity = jsonCompleteAction.getJsonObject("action")?.let { jsonAction ->
            deserializeAction(jsonAction, eventConditions, conditionsOperator)
        } ?: return null

        val extraEntityList = jsonCompleteAction.getJsonArray("intentExtras")
            ?.getListOf(::deserializeIntentExtra)
            ?: emptyList()

        val eventToggleList = jsonCompleteAction.getJsonArray("eventsToggle")
            ?.getListOf { jsonEventToggle -> deserializeEventToggle(jsonEventToggle, scenarioEvents)}
            ?: emptyList()

        val gestureFingerList = jsonCompleteAction.getJsonArray("gestureFingers")
            ?.getListOf { jsonGestureFinger -> deserializeGestureFinger(jsonGestureFinger)}
            ?: emptyList()

        return CompleteActionEntity(
            action = actionEntity,
            intentExtras = extraEntityList,
            eventsToggle = eventToggleList,
            gestureFingers = gestureFingerList,
        )
    }

    // ======================= SCENARIO

    /** @return the deserialized scenario. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeScenario(jsonScenario: JsonObject): ScenarioEntity? {
        val id = jsonScenario.getLong("id", true) ?: return null

        val detectionQuality = deserializeScenarioDetectionQuality(jsonScenario)
            .coerceIn(DETECTION_QUALITY_LOWER_BOUND, DETECTION_QUALITY_UPPER_BOUND)

        return ScenarioEntity(
            id = id,
            name = jsonScenario.getString("name") ?: "",
            computeRate = jsonScenario.getDouble("computeRate") ?: 0.0,
            detectionQuality = detectionQuality,
            randomize = jsonScenario.getBoolean("randomize") ?: false,
            keepScreenOn = jsonScenario.getBoolean("keepScreenOn") ?: false,
        )
    }

    /** @return the scenario detection quality. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeScenarioDetectionQuality(jsonScenario: JsonObject): Int =
        jsonScenario.getInt("detectionQuality") ?: DETECTION_QUALITY_DEFAULT_VALUE


    // ======================= EVENT

    open fun deserializeEvent(jsonEvent: JsonObject): EventEntity? {
        val id = jsonEvent.getLong("id", true) ?: return null
        jsonEvent.getLong("scenarioId", true) ?: return null
        val type = deserializeEventType(jsonEvent) ?: return null

        val conditionOperator = jsonEvent.getInt("conditionOperator")
            ?.coerceIn(OPERATOR_LOWER_BOUND, OPERATOR_UPPER_BOUND)
            ?: OPERATOR_DEFAULT_VALUE

        // Trigger events keep detecting without cooldown, this is set when they are moved into their group
        var executionFlow = EventExecutionFlowType.BREAK_FRAME
        var cooldownMs: Long? = null
        if (type == LegacyEventType.IMAGE_EVENT) {
            executionFlow = getLegacyExecutionFlow(jsonEvent.getBoolean("keepDetecting"))
            cooldownMs = jsonEvent.getLong("detectionCooldownMs") ?: 0L
        }

        setLegacyConditionOperator(id, conditionOperator)

        return EventEntity(
            id = id,
            groupId = type.temporaryGroupId,
            name = jsonEvent.getString("name") ?: "",
            priority = jsonEvent.getInt("priority")?.coerceAtLeast(0) ?: 0,
            enabledOnStart = jsonEvent.getBoolean("enabledOnStart") ?: true,
            executionFlow = executionFlow,
            detectionCooldownMs = cooldownMs,
        )
    }

    /** @return the type of event. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeEventType(jsonEvent: JsonObject): LegacyEventType? =
        jsonEvent.getEnum<LegacyEventType>("type", shouldLogError = true)


    // ======================= CONDITION

    /** @return the deserialized condition list. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeCondition(jsonCondition: JsonObject): ConditionEntity? =
        when (deserializeConditionType(jsonCondition)) {
            ConditionType.ON_BROADCAST_RECEIVED -> deserializeConditionBroadcastReceived(jsonCondition)
            ConditionType.ON_COLOR_DETECTED -> deserializeConditionColorDetected(jsonCondition)
            ConditionType.ON_COUNTER_REACHED -> deserializeConditionCounterReached(jsonCondition)
            ConditionType.ON_IMAGE_DETECTED -> deserializeConditionImageDetected(jsonCondition)
            ConditionType.ON_NUMBER_DETECTED -> deserializeConditionNumberDetected(jsonCondition)
            ConditionType.ON_TEXT_DETECTED -> deserializeConditionTextDetected(jsonCondition)
            ConditionType.ON_TIMER_REACHED -> deserializeConditionTimerReached(jsonCondition)
            null -> null
        }

    /** @return the type of condition. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionImageDetected(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val area = jsonCondition.getRect("areaLeft", "areaTop", "areaRight", "areaBottom")
            ?: return null
        val path = jsonCondition.getString("path", true) ?: return null

        return ConditionEntity(
            id = id,
            eventId = eventId,
            name = jsonCondition.getString("name") ?: "",
            priority = jsonCondition.getInt("priority") ?: 0,
            type = ConditionType.ON_IMAGE_DETECTED,
            path = path,
            areaLeft = area.left,
            areaTop = area.top,
            areaRight = area.right,
            areaBottom = area.bottom,
            shouldBeDetected = jsonCondition.getBoolean("shouldBeDetected") ?: true,
            detectionType = jsonCondition.getInt("detectionType")
                ?.coerceIn(DETECTION_TYPE_LOWER_BOUND, DETECTION_TYPE_UPPER_BOUND)
                ?: DETECTION_TYPE_DEFAULT_VALUE,
            threshold = jsonCondition.getInt("threshold")
                ?.coerceIn(CONDITION_THRESHOLD_LOWER_BOUND, CONDITION_THRESHOLD_UPPER_BOUND)
                ?: CONDITION_THRESHOLD_DEFAULT_VALUE,
            detectionAreaLeft = jsonCondition.getInt("detectionAreaLeft"),
            detectionAreaTop = jsonCondition.getInt("detectionAreaTop"),
            detectionAreaRight = jsonCondition.getInt("detectionAreaRight"),
            detectionAreaBottom = jsonCondition.getInt("detectionAreaBottom"),
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionNumberDetected(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val area = jsonCondition.getRect("detectionAreaLeft", "detectionAreaTop", "detectionAreaRight", "detectionAreaBottom")
            ?: return null

        val counterComparisonOperation = jsonCondition.getEnum<CounterComparisonOperation>("numberCounterComparisonOperation")
            ?: return null
        val counterOperationValueType = jsonCondition.getEnum<CounterOperationValueType>("numberCounterOperationValueType")
            ?: CounterOperationValueType.NUMBER
        val counterOperationValue = jsonCondition.getDouble("numberCounterValue") ?: 0.0
        val counterOperationCounterName = jsonCondition.getString("numberCounterOperationCounterName") ?: ""

        return ConditionEntity(
            id = id,
            eventId = eventId,
            name = jsonCondition.getString("name") ?: "",
            priority = 0,
            type = ConditionType.ON_NUMBER_DETECTED,
            shouldBeDetected = jsonCondition.getBoolean("shouldBeDetected") ?: true,
            detectionAreaLeft = area.left,
            detectionAreaTop = area.top,
            detectionAreaRight = area.right,
            detectionAreaBottom = area.bottom,
            numberCounterComparisonOperation = counterComparisonOperation,
            numberCounterOperationValueType = counterOperationValueType,
            numberCounterValue = counterOperationValue,
            numberCounterOperationCounterName = counterOperationCounterName,
            numberFormatType = jsonCondition.getEnum<NumberFormatType>("numberFormatType") ?: NumberFormatType.AUTO,
            threshold = jsonCondition.getInt("threshold")
                ?.coerceIn(CONDITION_THRESHOLD_LOWER_BOUND, CONDITION_THRESHOLD_UPPER_BOUND)
                ?: CONDITION_THRESHOLD_DEFAULT_VALUE,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionBroadcastReceived(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val broadcastAction = jsonCondition.getString("broadcastAction") ?: return null

        return ConditionEntity(
            id = id,
            eventId = eventId,
            priority = 0,
            name = jsonCondition.getString("name") ?: "",
            type = ConditionType.ON_BROADCAST_RECEIVED,
            broadcastSource = getLegacyBroadcastSource(broadcastAction),
            broadcastAction = broadcastAction,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionColorDetected(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val colorRgba = jsonCondition.getInt("colorRgba") ?: return null
        val area = jsonCondition.getRect("detectionAreaLeft", "detectionAreaTop", "detectionAreaRight", "detectionAreaBottom")
            ?: return null

        return ConditionEntity(
            id = id,
            eventId = eventId,
            priority = 0,
            name = jsonCondition.getString("name") ?: "",
            type = ConditionType.ON_COLOR_DETECTED,
            shouldBeDetected = jsonCondition.getBoolean("shouldBeDetected") ?: true,
            colorRgba = colorRgba,
            threshold = jsonCondition.getInt("threshold")
                ?.coerceIn(CONDITION_THRESHOLD_LOWER_BOUND, CONDITION_THRESHOLD_UPPER_BOUND)
                ?: CONDITION_THRESHOLD_DEFAULT_VALUE,
            detectionAreaLeft = area.left,
            detectionAreaTop = area.top,
            detectionAreaRight = area.right,
            detectionAreaBottom = area.bottom,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionCounterReached(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val counterName = jsonCondition.getString("counterName") ?: return null
        val counterComparisonOperation = jsonCondition.getEnum<CounterComparisonOperation>("counterComparisonOperation")
            ?: return null

        val counterOperationValueType = jsonCondition.getEnum<CounterOperationValueType>("counterOperationValueType")
            ?: CounterOperationValueType.NUMBER
        val counterOperationCounterName = jsonCondition.getString("counterOperationCounterName") ?: ""

        return ConditionEntity(
            id = id,
            eventId = eventId,
            name = jsonCondition.getString("name") ?: "",
            priority = 0,
            type = ConditionType.ON_COUNTER_REACHED,
            counterName = counterName,
            counterComparisonOperation = counterComparisonOperation,
            counterOperationValueType = counterOperationValueType,
            counterValue = deserializeCounterConditionValue(jsonCondition),
            counterOperationCounterName = counterOperationCounterName,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionTextDetected(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val textToDetect = jsonCondition.getString("textToDetect") ?: return null
        val area = jsonCondition.getRect("detectionAreaLeft", "detectionAreaTop", "detectionAreaRight", "detectionAreaBottom")
            ?: return null

        return ConditionEntity(
            id = id,
            eventId = eventId,
            priority = 0,
            name = jsonCondition.getString("name") ?: "",
            type = ConditionType.ON_TEXT_DETECTED,
            shouldBeDetected = jsonCondition.getBoolean("shouldBeDetected") ?: true,
            textToDetect = textToDetect,
            threshold = jsonCondition.getInt("threshold")
                ?.coerceIn(CONDITION_THRESHOLD_LOWER_BOUND, CONDITION_THRESHOLD_UPPER_BOUND)
                ?: CONDITION_THRESHOLD_DEFAULT_VALUE,
            detectionAreaLeft = area.left,
            detectionAreaTop = area.top,
            detectionAreaRight = area.right,
            detectionAreaBottom = area.bottom,
            textAlphabet = jsonCondition.getString("textAlphabet") ?: "LATIN",
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionTimerReached(jsonCondition: JsonObject): ConditionEntity? {
        val id = jsonCondition.getLong("id", true) ?: return null
        val eventId = jsonCondition.getLong("eventId", true) ?: return null
        val timerValueMs = jsonCondition.getLong("timerValueMs") ?: return null
        val restartWhenReached = jsonCondition.getBoolean("restartWhenReached") ?: return null

        return ConditionEntity(
            id = id,
            eventId = eventId,
            name = jsonCondition.getString("name") ?: "",
            priority = 0,
            type = ConditionType.ON_TIMER_REACHED,
            timerValueMs = timerValueMs,
            restartWhenReached = restartWhenReached,
        )
    }

    /** @return the type of condition. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeConditionType(jsonCondition: JsonObject): ConditionType? =
        jsonCondition.getEnum<ConditionType>("type", shouldLogError = true)


    // ======================= ACTION

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeAction(
        jsonAction: JsonObject,
        eventConditions: List<ConditionEntity>,
        conditionsOperator: Int,
    ): ActionEntity? =
        when (deserializeActionType(jsonAction)) {
            ActionType.CLICK -> deserializeActionClick(jsonAction, eventConditions, conditionsOperator)
            ActionType.GESTURE -> deserializeActionGesture(jsonAction)
            ActionType.PAUSE -> deserializeActionPause(jsonAction)
            ActionType.INTENT -> deserializeActionIntent(jsonAction)
            ActionType.TOGGLE_EVENT -> deserializeActionToggleEvent(jsonAction)
            ActionType.CHANGE_COUNTER -> deserializeActionChangeCounter(jsonAction)
            ActionType.NOTIFICATION -> deserializeActionNotification(jsonAction)
            ActionType.SYSTEM -> deserializeActionSystem(jsonAction)
            ActionType.TEXT -> deserializeActionSetText(jsonAction)
            null -> null
        }

    /** The position and press duration of a click are contained in its gesture fingers. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionClick(
        jsonClick: JsonObject,
        eventConditions: List<ConditionEntity>,
        conditionsOperator: Int,
    ): ActionEntity? {
        val id = jsonClick.getLong("id", true) ?: return null
        val eventId = jsonClick.getLong("eventId", true) ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonClick.getString("name") ?: "",
            priority = jsonClick.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.CLICK,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionGesture(jsonSwipe: JsonObject): ActionEntity? {
        val id = jsonSwipe.getLong("id", true) ?: return null
        val eventId = jsonSwipe.getLong("eventId", true) ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonSwipe.getString("name") ?: "",
            priority = jsonSwipe.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.GESTURE,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionPause(jsonPause: JsonObject): ActionEntity? {
        val id = jsonPause.getLong("id", true) ?: return null
        val eventId = jsonPause.getLong("eventId", true) ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonPause.getString("name") ?: "",
            priority = jsonPause.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.PAUSE,
            pauseDuration = jsonPause.getLong("pauseDuration")?.coerceAtLeast(0) ?: DEFAULT_PAUSE_DURATION,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionIntent(jsonIntent: JsonObject): ActionEntity? {
        val id = jsonIntent.getLong("id", true) ?: return null
        val eventId = jsonIntent.getLong("eventId", true) ?: return null
        val intentAction = jsonIntent.getString("intentAction", true) ?: return null
        val isBroadcast = jsonIntent.getBoolean("isBroadcast") ?: false
        val componentName = jsonIntent.getString("componentName")

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonIntent.getString("name") ?: "",
            priority = jsonIntent.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.INTENT,
            intentTarget = getLegacyIntentTarget(
                isAdvanced = jsonIntent.getBoolean("isAdvanced"),
                isBroadcast = isBroadcast,
                componentName = componentName,
            ),
            isBroadcast = isBroadcast,
            intentAction = intentAction,
            componentName = componentName,
            flags = jsonIntent.getInt("flags")?.coerceAtLeast(0) ?: 0,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionToggleEvent(jsonToggleEvent: JsonObject): ActionEntity? {
        val id = jsonToggleEvent.getLong("id", true) ?: return null
        val eventId = jsonToggleEvent.getLong("eventId", true) ?: return null
        val toggleAll = jsonToggleEvent.getBoolean("toggleAll") ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonToggleEvent.getString("name") ?: "",
            priority = jsonToggleEvent.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.TOGGLE_EVENT,
            toggleAll = toggleAll,
            toggleAllType = jsonToggleEvent.getEnum<EventToggleType>("toggleAllType"),
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionChangeCounter(jsonChangeCounter: JsonObject): ActionEntity? {
        val id = jsonChangeCounter.getLong("id", true) ?: return null
        val eventId = jsonChangeCounter.getLong("eventId", true) ?: return null
        val counterName = jsonChangeCounter.getString("counterName") ?: return null
        val counterOperation = jsonChangeCounter.getEnum<ChangeCounterOperationType>("counterOperation") ?: return null

        val counterOperationCounterName = jsonChangeCounter.getString("counterOperationCounterName") ?: ""
        val counterOperationConditionId = jsonChangeCounter.getLong("counterOperationConditionId")
        val counterOperationConditionPositionType = jsonChangeCounter
            .getEnum<CounterOperationConditionPositionType>("counterOperationConditionPositionType")

        // A condition value without its condition can't be used, fallback to the default number value
        val counterOperationValueType = jsonChangeCounter.getEnum<CounterOperationValueType>("counterOperationValueType")
            ?.takeIf { type ->
                type != CounterOperationValueType.CONDITION ||
                        (counterOperationConditionId != null && counterOperationConditionPositionType != null)
            }
            ?: CounterOperationValueType.NUMBER
        val isConditionValue = counterOperationValueType == CounterOperationValueType.CONDITION

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonChangeCounter.getString("name") ?: "",
            priority = jsonChangeCounter.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.CHANGE_COUNTER,
            counterName = counterName,
            counterOperation = counterOperation,
            counterOperationValueType = counterOperationValueType,
            counterOperationValue = deserializeCounterActionValue(jsonChangeCounter),
            counterOperationCounterName = counterOperationCounterName,
            counterOperationConditionId = if (isConditionValue) counterOperationConditionId else null,
            counterOperationConditionPositionType =
                if (isConditionValue) counterOperationConditionPositionType else null,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionNotification(jsonNotification: JsonObject): ActionEntity? {
        val id = jsonNotification.getLong("id", true) ?: return null
        val eventId = jsonNotification.getLong("eventId", true) ?: return null
        val channelImportance = jsonNotification.getInt("notificationImportance") ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonNotification.getString("name") ?: "",
            priority = jsonNotification.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.NOTIFICATION,
            notificationImportance = channelImportance,
            notificationMessageText = jsonNotification.getString("notificationMessageText") ?: "",
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionSystem(jsonSystem: JsonObject): ActionEntity? {
        val id = jsonSystem.getLong("id", true) ?: return null
        val eventId = jsonSystem.getLong("eventId", true) ?: return null
        val type = jsonSystem.getEnum<SystemActionType>("systemActionType") ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonSystem.getString("name") ?: "",
            priority = jsonSystem.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.SYSTEM,
            systemActionType = type,
        )
    }

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionSetText(jsonSetText: JsonObject): ActionEntity? {
        val id = jsonSetText.getLong("id", true) ?: return null
        val eventId = jsonSetText.getLong("eventId", true) ?: return null

        return ActionEntity(
            id = id,
            eventId = eventId,
            name = jsonSetText.getString("name") ?: "",
            priority = jsonSetText.getInt("priority")?.coerceAtLeast(0) ?: 0,
            type = ActionType.TEXT,
            textValue = jsonSetText.getString("textValue") ?: "",
            textValidateInput = jsonSetText.getBoolean("textValidateInput") ?: false,
        )
    }

    /** @return the type of condition. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeActionType(jsonAction: JsonObject): ActionType? =
        jsonAction.getEnum<ActionType>("type", shouldLogError = true)


    // ======================= INTENT EXTRA

    /** @return the deserialized intent extra. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeIntentExtra(jsonExtra: JsonObject): IntentExtraEntity? {
        val id = jsonExtra.getLong("id", true) ?: return null
        val actionId = jsonExtra.getLong("actionId", true) ?: return null
        val type = jsonExtra.getEnum<IntentExtraType>("type", true) ?: return null
        val key = jsonExtra.getString("key", true) ?: return null
        val value = jsonExtra.getString("value", true) ?: return null

        return IntentExtraEntity(id, actionId, type, key, value)
    }


    // ======================= EVENT TOGGLE

    /** @return the deserialized event toggle. Before event groups, a toggle could only target an event. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeEventToggle(jsonExtra: JsonObject, scenarioEvents: List<EventEntity>): EventToggleEntity? {
        val id = jsonExtra.getLong("id", true) ?: return null
        val actionId = jsonExtra.getLong("actionId", true) ?: return null
        val type = jsonExtra.getEnum<EventToggleType>("type", true) ?: return null
        val toggleEventId = jsonExtra.getLong("toggleEventId", true) ?: return null

        if (!scenarioEvents.containsId(toggleEventId)) {
            Log.w(TAG, "Can't deserialize event toggle, toggleEventId is not valid.")
            return null
        }

        return EventToggleEntity(
            id = id,
            actionId = actionId,
            type = type,
            toggleEventId = toggleEventId,
            toggleEventGroupId = null,
        )
    }


    // ======================= GESTURES

    /** @return the deserialized gesture finger with its motions. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeGestureFinger(jsonGestureFingerWithMotions: JsonObject): GestureFingerWithMotions? {
        val jsonFinger = jsonGestureFingerWithMotions.getJsonObject("finger", true) ?: return null

        val finger = GestureFingerEntity(
            id = jsonFinger.getLong("id", true) ?: return null,
            actionId = jsonFinger.getLong("actionId", true) ?: return null,
            index = jsonFinger.getInt("index", true) ?: return null,
            startTimeMs = jsonFinger.getLong("startTimeMs") ?: 0L,
        )

        val motions = jsonGestureFingerWithMotions.getJsonArray("motions")
            ?.getListOf(::deserializeGestureFingerMotion)
            ?: emptyList()

        return GestureFingerWithMotions(finger = finger, motions = motions)
    }

    /** @return the deserialized gesture finger motion. */
    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeGestureFingerMotion(jsonMotion: JsonObject): GestureFingerMotionEntity? =
        GestureFingerMotionEntity(
            id = jsonMotion.getLong("id", true) ?: return null,
            fingerId = jsonMotion.getLong("fingerId", true) ?: return null,
            index = jsonMotion.getInt("index", true) ?: return null,
            motionType = jsonMotion.getEnum<GestureFingerMotionType>("motionType", true) ?: return null,
            durationMs = jsonMotion.getLong("durationMs"),
            xCoordinateType = jsonMotion.getEnum<CoordinatesType>("xCoordinateType"),
            yCoordinateType = jsonMotion.getEnum<CoordinatesType>("yCoordinateType"),
            conditionId = jsonMotion.getLong("conditionId"),
            xLiteral = jsonMotion.getInt("xLiteral"),
            xCounter = jsonMotion.getString("xCounter"),
            yLiteral = jsonMotion.getInt("yLiteral"),
            yCounter = jsonMotion.getString("yCounter"),
            xOffsetCoordinateType = jsonMotion.getEnum<CoordinatesType>("xOffsetCoordinateType"),
            yOffsetCoordinateType = jsonMotion.getEnum<CoordinatesType>("yOffsetCoordinateType"),
            xOffsetLiteral = jsonMotion.getInt("xOffsetLiteral"),
            xOffsetCounter = jsonMotion.getString("xOffsetCounter"),
            yOffsetLiteral = jsonMotion.getInt("yOffsetLiteral"),
            yOffsetCounter = jsonMotion.getString("yOffsetCounter"),
            releaseHoldType = jsonMotion.getEnum<GestureReleaseHoldType>("releaseHoldType"),
            holdDurationMs = jsonMotion.getLong("holdDurationMs"),
        )

    // ======================= COMPAT METHODS

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeCounterConditionValue(jsonCounterCondition: JsonObject): Double =
        jsonCounterCondition.getDouble("counterValue") ?: 0.0

    @VisibleForTesting(otherwise = VisibleForTesting.PROTECTED)
    open fun deserializeCounterActionValue(jsonCounterCondition: JsonObject): Double =
        jsonCounterCondition.getDouble("counterOperationValue") ?: 0.0

}