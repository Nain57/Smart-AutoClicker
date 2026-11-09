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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.condition.screen.text

import android.content.Context
import android.graphics.Rect

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.EditScreenConditionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.updateEditedCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.getDisplayNameResId
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.formatters.toAreaDisplayText

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [TextConditionScreen]. The condition edition must be started before creating it. */
@OverlayViewModel
class TextConditionViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val editScreenCondition: EditScreenConditionUseCase,
) : ViewModel() {

    private val editedConditionHasChanged: StateFlow<Boolean> = editScreenCondition.editedConditionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    /** Tells if the user is currently editing a condition. If that's not the case, dialog should be closed. */
    val isEditingCondition: Flow<Boolean> = editScreenCondition.isEditingCondition

    /** Null while loading. */
    val uiState: StateFlow<TextConditionUiState?> = editScreenCondition.editedConditionState
        .map { state -> state.toUiState() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedConditionHasChanged.value

    fun isConditionRelatedToClick(): Boolean =
        editScreenCondition.isReferencedByAction()

    fun setName(name: String) {
        editScreenCondition.setName(name)
    }

    fun setTextToDetect(text: String) {
        updateEditedCondition { oldCondition -> oldCondition.copy(text = text) }
    }

    fun toggleShouldBeDetected() {
        editScreenCondition.toggleShouldBeDetected()
    }

    /** Set the area to detect the text in, in screen pixels. */
    fun setDetectionArea(area: Rect) {
        updateEditedCondition { oldCondition -> oldCondition.copy(detectionArea = area) }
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

    private fun updateEditedCondition(closure: (oldValue: ScreenCondition.Text) -> ScreenCondition.Text) {
        editScreenCondition.updateEditedCondition(closure)
    }

    private fun EditedElementState<ScreenCondition>.toUiState(): TextConditionUiState? {
        val condition = value as? ScreenCondition.Text ?: return null

        return TextConditionUiState(
            canBeSaved = canBeSaved,
            name = condition.name,
            nameError = condition.name.isEmpty(),
            textToDetect = condition.text,
            alphabetDescription = context.getString(condition.alphabet.getDisplayNameResId()),
            shouldBeDetected = condition.shouldBeDetected,
            detectionAreaDescription = condition.detectionArea.toAreaDisplayText(context),
            detectionAreaError = condition.detectionArea.isEmpty,
            threshold = condition.threshold,
        )
    }
}
