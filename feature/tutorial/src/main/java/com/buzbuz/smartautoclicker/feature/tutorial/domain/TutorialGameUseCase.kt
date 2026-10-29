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

import com.buzbuz.smartautoclicker.core.common.overlays.compose.OverlayWindowsController
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayBackStack
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.overlays.menu.implementation.common.OverlayMenuPositionDataSource
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialSubjectController
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialSubjectState
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStep
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.tutorial.step.TutorialStepStartCondition
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.feature.tutorial.ui.overlay.TutorialSpotlightDestination

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull

import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds

/** What the tutorial game screens share: the tutorial and detection states, and the control of the floating UI. */
@OptIn(ExperimentalCoroutinesApi::class)
class TutorialGameUseCase @Inject constructor(
    private val tutorialRepository: TutorialRepository,
    private val smartProcessingRepository: SmartProcessingRepository,
    private val overlayWindowsController: OverlayWindowsController,
    private val menuPositionDataSource: OverlayMenuPositionDataSource,
    private val overlayBackStack: OverlayBackStack,
) {

    val subjectState: Flow<TutorialSubjectState> = tutorialRepository.tutorialSubjectController
        .flatMapLatest { controller -> controller?.state ?: emptyFlow() }

    /** The detection is stopped once the user stops the tutorial from the floating UI. */
    @OptIn(FlowPreview::class)
    val isScenarioStopped: Flow<Boolean> = smartProcessingRepository.scenarioId
        .map { id -> id == null }
        .debounce(1.seconds)

    /**
     * A step started immediately is not started for an instant, kept displayed meanwhile: hiding the step overlay
     * would make it blink.
     */
    val isStepOverlayDisplayed: Flow<Boolean> = tutorialRepository.tutorialState
        .mapNotNull { state ->
            if (state is TutorialState.Started && !state.isCurrentStepStarted
                && state.currentStep?.stepStartCondition == TutorialStepStartCondition.Immediate) return@mapNotNull null

            state is TutorialState.Started && state.currentStep is TutorialStep.TutorialOverlay
                    && state.isCurrentStepStarted && !state.isCompleted
        }

    /** The overlay below the step overlay. It is displayed again when it changes, see [redisplayStepOverlay]. */
    val overlayBelowStepOverlay: StateFlow<OverlayDestination?> = overlayBackStack.topDestination

    /**
     * The visibility requested by the last started [TutorialStep.ChangeFloatingUiVisibility]. Displayed once the steps
     * are over: skipping them can leave it hidden.
     */
    val isFloatingUiDisplayed: Flow<Boolean> = tutorialRepository.tutorialState
        .filterIsInstance<TutorialState.Started>()
        .mapNotNull { state ->
            when (val step = state.currentStep) {
                is TutorialStep.EndStep -> true
                is TutorialStep.ChangeFloatingUiVisibility -> step.newVisibility.takeIf { state.isCurrentStepStarted }
                else -> null
            }
        }

    val isFloatingUiSuspended: StateFlow<Boolean> = overlayWindowsController.isSuspended

    /** True when all steps were completed, not skipped, and the game is won. */
    val isGameCompleted: Flow<Boolean> = tutorialRepository.tutorialState
        .combine(subjectState) { tutorialState, subject ->
            val endStep = (tutorialState as? TutorialState.Started)?.currentStep as? TutorialStep.EndStep
            endStep?.completed == true && subject.isWon == true
        }

    fun getSubjectController(): TutorialSubjectController? =
        tutorialRepository.tutorialSubjectController.value

    fun setFloatingUiSuspended(suspended: Boolean) {
        overlayWindowsController.setSuspended(suspended)
    }

    /** Shows or hides the instructions of the current step, see [isStepOverlayDisplayed]. */
    fun setStepOverlayDisplayed(isDisplayed: Boolean) {
        if (isDisplayed) overlayBackStack.setFullscreen(TutorialSpotlightDestination)
        else overlayBackStack.removeFullscreen()
    }

    /** Displays the step overlay in a new window: the current one fades out, then the new one fades in. */
    fun redisplayStepOverlay() {
        overlayBackStack.removeFullscreen()
        overlayBackStack.setFullscreen(TutorialSpotlightDestination)
    }

    /** Keeps the floating menu at [position], in screen coordinates, until [unlockMenuPosition]. */
    fun lockMenuPosition(position: Point) {
        menuPositionDataSource.lockPosition(position)
    }

    fun unlockMenuPosition() {
        menuPositionDataSource.unlockPosition()
    }

    fun stopDetection() {
        smartProcessingRepository.stopDetection()
    }

    fun stopTutorial() {
        tutorialRepository.stopTutorial()
    }
}

private val TutorialSubjectState.isWon: Boolean?
    get() = when (this) {
        is TutorialSubjectState.QuickClickGame -> isWon
        is TutorialSubjectState.TimingGame -> isWon
    }
