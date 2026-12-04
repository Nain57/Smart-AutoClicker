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

import com.buzbuz.smartautoclicker.core.domain.model.counter.Counter
import com.buzbuz.smartautoclicker.core.smart.debugging.CountersInitMessageKt.counterInitialValues
import com.buzbuz.smartautoclicker.core.smart.debugging.countersInitMessage
import com.buzbuz.smartautoclicker.core.smart.debugging.debugReportMessage
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportCounterInitialValue
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.eventMessage

import com.buzbuz.smartautoclicker.core.smart.debugging.CountersInitMessage as ProtoCountersInitMessage
import com.buzbuz.smartautoclicker.core.smart.debugging.DebugReportMessage as ProtoDebugReportMessage
import com.buzbuz.smartautoclicker.core.smart.debugging.EventMessage as ProtoEventMessage


internal fun List<Counter>.toCountersInitProtobuf(): ProtoDebugReportMessage =
    debugReportMessage {
        relativeTimestampMs = 0L
        countersInitMessage = countersInitMessage {
            initialValues.addAll(
                this@toCountersInitProtobuf.map { counter ->
                    counterInitialValues {
                        name = counter.counterName
                        initialValue = counter.defaultValue
                    }
                }
            )
        }
    }

internal fun DebugReportEventOccurrence.toProtobuf(): ProtoDebugReportMessage =
    debugReportMessage {
        relativeTimestampMs = this@toProtobuf.relativeTimestampMs
        when (this@toProtobuf) {
            is DebugReportEventOccurrence.Event -> eventMessage = this@toProtobuf.toEventProtobuf()
            is DebugReportEventOccurrence.HeldEventCheck -> heldEventCheckMessage = this@toProtobuf.toHeldEventCheckProtobuf()
        }
    }

private fun DebugReportEventOccurrence.Event.toEventProtobuf(): ProtoEventMessage =
    eventMessage {
        eventId = this@toEventProtobuf.eventId
        frameNumber = this@toEventProtobuf.frameNumber
        results.addAll(this@toEventProtobuf.conditionsResults.map { result -> result.toProtobuf() })
        eventStateChanges.addAll(this@toEventProtobuf.eventStateChanges.map { change -> change.toProtobuf() })
        eventGroupStateChanges.addAll(
            this@toEventProtobuf.eventGroupStateChanges.map { change -> change.toProtobuf() }
        )
        counterStateChanges.addAll(
            this@toEventProtobuf.counterChanges.map { counterChange -> counterChange.toProtobuf() }
        )
    }

internal fun ProtoDebugReportMessage.toCountersInitialValues(): List<DebugReportCounterInitialValue>? =
    if (messageTypeCase == ProtoDebugReportMessage.MessageTypeCase.COUNTERSINITMESSAGE)
        countersInitMessage.toDomain()
    else null

private fun ProtoCountersInitMessage.toDomain(): List<DebugReportCounterInitialValue> =
    initialValuesList.map { entry ->
        DebugReportCounterInitialValue(
            counterName = entry.name,
            initialValue = entry.initialValue,
        )
    }

internal fun ProtoDebugReportMessage.toDomain(): DebugReportEventOccurrence? =
    when (messageTypeCase) {
        ProtoDebugReportMessage.MessageTypeCase.EVENTMESSAGE ->
            eventMessage.toDomain(relativeTimestampMs)
        ProtoDebugReportMessage.MessageTypeCase.HELDEVENTCHECKMESSAGE ->
            heldEventCheckMessage.toDomain(relativeTimestampMs)
        ProtoDebugReportMessage.MessageTypeCase.COUNTERSINITMESSAGE -> null
        ProtoDebugReportMessage.MessageTypeCase.MESSAGETYPE_NOT_SET,
        null -> {
            Log.e(LOG_TAG, "Can't read DebugReportEventOccurrence from protobuf")
            null
        }
    }

private fun ProtoEventMessage.toDomain(relativeTimestamp: Long): DebugReportEventOccurrence.Event =
    DebugReportEventOccurrence.Event(
        eventId = eventId,
        frameNumber = frameNumber,
        relativeTimestampMs = relativeTimestamp,
        counterChanges = counterStateChangesList.map { counterResult -> counterResult.toDomain() },
        eventStateChanges = eventStateChangesList.map { stateChange -> stateChange.toDomain() },
        eventGroupStateChanges = eventGroupStateChangesList.map { stateChange -> stateChange.toDomain() },
        conditionsResults = resultsList.mapNotNull { conditionResult -> conditionResult.toDomain() },
    )

private const val LOG_TAG = "DebugReportEventOccurrenceMapping"
