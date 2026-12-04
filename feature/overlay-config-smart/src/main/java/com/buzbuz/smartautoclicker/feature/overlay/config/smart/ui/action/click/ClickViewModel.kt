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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.ui.action.click

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Point

import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope

import com.buzbuz.smartautoclicker.core.common.actions.GESTURE_DURATION_MAX_VALUE
import com.buzbuz.smartautoclicker.core.common.overlays.di.OverlayViewModel
import com.buzbuz.smartautoclicker.core.domain.model.action.Action
import com.buzbuz.smartautoclicker.core.domain.model.action.Click
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.ConditionTarget
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.core.domain.model.event.Event
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.EditionRepository
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.EditedElementState
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditActionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.EditGesturePositionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.updateEditedAction
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetDetectedScreenConditionsUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetImageConditionBitmapUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetGesturePositionUiStateUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action.GetOffsetDescriptionUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.getEventConfigPreferences
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.utils.putClickPressDurationConfig

import dagger.hilt.android.qualifiers.ApplicationContext

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

import javax.inject.Inject

/** ViewModel for the [ClickScreen]. The action edition must be started before creating it. */
@OverlayViewModel
class ClickViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val editAction: EditActionUseCase,
    private val editGesturePosition: EditGesturePositionUseCase,
    private val getGesturePositionUiState: GetGesturePositionUiStateUseCase,
    private val getOffsetDescription: GetOffsetDescriptionUseCase,
    private val getImageConditionBitmap: GetImageConditionBitmapUseCase,
    editionRepository: EditionRepository,
    getDetectedScreenConditions: GetDetectedScreenConditionsUseCase,
) : ViewModel() {

    /** Event configuration shared preferences, keeping the last saved press duration as default for the next clicks. */
    private val sharedPreferences: SharedPreferences = context.getEventConfigPreferences()

    private val editedActionHasChanged: StateFlow<Boolean> = editAction.editedActionState
        .map { it.hasChanged }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    private val detectedConditions: StateFlow<List<ScreenCondition>> = getDetectedScreenConditions()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** Tells if the user is currently editing an action. If that's not the case, dialog should be closed. */
    val isEditingAction: Flow<Boolean> = editAction.isEditingAction

    /** Null while loading. */
    val uiState: StateFlow<ClickUiState?> = combine(
        editAction.editedActionState,
        editionRepository.editionState.editedEventState,
        editionRepository.editionState.editedEventScreenConditionsState,
    ) { actionState, eventState, conditionsState ->
        actionState.toUiState(
            event = eventState.value ?: return@combine null,
            eventConditions = conditionsState.value ?: emptyList(),
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun hasUnsavedModifications(): Boolean =
        editedActionHasChanged.value

    /** True if the user must pick the condition to click on, false to use the first detected one by default. */
    fun shouldSelectCondition(): Boolean =
        editGesturePosition.isConditionSelectionRequired()

    /** @return the conditions of the edited event that can be clicked on. */
    fun getSelectableConditions(): List<ScreenCondition> =
        detectedConditions.value

    fun setName(name: String) {
        editAction.setName(name)
    }

    /**
     * @param value the new press duration in milliseconds, capped to the maximum gesture duration. An empty value
     * removes the duration, and anything else that isn't a number is ignored.
     */
    fun setPressDuration(value: String) {
        val durationMs =
            if (value.isEmpty()) null
            else value.toLongOrNull()?.coerceAtMost(GESTURE_DURATION_MAX_VALUE) ?: return

        editAction.updateEditedAction<Click> { oldValue -> oldValue.copy(pressDuration = durationMs) }
    }

    /** Set the x coordinate of the click to a literal value, 0 if it isn't a number. */
    fun setPositionX(value: String) {
        val x = CoordinatesValue.Literal(value.toIntOrNull() ?: 0)
        updatePosition { position -> editGesturePosition.setX(position, x) }
    }

    /** Set the y coordinate of the click to a literal value, 0 if it isn't a number. */
    fun setPositionY(value: String) {
        val y = CoordinatesValue.Literal(value.toIntOrNull() ?: 0)
        updatePosition { position -> editGesturePosition.setY(position, y) }
    }

    /** @return the position of the click, null if it isn't a pair of literal coordinates. */
    fun getLiteralPosition(): Point? =
        (editAction.getEditedAction() as? Click)?.getLiteralPosition()

    /** @return the press duration of the click, 0 if it has none. */
    fun getPressDurationMs(): Long =
        (editAction.getEditedAction() as? Click)?.pressDuration ?: 0

    /** Set the click position to the literal coordinates of [position], replacing any condition or counter. */
    fun setPosition(position: Point) {
        updatePosition {
            Position.Coordinates(x = CoordinatesValue.Literal(position.x), y = CoordinatesValue.Literal(position.y))
        }
    }

    /** Set the x coordinate of the click to the value of the counter named [counterName]. */
    fun setPositionXCounter(counterName: String) {
        updatePosition { position -> editGesturePosition.setX(position, CoordinatesValue.Counter(counterName)) }
    }

    /** Set the y coordinate of the click to the value of the counter named [counterName]. */
    fun setPositionYCounter(counterName: String) {
        updatePosition { position -> editGesturePosition.setY(position, CoordinatesValue.Counter(counterName)) }
    }

    /** Click on the first condition detected by the parent event, whichever it is. */
    fun setClickOnDetectedCondition() {
        updatePosition { Position.Condition(ConditionTarget.FirstDetected) }
    }

    /** Click on [condition] when the event conditions are fulfilled. */
    fun setConditionToBeClicked(condition: ScreenCondition) {
        updatePosition { Position.Condition(ConditionTarget.Specific(condition.id)) }
    }

    /** Stop clicking on a condition and go back to a click on the center of the screen. */
    fun removeClickOnCondition() {
        updatePosition { editGesturePosition.getScreenCenter() }
    }

    /** @return the offset of the click, at 0 if it has none. */
    fun getOffset(): Position.Coordinates =
        editGesturePosition.getOffsetCoordinates((editAction.getEditedAction() as? Click)?.offset)

    fun setOffset(offset: Position.Coordinates) {
        editAction.updateEditedAction<Click> { oldValue -> oldValue.copy(offset = offset) }
    }

    /** @return the condition the offset of the click is applied to, null if it can't be known. */
    fun getOffsetCondition(): ScreenCondition? =
        editGesturePosition.getTargetedCondition((editAction.getEditedAction() as? Click)?.position)

    suspend fun getConditionBitmap(condition: ScreenCondition.Image): Bitmap? =
        getImageConditionBitmap(condition)

    /**
     * Add the edited action to the event, or update it if it is already in it. Ends the action edition.
     * The press duration of the click is kept as default for the next ones.
     */
    fun saveAction() {
        (editAction.getEditedAction() as? Click)?.let { click ->
            sharedPreferences.edit { putClickPressDurationConfig(click.pressDuration ?: 0) }
        }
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

    private fun updatePosition(transform: (Position?) -> Position) {
        editAction.updateEditedAction<Click> { oldValue -> oldValue.copy(position = transform(oldValue.position)) }
    }

    private fun EditedElementState<Action>.toUiState(event: Event, eventConditions: List<ScreenCondition>): ClickUiState? {
        val click = value as? Click ?: return null
        val pressDurationMs = click.pressDuration ?: -1

        return ClickUiState(
            canBeSaved = canBeSaved,
            name = click.name ?: "",
            nameError = click.name.isNullOrEmpty(),
            pressDuration = click.pressDuration?.toString() ?: "",
            pressDurationError = pressDurationMs <= 0,
            position = getGesturePositionUiState(click.position, eventConditions),
            offsetDescription = getOffsetDescription(click.offset),
        )
    }
}
