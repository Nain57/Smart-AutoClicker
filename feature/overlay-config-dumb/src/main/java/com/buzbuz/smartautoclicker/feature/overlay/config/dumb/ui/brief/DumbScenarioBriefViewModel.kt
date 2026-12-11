/*
 * Copyright (C) 2024 Kevin Buzeau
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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.brief

import android.content.Context
import android.util.Log

import androidx.core.graphics.toPoint
import androidx.core.graphics.toPointF
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.engine.DumbEngine
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGesture
import com.buzbuz.smartautoclicker.core.ui.model.toGestureDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.DumbEditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.GetEditedDumbActionsDetailsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture.toGestureDescription
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.DumbActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.selection.createNewDumbAction

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** View model for the [DumbScenarioBriefMenu]. */
@OverlayViewModel
internal class DumbScenarioBriefViewModel @Inject constructor(
    private val dumbEditionRepository: DumbEditionRepository,
    private val dumbEngine: DumbEngine,
    getEditedDumbActionsDetails: GetEditedDumbActionsDetailsUseCase,
) : ViewModel() {

    private val briefState: MutableStateFlow<BriefState> = MutableStateFlow(BriefState())

    /** Null while loading. */
    val uiState: StateFlow<DumbScenarioBriefUiState?> = combine(
        getEditedDumbActionsDetails(withPositions = false).filterNotNull(),
        briefState,
        dumbEngine.isRunning,
        dumbEditionRepository.actionsToCopy.map { it.isNotEmpty() },
    ) { actions, state, isEngineRunning, isCopyAvailable ->
        val recordedActionIndex = actions.indexOfFirst { it.action.id == state.recordedActionId }
        val focusedIndex = when {
            actions.isEmpty() -> 0
            recordedActionIndex != -1 -> recordedActionIndex
            else -> state.focusedIndex.coerceIn(actions.indices)
        }

        // The recorded gesture is kept until its action is inserted, or the previous focused action would flash
        val isRecordedGestureDisplayed = state.isGestureCaptureStarted ||
                (state.recordedActionId != null && recordedActionIndex == -1)

        DumbScenarioBriefUiState(
            actions = actions,
            focusedIndex = focusedIndex,
            visualization =
                if (isRecordedGestureDisplayed) state.recordedGesture?.toBriefVisualization()
                else actions.getOrNull(focusedIndex)?.action?.toBriefVisualization(),
            mode = when {
                state.isActionTesting || isEngineRunning -> DumbScenarioBriefMode.ACTION_TESTING
                state.isGestureCaptureStarted -> DumbScenarioBriefMode.GESTURE_CAPTURE
                else -> DumbScenarioBriefMode.IDLE
            },
            isCopyAvailable = isCopyAvailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFocusedIndex(index: Int) {
        val actions = dumbEditionRepository.editedDumbScenario.value?.dumbActions
        briefState.update { state ->
            val isRecordedActionInserted = actions?.any { it.id == state.recordedActionId } == true
            state.copy(
                focusedIndex = index,
                recordedActionId = if (isRecordedActionInserted) null else state.recordedActionId,
            )
        }
    }

    /** @return the action at [index], null if it doesn't exist. */
    fun getAction(index: Int): DumbAction? =
        dumbEditionRepository.editedDumbScenario.value?.dumbActions?.getOrNull(index)

    /** @param context the Android Context, for the default values of the action. */
    fun createNewDumbAction(context: Context, type: DumbActionType): DumbAction =
        dumbEditionRepository.dumbActionBuilder.createNewDumbAction(context, type)

    /** Add [action] after the focused action, and focus it. */
    fun addNewDumbAction(action: DumbAction) {
        val actions = dumbEditionRepository.editedDumbScenario.value?.dumbActions ?: return
        val insertionIndex = getNewActionInsertionIndex(actions)

        dumbEditionRepository.addNewDumbAction(action, insertionIndex)
        briefState.update { it.copy(focusedIndex = insertionIndex, recordedActionId = null) }
    }

    /** @return the index of a new action, right after the focused one. */
    private fun getNewActionInsertionIndex(actions: List<DumbAction>): Int =
        if (actions.isEmpty()) 0 else briefState.value.getFocusedIndex(actions) + 1

    fun updateDumbAction(action: DumbAction) {
        dumbEditionRepository.updateDumbAction(action)
    }

    fun deleteDumbAction(action: DumbAction) {
        dumbEditionRepository.deleteDumbAction(action)
        briefState.update { it.copy(recordedActionId = null) }
    }

    fun deleteAction(index: Int) {
        getAction(index)?.let(::deleteDumbAction)
    }

    /** Move the action at [from] to [to], keeping it focused. */
    fun moveAction(from: Int, to: Int) {
        if (from == to) return

        val actions = dumbEditionRepository.editedDumbScenario.value?.dumbActions?.toMutableList() ?: return
        if (from !in actions.indices || to !in actions.indices) return

        actions.add(to, actions.removeAt(from))
        dumbEditionRepository.updateDumbActions(actions)
        briefState.update { it.copy(focusedIndex = to, recordedActionId = null) }
    }

    /** Execute the action at [index], once the menu is hidden. Its execution can be stopped with [stopAction]. */
    fun playAction(index: Int) {
        val action = getAction(index) ?: return
        if (briefState.value.isActionTesting) return

        briefState.update { it.copy(isActionTesting = true) }
        viewModelScope.launch {
            delay(ACTION_TRY_DELAY)
            dumbEngine.tryDumbAction(action) {
                briefState.update { it.copy(isActionTesting = false) }
            }
        }
    }

    /** @return true if an action was executed and is now stopped, false if there was nothing to stop. */
    fun stopAction(): Boolean {
        if (!dumbEngine.isRunning.value) return false

        dumbEngine.stopDumbScenario()
        return true
    }

    fun startGestureCapture() {
        briefState.update { state ->
            if (state.isGestureCaptureStarted) state
            else state.copy(isGestureCaptureStarted = true, recordedGesture = null, recordedActionId = null)
        }
    }

    /** @param gesture the gesture being recorded, null if it was discarded. */
    fun updateRecordedGesture(gesture: RecordedGesture?) {
        briefState.update { state ->
            if (!state.isGestureCaptureStarted) state
            else state.copy(recordedGesture = gesture)
        }
    }

    /**
     * Ends the capture, adding the recorded gesture as a new action if any was actually captured.
     *
     * @param context the Android Context, for the default name of the action.
     */
    fun endGestureCapture(context: Context, gesture: RecordedGesture?) {
        if (!briefState.value.isGestureCaptureStarted) return

        // The scenario is saved when the brief is closed, and an invalid action can't be saved.
        val action = gesture?.toDumbAction(context)?.takeIf { action ->
            action.isValid().also { isValid -> if (!isValid) Log.w(TAG, "Dropping invalid recorded action $action") }
        }
        val insertionIndex = dumbEditionRepository.editedDumbScenario.value?.dumbActions
            ?.let(::getNewActionInsertionIndex)
        briefState.update { state ->
            state.copy(isGestureCaptureStarted = false, recordedGesture = gesture, recordedActionId = action?.id)
        }

        action ?: return
        dumbEditionRepository.addNewDumbAction(action, insertionIndex)
    }

    fun cancelGestureCapture() {
        briefState.update { state ->
            state.copy(isGestureCaptureStarted = false, recordedGesture = null, recordedActionId = null)
        }
    }

    private fun RecordedGesture.toDumbAction(context: Context): DumbAction =
        when (this) {
            is RecordedGesture.Click ->
                dumbEditionRepository.dumbActionBuilder.createNewDumbClick(context, position.toPoint())
            is RecordedGesture.Gesture ->
                dumbEditionRepository.dumbActionBuilder.createNewDumbGesture(context, fingers)
        }
}

private data class BriefState(
    val focusedIndex: Int = 0,
    val isGestureCaptureStarted: Boolean = false,
    /** The gesture being recorded, or the last recorded one. */
    val recordedGesture: RecordedGesture? = null,
    /** Action created from the last recorded gesture, until the brief focuses it. */
    val recordedActionId: Identifier? = null,
    /** True from the request to try an action, until its execution is over. */
    val isActionTesting: Boolean = false,
)

/** @param actions the actions of the edited scenario, must not be empty. */
private fun BriefState.getFocusedIndex(actions: List<DumbAction>): Int {
    val recordedActionIndex = actions.indexOfFirst { it.id == recordedActionId }
    return if (recordedActionIndex != -1) recordedActionIndex else focusedIndex.coerceIn(actions.indices)
}

private fun DumbAction.toBriefVisualization(): DumbActionBriefVisualization =
    when (this) {
        is DumbAction.DumbClick -> DumbActionBriefVisualization.Click(position.toPointF(), pressDurationMs)
        is DumbAction.DumbGesture -> DumbActionBriefVisualization.Gesture(toGestureDescription())
        is DumbAction.DumbPause -> DumbActionBriefVisualization.Pause(pauseDurationMs)
    }

private fun RecordedGesture.toBriefVisualization(): DumbActionBriefVisualization =
    when (this) {
        is RecordedGesture.Click -> DumbActionBriefVisualization.Click(position, durationMs)
        is RecordedGesture.Gesture -> DumbActionBriefVisualization.Gesture(fingers.toGestureDescription())
    }

private val ACTION_TRY_DELAY = 500.milliseconds

/** Tag for logs. */
private const val TAG = "DumbScenarioBriefViewModel"
