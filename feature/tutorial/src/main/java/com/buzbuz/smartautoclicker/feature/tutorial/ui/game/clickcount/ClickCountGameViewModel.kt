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

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.subject.quickclickgame.QuickClickGameTargetType
import com.buzbuz.smartautoclicker.feature.tutorial.R
import com.buzbuz.smartautoclicker.feature.tutorial.domain.TutorialGameUseCase

import dagger.hilt.android.lifecycle.HiltViewModel

import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import javax.inject.Inject

/** ViewModel for the [ClickCountGameScreen]. */
@HiltViewModel
internal class ClickCountGameViewModel @Inject constructor(
    private val tutorialGame: TutorialGameUseCase,
) : ViewModel() {

    private val gameState: Flow<TutorialSubjectState.QuickClickGame> = tutorialGame.subjectState
        .filterIsInstance<TutorialSubjectState.QuickClickGame>()

    /** Kept while the screen is stopped, to restore the floating UI when it is started again. */
    private val isFloatingUiDisplayed: StateFlow<Boolean> = tutorialGame.isFloatingUiDisplayed
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    private val isCompletionDialogDismissed = MutableStateFlow(false)

    private var isScreenStarted: Boolean = false
    private var menuPosition: Point? = null
    /** Applies the floating UI visibility and the step overlay of the tutorial, while the screen is started. */
    private var tutorialUiJob: Job? = null

    val shouldExit: StateFlow<Boolean> = tutorialGame.isScenarioStopped
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), false)

    val uiState: StateFlow<ClickCountGameUiState> = combine(
        gameState,
        tutorialGame.isGameCompleted,
        isCompletionDialogDismissed,
        tutorialGame.isFloatingUiSuspended,
    ) { game, isCompleted, isDialogDismissed, isFloatingUiSuspended ->
        game.toUiState(
            isMenuPlaceholderVisible = isFloatingUiSuspended,
            isCompletionDialogDisplayed = isCompleted && !isDialogDismissed,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), ClickCountGameUiState.Loading)

    fun startGame() {
        isCompletionDialogDismissed.value = false
        getGameController()?.start()
    }

    fun onTargetHit(type: QuickClickGameTargetType) {
        getGameController()?.onGameTargetHit(type)
    }

    fun dismissCompletionDialog() {
        isCompletionDialogDismissed.value = true
    }

    /** @param position the position of the floating menu placeholder, in screen coordinates. */
    fun onMenuPlaceholderPositioned(position: Point) {
        if (position == menuPosition) return
        menuPosition = position

        if (isScreenStarted) {
            tutorialGame.unlockMenuPosition()
            tutorialGame.lockMenuPosition(position)
        }
    }

    fun onScreenStarted() {
        isScreenStarted = true
        menuPosition?.let(tutorialGame::lockMenuPosition)

        tutorialUiJob = viewModelScope.launch {
            launch {
                isFloatingUiDisplayed.collect { isDisplayed -> tutorialGame.setFloatingUiSuspended(!isDisplayed) }
            }
            launch {
                tutorialGame.isStepOverlayDisplayed
                    .distinctUntilChanged()
                    .collect(tutorialGame::setStepOverlayDisplayed)
            }
        }
    }

    fun onScreenStopped() {
        isScreenStarted = false
        tutorialUiJob?.cancel()
        tutorialUiJob = null

        tutorialGame.stopDetection()
        tutorialGame.setStepOverlayDisplayed(false)
        tutorialGame.setFloatingUiSuspended(true)
        tutorialGame.unlockMenuPosition()
    }

    override fun onCleared() {
        tutorialGame.stopTutorial()
    }

    private fun getGameController(): TutorialSubjectController.QuickClickGame? =
        tutorialGame.getSubjectController() as? TutorialSubjectController.QuickClickGame
}

private fun TutorialSubjectState.QuickClickGame.toUiState(
    isMenuPlaceholderVisible: Boolean,
    isCompletionDialogDisplayed: Boolean,
): ClickCountGameUiState.Loaded {
    val isGameStarted = !isFinished && timeLeft > 0

    return ClickCountGameUiState.Loaded(
        instructionsRes = subject.instructionsResId,
        score = score,
        highScore = subject.scoreToReach,
        timeLeft = timeLeft,
        isGameStarted = isGameStarted,
        targets = if (isGameStarted) targets.map { (type, state) -> state.toUiState(type) } else emptyList(),
        isMenuPlaceholderVisible = isMenuPlaceholderVisible,
        isCompletionDialogDisplayed = isCompletionDialogDisplayed,
    )
}

private fun QuickClickGameTargetState.toUiState(type: QuickClickGameTargetType): ClickCountGameTargetUiState {
    val x = position.x
    val y = position.y

    return when (type) {
        QuickClickGameTargetType.IMAGE_BLUE -> ClickCountGameTargetUiState.Image(type, x, y, R.drawable.ic_target_blue)
        QuickClickGameTargetType.IMAGE_RED -> ClickCountGameTargetUiState.Image(type, x, y, R.drawable.ic_target_red)
        QuickClickGameTargetType.IMAGE_GREEN -> ClickCountGameTargetUiState.Image(type, x, y, R.drawable.ic_target_green)
        QuickClickGameTargetType.IMAGE_YELLOW -> ClickCountGameTargetUiState.Image(type, x, y, R.drawable.ic_target_yellow)
        QuickClickGameTargetType.TEXT_DAY -> ClickCountGameTargetUiState.Label(type, x, y, R.string.button_text_day)
        QuickClickGameTargetType.TEXT_GOODBYE -> ClickCountGameTargetUiState.Label(type, x, y, R.string.button_text_goodbye)
        QuickClickGameTargetType.TEXT_HELLO -> ClickCountGameTargetUiState.Label(type, x, y, R.string.button_text_hello)
        QuickClickGameTargetType.TEXT_NIGHT -> ClickCountGameTargetUiState.Label(type, x, y, R.string.button_text_night)
        QuickClickGameTargetType.NUMBER -> ClickCountGameTargetUiState.Number(
            type = type,
            x = x,
            y = y,
            value = (this as? QuickClickGameTargetState.ChangingContent)?.content?.toString().orEmpty(),
        )
    }
}
