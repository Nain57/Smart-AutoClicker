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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.IRepository
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.event.TriggerEvent
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason

import io.mockk.coEvery
import io.mockk.mockk

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class GetOccurrenceEventUseCaseTest {

    private val mockSmartRepository: IRepository = mockk()

    private val screenEvent = screenEvent(id = 1L)
    private val triggerEvent = triggerEvent(id = 1L)

    private lateinit var useCase: GetOccurrenceEventUseCase

    @Before
    fun setUp() {
        coEvery { mockSmartRepository.getScreenEvents(SCENARIO_ID) } returns listOf(screenEvent(id = 2L), screenEvent)
        coEvery { mockSmartRepository.getTriggerEvents(SCENARIO_ID) } returns listOf(triggerEvent, triggerEvent(id = 3L))

        useCase = GetOccurrenceEventUseCase(mockSmartRepository)
    }

    @Test
    fun `screen event of a screen occurrence`() = runTest {
        assertEquals(screenEvent, useCase(SCENARIO_ID, screenOccurrence(eventId = 1L)))
    }

    @Test
    fun `screen event of a held screen event check`() = runTest {
        val occurrence = DebugReportEventOccurrence.HeldEventCheck.Screen(
            eventId = 1L,
            relativeTimestampMs = 0L,
            conditionsResults = emptyList(),
            releaseReason = DebugReportHoldReleaseReason.UNFULFILLED,
            holdDurationMs = 100L,
            frameNumber = 1L,
        )

        assertEquals(screenEvent, useCase(SCENARIO_ID, occurrence))
    }

    @Test
    fun `trigger event of a trigger occurrence`() = runTest {
        val occurrence = DebugReportEventOccurrence.TriggerEvent(
            eventId = 1L,
            relativeTimestampMs = 0L,
            conditionsResults = emptyList(),
            counterChanges = emptyList(),
            eventStateChanges = emptyList(),
        )

        assertEquals(triggerEvent, useCase(SCENARIO_ID, occurrence))
    }

    @Test
    fun `trigger event of a held trigger event check`() = runTest {
        val occurrence = DebugReportEventOccurrence.HeldEventCheck.Trigger(
            eventId = 1L,
            relativeTimestampMs = 0L,
            conditionsResults = emptyList(),
            releaseReason = null,
            holdDurationMs = 100L,
        )

        assertEquals(triggerEvent, useCase(SCENARIO_ID, occurrence))
    }

    @Test
    fun `null when the event doesn't exist anymore`() = runTest {
        assertNull(useCase(SCENARIO_ID, screenOccurrence(eventId = 42L)))
    }

    private fun screenOccurrence(eventId: Long) = DebugReportEventOccurrence.ScreenEvent(
        eventId = eventId,
        relativeTimestampMs = 0L,
        conditionsResults = emptyList(),
        counterChanges = emptyList(),
        eventStateChanges = emptyList(),
        frameNumber = 1L,
    )

    private fun screenEvent(id: Long) = ScreenEvent(
        id = Identifier(id = id),
        scenarioId = Identifier(id = SCENARIO_ID),
        name = "Screen $id",
        conditionOperator = 1,
        priority = 0,
        keepDetecting = false,
        cooldownMs = 0,
    )

    private fun triggerEvent(id: Long) = TriggerEvent(
        id = Identifier(id = id),
        scenarioId = Identifier(id = SCENARIO_ID),
        name = "Trigger $id",
        conditionOperator = 1,
    )
}

private const val SCENARIO_ID = 10L
