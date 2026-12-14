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
import com.buzbuz.smartautoclicker.code.smart.detectionmodels.text.domain.OCRAlphabet
import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.database.entity.BroadcastSourceType
import com.buzbuz.smartautoclicker.core.database.entity.ConditionEntity
import com.buzbuz.smartautoclicker.core.database.entity.ConditionType
import com.buzbuz.smartautoclicker.core.database.entity.NumberFormatType as DbNumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.OR
import com.buzbuz.smartautoclicker.core.domain.model.counter.CounterOperationValue
import com.buzbuz.smartautoclicker.core.domain.model.condition.BroadcastSource
import com.buzbuz.smartautoclicker.core.domain.model.condition.Condition
import com.buzbuz.smartautoclicker.core.domain.model.condition.ConditionLink
import com.buzbuz.smartautoclicker.core.domain.model.condition.NumberFormatType
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.condition.TriggerCondition

internal fun Condition.toEntity(): ConditionEntity = when (this) {
    is ScreenCondition.Color -> toColorConditionEntity()
    is ScreenCondition.Image -> toImageConditionEntity()
    is ScreenCondition.Number -> toNumberConditionEntity()
    is ScreenCondition.Text -> toTextConditionEntity()
    is TriggerCondition.OnBroadcastReceived -> toBroadcastReceivedEntity()
    is TriggerCondition.OnCounterCountReached -> toCounterReachedEntity()
    is TriggerCondition.OnTimerReached -> toTimerReachedEntity()
}.copy(
    operator = link.operator,
    openingParentheses = link.openingParentheses,
    closingParentheses = link.closingParentheses,
)

private fun ScreenCondition.Color.toColorConditionEntity() = ConditionEntity(
    id = id.databaseId,
    eventId = eventId.databaseId,
    name = name,
    priority = priority,
    type = ConditionType.ON_COLOR_DETECTED,
    threshold = threshold,
    shouldBeDetected = shouldBeDetected,
    colorRgba = color,
    detectionAreaLeft = detectionArea.left,
    detectionAreaTop = detectionArea.top,
    detectionAreaRight = detectionArea.right,
    detectionAreaBottom = detectionArea.bottom,
)

/** @return the entity equivalent of this condition. */
private fun ScreenCondition.Image.toImageConditionEntity() = ConditionEntity(
    id = id.databaseId,
    eventId = eventId.databaseId,
    name = name,
    priority = priority,
    type = ConditionType.ON_IMAGE_DETECTED,
    threshold = threshold,
    shouldBeDetected = shouldBeDetected,
    path = path,
    areaLeft = area.left,
    areaTop = area.top,
    areaRight = area.right,
    areaBottom = area.bottom,
    detectionType = detectionType,
    detectionAreaLeft = detectionArea?.left,
    detectionAreaTop = detectionArea?.top,
    detectionAreaRight = detectionArea?.right,
    detectionAreaBottom = detectionArea?.bottom,
)

private fun ScreenCondition.Number.toNumberConditionEntity(): ConditionEntity =
    ConditionEntity(
        id = id.databaseId,
        eventId = eventId.databaseId,
        name = name,
        priority = priority,
        type = ConditionType.ON_NUMBER_DETECTED,
        threshold = threshold,
        shouldBeDetected = shouldBeDetected,
        detectionAreaLeft = detectionArea.left,
        detectionAreaTop = detectionArea.top,
        detectionAreaRight = detectionArea.right,
        detectionAreaBottom = detectionArea.bottom,
        numberCounterComparisonOperation = comparisonOperation.toEntity(),
        numberCounterOperationValueType = counterValue.toEntityType(),
        numberCounterValue = (counterValue as? CounterOperationValue.Number)?.value,
        numberCounterOperationCounterName = (counterValue as? CounterOperationValue.Counter)?.counterName,
        numberFormatType = numberFormatType.toEntity(),
    )

