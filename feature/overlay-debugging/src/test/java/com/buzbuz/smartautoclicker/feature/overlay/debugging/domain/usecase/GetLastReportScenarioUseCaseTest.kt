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
import com.buzbuz.smartautoclicker.core.domain.SmartRepository
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportOverview
import com.buzbuz.smartautoclicker.feature.overlay.debugging.testEvent

import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

import kotlin.time.Duration.Companion.seconds

class GetLastReportScenarioUseCaseTest {

    private val mockDebuggingRepository: DebuggingRepository = mockk()
    private val mockSmartRepository: SmartRepository = mockk()

    private val lastReportOverview = MutableStateFlow<DebugReportOverview?>(null)

    private lateinit var useCase: GetLastReportScenarioUseCase

    @Before
    fun setUp() {
        every { mockDebuggingRepository.getLastReportOverview() } returns lastReportOverview
        coEvery { mockSmartRepository.getScenario(any()) } returns null

        useCase = GetLastReportScenarioUseCase(mockDebuggingRepository, mockSmartRepository)
    }

    @Test
    fun `no scenario without report`() = runTest {
        assertNull(useCase.scenario().first())
        assertNull(useCase.events().first())
    }

    @Test
    fun `no scenario when the report scenario doesn't exist anymore`() = runTest {
        lastReportOverview.value = overview(scenarioId = SCENARIO_ID)

        assertNull(useCase.scenario().first())
        assertNull(useCase.events().first())
        verify(exactly = 0) { mockSmartRepository.getEventsFlow(any()) }
    }

    @Test
    fun `scenario of the report`() = runTest {
        val scenario = scenario()
        coEvery { mockSmartRepository.getScenario(SCENARIO_ID) } returns scenario
        lastReportOverview.value = overview(scenarioId = SCENARIO_ID)

        assertEquals(scenario, useCase.scenario().first())
    }

    @Test
    fun `events of the report scenario`() = runTest {
        val events = listOf(testEvent(id = 1L), testEvent(id = 2L))
        coEvery { mockSmartRepository.getScenario(SCENARIO_ID) } returns scenario()
        every { mockSmartRepository.getEventsFlow(SCENARIO_ID) } returns flowOf(events)
        lastReportOverview.value = overview(scenarioId = SCENARIO_ID)

        assertEquals(events, useCase.events().first())
    }

    private fun overview(scenarioId: Long) = DebugReportOverview(
        scenarioId = scenarioId,
        duration = 10.seconds,
        frameCount = 100,
        averageFrameProcessingDuration = 1.seconds,
        eventFulfilledCount = 3,
        counterNames = emptySet(),
    )

    private fun scenario() = Scenario(id = Identifier(id = SCENARIO_ID), name = "Scenario", detectionQuality = 600)

}

private const val SCENARIO_ID = 42L
