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
package com.buzbuz.smartautoclicker.core.database.mapper

import android.graphics.Rect

import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.CounterOperationValueType
import com.buzbuz.smartautoclicker.core.database.entity.NumberFormatType as DbNumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.EXACT
import com.buzbuz.smartautoclicker.core.domain.model.counter.ComparisonOperation
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.NumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition

internal object ConditionTestsData {

    const val CONDITION_ID = 25L
    const val CONDITION_EVENT_ID = EventTestsData.EVENT_ID
    const val CONDITION_NAME = "Condition name"

    const val CONDITION_PATH = "/toto/tutu/tata"
    const val CONDITION_LEFT = 0
    const val CONDITION_TOP = 45
    const val CONDITION_RIGHT = 69
    const val CONDITION_BOTTOM = 89
    const val CONDITION_THRESHOLD = 25
    const val CONDITION_DETECTION_TYPE = EXACT

    const val CONDITION_BROADCAST_ACTION = "com.buzbuz.broadcast"

    const val CONDITION_COUNTER_NAME = "tototutu"
    val CONDITION_COUNTER_OPERATION = ComparisonOperation.GREATER_OR_EQUALS
    const val CONDITION_COUNTER_VALUE = 10.0

    const val CONDITION_TIMER_MS = 500L

    val CONDITION_NUMBER_DETECTION_AREA = Rect(10, 20, 110, 120)
    val CONDITION_NUMBER_COMPARISON_OPERATION = ComparisonOperation.GREATER
    const val CONDITION_NUMBER_VALUE = 42.0
    const val CONDITION_NUMBER_THRESHOLD = 10

    fun getNewNumberConditionEntity(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        detectionArea: Rect = CONDITION_NUMBER_DETECTION_AREA,
        comparisonOperation: ComparisonOperation = CONDITION_NUMBER_COMPARISON_OPERATION,
        numberValue: Double = CONDITION_NUMBER_VALUE,
        threshold: Int = CONDITION_NUMBER_THRESHOLD,
        numberFormatType: DbNumberFormatType? = null,
        shouldBeDetected: Boolean = true,
        eventId: Long,
    ) = ConditionEntity(
        id = id,
        eventId = eventId,
        name = name,
        type = ConditionType.ON_NUMBER_DETECTED,
        priority = 0,
        threshold = threshold,
        shouldBeDetected = shouldBeDetected,
        detectionAreaLeft = detectionArea.left,
        detectionAreaTop = detectionArea.top,
        detectionAreaRight = detectionArea.right,
        detectionAreaBottom = detectionArea.bottom,
        numberCounterComparisonOperation = comparisonOperation.toEntity(),
        numberCounterOperationValueType = CounterOperationValueType.NUMBER,
        numberCounterValue = numberValue,
        numberFormatType = numberFormatType,
    )

    fun getNewNumberCondition(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        detectionArea: Rect = CONDITION_NUMBER_DETECTION_AREA,
        comparisonOperation: ComparisonOperation = CONDITION_NUMBER_COMPARISON_OPERATION,
        numberValue: Double = CONDITION_NUMBER_VALUE,
        threshold: Int = CONDITION_NUMBER_THRESHOLD,
        numberFormatType: NumberFormatType = NumberFormatType.AUTO,
        shouldBeDetected: Boolean = true,
        eventId: Long,
    ) = ScreenCondition.Number(
        id = id.asIdentifier(),
        eventId = eventId.asIdentifier(),
        name = name,
        priority = 0,
        threshold = threshold,
        shouldBeDetected = shouldBeDetected,
        detectionArea = detectionArea,
        comparisonOperation = comparisonOperation,
        counterValue = CounterOperationValue.Number(numberValue),
        numberFormatType = numberFormatType,
    )

