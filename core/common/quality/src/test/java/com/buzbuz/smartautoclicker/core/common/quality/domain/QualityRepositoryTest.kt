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
package com.buzbuz.smartautoclicker.core.common.quality.domain

import android.content.Context
import android.os.Build

import androidx.activity.ComponentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleObserver
import androidx.test.core.app.ApplicationProvider

import com.buzbuz.smartautoclicker.core.common.quality.data.INVALID_TIME
import com.buzbuz.smartautoclicker.core.common.quality.data.QualityDataSource
import com.buzbuz.smartautoclicker.core.common.quality.data.QualityMetrics

import io.mockk.coEvery
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.slot
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

import kotlin.time.Duration.Companion.minutes

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class QualityRepositoryTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val mockQualityDataSource: QualityDataSource = mockk()
    private val qualityMetricsFlow = MutableStateFlow(METRICS_FIRST_TIME)

    private val activityObserver = slot<LifecycleObserver>()
    private val mockLifecycle: Lifecycle = mockk {
        every { currentState } returns Lifecycle.State.RESUMED
        every { addObserver(capture(activityObserver)) } just runs
        every { removeObserver(any()) } just runs
    }
    private val mockActivity: ComponentActivity = mockk {
        every { lifecycle } returns mockLifecycle
        every { isChangingConfigurations } returns false
    }

    private var completedCount = 0

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        every { mockQualityDataSource.qualityMetrics() } returns qualityMetricsFlow
        coEvery { mockQualityDataSource.edit(any()) } coAnswers {
            qualityMetricsFlow.value = firstArg<suspend (QualityMetrics) -> QualityMetrics>()(qualityMetricsFlow.value)
        }
    }

    private fun createRepository(monitor: QualityMetricsMonitor): QualityRepository =
        QualityRepository(context, monitor, testDispatcher, testDispatcher)

    private fun createMonitor(): QualityMetricsMonitor =
        QualityMetricsMonitor(mockQualityDataSource, testDispatcher)

    @Test
    fun `quality is not stuck on Unknown when metrics are read before the repository subscribes`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE
        val monitor = createMonitor()
        // The eager sharing reads the data source before the repository exists.
        advanceUntilIdle()

        val repository = createRepository(monitor)
        runCurrent()

        assertEquals(Quality.ExternalIssue, repository.quality.value)
    }

    @Test
    fun `quality is FirstTime when service never started`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_FIRST_TIME
        val repository = createRepository(createMonitor())
        runCurrent()

        assertEquals(Quality.FirstTime, repository.quality.value)
    }

    @Test
    fun `quality is Crashed when a scenario was running`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_CRASHED
        val repository = createRepository(createMonitor())
        runCurrent()

        assertEquals(Quality.Crashed, repository.quality.value)
    }

    @Test
    fun `quality is ExternalIssue when service restarted without running scenario`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE
        val repository = createRepository(createMonitor())
        runCurrent()

        assertEquals(Quality.ExternalIssue, repository.quality.value)
    }

    @Test
    fun `quality goes back to High after the grace period`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE
        val repository = createRepository(createMonitor())
        runCurrent()

        advanceTimeBy(4.minutes)
        assertEquals(Quality.ExternalIssue, repository.quality.value)

        advanceTimeBy(1.minutes)
        runCurrent()
        assertEquals(Quality.High, repository.quality.value)
    }

    @Test
    fun `quality is not affected by metrics updates after the start`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE
        val repository = createRepository(createMonitor())
        runCurrent()

        qualityMetricsFlow.value = METRICS_CRASHED
        runCurrent()

        assertEquals(Quality.ExternalIssue, repository.quality.value)
    }

    @Test
    fun `troubleshooting flow shows the dialog`() = testScope.runTest {
        val repository = createRepository(createMonitor())

        repository.startTroubleshootingUiFlow(mockActivity) { completedCount++ }

        assertTrue(repository.isTroubleshootingDialogVisible.value)
        assertEquals(0, completedCount)
    }

    @Test
    fun `closing the troubleshooting dialog hides it and completes the flow`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity) { completedCount++ }

        repository.onTroubleshootingDialogClosed()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(1, completedCount)
        verify(exactly = 1) { mockLifecycle.removeObserver(activityObserver.captured) }
    }

    @Test
    fun `troubleshooting flow can be started without completion callback`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity)

        repository.onTroubleshootingDialogClosed()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
    }

    @Test
    fun `closing the troubleshooting dialog twice completes the flow once`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity) { completedCount++ }

        repository.onTroubleshootingDialogClosed()
        repository.onTroubleshootingDialogClosed()

        assertEquals(1, completedCount)
    }

    @Test
    fun `activity destruction cancels the troubleshooting flow`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity) { completedCount++ }

        (activityObserver.captured as DefaultLifecycleObserver).onDestroy(mockActivity)
        repository.onTroubleshootingDialogClosed()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(0, completedCount)
    }

    @Test
    fun `activity recreation keeps the troubleshooting dialog without completing the flow`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity) { completedCount++ }

        every { mockActivity.isChangingConfigurations } returns true
        (activityObserver.captured as DefaultLifecycleObserver).onDestroy(mockActivity)
        assertTrue(repository.isTroubleshootingDialogVisible.value)

        repository.onTroubleshootingDialogClosed()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(0, completedCount)
    }

    @Test
    fun `clearing the dialog host hides the dialog of a recreated activity`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity)
        every { mockActivity.isChangingConfigurations } returns true
        (activityObserver.captured as DefaultLifecycleObserver).onDestroy(mockActivity)

        repository.onTroubleshootingDialogHostCleared()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
    }

    @Test
    fun `clearing the dialog host is ignored while the activity of the flow is alive`() = testScope.runTest {
        val repository = createRepository(createMonitor())
        repository.startTroubleshootingUiFlow(mockActivity)

        repository.onTroubleshootingDialogHostCleared()

        assertTrue(repository.isTroubleshootingDialogVisible.value)
    }

    @Test
    fun `troubleshooting flow is ignored for an already destroyed activity`() = testScope.runTest {
        every { mockLifecycle.currentState } returns Lifecycle.State.DESTROYED
        val repository = createRepository(createMonitor())

        repository.startTroubleshootingUiFlow(mockActivity) { completedCount++ }

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(0, completedCount)
        verify(exactly = 0) { mockLifecycle.addObserver(any()) }
    }

    @Test
    fun `troubleshooting if needed completes immediately without external issue`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_CRASHED.copy(accessibilityLossCount = 1)
        val repository = createRepository(createMonitor())
        runCurrent()

        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(1, completedCount)
    }

    @Test
    fun `troubleshooting if needed completes when the loss count is under the threshold`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE
        val repository = createRepository(createMonitor())
        runCurrent()

        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }
        runCurrent()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(1, completedCount)
    }

    @Test
    fun `troubleshooting if needed shows the dialog and counts it when a threshold is reached`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE.copy(accessibilityLossCount = 1)
        val repository = createRepository(createMonitor())
        runCurrent()

        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }
        runCurrent()

        assertTrue(repository.isTroubleshootingDialogVisible.value)
        assertEquals(0, completedCount)
        assertEquals(1, qualityMetricsFlow.value.troubleshootingDisplayCount)

        repository.onTroubleshootingDialogClosed()
        assertEquals(1, completedCount)
    }

    @Test
    fun `troubleshooting if needed skips a threshold already displayed`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE.copy(accessibilityLossCount = 2, troubleshootingDisplayCount = 1)
        val repository = createRepository(createMonitor())
        runCurrent()

        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }
        runCurrent()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(1, completedCount)
    }

    @Test
    fun `troubleshooting if needed completes when all thresholds are displayed`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE.copy(accessibilityLossCount = 10, troubleshootingDisplayCount = 3)
        val repository = createRepository(createMonitor())
        runCurrent()

        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }
        runCurrent()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(1, completedCount)
    }

    @Test
    fun `troubleshooting if needed shows the dialog only once per session`() = testScope.runTest {
        qualityMetricsFlow.value = METRICS_EXTERNAL_ISSUE.copy(accessibilityLossCount = 10)
        val repository = createRepository(createMonitor())
        runCurrent()
        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }
        runCurrent()
        repository.onTroubleshootingDialogClosed()

        repository.startTroubleshootingUiFlowIfNeeded(mockActivity) { completedCount++ }
        runCurrent()

        assertFalse(repository.isTroubleshootingDialogVisible.value)
        assertEquals(2, completedCount)
    }

    private companion object {
        val METRICS_FIRST_TIME = QualityMetrics(
            lastServiceStartTimeMs = INVALID_TIME,
            lastScenarioStartTimeMs = INVALID_TIME,
            accessibilityLossCount = 0,
            troubleshootingDisplayCount = 0,
        )
        val METRICS_EXTERNAL_ISSUE = METRICS_FIRST_TIME.copy(lastServiceStartTimeMs = 1_000L)
        val METRICS_CRASHED = METRICS_EXTERNAL_ISSUE.copy(lastScenarioStartTimeMs = 2_000L)
    }
}
