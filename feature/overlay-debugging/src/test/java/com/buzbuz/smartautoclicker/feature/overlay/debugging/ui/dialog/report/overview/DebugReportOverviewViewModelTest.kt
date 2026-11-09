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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.overview

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.DebuggingRepository
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.report.DebugReportOverview
import com.buzbuz.smartautoclicker.feature.overlay.debugging.R
import com.buzbuz.smartautoclicker.feature.overlay.debugging.domain.usecase.GetLastReportScenarioUseCase

import io.mockk.every
import io.mockk.mockk

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class DebugReportOverviewViewModelTest {

    private val mockDebuggingRepository: DebuggingRepository = mockk()
    private val mockGetLastReportScenario: GetLastReportScenarioUseCase = mockk()

    private val lastReportOverview = MutableStateFlow<DebugReportOverview?>(null)
    private val lastReportScenario = MutableStateFlow<Scenario?>(null)

    private lateinit var viewModel: DebugReportOverviewViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        every { mockDebuggingRepository.getLastReportOverview() } returns lastReportOverview
        every { mockGetLastReportScenario.scenario() } returns lastReportScenario

        viewModel = DebugReportOverviewViewModel(mockDebuggingRepository, mockGetLastReportScenario)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `loading before the report is read`() {
        assertEquals(DebugReportOverviewUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `not available without report`() = runTest {
        collectUiState()

        assertEquals(DebugReportOverviewUiState.NotAvailable, viewModel.uiState.value)
    }

    @Test
    fun `not available when the report scenario doesn't exist anymore`() = runTest {
        lastReportOverview.value = overview()
        collectUiState()

        assertEquals(DebugReportOverviewUiState.NotAvailable, viewModel.uiState.value)
    }

    @Test
    fun `report overview is displayed`() = runTest {
        lastReportOverview.value = overview()
        lastReportScenario.value = Scenario(id = Identifier(id = 1L), name = "My scenario", detectionQuality = 600)
        collectUiState()

        assertEquals(
            DebugReportOverviewUiState.Available(
                scenario = OverviewEntry(R.string.input_field_label_scenario_name, "My scenario"),
                totalDuration = OverviewEntry(R.string.item_title_report_total_duration, 12.seconds.toString()),
                frameCount = OverviewEntry(R.string.item_title_report_frame_processed, "150"),
                averageFrameProcessingDuration = OverviewEntry(
                    R.string.item_title_report_avg_image_processing_duration,
                    40.milliseconds.toString(),
                ),
                imageEventFulfilledCount = OverviewEntry(R.string.item_title_report_image_event_fulfilled, "7"),
                triggerEventFulfilledCount = OverviewEntry(R.string.item_title_report_trigger_event_fulfilled, "3"),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `not available once the report is cleared`() = runTest {
        lastReportOverview.value = overview()
        lastReportScenario.value = Scenario(id = Identifier(id = 1L), name = "My scenario", detectionQuality = 600)
        collectUiState()

        lastReportOverview.value = null
        lastReportScenario.value = null

        assertEquals(DebugReportOverviewUiState.NotAvailable, viewModel.uiState.value)
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun overview() = DebugReportOverview(
        scenarioId = 1L,
        duration = 12.seconds,
        frameCount = 150,
        averageFrameProcessingDuration = 40.milliseconds,
        imageEventFulfilledCount = 7,
        triggerEventFulfilledCount = 3,
        counterNames = emptySet(),
    )
}
