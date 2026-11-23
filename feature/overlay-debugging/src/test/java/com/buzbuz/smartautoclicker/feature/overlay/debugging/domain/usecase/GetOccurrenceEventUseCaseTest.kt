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

import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportHoldReleaseReason
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEventOccurrence
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testHeldEventCheck

import io.mockk.coEvery
import io.mockk.mockk

import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

class GetOccurrenceEventUseCaseTest {

    private val mockSmartRepository: SmartRepository = mockk()

    private val event = testEvent(id = 1L)

    private lateinit var useCase: GetOccurrenceEventUseCase

    @Before
    fun setUp() {
        coEvery { mockSmartRepository.getEvents(SCENARIO_ID) } returns listOf(testEvent(id = 2L), event, testEvent(id = 3L))

        useCase = GetOccurrenceEventUseCase(mockSmartRepository)
    }

    @Test
    fun `event of an occurrence`() = runTest {
        assertEquals(event, useCase(SCENARIO_ID, testEventOccurrence(eventId = 1L)))
    }

    @Test
    fun `event of a held event check`() = runTest {
        val occurrence = testHeldEventCheck(eventId = 1L, releaseReason = DebugReportHoldReleaseReason.UNFULFILLED)

        assertEquals(event, useCase(SCENARIO_ID, occurrence))
    }

    @Test
    fun `null when the event doesn't exist anymore`() = runTest {
        assertNull(useCase(SCENARIO_ID, testEventOccurrence(eventId = 42L)))
    }
}

private const val SCENARIO_ID = 10L
