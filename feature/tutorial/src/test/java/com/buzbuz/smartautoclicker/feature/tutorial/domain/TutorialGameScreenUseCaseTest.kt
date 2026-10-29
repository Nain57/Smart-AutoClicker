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

import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination

import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q])
class TutorialGameScreenUseCaseTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private val screenScope = CoroutineScope(testDispatcher)

    private val isFloatingUiDisplayedFlow = MutableSharedFlow<Boolean>(replay = 1)
    private val isGameCompletedFlow = MutableStateFlow(false)
    private val isStepOverlayDisplayedFlow = MutableStateFlow(false)
    private val overlayBelowFlow = MutableStateFlow<OverlayDestination?>(null)

    private val mockTutorialGame: TutorialGameUseCase = mockk(relaxed = true) {
        every { isScenarioStopped } returns MutableStateFlow(false)
        every { isFloatingUiDisplayed } returns isFloatingUiDisplayedFlow
        every { isFloatingUiSuspended } returns MutableStateFlow(false)
        every { isGameCompleted } returns isGameCompletedFlow
        every { isStepOverlayDisplayed } returns isStepOverlayDisplayedFlow
        every { overlayBelowStepOverlay } returns overlayBelowFlow
    }

    private lateinit var useCase: TutorialGameScreenUseCase

    @Before
    fun setUp() {
        useCase = TutorialGameScreenUseCase(mockTutorialGame)
    }

    @After
    fun tearDown() {
        screenScope.cancel()
    }

    @Test
    fun `completion dialog is not displayed while the game is not completed`() = runTest(testDispatcher) {
        assertFalse(useCase.isCompletionDialogDisplayed.first())
    }

    @Test
    fun `completion dialog is displayed until dismissed`() = runTest(testDispatcher) {
        isGameCompletedFlow.value = true
        assertTrue(useCase.isCompletionDialogDisplayed.first())

        useCase.dismissCompletionDialog()
        assertFalse(useCase.isCompletionDialogDisplayed.first())
    }

    @Test
    fun `completion dialog is displayed again after a new game`() = runTest(testDispatcher) {
        isGameCompletedFlow.value = true
        useCase.dismissCompletionDialog()

        useCase.onNewGameStarted()

        assertTrue(useCase.isCompletionDialogDisplayed.first())
    }

    @Test
    fun `floating UI is displayed by default once started`() {
        useCase.onScreenStarted(screenScope)

        verify { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `floating UI follows the tutorial while started`() = runTest(testDispatcher) {
        useCase.onScreenStarted(screenScope)

        isFloatingUiDisplayedFlow.emit(false)
        verify { mockTutorialGame.setFloatingUiSuspended(true) }

        isFloatingUiDisplayedFlow.emit(true)
        verify(exactly = 2) { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `floating UI visibility is kept while stopped`() = runTest(testDispatcher) {
        useCase.onScreenStarted(screenScope)
        isFloatingUiDisplayedFlow.emit(false)
        useCase.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        useCase.onScreenStarted(screenScope)

        verify { mockTutorialGame.setFloatingUiSuspended(true) }
        verify(exactly = 0) { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `floating UI is not changed by the tutorial while stopped`() = runTest(testDispatcher) {
        useCase.onScreenStarted(screenScope)
        useCase.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        isFloatingUiDisplayedFlow.emit(false)
        isFloatingUiDisplayedFlow.emit(true)

        verify(exactly = 0) { mockTutorialGame.setFloatingUiSuspended(any()) }
    }

    @Test
    fun `screen stopped stops the detection, hides the tutorial UI and unlocks the menu`() {
        useCase.onScreenStarted(screenScope)
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        useCase.onScreenStopped()

        verify { mockTutorialGame.stopDetection() }
        verify { mockTutorialGame.setStepOverlayDisplayed(false) }
        verify { mockTutorialGame.setFloatingUiSuspended(true) }
        verify { mockTutorialGame.unlockMenuPosition() }
    }

    @Test
    fun `step overlay follows the tutorial while started`() {
        useCase.onScreenStarted(screenScope)

        isStepOverlayDisplayedFlow.value = true
        verify { mockTutorialGame.redisplayStepOverlay() }

        isStepOverlayDisplayedFlow.value = false
        verify(exactly = 2) { mockTutorialGame.setStepOverlayDisplayed(false) }
    }

    @Test
    fun `step overlay is displayed again when the overlay below changes`() {
        isStepOverlayDisplayedFlow.value = true
        useCase.onScreenStarted(screenScope)
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        overlayBelowFlow.value = mockk<OverlayDestination>()

        verify(exactly = 1) { mockTutorialGame.redisplayStepOverlay() }
    }

    @Test
    fun `step overlay is not displayed when the overlay below changes while hidden`() {
        useCase.onScreenStarted(screenScope)
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        overlayBelowFlow.value = mockk<OverlayDestination>()

        verify(exactly = 0) { mockTutorialGame.redisplayStepOverlay() }
    }

    @Test
    fun `step overlay is displayed again once restarted`() {
        isStepOverlayDisplayedFlow.value = true
        useCase.onScreenStarted(screenScope)
        useCase.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        useCase.onScreenStarted(screenScope)

        verify { mockTutorialGame.redisplayStepOverlay() }
    }

    @Test
    fun `step overlay is not changed by the tutorial while stopped`() {
        useCase.onScreenStarted(screenScope)
        useCase.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        isStepOverlayDisplayedFlow.value = true

        verify(exactly = 0) { mockTutorialGame.redisplayStepOverlay() }
    }

    @Test
    fun `tutorial UI is not applied once the scope is cancelled`() {
        val scope = CoroutineScope(testDispatcher)
        useCase.onScreenStarted(scope)
        scope.cancel()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        isStepOverlayDisplayedFlow.value = true

        verify(exactly = 0) { mockTutorialGame.redisplayStepOverlay() }
    }

    @Test
    fun `menu position is locked once started`() {
        useCase.onMenuPlaceholderPositioned(Point(1, 2))
        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }

        useCase.onScreenStarted(screenScope)

        verify { mockTutorialGame.lockMenuPosition(Point(1, 2)) }
    }

    @Test
    fun `menu position is not locked when started before positioned`() {
        useCase.onScreenStarted(screenScope)

        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }
    }

    @Test
    fun `menu position is locked again when moved while started`() {
        useCase.onScreenStarted(screenScope)

        useCase.onMenuPlaceholderPositioned(Point(3, 4))

        verifyOrder {
            mockTutorialGame.unlockMenuPosition()
            mockTutorialGame.lockMenuPosition(Point(3, 4))
        }
    }

    @Test
    fun `menu position is not locked again at the same position`() {
        useCase.onScreenStarted(screenScope)
        useCase.onMenuPlaceholderPositioned(Point(3, 4))
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        useCase.onMenuPlaceholderPositioned(Point(3, 4))

        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }
        verify(exactly = 0) { mockTutorialGame.unlockMenuPosition() }
    }

    @Test
    fun `menu position is not locked when moved while stopped`() {
        useCase.onScreenStarted(screenScope)
        useCase.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        useCase.onMenuPlaceholderPositioned(Point(3, 4))

        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }
    }
}
