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
package com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay

import android.graphics.Rect

import androidx.compose.ui.graphics.toComposeRect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.MonitoredViewsManager
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStep
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepEndCondition
import com.buzbuz.smartautoclicker.core.display.config.DisplayConfigManager

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [TutorialSpotlightScreen]. */
@OverlayViewModel
internal class TutorialSpotlightViewModel @Inject constructor(
    private val tutorialRepository: TutorialRepository,
    private val monitoredViewsManager: MonitoredViewsManager,
    private val displayConfigManager: DisplayConfigManager,
    overlayBackStack: OverlayBackStack,
) : ViewModel() {

    /** This overlay is replaced once the overlay below changes, see TutorialGameUseCase.redisplayStepOverlay. */
    private val overlayBelow: OverlayDestination? = overlayBackStack.topDestination.value

    /**
     * A step is displayed once started, and kept until the next one is: when a step ends, this overlay is hidden with
     * an animation, and must not display the next step meanwhile. It is the same once the overlay below changes.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<TutorialSpotlightUiState> = tutorialRepository.tutorialState
        .combine(overlayBackStack.topDestination) { state, top -> state.startedOverlayStep.takeIf { top == overlayBelow } }
        .filterNotNull()
        .distinctUntilChanged()
        .flatMapLatest { step -> step.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(3_000), TutorialSpotlightUiState.Loading)

    fun toNextStep() {
        tutorialRepository.nextTutorialStep()
    }

    fun skipTutorial() {
        tutorialRepository.skipToLastTutorialStep()
    }

    /** The touches on the target are forwarded to it, this only notifies the tutorial of the click. */
    fun onTargetClicked() {
        val endCondition = tutorialRepository.tutorialState.value.overlayStep?.stepEndCondition
        if (endCondition is TutorialStepEndCondition.MonitoredViewClicked) {
            monitoredViewsManager.notifyClick(endCondition.type)
        }
    }

    private fun TutorialStep.TutorialOverlay.toUiState(): Flow<TutorialSpotlightUiState> =
        when (val endCondition = stepEndCondition) {
            TutorialStepEndCondition.NextButton -> flowOf(toLoadedUiState(isNextButtonVisible = true))

            is TutorialStepEndCondition.MonitoredViewClicked ->
                monitoredViewsManager.getViewPosition(endCondition.type)
                    ?.map { position -> toLoadedUiState(target = position) }
                    ?: flowOf(toLoadedUiState())

            TutorialStepEndCondition.Immediate,
            is TutorialStepEndCondition.OverlayStackVisibilityChanged -> flowOf(TutorialSpotlightUiState.Loading)
        }

    /** @param target the position of the element to click, empty while it is not displayed. */
    private fun TutorialStep.TutorialOverlay.toLoadedUiState(
        isNextButtonVisible: Boolean = false,
        target: Rect? = null,
    ): TutorialSpotlightUiState.Loaded {
        val displayedTarget = target?.takeUnless(Rect::isEmpty)

        return TutorialSpotlightUiState.Loaded(
            instructionsRes = contentTextResId,
            image = image?.let { TutorialInstructionsImageUiState(it.imageResId, it.imageDescResId) },
            isNextButtonVisible = isNextButtonVisible,
            target = displayedTarget?.toComposeRect(),
            isInstructionsInTopHalf = displayedTarget == null ||
                    displayedTarget.centerY() > displayConfigManager.displayConfig.sizePx.y / 2,
        )
    }
}

private val TutorialState.overlayStep: TutorialStep.TutorialOverlay?
    get() = (this as? TutorialState.Started)?.currentStep as? TutorialStep.TutorialOverlay

private val TutorialState.startedOverlayStep: TutorialStep.TutorialOverlay?
    get() = overlayStep?.takeIf { (this as TutorialState.Started).isCurrentStepStarted }
