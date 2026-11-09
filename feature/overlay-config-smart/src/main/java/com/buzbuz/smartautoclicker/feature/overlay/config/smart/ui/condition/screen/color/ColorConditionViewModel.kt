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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color

import android.graphics.Point
import android.graphics.Rect

import androidx.annotation.ColorInt
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.extensions.getBlueValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.extensions.getGreenValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.extensions.getRedValue
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.extensions.rgbToColorInt
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.color.extensions.toRgbaHexString

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ColorConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class ColorConditionViewModel @Inject constructor(
    private val editScreenCondition: EditScreenConditionUseCase,
) : ViewModel() {

    private val editedConditionHasChanged: StateFlow<Boolean> = editScreenCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editScreenCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<ColorConditionUiState?> = editScreenCondition.editedConditionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun isConditionRelatedToClick(): Boolean =
        editScreenCondition.isReferencedByAction()

    fun setName(name: String) {
        editScreenCondition.setName(name)
    }

    /** Set the value, between 0 and 255, of a [channel] of the color to detect. The other channels are kept. */
    fun setColorChannel(channel: ColorChannel, value: Int) {
        updateEditedCondition { oldCondition ->
            val color = oldCondition.color
            val newColor = when (channel) {
                ColorChannel.RED -> rgbToColorInt(value, color.getGreenValue(), color.getBlueValue())
                ColorChannel.GREEN -> rgbToColorInt(color.getRedValue(), value, color.getBlueValue())
                ColorChannel.BLUE -> rgbToColorInt(color.getRedValue(), color.getGreenValue(), value)
            }

            oldCondition.copy(color = newColor)
        }
    }

    /** Set the pixel to detect the color on, in screen pixels, and its color, as selected on a screen capture. */
    fun setCapturedPixel(position: Point, @ColorInt color: Int) {
        updateEditedCondition { oldCondition ->
            oldCondition.copy(
                color = color,
                detectionArea = Rect(position.x, position.y, position.x + 1, position.y + 1),
            )
        }
    }

    fun toggleShouldBeDetected() {
        editScreenCondition.toggleShouldBeDetected()
    }

    fun setThreshold(value: Int) {
        editScreenCondition.setThreshold(value)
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

    private fun updateEditedCondition(closure: (oldValue: ScreenCondition.Color) -> ScreenCondition.Color) {
        editScreenCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<ScreenCondition>.toUiState(): ColorConditionUiState? {
        val condition = value as? ScreenCondition.Color ?: return null

        return ColorConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            color = condition.color,
            colorText = condition.color.toRgbaHexString(),
            red = condition.color.getRedValue(),
            green = condition.color.getGreenValue(),
            blue = condition.color.getBlueValue(),
            shouldBeDetected = condition.shouldBeDetected,
            threshold = condition.threshold,
        )
    }
}
