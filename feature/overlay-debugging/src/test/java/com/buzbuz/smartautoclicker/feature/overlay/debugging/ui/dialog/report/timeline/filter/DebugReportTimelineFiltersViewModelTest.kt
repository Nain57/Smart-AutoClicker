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
package com.buzbuz.smartautoclicker.feature.overlay.debugging.ui.dialog.report.timeline.filter

import android.os.Build

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class DebugReportTimelineFiltersViewModelTest {

    private lateinit var viewModel: DebugReportTimelineFiltersViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `default filters without current filters`() {
        createViewModel()

        assertEquals(
            listOf(
                DebugReportTimelineFilter.Time(lowerBoundMs = 0, upperBoundMs = REPORT_DURATION_MS),
                DebugReportTimelineFilter.Events(),
                DebugReportTimelineFilter.Hold(),
            ),
            viewModel.getFilters(),
        )
    }

    @Test
    fun `ui state of the default filters`() {
        createViewModel()

        assertEquals(
            DebugReportTimelineFiltersUiState(
                time = DebugReportTimeFilterUiState(
                    durationMs = REPORT_DURATION_MS,
                    lowerValueMs = 0,
                    upperValueMs = REPORT_DURATION_MS,
                    lowerValueText = "00:00:00.000",
                    upperValueText = "00:00:10.000",
                    isRangeSelectable = true,
                ),
                events = DebugReportEventsFilterUiState(isShown = true, filteredCount = 0),
                hold = DebugReportHoldFilterUiState(showHoldChecks = true, showReleases = true),
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `current filters are restored`() {
        val currentFilters = listOf(
            DebugReportTimelineFilter.Time(lowerBoundMs = 1_000, upperBoundMs = 5_000),
            DebugReportTimelineFilter.Events(filteredIds = setOf(1L, 2L)),
            DebugReportTimelineFilter.Hold(showHoldChecks = false, showReleases = true),
        )
        createViewModel(currentFilters = currentFilters)

        assertEquals(currentFilters, viewModel.getFilters())

        val uiState = viewModel.uiState.value
        assertEquals(1_000L, uiState.time.lowerValueMs)
        assertEquals(5_000L, uiState.time.upperValueMs)
        assertEquals(DebugReportEventsFilterUiState(isShown = true, filteredCount = 2), uiState.events)
        assertEquals(DebugReportHoldFilterUiState(showHoldChecks = false, showReleases = true), uiState.hold)
    }

    @Test
    fun `empty report time range is never empty`() {
        createViewModel(reportDurationMs = 0)

        assertEquals(
            DebugReportTimelineFilter.Time(lowerBoundMs = 0, upperBoundMs = 1),
            viewModel.getFilters().first(),
        )
        assertFalse(viewModel.uiState.value.time.isRangeSelectable)
    }

    @Test
    fun `time range can't be set on an empty report`() {
        createViewModel(reportDurationMs = 0)

        viewModel.setTimeRange(lowerValueMs = 0, upperValueMs = 0)

        assertEquals(
            DebugReportTimelineFilter.Time(lowerBoundMs = 0, upperBoundMs = 1),
            viewModel.getFilters().first(),
        )
    }

    @Test
    fun `time range is updated`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setTimeRange(lowerValueMs = 1_250, upperValueMs = 7_000)

        assertEquals(
            DebugReportTimelineFilter.Time(lowerBoundMs = 1_250, upperBoundMs = 7_000),
            viewModel.getFilters().first(),
        )
        assertEquals("00:00:01.250", viewModel.uiState.value.time.lowerValueText)
        assertEquals("00:00:07.000", viewModel.uiState.value.time.upperValueText)
    }

    @Test
    fun `time range is kept in the report and never empty`() {
        createViewModel()

        viewModel.setTimeRange(lowerValueMs = -10, upperValueMs = REPORT_DURATION_MS + 10)
        assertEquals(
            DebugReportTimelineFilter.Time(lowerBoundMs = 0, upperBoundMs = REPORT_DURATION_MS),
            viewModel.getFilters().first(),
        )

        viewModel.setTimeRange(lowerValueMs = 4_000, upperValueMs = 4_000)
        assertEquals(
            DebugReportTimelineFilter.Time(lowerBoundMs = 4_000, upperBoundMs = 4_001),
            viewModel.getFilters().first(),
        )

        viewModel.setTimeRange(lowerValueMs = REPORT_DURATION_MS, upperValueMs = REPORT_DURATION_MS)
        assertEquals(
            DebugReportTimelineFilter.Time(lowerBoundMs = REPORT_DURATION_MS - 1, upperBoundMs = REPORT_DURATION_MS),
            viewModel.getFilters().first(),
        )
    }

    @Test
    fun `hiding events hides the filtered count`() = runTest {
        createViewModel(currentFilters = listOf(DebugReportTimelineFilter.Events(filteredIds = setOf(1L))))
        collectUiState()

        viewModel.setShowEvents(false)

        assertEquals(
            DebugReportTimelineFilter.Events(filterAll = true, filteredIds = setOf(1L)),
            viewModel.getEventsFilter(),
        )
        assertEquals(
            DebugReportEventsFilterUiState(isShown = false, filteredCount = 0),
            viewModel.uiState.value.events,
        )

        viewModel.setShowEvents(true)

        assertEquals(
            DebugReportEventsFilterUiState(isShown = true, filteredCount = 1),
            viewModel.uiState.value.events,
        )
    }

    @Test
    fun `events filter is set`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setEventsFilter(DebugReportTimelineFilter.Events(filteredIds = setOf(1L, 2L)))

        assertEquals(DebugReportTimelineFilter.Events(filteredIds = setOf(1L, 2L)), viewModel.getEventsFilter())
        assertEquals(2, viewModel.uiState.value.events.filteredCount)
    }

    @Test
    fun `events filter doesn't change the shown state`() {
        createViewModel(currentFilters = listOf(DebugReportTimelineFilter.Events(filterAll = true)))

        viewModel.setEventsFilter(DebugReportTimelineFilter.Events(filteredIds = setOf(1L)))

        assertEquals(
            DebugReportTimelineFilter.Events(filterAll = true, filteredIds = setOf(1L)),
            viewModel.getEventsFilter(),
        )
    }

    @Test
    fun `hold filters are updated`() = runTest {
        createViewModel()
        collectUiState()

        viewModel.setShowHoldChecks(false)
        viewModel.setShowReleases(false)

        assertEquals(
            DebugReportTimelineFilter.Hold(showHoldChecks = false, showReleases = false),
            viewModel.getFilters().last(),
        )
        assertEquals(
            DebugReportHoldFilterUiState(showHoldChecks = false, showReleases = false),
            viewModel.uiState.value.hold,
        )
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.N])
    fun `no hold filters before gestures can be held`() {
        createViewModel()

        assertNull(viewModel.uiState.value.hold)
    }

    private fun createViewModel(
        reportDurationMs: Long = REPORT_DURATION_MS,
        currentFilters: List<DebugReportTimelineFilter> = emptyList(),
    ) {
        viewModel = DebugReportTimelineFiltersViewModel(
            DebugReportTimelineFiltersDestination(
                reportDurationMs = reportDurationMs,
                currentFilters = currentFilters,
                onFiltersApplied = {},
            )
        )
    }

    private fun TestScope.collectUiState() {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }
}

private const val REPORT_DURATION_MS = 10_000L