private fun ScreenCondition.Text.toTextConditionEntity() = ConditionEntity(
    id = id.databaseId,
    eventId = eventId.databaseId,
    name = name,
    priority = priority,
    type = ConditionType.ON_TEXT_DETECTED,
    threshold = threshold,
    shouldBeDetected = shouldBeDetected,
    textToDetect = text,
    textAlphabet = alphabet.name,
    detectionAreaLeft = detectionArea.left,
    detectionAreaTop = detectionArea.top,
    detectionAreaRight = detectionArea.right,
    detectionAreaBottom = detectionArea.bottom,
)

private fun TriggerCondition.OnBroadcastReceived.toBroadcastReceivedEntity(): ConditionEntity =
    ConditionEntity(
        id = id.databaseId,
        eventId = eventId.databaseId,
        name = name,
        type = ConditionType.ON_BROADCAST_RECEIVED,
        broadcastSource = BroadcastSourceType.valueOf(source.name),
        broadcastAction = intentAction,
        broadcastAppMessage = appMessage,
        broadcastClearWhenVerified = clearWhenVerified,
        priority = priority,
    )

private fun TriggerCondition.OnCounterCountReached.toCounterReachedEntity(): ConditionEntity =
    ConditionEntity(
        id = id.databaseId,
        eventId = eventId.databaseId,
        name = name,
        type = ConditionType.ON_COUNTER_REACHED,
        counterName = counterName,
        counterComparisonOperation = comparisonOperation.toEntity(),
        counterOperationValueType = counterValue.toEntityType(),
        counterValue = (counterValue as? CounterOperationValue.Number)?.value,
        counterOperationCounterName = (counterValue as? CounterOperationValue.Counter)?.counterName,
        priority = priority,
    )

private fun TriggerCondition.OnTimerReached.toTimerReachedEntity(): ConditionEntity =
    ConditionEntity(
        id = id.databaseId,
        eventId = eventId.databaseId,
        name = name,
        type = ConditionType.ON_TIMER_REACHED,
        timerValueMs = durationMs,
        restartWhenReached = restartWhenReached,
        priority = priority,
    )


internal fun ConditionEntity.toDomain(cleanIds: Boolean = false): Condition =
    when (type) {
        ConditionType.ON_BROADCAST_RECEIVED -> toDomainBroadcastReceived(cleanIds)
        ConditionType.ON_COLOR_DETECTED -> toDomainColorCondition(cleanIds)
        ConditionType.ON_COUNTER_REACHED -> toDomainCounterReached(cleanIds)
        ConditionType.ON_IMAGE_DETECTED -> toDomainImageCondition(cleanIds)
        ConditionType.ON_NUMBER_DETECTED -> toDomainNumberCondition(cleanIds)
        ConditionType.ON_TEXT_DETECTED -> toDomainTextCondition(cleanIds)
        ConditionType.ON_TIMER_REACHED -> toDomainTimerReached(cleanIds)
    }.copyWithLink(
        ConditionLink(
            operator = operator.toConditionOperator(),
            openingParentheses = openingParentheses,
            closingParentheses = closingParentheses,
        )
    )

private fun ConditionEntity.toDomainColorCondition(cleanIds: Boolean = false): ScreenCondition.Color =
    ScreenCondition.Color(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        threshold = threshold!!,
        shouldBeDetected = shouldBeDetected ?: true,
        detectionArea = getDetectionArea()!!,
        color = colorRgba!!,
    )

private fun ConditionEntity.toDomainImageCondition(cleanIds: Boolean = false): ScreenCondition.Image =
    ScreenCondition.Image(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        path = path!!,
        area = Rect(areaLeft!!, areaTop!!, areaRight!!, areaBottom!!),
        threshold = threshold!!,
        detectionType = detectionType!!,
        detectionArea = getDetectionArea(),
        shouldBeDetected = shouldBeDetected ?: true,
    )

