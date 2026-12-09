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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.brief

import android.content.Context
import android.graphics.Bitmap
import android.os.Build

import androidx.core.graphics.toPoint
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.TutorialRepository
import com.buzbuz.smartautoclicker.core.common.tutorial.domain.model.state.TutorialState
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.processing.domain.SmartProcessingRepository
import com.buzbuz.smartautoclicker.core.processing.domain.model.DetectionState
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGesture
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.action.toBriefVisualization
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetActionBriefVisualizationUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.copy.availability.IsActionCopyAvailableUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.selection.ActionType
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.CreateNewActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetEditedEventActionsUseCase

import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

import javax.inject.Inject
import kotlin.time.Duration.Companion.milliseconds

/** ViewModel for the [SmartActionsBriefScreen]. The event edition must be started before creating it. */
@OverlayViewModel
class SmartActionsBriefViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
    private val smartProcessingRepository: SmartProcessingRepository,
    getEditedEventActions: GetEditedEventActionsUseCase,
    private val getActionBriefVisualization: GetActionBriefVisualizationUseCase,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    tutorialRepository: TutorialRepository,
    isActionCopyAvailable: IsActionCopyAvailableUseCase,
    private val createNewActionUseCase: CreateNewActionUseCase,
) : ViewModel() {

    private val briefState: MutableStateFlow<BriefState> = MutableStateFlow(
        BriefState(focusedIndex = (destination as SmartActionsBriefDestination).initialFocusedIndex)
    )

    /** Null while loading. */
    val uiState: StateFlow<SmartActionsBriefUiState?> = combine(
        getEditedEventActions(),
        briefState,
        smartProcessingRepository.detectionState,
        tutorialRepository.tutorialState.map { it is TutorialState.Started },
        isActionCopyAvailable(),
    ) { editedActions, state, detectionState, isTutorialStarted, isCopyAvailable ->
        val actions = editedActions.actions
        val recordedActionIndex = actions.indexOfFirst { it.id == state.recordedActionId }
        val focusedIndex = state.getFocusedIndex(actions)

        // The recorded gesture is kept until its action is inserted, or the previous focused action would flash
        val isRecordedGestureDisplayed = state.isGestureCaptureStarted ||
                (state.recordedActionId != null && recordedActionIndex == -1)

        SmartActionsBriefUiState(
            actions = editedActions.items,
            focusedIndex = focusedIndex,
            visualization =
                if (isRecordedGestureDisplayed) state.recordedGesture?.toBriefVisualization()
                else actions.getOrNull(focusedIndex)?.let { action -> getActionBriefVisualization(action) },
            mode = when {
                detectionState == DetectionState.DETECTING -> SmartActionsBriefMode.ACTION_TESTING
                state.isGestureCaptureStarted -> SmartActionsBriefMode.GESTURE_CAPTURE
                else -> SmartActionsBriefMode.IDLE
            },
            isAutoHideEnabled = !isTutorialStarted,
            isCopyAvailable = isCopyAvailable,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setFocusedIndex(index: Int) {
        val actions = editionRepository.editionState.getEditedEventActions<Action>()
        briefState.update { state ->
            val isRecordedActionInserted = actions?.any { it.id == state.recordedActionId } == true
            val isNewActionInserted = actions?.any { it.id == state.newActionId } == true
            state.copy(
                focusedIndex = index,
                recordedActionId = if (isRecordedActionInserted) null else state.recordedActionId,
                newActionId = if (isNewActionInserted) null else state.newActionId,
            )
        }
    }

    /**
     * Create a new action with the default values from configuration.
     *
     * @param context the Android Context, for the default action name.
     * @param type the type of action to create.
     */
    fun createNewAction(context: Context, type: ActionType): Action =
        createNewActionUseCase(context, type)

    /** @return the action at [index], null if it doesn't exist. */
    fun getAction(index: Int): Action? =
        editionRepository.editionState.getEditedEventActions<Action>()?.getOrNull(index)

    /**
     * Start the edition of [action], before pushing its configuration dialog. A new action, created or copied, is
     * inserted after the focused one by its dialog, and focused.
     */
    fun startActionEdition(action: Action) {
        val actions = getEditedActions()
        if (actions == null || actions.any { it.id == action.id }) {
            briefState.update { it.copy(newActionId = null) }
            editionRepository.startActionEdition(action)
            return
        }

        val insertionIndex = getNewActionInsertionIndex(actions)
        briefState.update { it.copy(newActionId = action.id) }
        editionRepository.startActionEdition(action, insertionIndex)
    }

    private fun getEditedActions(): List<Action>? =
        editionRepository.editionState.getEditedEventActions<Action>()

    /** @return the index of a new action, right after the focused one. */
    private fun getNewActionInsertionIndex(actions: List<Action>): Int =
        if (actions.isEmpty()) 0 else briefState.value.getFocusedIndex(actions) + 1

    /** Move the action at [from] to [to], keeping it focused. */
    fun moveAction(from: Int, to: Int) {
        if (from == to) return

        val actions = editionRepository.editionState.getEditedEventActions<Action>()?.toMutableList() ?: return
        if (from !in actions.indices || to !in actions.indices) return

        actions.add(to, actions.removeAt(from))
        editionRepository.updateActionsOrder(actions)
        briefState.update { it.copy(focusedIndex = to, recordedActionId = null, newActionId = null) }
    }

    fun deleteAction(index: Int) {
        val action = getAction(index) ?: return

        editionRepository.apply {
            startActionEdition(action)
            deleteEditedAction()
        }
        briefState.update { it.copy(recordedActionId = null, newActionId = null) }
    }

    /**
     * Execute the action at [index], once the menu is hidden. Its execution can be stopped with [stopAction].
     *
     * @param context the Android Context, to execute the action.
     */
    fun playAction(context: Context, index: Int) {
        val scenario = editionRepository.editionState.getScenario() ?: return
        val action = getAction(index) ?: return

        viewModelScope.launch {
            delay(ACTION_TRY_DELAY)
            smartProcessingRepository.tryAction(context, scenario, action)
        }
    }

    /** @return true if an action was executed and is now stopped, false if there was nothing to stop. */
    fun stopAction(): Boolean {
        if (!smartProcessingRepository.isRunning()) return false

        smartProcessingRepository.stopDetection()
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

        val action = gesture?.toAction(context)
        val insertionIndex = getEditedActions()?.let(::getNewActionInsertionIndex)
        briefState.update { state ->
            state.copy(isGestureCaptureStarted = false, recordedGesture = gesture, recordedActionId = action?.id)
        }

        action ?: return
        editionRepository.apply {
            if (insertionIndex == null) startActionEdition(action) else startActionEdition(action, insertionIndex)
            upsertEditedAction()
        }
    }

    fun cancelGestureCapture() {
        briefState.update { state ->
            state.copy(isGestureCaptureStarted = false, recordedGesture = null, recordedActionId = null)
        }
    }

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    private fun RecordedGesture.toAction(context: Context): Action {
        val builder = editionRepository.editedItemsBuilder

        return when (this) {
            is RecordedGesture.Click -> builder.createNewClick(context).copy(
                position = position.toPoint().let { pt -> coordinates(pt.x, pt.y) },
                pressDuration = durationMs,
            )

            is RecordedGesture.Gesture -> {
                val gestureStartMs = fingers.minOfOrNull { it.pressedAtMs } ?: 0L
                builder.createNewGesture(context).copy(
                    fingers = fingers.map { finger ->
                        GestureFinger(
                            id = builder.newFingerIdentifier(),
                            startTimeMs = finger.pressedAtMs - gestureStartMs,
                            motions = finger.motions.mapNotNull { motion -> motion.toGestureFingerMotion() },
                        )
                    }
                )
            }
        }
    }

    private fun RecordedGestureFingerMotion.toGestureFingerMotion(): GestureFingerMotion? {
        val builder = editionRepository.editedItemsBuilder

        return when {
            this is RecordedGestureFingerMotion.Press -> GestureFingerMotion.Press(
                id = builder.newMotionIdentifier(),
                position = position.toPoint().let { pt -> coordinates(pt.x, pt.y) },
                offset = coordinates(0, 0),
            )

            this is RecordedGestureFingerMotion.Move -> GestureFingerMotion.Move(
                id = builder.newMotionIdentifier(),
                position = moveToPosition.toPoint().let { pt -> coordinates(pt.x, pt.y) },
                offset = coordinates(0, 0),
                durationMs = moveToDurationMs,
            )

            this is RecordedGestureFingerMotion.Release -> GestureFingerMotion.Release(id = builder.newMotionIdentifier())

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is RecordedGestureFingerMotion.Wait ->
                GestureFingerMotion.Wait(id = builder.newMotionIdentifier(), durationMs = waitDurationMs)

            else -> null
        }
    }

    private fun coordinates(x: Int, y: Int): Position.Coordinates =
        Position.Coordinates(x = CoordinatesValue.Literal(x), y = CoordinatesValue.Literal(y))
}

private data class BriefState(
    val focusedIndex: Int,
    val isGestureCaptureStarted: Boolean = false,
    /** The gesture being recorded, or the last recorded one. */
    val recordedGesture: RecordedGesture? = null,
    /** Action created from the last recorded gesture, until the brief focuses it. */
    val recordedActionId: Identifier? = null,
    /** Action created or copied from a dialog, until the brief focuses it. */
    val newActionId: Identifier? = null,
)

/** @return the index of the focused action in [actions]: the new action once inserted, 0 if there is none. */
private fun BriefState.getFocusedIndex(actions: List<Action>): Int {
    if (actions.isEmpty()) return 0

    val recordedActionIndex = actions.indexOfFirst { it.id == recordedActionId }
    if (recordedActionIndex != -1) return recordedActionIndex

    val newActionIndex = actions.indexOfFirst { it.id == newActionId }
    if (newActionIndex != -1) return newActionIndex

    return focusedIndex.coerceIn(actions.indices)
}

private val ACTION_TRY_DELAY = 500.milliseconds
