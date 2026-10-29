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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.timing

import android.graphics.Point
import android.os.Build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.TutorialSubject
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameScreenUseCase
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameUseCase

import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

import org.junit.After
import org.junit.Assert.assertEquals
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
class TimingGameViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val subjectStateFlow = MutableSharedFlow<TutorialSubjectState>(replay = 1)
    private val controllerStateFlow = MutableStateFlow<TutorialSubjectState>(gameState())
    private val isScenarioStoppedFlow = MutableStateFlow(false)
    private val isFloatingUiSuspendedFlow = MutableStateFlow(false)
    private val isGameCompletedFlow = MutableStateFlow(false)

    private val mockController: TutorialSubjectController.TimingGame = mockk(relaxed = true) {
        every { state } returns controllerStateFlow
    }
    private val mockTutorialGame: TutorialGameUseCase = mockk(relaxed = true) {
        every { subjectState } returns subjectStateFlow
        every { isScenarioStopped } returns isScenarioStoppedFlow
        every { isFloatingUiDisplayed } returns MutableSharedFlow()
        every { isFloatingUiSuspended } returns isFloatingUiSuspendedFlow
        every { isGameCompleted } returns isGameCompletedFlow
        every { isStepOverlayDisplayed } returns MutableStateFlow(false)
        every { getSubjectController() } returns mockController
    }

    private lateinit var viewModel: TimingGameViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = TimingGameViewModel(mockTutorialGame, TutorialGameScreenUseCase(mockTutorialGame))
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is initially loading`() {
        assertEquals(TimingGameUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `ui state is the state of the game`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(
            gameState(isStarted = true, clickCount = 3, cumulativeTimeDiffMs = 42, lastTimeDiffMs = -12)
        )

        assertEquals(
            TimingGameUiState.Loaded(
                instructionsRes = INSTRUCTIONS_RES,
                clickCount = 3,
                targetClickCount = TARGET_CLICK_COUNT,
                targetTotalDiffMs = TARGET_TOTAL_DIFF_MS,
                cumulativeTimeDiffMs = "+42",
                lastTimeDiffMs = "-12",
                isTimingButtonEnabled = true,
                isMenuPlaceholderVisible = false,
                isCompletionDialogDisplayed = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `null time differences are positive`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(gameState(cumulativeTimeDiffMs = 0, lastTimeDiffMs = 0))

        assertEquals("+0", viewModel.uiState.loaded().cumulativeTimeDiffMs)
        assertEquals("+0", viewModel.uiState.loaded().lastTimeDiffMs)
    }

    @Test
    fun `ui state ignores the state of another game`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(
            TutorialSubjectState.QuickClickGame(
                subject = mockk(),
                isFinished = false,
                isWon = null,
                timeLeft = 0,
                score = 0,
                targets = emptyMap(),
            )
        )

        assertEquals(TimingGameUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `timing button is disabled once the game is won`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(gameState(isStarted = true, isWon = true))

        assertFalse(viewModel.uiState.loaded().isTimingButtonEnabled)
    }

    @Test
    fun `timing button is disabled once the game is lost`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(gameState(isStarted = true, isWon = false))

        assertFalse(viewModel.uiState.loaded().isTimingButtonEnabled)
    }

    @Test
    fun `menu placeholder is visible while the floating UI is suspended`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        subjectStateFlow.emit(gameState())

        isFloatingUiSuspendedFlow.value = true
        assertTrue(viewModel.uiState.loaded().isMenuPlaceholderVisible)

        isFloatingUiSuspendedFlow.value = false
        assertFalse(viewModel.uiState.loaded().isMenuPlaceholderVisible)
    }

    @Test
    fun `completion dialog is displayed until dismissed`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        subjectStateFlow.emit(gameState())

        isGameCompletedFlow.value = true
        assertTrue(viewModel.uiState.loaded().isCompletionDialogDisplayed)

        viewModel.dismissCompletionDialog()
        assertFalse(viewModel.uiState.loaded().isCompletionDialogDisplayed)
    }

    @Test
    fun `completion dialog is displayed again after a new game`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        subjectStateFlow.emit(gameState())
        isGameCompletedFlow.value = true
        viewModel.dismissCompletionDialog()

        viewModel.onTimingButtonHit()

        assertTrue(viewModel.uiState.loaded().isCompletionDialogDisplayed)
    }

    @Test
    fun `timing button hit starts the game when not started`() {
        controllerStateFlow.value = gameState(isStarted = false)

        viewModel.onTimingButtonHit()

        verify { mockController.start() }
        verify(exactly = 0) { mockController.onGameTimingButtonHit() }
    }

    @Test
    fun `timing button hit is given to the started game`() {
        controllerStateFlow.value = gameState(isStarted = true)

        viewModel.onTimingButtonHit()

        verify { mockController.onGameTimingButtonHit() }
        verify(exactly = 0) { mockController.start() }
    }

    @Test
    fun `completion dialog is kept dismissed on hits of the started game`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }
        subjectStateFlow.emit(gameState(isStarted = true))
        controllerStateFlow.value = gameState(isStarted = true)
        isGameCompletedFlow.value = true
        viewModel.dismissCompletionDialog()

        viewModel.onTimingButtonHit()

        assertFalse(viewModel.uiState.loaded().isCompletionDialogDisplayed)
    }

    @Test
    fun `reset game stops the controller`() {
        viewModel.resetGame()

        verify { mockController.stop() }
    }

    @Test
    fun `controller of another game is not used`() {
        val mockClickController: TutorialSubjectController.QuickClickGame = mockk()
        every { mockTutorialGame.getSubjectController() } returns mockClickController

        viewModel.onTimingButtonHit()
        viewModel.resetGame()

        verify(exactly = 0) { mockClickController.start() }
        verify(exactly = 0) { mockClickController.stop() }
    }

    @Test
    fun `exit when the scenario is stopped`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.shouldExit.collect {} }
        assertFalse(viewModel.shouldExit.value)

        isScenarioStoppedFlow.value = true

        assertTrue(viewModel.shouldExit.value)
    }

    @Test
    fun `screen started applies the tutorial UI`() {
        viewModel.onScreenStarted()

        verify { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `screen stopped stops the detection`() {
        viewModel.onScreenStarted()

        viewModel.onScreenStopped()

        verify { mockTutorialGame.stopDetection() }
    }

    @Test
    fun `menu position is locked once started`() {
        viewModel.onMenuPlaceholderPositioned(Point(1, 2))

        viewModel.onScreenStarted()

        verify { mockTutorialGame.lockMenuPosition(Point(1, 2)) }
    }

    @Test
    fun `tutorial is stopped when the view model is cleared`() {
        val store = ViewModelStore()
        ViewModelProvider(store, factory(viewModel))[TimingGameViewModel::class.java]

        store.clear()

        verify { mockTutorialGame.stopTutorial() }
    }

    private fun gameState(
        isStarted: Boolean = false,
        isWon: Boolean? = null,
        clickCount: Int = 0,
        cumulativeTimeDiffMs: Long = 0,
        lastTimeDiffMs: Long = 0,
    ) = TutorialSubjectState.TimingGame(
        subject = TutorialSubject.TimingGame(
            instructionsResId = INSTRUCTIONS_RES,
            frequencyMs = 1_000,
            clickCount = TARGET_CLICK_COUNT,
            targetTotalDiffMs = TARGET_TOTAL_DIFF_MS,
        ),
        isStarted = isStarted,
        isWon = isWon,
        clickCount = clickCount,
        cumulativeTimeDiffMs = cumulativeTimeDiffMs,
        lastTimeDiffMs = lastTimeDiffMs,
    )

    private fun StateFlow<TimingGameUiState>.loaded(): TimingGameUiState.Loaded =
        value as TimingGameUiState.Loaded

    @Suppress("UNCHECKED_CAST")
    private fun factory(viewModel: ViewModel) = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel as T
    }
}

private const val INSTRUCTIONS_RES = 42
private const val TARGET_CLICK_COUNT = 5
private const val TARGET_TOTAL_DIFF_MS = 100L