private fun ConditionEntity.toDomainNumberCondition(cleanIds: Boolean = false): ScreenCondition.Number =
    ScreenCondition.Number(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        threshold = threshold!!,
        shouldBeDetected = shouldBeDetected ?: true,
        detectionArea = getDetectionArea()!!,
        comparisonOperation = numberCounterComparisonOperation!!.toDomain(),
        counterValue = getDomainCounterOperationValue(
            type = numberCounterOperationValueType,
            numberValue = numberCounterValue,
            counterName = numberCounterOperationCounterName,
        ),
        numberFormatType = numberFormatType.toDomain(),
    )

private fun ConditionEntity.toDomainTextCondition(cleanIds: Boolean = false): ScreenCondition.Text =
    ScreenCondition.Text(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        threshold = threshold!!,
        shouldBeDetected = shouldBeDetected ?: true,
        detectionArea = getDetectionArea()!!,
        text = textToDetect!!,
        alphabet = getTextAlphabet(),
    )

private fun ConditionEntity.toDomainBroadcastReceived(cleanIds: Boolean = false): TriggerCondition {
    val source = broadcastSource.toDomain()

    return TriggerCondition.OnBroadcastReceived(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        source = source,
        intentAction = if (source.app != null) broadcastAction.orEmpty() else broadcastAction!!,
        appMessage = broadcastAppMessage,
        clearWhenVerified = broadcastClearWhenVerified,
    )
}

private fun ConditionEntity.toDomainCounterReached(cleanIds: Boolean = false): TriggerCondition =
    TriggerCondition.OnCounterCountReached(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        counterName = counterName!!,
        comparisonOperation = counterComparisonOperation!!.toDomain(),
        counterValue = getDomainCounterOperationValue(
            type = counterOperationValueType,
            numberValue = counterValue,
            counterName = counterOperationCounterName,
        ),
    )


private fun ConditionEntity.toDomainTimerReached(cleanIds: Boolean = false): TriggerCondition =
    TriggerCondition.OnTimerReached(
        id = Identifier(id = id, asTemporary = cleanIds),
        eventId = Identifier(id = eventId, asTemporary = cleanIds),
        name = name,
        priority = priority,
        durationMs = timerValueMs!!,
        restartWhenReached = restartWhenReached!!,
    )

private fun ConditionEntity.getDetectionArea(): Rect? =
    if (detectionAreaLeft != null && detectionAreaTop != null && detectionAreaRight != null && detectionAreaBottom != null)
        Rect(detectionAreaLeft, detectionAreaTop, detectionAreaRight, detectionAreaBottom)
    else
        null

private fun BroadcastSourceType?.toDomain(): BroadcastSource =
    this?.let { BroadcastSource.valueOf(name) } ?: BroadcastSource.RAW

private fun DbNumberFormatType?.toDomain(): NumberFormatType =
    when (this) {
        DbNumberFormatType.DOT_DECIMAL -> NumberFormatType.DOT_DECIMAL
        DbNumberFormatType.COMMA_DECIMAL -> NumberFormatType.COMMA_DECIMAL
        DbNumberFormatType.AUTO, null -> NumberFormatType.AUTO
    }

private fun NumberFormatType.toEntity(): DbNumberFormatType =
    when (this) {
        NumberFormatType.AUTO -> DbNumberFormatType.AUTO
        NumberFormatType.DOT_DECIMAL -> DbNumberFormatType.DOT_DECIMAL
        NumberFormatType.COMMA_DECIMAL -> DbNumberFormatType.COMMA_DECIMAL
    }

private fun ConditionEntity.getTextAlphabet(): OCRAlphabet =
    textAlphabet?.let {
        try {
            OCRAlphabet.valueOf(it)
        } catch (_: IllegalArgumentException) { OCRAlphabet.LATIN }
    } ?: OCRAlphabet.LATIN

@ConditionOperator
private fun Int.toConditionOperator(): Int =
    if (this == OR) OR else AND
