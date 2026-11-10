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
package com.buzbuz.smartautoclicker.core.smart.debugging.data.mapping

import android.util.Log

import com.buzbuz.smartautoclicker.core.smart.debugging.ConditionResultMessageKt.screenConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.ConditionResultMessageKt.triggerConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.conditionResultMessage
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult

import com.buzbuz.smartautoclicker.core.smart.debugging.ConditionResultMessage as ProtoConditionResultMessage


internal fun DebugReportConditionResult.toProtobuf(): ProtoConditionResultMessage =
    conditionResultMessage {
        val result = this@toProtobuf

        conditionId = result.conditionId
        isFulfilled = result.isFulFilled
        when (result) {
            is DebugReportConditionResult.ScreenCondition ->
                screenConditionResult = screenConditionResult {
                    durationMs = result.detectionDurationMs
                    confidenceRate = result.confidenceRate
                }

            is DebugReportConditionResult.TriggerCondition ->
                triggerConditionResult = triggerConditionResult {}
        }
    }

internal fun ProtoConditionResultMessage.toDomain(): DebugReportConditionResult? =
    when (conditionTypeCase) {
        ProtoConditionResultMessage.ConditionTypeCase.SCREENCONDITIONRESULT ->
            DebugReportConditionResult.ScreenCondition(
                conditionId = conditionId,
                isFulFilled = isFulfilled,
                detectionDurationMs = screenConditionResult.durationMs,
                confidenceRate = screenConditionResult.confidenceRate,
            )

        ProtoConditionResultMessage.ConditionTypeCase.TRIGGERCONDITIONRESULT ->
            DebugReportConditionResult.TriggerCondition(
                conditionId = conditionId,
                isFulFilled = isFulfilled,
            )

        ProtoConditionResultMessage.ConditionTypeCase.CONDITIONTYPE_NOT_SET,
        null -> {
            Log.e(LOG_TAG, "Can't read DebugReportConditionResult from protobuf, condition type is not set")
            null
        }
    }

private const val LOG_TAG = "DebugReportConditionResultMapping"
