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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.condition.screen.image

import android.graphics.Bitmap
import android.graphics.Rect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.compose.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.DetectionType
import com.buzbuz.smartautoclicker.core.domain.model.IN_AREA
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.smart.config.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.smart.config.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.smart.config.ui.common.uistate.condition.ScreenConditionVisualization

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject
import kotlin.math.max

/** ViewModel for the [ImageConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class ImageConditionViewModel @Inject constructor(
    private val editScreenCondition: EditScreenConditionUseCase,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
) : ViewModel() {

    private val editedConditionHasChanged: StateFlow<Boolean> = editScreenCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editScreenCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<ImageConditionUiState?> = editScreenCondition.editedConditionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun isConditionRelatedToClick(): Boolean =
        editScreenCondition.isReferencedByAction()

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    fun setName(name: String) {
        updateEditedCondition { it.copy(name = name) }
    }

    fun toggleShouldBeDetected() {
        updateEditedCondition { oldCondition ->
            oldCondition.copy(shouldBeDetected = !oldCondition.shouldBeDetected)
        }
    }

    /** Set the detection type. The detection area defaults to the captured area when switching to [IN_AREA]. */
    fun setDetectionType(@DetectionType newType: Int) {
        updateEditedCondition { oldCondition ->
            val detectionArea =
                if (oldCondition.detectionArea == null && newType == IN_AREA) oldCondition.area
                else oldCondition.detectionArea

            oldCondition.copy(detectionType = newType, detectionArea = detectionArea)
        }
    }

    /** Set the area to detect in. It can't be smaller than the image, nor start outside of the screen. */
    fun setDetectionArea(area: Rect) {
        updateEditedCondition { oldCondition ->
            oldCondition.copy(detectionArea = sanitizeAreaForCondition(area, oldCondition.area))
        }
    }

    fun setThreshold(value: Int) {
        updateEditedCondition { oldCondition -> oldCondition.copy(threshold = value) }
    }

    /** Add the edited condition to the event, or update it if it is already in it. Ends the condition edition. */
    fun saveCondition() {
        editScreenCondition.saveEditedCondition()
    }

    /** Remove the edited condition from the event. Ends the condition edition. */
    fun deleteCondition() {
        editScreenCondition.deleteEditedCondition()
    }

    /** Drop all changes made to the edited condition. Ends the condition edition. */
    fun discardCondition() {
        editScreenCondition.discardEditedCondition()
    }

    private fun updateEditedCondition(closure: (oldValue: ScreenCondition.Image) -> ScreenCondition.Image) {
        editScreenCondition.updateEditedCondition(closure)
    }

    private fun sanitizeAreaForCondition(area: Rect, conditionArea: Rect): Rect {
        val left = max(area.left, 0)
        val top = max(area.top, 0)
        val width = max(area.right - left, conditionArea.width())
        val height = max(area.bottom - top, conditionArea.height())

        return Rect(left, top, left + width, top + height)
    }

    private fun EditedElementState<ScreenCondition>.toUiState(): ImageConditionUiState? {
        val condition = value as? ScreenCondition.Image ?: return null

        return ImageConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            image = ScreenConditionVisualization.Image(condition),
            shouldBeDetected = condition.shouldBeDetected,
            detectionType = condition.detectionType,
            detectionArea = condition.detectionArea ?: condition.area,
            threshold = condition.threshold,
        )
    }
}

/** The maximum threshold value selectable by the user. */
const val MAX_THRESHOLD = 20f
