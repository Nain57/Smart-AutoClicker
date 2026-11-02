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
package com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.editor

import android.graphics.Point

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.overlays.compose.composable.gesture.GestureEditorTarget
import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.common.overlays.compose.navigation.OverlayDestination
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbAction
import com.buzbuz.smartautoclicker.core.dumb.domain.model.DumbGestureFingerMotion
import com.buzbuz.smartautoclicker.core.ui.views.gesture.record.RecordedGestureFinger
import com.buzbuz.smartautoclicker.feature.dumb.config.domain.usecase.EditDumbGestureUseCase
import com.buzbuz.smartautoclicker.feature.dumb.config.ui.actions.gesture.toGestureDescription

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/**
 * ViewModel for the [DumbGestureEditorScreen]. The gesture is edited locally, and given back to the caller once the
 * edition is confirmed.
 */
@OverlayViewModel
internal class DumbGestureEditorViewModel @Inject constructor(
    destination: OverlayDestination,
    private val editDumbGesture: EditDumbGestureUseCase,
) : ViewModel() {

    private val args = destination as DumbGestureEditorDestination

    private val target: GestureEditorTarget = when (val mode = args.mode) {
        is DumbGestureEditorMode.AllMotions -> GestureEditorTarget.AllMotions(mode.fingerIndex)
        is DumbGestureEditorMode.SingleMotion -> GestureEditorTarget.SingleMotion(mode.motionId)
    }

    private val editedGesture: MutableStateFlow<DumbAction.DumbGesture> = MutableStateFlow(args.gesture)
    private val isRecording: MutableStateFlow<Boolean> = MutableStateFlow(false)
    private val isGestureVisible: MutableStateFlow<Boolean> = MutableStateFlow(true)

    val uiState: StateFlow<DumbGestureEditorUiState> = combine(editedGesture, isRecording, isGestureVisible, ::toUiState)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5_000),
            toUiState(editedGesture.value, isRecording.value, isGestureVisible.value),
        )

    fun getEditedGesture(): DumbAction.DumbGesture =
        editedGesture.value

    /** @return the position of the edited motion in single motion. Null in all motions. */
    fun getTargetPosition(): Point? {
        val motionId = (target as? GestureEditorTarget.SingleMotion)?.motionId ?: return null

        return editedGesture.value.fingers
            .firstNotNullOfOrNull { finger -> finger.motions.find { it.id == motionId } }
            .let { motion -> (motion as? DumbGestureFingerMotion.Positionable)?.position }
    }

    fun updateMotionPosition(fingerIndex: Int, motionId: Identifier, x: Int, y: Int) {
        editedGesture.value = editDumbGesture.updateMotionPosition(editedGesture.value, fingerIndex, motionId) {
            Point(x, y)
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

        editedGesture.value = editDumbGesture.setFingerMotions(editedGesture.value, fingerIndex, recordedFinger)
    }

    /** Hide or show the gesture. It can't be changed while recording. */
    fun toggleGestureVisibility() {
        if (isRecording.value) return
        isGestureVisible.value = !isGestureVisible.value
    }

    private fun toUiState(
        gesture: DumbAction.DumbGesture,
        recording: Boolean,
        visible: Boolean,
    ): DumbGestureEditorUiState =
        DumbGestureEditorUiState(
            gesture = gesture.toGestureDescription((target as? GestureEditorTarget.SingleMotion)?.motionId),
            target = target,
            isRecordAvailable = target is GestureEditorTarget.AllMotions,
            isRecording = recording,
            isGestureVisible = visible,
        )
}
