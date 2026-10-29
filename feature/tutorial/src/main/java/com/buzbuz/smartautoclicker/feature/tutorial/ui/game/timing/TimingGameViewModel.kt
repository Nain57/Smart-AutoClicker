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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameScreenUseCase
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [TimingGameScreen]. */
@HiltViewModel
internal class TimingGameViewModel @Inject constructor(
    private val tutorialGame: TutorialGameUseCase,
    private val gameScreen: TutorialGameScreenUseCase,
) : ViewModel() {

    private val gameState: Flow<TutorialSubjectState.TimingGame> = tutorialGame.subjectState
        .filterIsInstance<TutorialSubjectState.TimingGame>()

    val shouldExit: StateFlow<Boolean> = gameScreen.shouldExit
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), false)

    val uiState: StateFlow<TimingGameUiState> = combine(
        gameState,
        gameScreen.isCompletionDialogDisplayed,
        gameScreen.isMenuPlaceholderVisible,
    ) { game, isCompletionDialogDisplayed, isMenuPlaceholderVisible ->
        game.toUiState(
            isMenuPlaceholderVisible = isMenuPlaceholderVisible,
            isCompletionDialogDisplayed = isCompletionDialogDisplayed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), TimingGameUiState.Loading)

    /** Starts the game on the first hit, then gives the hits to the game. */
    fun onTimingButtonHit() {
        val controller = getGameController() ?: return
        val isStarted = (controller.state.value as? TutorialSubjectState.TimingGame)?.isStarted == true

        if (isStarted) {
            controller.onGameTimingButtonHit()
        } else {
            gameScreen.onNewGameStarted()
            controller.start()
        }
    }

    fun resetGame() {
        getGameController()?.stop()
    }

    fun dismissCompletionDialog() {
        gameScreen.dismissCompletionDialog()
    }

    /** @param position the position of the floating menu placeholder, in screen coordinates. */
    fun onMenuPlaceholderPositioned(position: Point) {
        gameScreen.onMenuPlaceholderPositioned(position)
    }

    fun onScreenStarted() {
        gameScreen.onScreenStarted(viewModelScope)
    }

    fun onScreenStopped() {
        gameScreen.onScreenStopped()
    }

    override fun onCleared() {
        tutorialGame.stopTutorial()
    }

    private fun getGameController(): TutorialSubjectController.TimingGame? =
        tutorialGame.getSubjectController() as? TutorialSubjectController.TimingGame
}

private fun TutorialSubjectState.TimingGame.toUiState(
    isMenuPlaceholderVisible: Boolean,
    isCompletionDialogDisplayed: Boolean,
): TimingGameUiState.Loaded =
    TimingGameUiState.Loaded(
        instructionsRes = subject.instructionsResId,
        clickCount = clickCount,
        targetClickCount = subject.clickCount,
        targetTotalDiffMs = subject.targetTotalDiffMs,
        cumulativeTimeDiffMs = cumulativeTimeDiffMs.toSignedString(),
        lastTimeDiffMs = lastTimeDiffMs.toSignedString(),
        isTimingButtonEnabled = isWon == null,
        isMenuPlaceholderVisible = isMenuPlaceholderVisible,
        isCompletionDialogDisplayed = isCompletionDialogDisplayed,
    )

private fun Long.toSignedString(): String =
    if (this >= 0) "+$this" else "$this"
