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
package com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.actions.gesture

import android.content.Context
import android.graphics.Point
import android.os.Build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFinger
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MAX_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_COUNT_MIN_VALUE
import com.buzbuz.smartautoclicker.core.dumb.domain.model.REPEAT_DELAY_MAX_MS
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.R
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.EditDumbGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.domain.usecase.canSwap
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toBoundedInt
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toBoundedLong
import com.buzbuz.smartautoclicker.feature.overlay.config.dumb.ui.common.toRepeatCountUiState

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

import javax.inject.Inject

/** ViewModel for the [DumbGestureScreen]. */
@OverlayViewModel
internal class DumbGestureViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editDumbGesture: EditDumbGestureUseCase,
    destination: OverlayDestination,
) : ViewModel() {

    private val args = destination as DumbGestureDestination

    private val editedDumbGesture: MutableStateFlow<DumbAction.DumbGesture> = MutableStateFlow(args.dumbGesture)
    /** The index of the finger displayed. It is kept in the bounds of the gesture fingers when used. */
    private val selectedFinger: MutableStateFlow<Int> = MutableStateFlow(0)
    /** The motions displayed with all their fields, all others are collapsed. */
    private val expandedMotions: MutableStateFlow<Set<Identifier>> = MutableStateFlow(emptySet())

    val uiState: StateFlow<DumbGestureUiState> = combine(editedDumbGesture, selectedFinger, expandedMotions, ::toUiState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            toUiState(editedDumbGesture.value, selectedFinger.value, expandedMotions.value),
        )

    fun getEditedDumbGesture(): DumbAction.DumbGesture =
        editedDumbGesture.value

    /** Replace the edited gesture, with the one edited on the screen. */
    fun setEditedDumbGesture(gesture: DumbAction.DumbGesture) {
        editedDumbGesture.value = gesture
    }

    fun setName(name: String) {
        editedDumbGesture.update { gesture -> gesture.copy(name = name) }
    }

    /** @param value the user input. Empty is kept as 0 to display the field error. */
    fun setRepeatCount(value: String) {
        editedDumbGesture.update { gesture -> gesture.copy(repeatCount = value.toBoundedInt(REPEAT_COUNT_MAX_VALUE)) }
    }

    fun toggleInfiniteRepeat() {
        editedDumbGesture.update { gesture -> gesture.copy(isRepeatInfinite = !gesture.isRepeatInfinite) }
    }

    /** @param value the user input, in milliseconds. Empty is kept as 0, the minimum delay. */
    fun setRepeatDelay(value: String) {
        editedDumbGesture.update { gesture -> gesture.copy(repeatDelayMs = value.toBoundedLong(REPEAT_DELAY_MAX_MS)) }
    }

    /** @return the index of the displayed finger, kept in the bounds of the gesture fingers. */
    fun getSelectedFingerIndex(): Int =
        editedDumbGesture.value.selectedFingerIndex()

    fun selectFinger(fingerIndex: Int) {
        selectedFinger.value = fingerIndex
    }

    /** Add a finger to the gesture, and select it. */
    fun addFinger() {
        editedDumbGesture.update { gesture ->
            editDumbGesture.addFinger(gesture).also { newGesture ->
                if (newGesture !== gesture) selectedFinger.value = newGesture.fingers.lastIndex
            }
        }
    }

    /** Delete the selected finger, and select the previous one. The first finger can't be deleted. */
    fun deleteFinger() {
        editedDumbGesture.update { gesture ->
            val fingerIndex = gesture.selectedFingerIndex()
            if (fingerIndex == 0) return@update gesture

            selectedFinger.value = fingerIndex - 1
            editDumbGesture.deleteFinger(gesture, fingerIndex)
        }
    }

    /** @param value the delay before the press of the selected finger. Empty is 0, and the first finger is ignored. */
    fun setFingerStartTime(value: String) {
        val startTimeMs = value.toBoundedLong(MAX_START_TIME_MS)
        editedDumbGesture.update { gesture ->
            val fingerIndex = gesture.selectedFingerIndex()
            if (fingerIndex == 0) gesture
            else editDumbGesture.setFingerStartTime(gesture, fingerIndex, startTimeMs)
        }
    }

    /** Add a move before the release of the selected finger, and expand it. */
    fun addMove() {
        editedDumbGesture.update { gesture ->
            val (newGesture, moveId) = editDumbGesture.addMove(gesture, gesture.selectedFingerIndex())
            expandedMotions.update { it + moveId }
            newGesture
        }
    }

    /** Add a wait before the release of the selected finger, and expand it. Ignored before Android O. */
    fun addWait() {
        editedDumbGesture.update { gesture ->
            val (newGesture, waitId) = editDumbGesture.addWait(gesture, gesture.selectedFingerIndex())
                ?: return@update gesture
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
        updateSelectedFinger { gesture, fingerIndex -> editDumbGesture.moveMotion(gesture, fingerIndex, motionId, -1) }
    }

    fun moveMotionDown(motionId: Identifier) {
        updateSelectedFinger { gesture, fingerIndex -> editDumbGesture.moveMotion(gesture, fingerIndex, motionId, 1) }
    }

    fun deleteMotion(motionId: Identifier) {
        expandedMotions.update { it - motionId }
        updateSelectedFinger { gesture, fingerIndex -> editDumbGesture.deleteMotion(gesture, fingerIndex, motionId) }
    }

    /** @param value the duration of a move or a wait in milliseconds. Empty is kept as 0 to display the field error. */
    fun setMotionDuration(motionId: Identifier, value: String) {
        val durationMs = value.toBoundedLong(DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS)
        updateSelectedFinger { gesture, fingerIndex ->
            editDumbGesture.updateMotion(gesture, fingerIndex, motionId) { motion ->
                when (motion) {
                    is DumbGestureFingerMotion.Move -> motion.copy(durationMs = durationMs)
                    is DumbGestureFingerMotion.Wait ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) motion.copy(durationMs = durationMs)
                        else motion
                    else -> motion
                }
            }
        }
    }

    fun setMotionX(motionId: Identifier, value: String) {
        val x = value.toBoundedInt(Int.MAX_VALUE)
        updateMotionPosition(motionId) { position -> Point(x, position.y) }
    }

    fun setMotionY(motionId: Identifier, value: String) {
        val y = value.toBoundedInt(Int.MAX_VALUE)
        updateMotionPosition(motionId) { position -> Point(position.x, y) }
    }

    fun setMotionPosition(motionId: Identifier, position: Point) {
        updateMotionPosition(motionId) { position }
    }

    /** Notify the destination of the edited gesture. */
    fun saveDumbGesture() {
        args.onDumbGestureSaved(editedDumbGesture.value.withValidInfiniteRepeat())
    }

    fun deleteDumbGesture() {
        args.onDumbGestureDeleted(editedDumbGesture.value)
    }

    fun discardDumbGesture() {
        args.onDumbGestureDiscarded()
    }

    private fun updateMotionPosition(motionId: Identifier, transform: (Point) -> Point) {
        updateSelectedFinger { gesture, fingerIndex ->
            editDumbGesture.updateMotionPosition(gesture, fingerIndex, motionId, transform)
        }
    }

    private fun updateSelectedFinger(
        transform: (gesture: DumbAction.DumbGesture, fingerIndex: Int) -> DumbAction.DumbGesture,
    ) {
        editedDumbGesture.update { gesture -> transform(gesture, gesture.selectedFingerIndex()) }
    }

    private fun DumbAction.DumbGesture.selectedFingerIndex(): Int =
        selectedFinger.value.coerceIn(0, fingers.lastIndex.coerceAtLeast(0))

    private fun toUiState(
        gesture: DumbAction.DumbGesture,
        fingerIndex: Int,
        expandedMotions: Set<Identifier>,
    ): DumbGestureUiState {
        val selectedIndex = fingerIndex.coerceIn(0, gesture.fingers.lastIndex.coerceAtLeast(0))
        val finger = gesture.fingers.getOrNull(selectedIndex)

        return DumbGestureUiState(
            canBeSaved = gesture.withValidInfiniteRepeat().isValid(),
            name = gesture.name,
            nameError = gesture.name.isEmpty(),
            repeatCount = gesture.toRepeatCountUiState(),
            repeatDelay = gesture.repeatDelayMs.toString(),
            repeatDelayError = !gesture.isRepeatDelayValid(),
            finger = gesture.toFingerUiState(finger, selectedIndex),
            motions = finger?.motions?.mapIndexedNotNull { index, motion ->
                motion.toUiState(finger, index, isExpanded = motion.id in expandedMotions)
            } ?: emptyList(),
            isAddWaitVisible = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O,
        )
    }

    private fun DumbAction.DumbGesture.toFingerUiState(
        finger: DumbGestureFinger?,
        selectedIndex: Int,
    ): DumbGestureFingerUiState {
        val durationMs = finger?.getDurationMs() ?: 0L
        return DumbGestureFingerUiState(
            count = fingers.size,
            selectedIndex = selectedIndex,
            indexesInError = fingers.indices.filterTo(mutableSetOf()) { index -> !fingers[index].isValid() },
            startTimeMs = if (selectedIndex == 0) "0" else finger?.startTimeMs?.toString() ?: "0",
            isStartTimeEditable = selectedIndex != 0,
            isDeletable = selectedIndex != 0,
            durationDescription = context.getString(
                R.string.item_header_finger_desc,
                durationMs,
                DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS,
            ),
            durationError = durationMs >= DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS,
        )
    }

    private fun DumbGestureFingerMotion.toUiState(
        finger: DumbGestureFinger,
        index: Int,
        isExpanded: Boolean,
    ): DumbGestureMotionUiState? =
        when {
            this is DumbGestureFingerMotion.Press -> DumbGestureMotionUiState.Press(
                id = id,
                isExpanded = isExpanded,
                description = context.getString(
                    R.string.item_desc_gesture_press_value,
                    position.x.toString(),
                    position.y.toString(),
                ),
                positionX = position.x.toString(),
                positionY = position.y.toString(),
            )

            this is DumbGestureFingerMotion.Move -> DumbGestureMotionUiState.Move(
                id = id,
                isExpanded = isExpanded,
                description = context.getString(
                    R.string.item_desc_gesture_move_value,
                    position.x.toString(),
                    position.y.toString(),
                ),
                isInError = !isValid(),
                canMoveUp = finger.canSwap(index, index - 1),
                canMoveDown = finger.canSwap(index, index + 1),
                positionX = position.x.toString(),
                positionY = position.y.toString(),
                durationMs = durationMs.toString(),
            )

            this is DumbGestureFingerMotion.Release -> DumbGestureMotionUiState.Release(
                id = id,
                description = context.getString(R.string.item_desc_gesture_release),
            )

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is DumbGestureFingerMotion.Wait ->
                DumbGestureMotionUiState.Wait(
                    id = id,
                    isExpanded = isExpanded,
                    description = context.getString(R.string.item_desc_gesture_wait, durationMs),
                    isInError = !isValid(),
                    canMoveUp = finger.canSwap(index, index - 1),
                    canMoveDown = finger.canSwap(index, index + 1),
                    durationMs = durationMs.toString(),
                )

            else -> null
        }
}

/** The repeat count of an infinite gesture isn't displayed in error: an invalid one is replaced by the minimum value. */
private fun DumbAction.DumbGesture.withValidInfiniteRepeat(): DumbAction.DumbGesture =
    if (isRepeatInfinite && !isRepeatCountValid()) copy(repeatCount = REPEAT_COUNT_MIN_VALUE)
    else this

/** A finger starting at the maximum duration would always be in error. */
private val MAX_START_TIME_MS = DumbAction.DumbGesture.GESTURE_MAXIMUM_DURATION_MS - 1
