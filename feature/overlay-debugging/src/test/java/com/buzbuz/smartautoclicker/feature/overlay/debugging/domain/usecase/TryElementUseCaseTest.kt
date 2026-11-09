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

import android.content.Context

import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.ScreenEvent
import com.buzbuz.smartautoclicker.core.domain.model.scenario.Scenario
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.processing.domain.model.DetectionState
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.model.live.DebugLiveEventOccurrence
import com.buzbuz.smartautoclicker.core.smart.debugging.domain.usecase.GetDebugLiveDetectionResultUseCase

import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Before
import org.junit.Test

import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class TryElementUseCaseTest {

    private val mockSmartProcessingRepository: SmartProcessingRepository = mockk(relaxed = true)
    private val mockGetDebugLiveDetectionResult: GetDebugLiveDetectionResultUseCase = mockk()
    private val mockContext: Context = mockk()
    private val mockScenario: Scenario = mockk()

    private val detectionState = MutableStateFlow(DetectionState.INACTIVE)
    private val lastResult = MutableStateFlow<DebugLiveEventOccurrence?>(null)

    private lateinit var useCase: TryElementUseCase

    @Before
    fun setUp() {
        every { mockSmartProcessingRepository.detectionState } returns detectionState
        every { mockGetDebugLiveDetectionResult.invoke(any(), any()) } returns lastResult

        useCase = TryElementUseCase(mockSmartProcessingRepository, mockGetDebugLiveDetectionResult)
    }

    @Test
    fun `results are provided while detecting`() = runTest {
        val result: DebugLiveEventOccurrence = mockk()
        detectionState.value = DetectionState.DETECTING
        lastResult.value = result

        assertSame(result, useCase.results().first())
    }

    @Test
    fun `results are null while not detecting`() = runTest {
        detectionState.value = DetectionState.RECORDING
        lastResult.value = mockk()

        assertNull(useCase.results().first())
    }

    @Test
    fun `results include the not fulfilled ones`() = runTest {
        useCase.results(minDisplayDuration = 1500.milliseconds).first()

        verify { mockGetDebugLiveDetectionResult.invoke(1500.milliseconds, false) }
    }

    @Test
    fun `try event waits for the overlays to hide`() = runTest {
        val event: ScreenEvent = mockk()
        launch { useCase.tryEvent(mockContext, mockScenario, event) }

        advanceTimeBy(499.milliseconds)
        runCurrent()
        coVerify(exactly = 0) { mockSmartProcessingRepository.tryEvent(any(), any(), any()) }

        advanceTimeBy(1.milliseconds)
        runCurrent()
        coVerify(exactly = 1) { mockSmartProcessingRepository.tryEvent(mockContext, mockScenario, event) }
    }

    @Test
    fun `try screen condition waits for the overlays to hide`() = runTest {
        val condition: ScreenCondition = mockk()
        launch { useCase.tryScreenCondition(mockContext, mockScenario, condition) }

        advanceTimeBy(499.milliseconds)
        runCurrent()
        coVerify(exactly = 0) { mockSmartProcessingRepository.tryScreenCondition(any(), any(), any()) }

        advanceTimeBy(1.milliseconds)
        runCurrent()
        coVerify(exactly = 1) {
            mockSmartProcessingRepository.tryScreenCondition(mockContext, mockScenario, condition)
        }
    }

    @Test
    fun `stop stops the running detection`() {
        every { mockSmartProcessingRepository.isRunning() } returns true

        useCase.stop()

        verify(exactly = 1) { mockSmartProcessingRepository.stopDetection() }
    }

    @Test
    fun `stop does nothing when nothing is running`() {
        every { mockSmartProcessingRepository.isRunning() } returns false

        useCase.stop()

        verify(exactly = 0) { mockSmartProcessingRepository.stopDetection() }
    }
}
