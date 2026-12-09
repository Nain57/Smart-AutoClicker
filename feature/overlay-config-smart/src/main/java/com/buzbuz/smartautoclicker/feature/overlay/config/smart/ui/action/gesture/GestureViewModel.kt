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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Point
import android.os.Build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFinger
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion.Release.Hold
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Positionable
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.R
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGesturePositionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.canSwap
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetDetectedScreenConditionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetGesturePositionUiStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetOffsetDescriptionUseCase

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [GestureScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class GestureViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editAction: EditActionUseCase,
    private val editGesture: EditGestureUseCase,
    private val editGesturePosition: EditGesturePositionUseCase,
    private val getGesturePositionUiState: GetGesturePositionUiStateUseCase,
    private val getOffsetDescription: GetOffsetDescriptionUseCase,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    editionRepository: EditionRepository,
    getDetectedScreenConditions: GetDetectedScreenConditionsUseCase,
) : ViewModel() {

    /** The index of the finger displayed. It is kept in the bounds of the gesture fingers when used. */
    private val selectedFinger: MutableStateFlow<Int> = MutableStateFlow(0)
    /** The motions displayed with all their fields, all others are collapsed. */
    private val expandedMotions: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val detectedConditions: StateFlow<List<ScreenCondition>> = getDetectedScreenConditions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<GestureUiState?> = combine(
        editAction.editedActionState,
        editionRepository.editionState.editedEventState,
        editionRepository.editionState.editedEventScreenConditionsState,
        selectedFinger,
        expandedMotions,
    ) { actionState, eventState, conditionsState, fingerIndex, expanded ->
        actionState.toUiState(
            event = eventState.value ?: return@combine null,
            eventConditions = conditionsState.value ?: emptyList(),
            fingerIndex = fingerIndex,
            expandedMotions = expanded,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    /** True if the user must pick the condition to press on, false to use the first detected one by default. */
    fun shouldSelectCondition(): Boolean =
        editGesturePosition.isConditionSelectionRequired()

    /** @return the conditions of the edited event that can be pressed on. */
    fun getSelectableConditions(): List<ScreenCondition> =
        detectedConditions.value

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    fun setName(name: String) {
        editAction.setName(name)
    }

    /** @return the edited gesture, null if the edited action isn't one. */
    fun getEditedGesture(): Gesture? =
        editAction.getEditedAction() as? Gesture

    /** Replace the edited gesture, with the one edited on the screen. */
    fun setEditedGesture(gesture: Gesture) {
        updateGesture { gesture }
    }

    /** @return the index of the displayed finger, kept in the bounds of the gesture fingers. */
    fun getSelectedFingerIndex(): Int =
        getEditedGesture()?.selectedFingerIndex() ?: 0

    fun selectFinger(fingerIndex: Int) {
        selectedFinger.value = fingerIndex
    }

    /** Add a finger to the gesture, and select it. */
    fun addFinger() {
        updateGesture { gesture ->
            editGesture.addFinger(gesture).also { newGesture ->
                if (newGesture !== gesture) selectedFinger.value = newGesture.fingers.lastIndex
            }
        }
    }

    /** Delete the selected finger, and select the previous one. The first finger can't be deleted. */
    fun deleteFinger() {
        updateGesture { gesture ->
            val fingerIndex = gesture.selectedFingerIndex()
            if (fingerIndex == 0) return@updateGesture gesture

            selectedFinger.value = fingerIndex - 1
            editGesture.deleteFinger(gesture, fingerIndex)
        }
    }

    /** @param value the delay before the press of the selected finger. Empty is 0, and the first finger is ignored. */
    fun setFingerStartTime(value: String) {
        val startTimeMs = value.toDurationMs() ?: return
        updateGesture { gesture ->
            val fingerIndex = gesture.selectedFingerIndex()
            if (fingerIndex == 0) gesture
            else editGesture.setFingerStartTime(gesture, fingerIndex, startTimeMs)
        }
    }

    /** Add a move before the release of the selected finger, and expand it. */
    fun addMove() {
        updateGesture { gesture ->
            val (newGesture, moveId) = editGesture.addMove(gesture, gesture.selectedFingerIndex())
            expandedMotions.update { it + moveId }
            newGesture
        }
    }

    /** Add a wait before the release of the selected finger, and expand it. Ignored before Android O. */
    fun addWait() {
        updateGesture { gesture ->
            val (newGesture, waitId) = editGesture.addWait(gesture, gesture.selectedFingerIndex())
                ?: return@updateGesture gesture
            expandedMotions.update { it + waitId }
            newGesture
        }
    }

    fun toggleMotionExpanded(motionId: Identifier) {
        expandedMotions.update { expanded ->
            if (motionId in expanded) expanded - motionId
            else expanded + motionId
        }
    }

    fun moveMotionUp(motionId: Identifier) {
        updateGesture { gesture -> editGesture.moveMotion(gesture, gesture.selectedFingerIndex(), motionId, -1) }
    }

    fun moveMotionDown(motionId: Identifier) {
        updateGesture { gesture -> editGesture.moveMotion(gesture, gesture.selectedFingerIndex(), motionId, 1) }
    }

    fun deleteMotion(motionId: Identifier) {
        expandedMotions.update { it - motionId }
        updateGesture { gesture -> editGesture.deleteMotion(gesture, gesture.selectedFingerIndex(), motionId) }
    }

    /** @param value the duration of a move or a wait in milliseconds. Empty is 0, anything else not a number is ignored. */
    fun setMotionDuration(motionId: Identifier, value: String) {
        val durationMs = value.toDurationMs() ?: return
        updateMotion(motionId) { motion ->
            when (motion) {
                is GestureFingerMotion.Move -> motion.copy(durationMs = durationMs)
                is GestureFingerMotion.Wait ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) motion.copy(durationMs = durationMs)
                    else motion
                else -> motion
            }
        }
    }

    /** Set when the release happens. Only the first finger can hold, from Android O. */
    fun setReleaseWhen(motionId: Identifier, item: ReleaseWhenItem) {
        if (!canHold()) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        updateMotion(motionId) { motion ->
            if (motion !is GestureFingerMotion.Release) return@updateMotion motion
            motion.copy(
                hold = when (item) {
                    ReleaseWhenItem.Now -> Hold.None
                    ReleaseWhenItem.OnceUnfulfilled -> Hold.UntilUnfulfilled
                    ReleaseWhenItem.UntilActionsEnd -> Hold.UntilActionsEnd
                    ReleaseWhenItem.ForDuration -> motion.hold as? Hold.ForDuration ?: Hold.ForDuration(DEFAULT_HOLD_DURATION_MS)
                },
            )
        }
    }

    /** @param value the hold duration in milliseconds, ignored if the release isn't after a duration. Empty is 0. */
    fun setReleaseHoldDuration(motionId: Identifier, value: String) {
        if (!canHold()) return
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val durationMs = value.toDurationMs() ?: return
        updateMotion(motionId) { motion ->
            if (motion is GestureFingerMotion.Release && motion.hold is Hold.ForDuration)
                motion.copy(hold = Hold.ForDuration(durationMs))
            else motion
        }
    }

    /** Set the x coordinate of a press or a move to a literal value, 0 if it isn't a number. */
    fun setMotionX(motionId: Identifier, value: String) {
        val x = CoordinatesValue.Literal(value.toIntOrNull() ?: 0)
        updateMotionPosition(motionId) { position -> editGesturePosition.setX(position, x) }
    }

    /** Set the y coordinate of a press or a move to a literal value, 0 if it isn't a number. */
    fun setMotionY(motionId: Identifier, value: String) {
        val y = CoordinatesValue.Literal(value.toIntOrNull() ?: 0)
        updateMotionPosition(motionId) { position -> editGesturePosition.setY(position, y) }
    }

    /** Set the x coordinate of a press or a move to the value of the counter named [counterName]. */
    fun setMotionXCounter(motionId: Identifier, counterName: String) {
        updateMotionPosition(motionId) { position -> editGesturePosition.setX(position, CoordinatesValue.Counter(counterName)) }
    }

    /** Set the y coordinate of a press or a move to the value of the counter named [counterName]. */
    fun setMotionYCounter(motionId: Identifier, counterName: String) {
        updateMotionPosition(motionId) { position -> editGesturePosition.setY(position, CoordinatesValue.Counter(counterName)) }
    }

    /** Set the position of a press or a move to the literal coordinates of [position], replacing any counter. */
    fun setMotionPosition(motionId: Identifier, position: Point) {
        updateMotionPosition(motionId) {
            Position.Coordinates(x = CoordinatesValue.Literal(position.x), y = CoordinatesValue.Literal(position.y))
        }
    }

    /** Press or move on the first condition detected by the parent event, whichever it is. */
    fun setMotionOnDetectedCondition(motionId: Identifier) {
        updateMotionPosition(motionId) { Position.Condition(ConditionTarget.FirstDetected) }
    }

    /** Press or move on [condition] when the event conditions are fulfilled. */
    fun setMotionCondition(motionId: Identifier, condition: ScreenCondition) {
        updateMotionPosition(motionId) { Position.Condition(ConditionTarget.Specific(condition.id)) }
    }

    /** Stop pressing or moving on a condition and go back to the center of the screen. */
    fun removeMotionCondition(motionId: Identifier) {
        updateMotionPosition(motionId) { editGesturePosition.getScreenCenter() }
    }

    /** @return the offset of a press or a move of the selected finger, at 0 if it has none. */
    fun getMotionOffset(motionId: Identifier): Position.Coordinates =
        editGesturePosition.getOffsetCoordinates(getPositionableMotion(motionId)?.offset)

    /** @return the condition the offset of a press or a move of the selected finger is applied to, null if unknown. */
    fun getMotionOffsetCondition(motionId: Identifier): ScreenCondition? =
        editGesturePosition.getTargetedCondition(getPositionableMotion(motionId)?.position)

    fun setMotionOffset(motionId: Identifier, offset: Position.Coordinates) {
        updateMotion(motionId) { motion ->
            when (motion) {
                is GestureFingerMotion.Press -> motion.copy(offset = offset)
                is GestureFingerMotion.Move -> motion.copy(offset = offset)
                else -> motion
            }
        }
    }

    private fun getPositionableMotion(motionId: Identifier): Positionable? {
        val gesture = editAction.getEditedAction() as? Gesture
        val motion = gesture?.fingers?.getOrNull(gesture.selectedFingerIndex())?.motions?.find { it.id == motionId }
        return motion as? Positionable
    }

    /** Add the edited action to the event, or update it if it is already in it. Ends the action edition. */
    fun saveAction() {
        editAction.saveEditedAction()
    }

    /** Remove the edited action from the event. Ends the action edition. */
    fun deleteAction() {
        editAction.deleteEditedAction()
    }

    /** Drop all changes made to the edited action. Ends the action edition. */
    fun discardAction() {
        editAction.discardEditedAction()
    }

    private fun canHold(): Boolean {
        val gesture = editAction.getEditedAction() as? Gesture ?: return false
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && gesture.selectedFingerIndex() == 0
    }

    /** Update the edited gesture, unless [transform] didn't change it. */
    private fun updateGesture(transform: (Gesture) -> Gesture) {
        val gesture = editAction.getEditedAction() as? Gesture ?: return
        val newGesture = transform(gesture)
        if (newGesture != gesture) editAction.updateEditedAction<Gesture> { newGesture }
    }

    private fun updateMotion(motionId: Identifier, transform: (GestureFingerMotion) -> GestureFingerMotion) {
        updateGesture { gesture -> editGesture.updateMotion(gesture, gesture.selectedFingerIndex(), motionId, transform) }
    }

    private fun updateMotionPosition(motionId: Identifier, transform: (Position) -> Position) {
        updateMotion(motionId) { motion ->
            when (motion) {
                is GestureFingerMotion.Press -> motion.copy(position = transform(motion.position))
                is GestureFingerMotion.Move -> motion.copy(position = transform(motion.position))
                else -> motion
            }
        }
    }

    private fun Gesture.selectedFingerIndex(): Int =
        selectedFinger.value.coerceIn(0, fingers.lastIndex.coerceAtLeast(0))

    private fun EditedElementState<Action>.toUiState(
        event: Event,
        eventConditions: List<ScreenCondition>,
        fingerIndex: Int,
        expandedMotions: Set<Identifier>,
    ): GestureUiState? {
        val gesture = value as? Gesture ?: return null
        val selectedIndex = fingerIndex.coerceIn(0, gesture.fingers.lastIndex.coerceAtLeast(0))
        val finger = gesture.fingers.getOrNull(selectedIndex) ?: return null
        val canHold = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && selectedIndex == 0

        return GestureUiState(
            canBeSaved = canBeSaved,
            name = gesture.name ?: "",
            nameError = gesture.name.isNullOrEmpty(),
            finger = gesture.toFingerUiState(finger, selectedIndex),
            motions = finger.motions.mapIndexedNotNull { index, motion ->
                motion.toUiState(
                    finger = finger,
                    index = index,
                    isExpanded = motion.id in expandedMotions,
                    canHold = canHold,
                    eventConditions = eventConditions,
                )
            },
            isAddWaitVisible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
        )
    }

    private fun Gesture.toFingerUiState(finger: GestureFinger, selectedIndex: Int): GestureFingerUiState {
        val durationMs = finger.getDurationMs()
        return GestureFingerUiState(
            count = fingers.size,
            selectedIndex = selectedIndex,
            indexesInError = fingers.indices.filterTo(mutableSetOf()) { index -> !fingers[index].isComplete() },
            startTimeMs = if (selectedIndex == 0) "0" else finger.startTimeMs.toString(),
            isStartTimeEditable = selectedIndex != 0,
            isDeletable = selectedIndex != 0,
            durationDescription = context.getString(
                R.string.item_header_finger_desc,
                durationMs,
                Gesture.GESTURE_MAXIMUM_DURATION_MS,
            ),
            durationError = durationMs >= Gesture.GESTURE_MAXIMUM_DURATION_MS,
        )
    }

    private fun GestureFingerMotion.toUiState(
        finger: GestureFinger,
        index: Int,
        isExpanded: Boolean,
        canHold: Boolean,
        eventConditions: List<ScreenCondition>,
    ): GestureMotionUiState? =
        when {
            this is GestureFingerMotion.Press -> {
                val position = getGesturePositionUiState(position, eventConditions)
                GestureMotionUiState.Press(
                    id = id,
                    isExpanded = isExpanded,
                    description = position.toPressDescription(),
                    isInError = position.isInError(),
                    position = position,
                    offsetDescription = getOffsetDescription(offset),
                )
            }

            this is GestureFingerMotion.Move -> {
                val position = getGesturePositionUiState(position, eventConditions)
                val durationError = !isComplete()
                GestureMotionUiState.Move(
                    id = id,
                    isExpanded = isExpanded,
                    description = position.toMoveDescription(),
                    isInError = position.isInError() || durationError,
                    canMoveUp = finger.canSwap(index, index - 1),
                    canMoveDown = finger.canSwap(index, index + 1),
                    position = position,
                    offsetDescription = getOffsetDescription(offset),
                    durationMs = durationMs.toString(),
                    durationError = durationError,
                )
            }

            this is GestureFingerMotion.Release -> {
                val hold = if (canHold && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) hold else Hold.None
                val holdDurationError = !hold.isComplete()
                GestureMotionUiState.Release(
                    id = id,
                    isExpanded = canHold && isExpanded,
                    description = hold.toDescription(),
                    isInError = holdDurationError,
                    isExpandable = canHold,
                    releaseWhen = hold.toReleaseWhenItem(),
                    releaseWhenDescription = hold.toReleaseWhenDescription(),
                    holdDurationMs = (hold as? Hold.ForDuration)?.durationMs?.toString(),
                    holdDurationError = holdDurationError,
                )
            }

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is GestureFingerMotion.Wait ->
                GestureMotionUiState.Wait(
                    id = id,
                    isExpanded = isExpanded,
                    description = context.getString(R.string.item_desc_gesture_wait, durationMs),
                    isInError = !isComplete(),
                    canMoveUp = finger.canSwap(index, index - 1),
                    canMoveDown = finger.canSwap(index, index + 1),
                    durationMs = durationMs.toString(),
                    durationError = !isComplete(),
                )

            else -> null
        }

    private fun GesturePositionUiState.isInError(): Boolean =
        this is GesturePositionUiState.OnCondition && inError

    private fun GesturePositionUiState.toPressDescription(): String =
        when (this) {
            is GesturePositionUiState.Coordinates -> context.getString(R.string.item_desc_gesture_press_value, x, y)
            is GesturePositionUiState.OnCondition -> when {
                inError -> context.getString(R.string.item_desc_gesture_press_condition_error)
                condition == null -> context.getString(R.string.item_desc_gesture_press_condition_or)
                else -> context.getString(R.string.item_desc_gesture_press_condition, condition.name)
            }
        }

    private fun GesturePositionUiState.toMoveDescription(): String =
        when (this) {
            is GesturePositionUiState.Coordinates -> context.getString(R.string.item_desc_gesture_move_value, x, y)
            is GesturePositionUiState.OnCondition -> when {
                inError -> context.getString(R.string.item_desc_gesture_move_condition_error)
                condition == null -> context.getString(R.string.item_desc_gesture_move_condition_or)
                else -> context.getString(R.string.item_desc_gesture_move_condition, condition.name)
            }
        }

    private fun Hold.toReleaseWhenItem(): ReleaseWhenItem =
        when (this) {
            Hold.None -> ReleaseWhenItem.Now
            Hold.UntilUnfulfilled -> ReleaseWhenItem.OnceUnfulfilled
            Hold.UntilActionsEnd -> ReleaseWhenItem.UntilActionsEnd
            is Hold.ForDuration -> ReleaseWhenItem.ForDuration
        }

    private fun Hold.toDescription(): String =
        when (this) {
            Hold.None -> context.getString(R.string.item_desc_gesture_release_now)
            Hold.UntilUnfulfilled -> context.getString(R.string.item_desc_gesture_release_once_unfulfilled)
            Hold.UntilActionsEnd -> context.getString(R.string.item_desc_gesture_release_until_actions_end)
            is Hold.ForDuration -> context.getString(R.string.item_desc_gesture_release_for_duration, durationMs)
        }

    private fun Hold.toReleaseWhenDescription(): String =
        when (this) {
            Hold.None -> context.getString(R.string.field_gesture_release_desc_now)
            Hold.UntilUnfulfilled -> context.getString(R.string.field_gesture_release_desc_once_unfulfilled)
            Hold.UntilActionsEnd -> context.getString(R.string.field_gesture_release_desc_until_actions_end)
            is Hold.ForDuration -> context.getString(R.string.field_gesture_release_desc_for_duration, durationMs)
        }

    /** @return the duration in milliseconds, 0 if empty, or null if it isn't a number. */
    private fun String.toDurationMs(): Long? =
        if (isEmpty()) 0L else toLongOrNull()
}

private const val DEFAULT_HOLD_DURATION_MS = 1000L
