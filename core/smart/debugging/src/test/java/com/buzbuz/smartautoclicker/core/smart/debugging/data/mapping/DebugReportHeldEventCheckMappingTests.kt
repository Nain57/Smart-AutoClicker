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
package com.buzbuz.smartautoclicker.core.smart.debugging.data.mapping

import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportConditionResult
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason
import com.buzbuz.smartautoclicker.core.smart.debugging.heldEventCheckMessage

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

import com.buzbuz.smartautoclicker.core.smart.debugging.DebugReportMessage as ProtoDebugReportMessage

class DebugReportHeldEventCheckMappingTests {

    private fun DebugReportEventOccurrence.roundTrip(): DebugReportEventOccurrence? =
        ProtoDebugReportMessage.parseFrom(toProtobuf().toByteArray()).toDomain()

    private fun heldEventCheck(
        conditionsResults: List<DebugReportConditionResult> = emptyList(),
        releaseReason: DebugReportHoldReleaseReason? = null,
    ) = DebugReportEventOccurrence.HeldEventCheck(
        eventId = 12L,
        relativeTimestampMs = 4_500L,
        frameNumber = 42L,
        conditionsResults = conditionsResults,
        releaseReason = releaseReason,
        holdDurationMs = 1_250L,
    )

    @Test
    fun held_roundTrip() {
        val occurrence = heldEventCheck(
            conditionsResults = listOf(
                DebugReportConditionResult.ScreenCondition(
                    conditionId = 3L,
                    isFulFilled = true,
                    detectionDurationMs = 7L,
                    confidenceRate = 98.5,
                ),
            ),
        )

        assertEquals(occurrence, occurrence.roundTrip())
    }

    @Test
    fun released_roundTrip() {
        val occurrence = heldEventCheck(
            conditionsResults = listOf(
                DebugReportConditionResult.ScreenCondition(
                    conditionId = 3L,
                    isFulFilled = false,
                    detectionDurationMs = 7L,
                    confidenceRate = 12.0,
                ),
            ),
            releaseReason = DebugReportHoldReleaseReason.UNFULFILLED,
        )

        assertEquals(occurrence, occurrence.roundTrip())
    }

    @Test
    fun mixedConditions_roundTrip_keepsOrder() {
        val occurrence = heldEventCheck(
            conditionsResults = listOf(
                DebugReportConditionResult.TriggerCondition(conditionId = 5L, isFulFilled = true),
                DebugReportConditionResult.ScreenCondition(
                    conditionId = 3L,
                    isFulFilled = true,
                    detectionDurationMs = 7L,
                    confidenceRate = 98.5,
                ),
                DebugReportConditionResult.TriggerCondition(conditionId = 6L, isFulFilled = false),
            ),
            releaseReason = DebugReportHoldReleaseReason.UNFULFILLED,
        )

        assertEquals(occurrence, occurrence.roundTrip())
    }

    @Test
    fun allReleaseReasons_roundTrip() {
        DebugReportHoldReleaseReason.entries.forEach { reason ->
            val occurrence = heldEventCheck(releaseReason = reason)
            assertEquals(occurrence, occurrence.roundTrip())
        }
    }

    @Test
    fun heldEventCheck_hasNoActionsResults() {
        val occurrence = heldEventCheck()

        assertEquals(emptyList<Any>(), occurrence.counterChanges)
        assertEquals(emptyList<Any>(), occurrence.eventStateChanges)
    }

    @Test
    fun unspecifiedHoldState_isIgnored() {
        val message = heldEventCheckMessage {
            eventId = 1L
        }

        assertNull(message.toDomain(0L))
    }
}
