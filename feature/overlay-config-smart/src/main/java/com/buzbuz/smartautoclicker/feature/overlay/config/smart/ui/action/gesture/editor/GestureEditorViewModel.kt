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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.gesture.editor

import android.graphics.Point
import android.os.Build

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.domain.model.action.Gesture
import com.buzbuz.smartautoclicker.core.domain.model.action.gesture.GestureFingerMotion
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.ui.composable.gesture.GestureEditorTarget
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFinger
import com.buzbuz.smartautoclicker.core.ui.model.RecordedGestureFingerMotion
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGestureUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetGestureDescriptionUseCase

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import kotlin.math.roundToInt

import javax.inject.Inject

/**
 * ViewModel for the [GestureEditorScreen]. The gesture is edited locally, and given back to the caller once the
 * edition is confirmed.
 */
@OverlayViewModel
class GestureEditorViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editionRepository: EditionRepository,
    private val editGesture: EditGestureUseCase,
    getGestureDescription: GetGestureDescriptionUseCase,
) : ViewModel() {

    private val args = destination as GestureEditorDestination

    private val target: GestureEditorTarget = when (val mode = args.mode) {
        is GestureEditorMode.AllMotions -> GestureEditorTarget.AllMotions(mode.fingerIndex)
        is GestureEditorMode.SingleMotion -> GestureEditorTarget.SingleMotion(mode.motionId)
    }

    private val editedGesture: MutableStateFlow<Gesture> = MutableStateFlow(args.gesture)
    private val isRecording: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val isGestureVisible: MutableStateFlow<Boolean> = MutableStateFlow(true)

    private val initialUiState = GestureEditorUiState(
        gesture = null,
        target = target,
        isRecordAvailable = target is GestureEditorTarget.AllMotions,
    )

    val uiState: StateFlow<GestureEditorUiState> = combine(
        editedGesture.map { gesture ->
            getGestureDescription(gesture, (target as? GestureEditorTarget.SingleMotion)?.motionId)
        },
        isRecording,
        isGestureVisible,
    ) { description, recording, visible ->
        initialUiState.copy(gesture = description, isRecording = recording, isGestureVisible = visible)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), initialUiState)

    fun getEditedGesture(): Gesture =
        editedGesture.value

    /**
     * @return the screen position of the edited motion in single motion, as displayed to the user. Null in all
     * motions, or while the gesture is loading.
     */
    fun getTargetPosition(): Point? {
        val motionId = (target as? GestureEditorTarget.SingleMotion)?.motionId ?: return null
        val waypoint = uiState.value.gesture?.fingers
            ?.firstNotNullOfOrNull { finger -> finger.waypoints.find { it.isEditable && it.motionId == motionId } }
            ?: return null

        return Point(waypoint.position.x.roundToInt(), waypoint.position.y.roundToInt())
    }

    /** Dragging a waypoint always overrides its previous definition, be it a condition or a counter. */
    fun updateMotionPosition(fingerIndex: Int, motionId: Identifier, x: Int, y: Int) {
        val position = literalCoordinates(x, y)

        editedGesture.value = editGesture.updateMotion(editedGesture.value, fingerIndex, motionId) { motion ->
            when (motion) {
                is GestureFingerMotion.Press -> motion.copy(position = position)
                is GestureFingerMotion.Move -> motion.copy(position = position)
                else -> motion
            }
        }
    }

    /** Start recording a new finger replacing the edited one. Only in all motions, while the gesture is visible. */
    fun startRecording() {
        if (target !is GestureEditorTarget.AllMotions || !isGestureVisible.value) return
        isRecording.value = true
    }

    fun cancelRecording() {
        isRecording.value = false
    }

    /** Replace the motions of the edited finger with the recorded ones, and stop recording. */
    fun setRecordedFinger(recordedFinger: RecordedGestureFinger?) {
        val fingerIndex = (target as? GestureEditorTarget.AllMotions)?.fingerIndex ?: return
        if (!isRecording.value) return

        isRecording.value = false
        if (recordedFinger == null || recordedFinger.motions.isEmpty()) return

        val newMotions = recordedFinger.motions.mapNotNull { motion -> motion.toGestureFingerMotion() }
        editedGesture.value = editGesture.updateFinger(editedGesture.value, fingerIndex) { finger ->
            finger.copy(motions = newMotions)
        }
    }

    /** Hide or show the gesture. It can't be changed while recording. */
    fun toggleGestureVisibility() {
        if (isRecording.value) return
        isGestureVisible.value = !isGestureVisible.value
    }

    private fun RecordedGestureFingerMotion.toGestureFingerMotion(): GestureFingerMotion? {
        val id = editionRepository.editedItemsBuilder.newMotionIdentifier()

        return when {
            this is RecordedGestureFingerMotion.Press -> GestureFingerMotion.Press(
                id = id,
                position = literalCoordinates(position.x.roundToInt(), position.y.roundToInt()),
                offset = literalCoordinates(0, 0),
            )
            this is RecordedGestureFingerMotion.Move -> GestureFingerMotion.Move(
                id = id,
                position = literalCoordinates(moveToPosition.x.roundToInt(), moveToPosition.y.roundToInt()),
                offset = literalCoordinates(0, 0),
                durationMs = moveToDurationMs,
            )
            this is RecordedGestureFingerMotion.Release -> GestureFingerMotion.Release(id = id)

            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && this is RecordedGestureFingerMotion.Wait ->
                GestureFingerMotion.Wait(id = id, durationMs = waitDurationMs)

            else -> null
        }
    }

    private fun literalCoordinates(x: Int, y: Int): Position.Coordinates =
        Position.Coordinates(x = CoordinatesValue.Literal(x), y = CoordinatesValue.Literal(y))
}
