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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.game.clickcount

import android.graphics.Point
import android.graphics.PointF
import android.os.Build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.TutorialSubject
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetType
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameUseCase

import io.mockk.clearMocks
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.runs
import io.mockk.verify
import io.mockk.verifyOrder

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
class ClickCountGameViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    private val subjectStateFlow = MutableSharedFlow<TutorialSubjectState>(replay = 1)
    private val isScenarioStoppedFlow = MutableStateFlow(false)
    private val isFloatingUiDisplayedFlow = MutableSharedFlow<Boolean>(replay = 1)
    private val isFloatingUiSuspendedFlow = MutableStateFlow(false)
    private val isGameCompletedFlow = MutableStateFlow(false)
    private val isStepOverlayDisplayedFlow = MutableStateFlow(false)

    private val mockController: TutorialSubjectController.QuickClickGame = mockk(relaxed = true)
    private val mockTutorialGame: TutorialGameUseCase = mockk(relaxed = true) {
        every { subjectState } returns subjectStateFlow
        every { isScenarioStopped } returns isScenarioStoppedFlow
        every { isFloatingUiDisplayed } returns isFloatingUiDisplayedFlow
        every { isFloatingUiSuspended } returns isFloatingUiSuspendedFlow
        every { isGameCompleted } returns isGameCompletedFlow
        every { isStepOverlayDisplayed } returns isStepOverlayDisplayedFlow
        every { getSubjectController() } returns mockController
    }

    private lateinit var viewModel: ClickCountGameViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        viewModel = ClickCountGameViewModel(mockTutorialGame)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `ui state is initially loading`() {
        assertEquals(ClickCountGameUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun `ui state is the state of the game`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(gameState(timeLeft = 12, score = 3))

        assertEquals(
            ClickCountGameUiState.Loaded(
                instructionsRes = INSTRUCTIONS_RES,
                score = 3,
                highScore = SCORE_TO_REACH,
                timeLeft = 12,
                isGameStarted = true,
                targets = emptyList(),
                isMenuPlaceholderVisible = false,
                isCompletionDialogDisplayed = false,
            ),
            viewModel.uiState.value,
        )
    }

    @Test
    fun `game is not started once finished`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(gameState(timeLeft = 12, isFinished = true))

        assertFalse(viewModel.uiState.loaded().isGameStarted)
    }

    @Test
    fun `game is not started without time left`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(gameState(timeLeft = 0))

        assertFalse(viewModel.uiState.loaded().isGameStarted)
    }

    @Test
    fun `targets of the started game`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(
            gameState(
                timeLeft = 12,
                targets = mapOf(
                    QuickClickGameTargetType.IMAGE_RED to QuickClickGameTargetState.StaticContent(PointF(0.1f, 0.2f)),
                    QuickClickGameTargetType.TEXT_HELLO to QuickClickGameTargetState.StaticContent(PointF(0.3f, 0.4f)),
                    QuickClickGameTargetType.NUMBER to QuickClickGameTargetState.ChangingContent(PointF(0.5f, 0.6f), 42),
                ),
            )
        )

        assertEquals(
            listOf(
                ClickCountGameTargetUiState.Image(QuickClickGameTargetType.IMAGE_RED, 0.1f, 0.2f, R.drawable.ic_target_red),
                ClickCountGameTargetUiState.Label(QuickClickGameTargetType.TEXT_HELLO, 0.3f, 0.4f, R.string.button_text_hello),
                ClickCountGameTargetUiState.Number(QuickClickGameTargetType.NUMBER, 0.5f, 0.6f, "42"),
            ),
            viewModel.uiState.loaded().targets,
        )
    }

    @Test
    fun `no targets while the game is not started`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.uiState.collect {} }

        subjectStateFlow.emit(
            gameState(
                timeLeft = 0,
                targets = mapOf(
                    QuickClickGameTargetType.IMAGE_RED to QuickClickGameTargetState.StaticContent(PointF(0.1f, 0.2f)),
                ),
            )
        )

        assertEquals(emptyList<ClickCountGameTargetUiState>(), viewModel.uiState.loaded().targets)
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

        viewModel.startGame()

        assertTrue(viewModel.uiState.loaded().isCompletionDialogDisplayed)
    }

    @Test
    fun `start game starts the controller`() {
        viewModel.startGame()

        verify { mockController.start() }
    }

    @Test
    fun `target hit is given to the controller`() {
        viewModel.onTargetHit(QuickClickGameTargetType.TEXT_DAY)

        verify { mockController.onGameTargetHit(QuickClickGameTargetType.TEXT_DAY) }
    }

    @Test
    fun `controller of another game is not used`() {
        val mockTimingController: TutorialSubjectController.TimingGame = mockk()
        every { mockTutorialGame.getSubjectController() } returns mockTimingController

        viewModel.startGame()
        viewModel.onTargetHit(QuickClickGameTargetType.TEXT_DAY)

        verify(exactly = 0) { mockTimingController.start() }
    }

    @Test
    fun `exit when the scenario is stopped`() = runTest(testDispatcher) {
        backgroundScope.launch { viewModel.shouldExit.collect {} }
        assertFalse(viewModel.shouldExit.value)

        isScenarioStoppedFlow.value = true

        assertTrue(viewModel.shouldExit.value)
    }

    @Test
    fun `floating UI is displayed by default once started`() {
        viewModel.onScreenStarted()

        verify { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `floating UI follows the tutorial while started`() = runTest(testDispatcher) {
        viewModel.onScreenStarted()

        isFloatingUiDisplayedFlow.emit(false)
        verify { mockTutorialGame.setFloatingUiSuspended(true) }

        isFloatingUiDisplayedFlow.emit(true)
        verify(exactly = 2) { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `floating UI visibility is kept while stopped`() = runTest(testDispatcher) {
        viewModel.onScreenStarted()
        isFloatingUiDisplayedFlow.emit(false)
        viewModel.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        viewModel.onScreenStarted()

        verify { mockTutorialGame.setFloatingUiSuspended(true) }
        verify(exactly = 0) { mockTutorialGame.setFloatingUiSuspended(false) }
    }

    @Test
    fun `screen stopped stops the detection, hides the tutorial UI and unlocks the menu`() {
        viewModel.onScreenStarted()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        viewModel.onScreenStopped()

        verify { mockTutorialGame.stopDetection() }
        verify { mockTutorialGame.setStepOverlayDisplayed(false) }
        verify { mockTutorialGame.setFloatingUiSuspended(true) }
        verify { mockTutorialGame.unlockMenuPosition() }
    }

    @Test
    fun `step overlay follows the tutorial while started`() {
        viewModel.onScreenStarted()

        isStepOverlayDisplayedFlow.value = true
        verify { mockTutorialGame.setStepOverlayDisplayed(true) }

        isStepOverlayDisplayedFlow.value = false
        verify(exactly = 2) { mockTutorialGame.setStepOverlayDisplayed(false) }
    }

    @Test
    fun `step overlay is displayed again once restarted`() {
        isStepOverlayDisplayedFlow.value = true
        viewModel.onScreenStarted()
        viewModel.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        viewModel.onScreenStarted()

        verify { mockTutorialGame.setStepOverlayDisplayed(true) }
    }

    @Test
    fun `step overlay is not changed by the tutorial while stopped`() {
        viewModel.onScreenStarted()
        viewModel.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        isStepOverlayDisplayedFlow.value = true

        verify(exactly = 0) { mockTutorialGame.setStepOverlayDisplayed(any()) }
    }

    @Test
    fun `floating UI is not changed by the tutorial while stopped`() = runTest(testDispatcher) {
        viewModel.onScreenStarted()
        viewModel.onScreenStopped()
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        isFloatingUiDisplayedFlow.emit(false)
        isFloatingUiDisplayedFlow.emit(true)

        verify(exactly = 0) { mockTutorialGame.setFloatingUiSuspended(any()) }
    }

    @Test
    fun `menu position is locked once started`() {
        viewModel.onMenuPlaceholderPositioned(Point(1, 2))
        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }

        viewModel.onScreenStarted()

        verify { mockTutorialGame.lockMenuPosition(Point(1, 2)) }
    }

    @Test
    fun `menu position is not locked when started before positioned`() {
        viewModel.onScreenStarted()

        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }
    }

    @Test
    fun `menu position is locked again when moved while started`() {
        viewModel.onScreenStarted()

        viewModel.onMenuPlaceholderPositioned(Point(3, 4))

        verifyOrder {
            mockTutorialGame.unlockMenuPosition()
            mockTutorialGame.lockMenuPosition(Point(3, 4))
        }
    }

    @Test
    fun `menu position is not locked again at the same position`() {
        viewModel.onScreenStarted()
        viewModel.onMenuPlaceholderPositioned(Point(3, 4))
        clearMocks(mockTutorialGame, answers = false, recordedCalls = true)

        viewModel.onMenuPlaceholderPositioned(Point(3, 4))

        verify(exactly = 0) { mockTutorialGame.lockMenuPosition(any()) }
        verify(exactly = 0) { mockTutorialGame.unlockMenuPosition() }
    }

    @Test
    fun `tutorial is stopped when the view model is cleared`() {
        every { mockTutorialGame.stopTutorial() } just runs
        val store = ViewModelStore()
        ViewModelProvider(store, factory(viewModel))[ClickCountGameViewModel::class.java]

        store.clear()

        verify { mockTutorialGame.stopTutorial() }
    }

    private fun gameState(
        timeLeft: Long = 10,
        score: Int = 0,
        isFinished: Boolean = false,
        targets: Map<QuickClickGameTargetType, QuickClickGameTargetState> = emptyMap(),
    ) = TutorialSubjectState.QuickClickGame(
        subject = TutorialSubject.QuickClickGame(
            instructionsResId = INSTRUCTIONS_RES,
            scoreToReach = SCORE_TO_REACH,
            durationSeconds = 30,
            rules = mockk(),
        ),
        isFinished = isFinished,
        isWon = null,
        timeLeft = timeLeft,
        score = score,
        targets = targets,
    )

    private fun StateFlow<ClickCountGameUiState>.loaded(): ClickCountGameUiState.Loaded =
        value as ClickCountGameUiState.Loaded

    @Suppress("UNCHECKED_CAST")
    private fun factory(viewModel: ViewModel) = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel as T
    }
}

private const val INSTRUCTIONS_RES = 42
private const val SCORE_TO_REACH = 20