    fun getNewImageConditionEntity(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        path: String = CONDITION_PATH,
        priority: Int = 0,
        area: Rect = Rect(CONDITION_LEFT, CONDITION_TOP, CONDITION_RIGHT, CONDITION_BOTTOM),
        detectionArea: Rect? = null,
        threshold: Int = CONDITION_THRESHOLD,
        detectionType: Int = CONDITION_DETECTION_TYPE,
        shouldBeDetected: Boolean = true,
        eventId: Long
    ) = ConditionEntity(
        id = id,
        eventId = eventId,
        name = name,
        type = ConditionType.ON_IMAGE_DETECTED,
        priority = priority,
        shouldBeDetected = shouldBeDetected,
        path = path,
        areaLeft = area.left, areaTop = area.top, areaRight = area.right, areaBottom = area.bottom,
        threshold = threshold,
        detectionType = detectionType,
        detectionAreaLeft = detectionArea?.left,
        detectionAreaTop = detectionArea?.top,
        detectionAreaRight = detectionArea?.right,
        detectionAreaBottom = detectionArea?.bottom,
    )

    fun getNewImageCondition(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        priority: Int = 0,
        path: String = CONDITION_PATH,
        area: Rect = Rect(CONDITION_LEFT, CONDITION_TOP, CONDITION_RIGHT, CONDITION_BOTTOM),
        detectionArea: Rect? = null,
        threshold: Int = CONDITION_THRESHOLD,
        detectionType: Int = CONDITION_DETECTION_TYPE,
        shouldBeDetected: Boolean = true,
        eventId: Long
    ) = ScreenCondition.Image(
        id = id.asIdentifier(),
        eventId = eventId.asIdentifier(),
        name = name,
        threshold = threshold,
        shouldBeDetected = shouldBeDetected,
        priority = priority,
        path = path,
        area = area,
        detectionType = detectionType,
        detectionArea = detectionArea,
    )

    fun getNewBroadcastReceivedConditionEntity(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        source: BroadcastSourceType? = BroadcastSourceType.RAW,
        broadcastAction: String? = CONDITION_BROADCAST_ACTION,
        appMessage: String? = null,
        clearWhenVerified: Boolean = true,
        eventId: Long
    ) = ConditionEntity(id, eventId, name, ConditionType.ON_BROADCAST_RECEIVED, 0, broadcastSource = source,
        broadcastAction = broadcastAction, broadcastAppMessage = appMessage,
        broadcastClearWhenVerified = clearWhenVerified)

    fun getNewBroadcastReceivedCondition(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        source: BroadcastSource = BroadcastSource.RAW,
        broadcastAction: String = CONDITION_BROADCAST_ACTION,
        appMessage: String? = null,
        clearWhenVerified: Boolean = true,
        eventId: Long
    ) = TriggerCondition.OnBroadcastReceived(id.asIdentifier(), eventId.asIdentifier(), name, 0, source, broadcastAction,
        appMessage, clearWhenVerified)

    fun getNewCounterReachedConditionEntity(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        counterName: String = CONDITION_COUNTER_NAME,
        counterOperator: ComparisonOperation = CONDITION_COUNTER_OPERATION,
        counterValue: Double = CONDITION_COUNTER_VALUE,
        eventId: Long
    ) = ConditionEntity(id, eventId, name, ConditionType.ON_COUNTER_REACHED, counterName = counterName,
        counterComparisonOperation = counterOperator.toEntity(), priority = 0, counterValue = counterValue,
        counterOperationValueType = CounterOperationValueType.NUMBER,
    )

    fun getNewCounterReachedCondition(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        counterName: String = CONDITION_COUNTER_NAME,
        counterOperator: ComparisonOperation = CONDITION_COUNTER_OPERATION,
        counterValue: Double = CONDITION_COUNTER_VALUE,
        eventId: Long
    ) = TriggerCondition.OnCounterCountReached(id.asIdentifier(), eventId.asIdentifier(), name, 0, counterName,
        counterOperator, CounterOperationValue.Number(counterValue))

    fun getNewTimerReachedConditionEntity(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        timerValueMs: Long = CONDITION_TIMER_MS,
        restartWhenReached: Boolean = true,
        eventId: Long
    ) = ConditionEntity(id, eventId, name, ConditionType.ON_TIMER_REACHED, 0, timerValueMs = timerValueMs, restartWhenReached = restartWhenReached)

    fun getNewTimerReachedCondition(
        id: Long = CONDITION_ID,
        name: String = CONDITION_NAME,
        timerValueMs: Long = CONDITION_TIMER_MS,
        restartWhenReached: Boolean = true,
        eventId: Long
    ) = TriggerCondition.OnTimerReached(id.asIdentifier(), eventId.asIdentifier(), name, 0, timerValueMs, restartWhenReached)
}