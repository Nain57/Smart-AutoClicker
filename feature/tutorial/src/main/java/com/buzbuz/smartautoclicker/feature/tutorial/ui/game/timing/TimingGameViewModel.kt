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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameUseCase

import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class TimingGameViewModel @Inject constructor(
    private val tutorialGame: TutorialGameUseCase,
) : ViewModel() {

    private val timingGameState: Flow<TutorialSubjectState.TimingGame> = tutorialGame.subjectState
        .filterIsInstance<TutorialSubjectState.TimingGame>()

    val shouldStopGame: Flow<Boolean> = tutorialGame.isScenarioStopped

    val shouldDisplayStepOverlay: Flow<Boolean> = tutorialGame.isStepOverlayDisplayed

    val shouldDisplayFloatingUi: StateFlow<Boolean> = tutorialGame.isFloatingUiDisplayed
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), true)

    val shouldDisplayCompletionDialog: Flow<Boolean> = tutorialGame.isGameCompleted

    val uiState: StateFlow<TimingGameUiState?> = timingGameState
        .map { game -> game.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), null)

    fun resetGame() {
        getGameController()?.stop()
    }

    fun onTimingButtonHit() {
        val controller = getGameController() ?: return
        if (uiState.value?.isStarted == false) controller.start()
        else controller.onGameTimingButtonHit()
    }

    fun stopDetection() {
        tutorialGame.stopDetection()
    }

    fun stopTutorial() {
        tutorialGame.stopTutorial()
    }

    private fun getGameController(): TutorialSubjectController.TimingGame? =
        tutorialGame.getSubjectController() as? TutorialSubjectController.TimingGame

    private fun TutorialSubjectState.TimingGame.toUiState(): TimingGameUiState =
        TimingGameUiState(
            instructionsResId = subject.instructionsResId,
            isStarted = isStarted,
            isWon = isWon,
            clickCount = clickCount,
            targetClickCount = subject.clickCount,
            targetTotalDiffMs = subject.targetTotalDiffMs,
            cumulativeTimeDiffMs = cumulativeTimeDiffMs,
            lastTimeDiffMs = lastTimeDiffMs,
        )
}
