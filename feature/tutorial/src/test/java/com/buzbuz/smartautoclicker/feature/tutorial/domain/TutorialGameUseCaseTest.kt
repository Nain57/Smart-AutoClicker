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
package com.buzbuz.smartautoclicker.feature.tutorial.domain

import android.graphics.Point
import android.os.Build

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.menu.implementation.common.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStep
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepEndCondition
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepStartCondition
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay.TutorialSpotlightDestination

import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TutorialGameUseCaseTest {

    private val tutorialStateFlow = MutableStateFlow<TutorialState>(TutorialState.Stopped)
    private val subjectControllerFlow = MutableStateFlow<TutorialSubjectController?>(null)
    private val scenarioIdFlow = MutableStateFlow<Identifier?>(null)
    private val isSuspendedFlow = MutableStateFlow(false)

    private val mockTutorialRepository: TutorialRepository = mockk {
        every { tutorialState } returns tutorialStateFlow
        every { tutorialSubjectController } returns subjectControllerFlow
    }
    private val mockSmartProcessingRepository: SmartProcessingRepository = mockk {
        every { scenarioId } returns scenarioIdFlow
    }
    private val mockOverlayWindowsController: OverlayWindowsController = mockk {
        every { isSuspended } returns isSuspendedFlow
    }
    private val mockMenuPositionDataSource: OverlayMenuPositionDataSource = mockk()
    private val mockOverlayBackStack: OverlayBackStack = mockk {
        every { topDestination } returns MutableStateFlow(null)
        every { setFullscreen(any()) } just runs
        every { removeFullscreen() } just runs
    }

    private lateinit var useCase: TutorialGameUseCase

    @Before
    fun setUp() {
        useCase = TutorialGameUseCase(
            tutorialRepository = mockTutorialRepository,
            smartProcessingRepository = mockSmartProcessingRepository,
            overlayWindowsController = mockOverlayWindowsController,
            menuPositionDataSource = mockMenuPositionDataSource,
            overlayBackStack = mockOverlayBackStack,
        )
    }

    @Test
    fun `subject state is the state of the current controller`() = runTest {
        val state = quickClickGameState(isWon = null)
        subjectControllerFlow.value = controller(state)

        assertEquals(state, useCase.subjectState.first())
    }

    @Test
    fun `scenario is stopped only after the scenario id is null for one second`() = runTest {
        val values = mutableListOf<Boolean>()
        scenarioIdFlow.value = Identifier(databaseId = 1L)
        backgroundScope.launch { useCase.isScenarioStopped.toList(values) }
        runCurrent()

        scenarioIdFlow.value = null
        advanceTimeBy(500)
        scenarioIdFlow.value = Identifier(databaseId = 1L)
        advanceTimeBy(1_100)
        assertEquals(listOf(false), values)

        scenarioIdFlow.value = null
        advanceTimeBy(1_100)
        assertEquals(listOf(false, true), values)
    }

    @Test
    fun `step overlay is displayed for a started overlay step`() = runTest {
        tutorialStateFlow.value = started(step = overlayStep(), isCurrentStepStarted = true)

        assertTrue(useCase.isStepOverlayDisplayed.first())
    }

    @Test
    fun `step overlay is not displayed before its step is started`() = runTest {
        tutorialStateFlow.value = started(
            step = overlayStep(startCondition = TutorialStepStartCondition.GameWon),
            isCurrentStepStarted = false,
        )

        assertFalse(useCase.isStepOverlayDisplayed.first())
    }

    @Test
    fun `step overlay is kept displayed while an immediate step is starting`() = runTest {
        val values = mutableListOf<Boolean>()
        tutorialStateFlow.value = started(step = overlayStep(), isCurrentStepStarted = true)
        backgroundScope.launch { useCase.isStepOverlayDisplayed.toList(values) }
        runCurrent()

        tutorialStateFlow.value = started(step = overlayStep(), isCurrentStepStarted = false)
        runCurrent()

        assertEquals(listOf(true), values)
    }

    @Test
    fun `step overlay is displayed again in a new window`() {
        useCase.redisplayStepOverlay()

        verifyOrder {
            mockOverlayBackStack.removeFullscreen()
            mockOverlayBackStack.setFullscreen(TutorialSpotlightDestination)
        }
    }

    @Test
    fun `step overlay is not displayed once the tutorial is completed`() = runTest {
        tutorialStateFlow.value = started(step = overlayStep(), isCurrentStepStarted = true, isCompleted = true)

        assertFalse(useCase.isStepOverlayDisplayed.first())
    }

    @Test
    fun `step overlay is not displayed when the tutorial is stopped`() = runTest {
        assertFalse(useCase.isStepOverlayDisplayed.first())
    }

    @Test
    fun `floating UI visibility is the one of the last started visibility step`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch { useCase.isFloatingUiDisplayed.toList(values) }

        tutorialStateFlow.value = started(step = visibilityStep(false), isCurrentStepStarted = true)
        runCurrent()
        tutorialStateFlow.value = started(step = overlayStep(), isCurrentStepStarted = true)
        runCurrent()
        tutorialStateFlow.value = started(step = visibilityStep(true), isCurrentStepStarted = false)
        runCurrent()
        tutorialStateFlow.value = started(step = visibilityStep(true), isCurrentStepStarted = true)
        runCurrent()

        assertEquals(listOf(false, true), values)
    }

    @Test
    fun `floating UI is displayed once the steps are skipped`() = runTest {
        val values = mutableListOf<Boolean>()
        backgroundScope.launch { useCase.isFloatingUiDisplayed.toList(values) }

        tutorialStateFlow.value = started(step = visibilityStep(false), isCurrentStepStarted = true)
        runCurrent()
        tutorialStateFlow.value = started(step = TutorialStep.EndStep(completed = false), isCompleted = true)
        runCurrent()

        assertEquals(listOf(false, true), values)
    }

    @Test
    fun `step overlay is displayed in the fullscreen window`() {
        useCase.setStepOverlayDisplayed(true)

        verify { mockOverlayBackStack.setFullscreen(TutorialSpotlightDestination) }
    }

    @Test
    fun `step overlay is removed from the fullscreen window`() {
        useCase.setStepOverlayDisplayed(false)

        verify { mockOverlayBackStack.removeFullscreen() }
        verify(exactly = 0) { mockOverlayBackStack.setFullscreen(any()) }
    }

    @Test
    fun `floating UI suspension is the one of the overlay windows`() {
        assertSame(isSuspendedFlow, useCase.isFloatingUiSuspended)
    }

    @Test
    fun `game is completed when all steps are completed and the game is won`() = runTest {
        tutorialStateFlow.value = started(step = TutorialStep.EndStep(completed = true))
        subjectControllerFlow.value = controller(quickClickGameState(isWon = true))

        assertTrue(useCase.isGameCompleted.first())
    }

    @Test
    fun `game is completed when a timing game is won`() = runTest {
        tutorialStateFlow.value = started(step = TutorialStep.EndStep(completed = true))
        subjectControllerFlow.value = controller(
            TutorialSubjectState.TimingGame(
                subject = mockk(),
                isStarted = false,
                isWon = true,
                clickCount = 0,
                cumulativeTimeDiffMs = 0,
                lastTimeDiffMs = 0,
            )
        )

        assertTrue(useCase.isGameCompleted.first())
    }

    @Test
    fun `game is not completed when the steps are skipped`() = runTest {
        tutorialStateFlow.value = started(step = TutorialStep.EndStep(completed = false))
        subjectControllerFlow.value = controller(quickClickGameState(isWon = true))

        assertFalse(useCase.isGameCompleted.first())
    }

    @Test
    fun `game is not completed while the game is not won`() = runTest {
        tutorialStateFlow.value = started(step = TutorialStep.EndStep(completed = true))
        subjectControllerFlow.value = controller(quickClickGameState(isWon = null))

        assertFalse(useCase.isGameCompleted.first())
    }

    @Test
    fun `game is not completed before the end step`() = runTest {
        tutorialStateFlow.value = started(step = overlayStep())
        subjectControllerFlow.value = controller(quickClickGameState(isWon = true))

        assertFalse(useCase.isGameCompleted.first())
    }

    @Test
    fun `subject controller is the current one`() {
        val controller = controller(quickClickGameState(isWon = null))
        subjectControllerFlow.value = controller

        assertSame(controller, useCase.getSubjectController())
    }

    @Test
    fun `floating UI suspension is set on the overlay windows`() {
        every { mockOverlayWindowsController.setSuspended(any()) } just runs

        useCase.setFloatingUiSuspended(true)

        verify { mockOverlayWindowsController.setSuspended(true) }
    }

    @Test
    fun `menu position is locked and unlocked`() {
        every { mockMenuPositionDataSource.lockPosition(any()) } just runs
        every { mockMenuPositionDataSource.unlockPosition() } just runs
        val position = Point(10, 20)

        useCase.lockMenuPosition(position)
        useCase.unlockMenuPosition()

        verify { mockMenuPositionDataSource.lockPosition(position) }
        verify { mockMenuPositionDataSource.unlockPosition() }
    }

    @Test
    fun `stop detection and tutorial`() {
        every { mockSmartProcessingRepository.stopDetection() } just runs
        every { mockTutorialRepository.stopTutorial() } just runs

        useCase.stopDetection()
        useCase.stopTutorial()

        verify { mockSmartProcessingRepository.stopDetection() }
        verify { mockTutorialRepository.stopTutorial() }
    }

    private fun started(step: TutorialStep, isCurrentStepStarted: Boolean = true, isCompleted: Boolean = false) =
        TutorialState.Started(
            tutorial = mockk(),
            isCompleted = isCompleted,
            isCurrentStepStarted = isCurrentStepStarted,
            currentStep = step,
        )

    private fun overlayStep(startCondition: TutorialStepStartCondition = TutorialStepStartCondition.Immediate) =
        TutorialStep.TutorialOverlay(
            stepStartCondition = startCondition,
            stepEndCondition = TutorialStepEndCondition.NextButton,
            contentTextResId = 1,
        )

    private fun visibilityStep(isVisible: Boolean) =
        TutorialStep.ChangeFloatingUiVisibility(
            newVisibility = isVisible,
            stepStartCondition = TutorialStepStartCondition.Immediate,
        )

    private fun quickClickGameState(isWon: Boolean?) =
        TutorialSubjectState.QuickClickGame(
            subject = mockk(),
            isFinished = isWon != null,
            isWon = isWon,
            timeLeft = 0,
            score = 0,
            targets = emptyMap(),
        )

    private fun controller(state: TutorialSubjectState): TutorialSubjectController.QuickClickGame =
        mockk { every { this@mockk.state } returns MutableStateFlow(state) }
}
