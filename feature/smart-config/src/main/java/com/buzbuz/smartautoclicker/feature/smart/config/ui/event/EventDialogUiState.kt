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
package com.buzbuz.smartautoclicker.feature.smart.config.ui.event

import androidx.annotation.ColorInt
import androidx.annotation.DrawableRes

import com.buzbuz.smartautoclicker.core.base.identifier.Identifier
import com.buzbuz.smartautoclicker.core.common.designsystem.components.dropdown.TimeUnitDropdownItem
import com.buzbuz.smartautoclicker.core.domain.model.ConditionOperator
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition

/** State of the [EventDialog]. */
sealed interface EventDialogUiState {

    /** True if the edited event is valid and can be saved in the scenario. */
    val canBeSaved: Boolean
    val name: String
    val nameError: Boolean
    val enabledOnStart: Boolean
    @get:ConditionOperator val conditionOperator: Int
    val actions: List<EventChildUiItem>

    data class Screen(
        override val canBeSaved: Boolean,
        override val name: String,
        override val nameError: Boolean,
        override val enabledOnStart: Boolean,
        @get:ConditionOperator override val conditionOperator: Int,
        override val actions: List<EventChildUiItem>,
        val conditions: List<ScreenConditionUiItem>,
        val keepDetecting: Boolean,
        val cooldown: CooldownUiState,
        /** True if the event is complete and can be tried on the screen. */
        val canTryEvent: Boolean,
    ) : EventDialogUiState

    data class Trigger(
        override val canBeSaved: Boolean,
        override val name: String,
        override val nameError: Boolean,
        override val enabledOnStart: Boolean,
        @get:ConditionOperator override val conditionOperator: Int,
        override val actions: List<EventChildUiItem>,
        val conditions: List<EventChildUiItem>,
    ) : EventDialogUiState
}

/** An action or a trigger condition of the event, displayed as its icon. */
data class EventChildUiItem(
    @param:DrawableRes val icon: Int,
    val isInError: Boolean,
)

/** A screen condition of the event, displayed as a card with a preview of what is detected. */
data class ScreenConditionUiItem(
    val id: Identifier,
    val name: String,
    @param:DrawableRes val shouldBeDetectedIcon: Int,
    /** Null when the detection type can't be configured for this condition. */
    @param:DrawableRes val detectionTypeIcon: Int?,
    val thresholdText: String,
    val visualization: ScreenConditionVisualization,
    val isInError: Boolean,
)

/** What a screen condition is looking for on the screen. */
sealed interface ScreenConditionVisualization {
    data class Color(@param:ColorInt val color: Int) : ScreenConditionVisualization
    /** The bitmap is loaded by the UI, it is too large to be kept in the state. */
    data class Image(val condition: ScreenCondition.Image) : ScreenConditionVisualization
    data class Text(val text: String) : ScreenConditionVisualization
}

/**
 * @param value the cooldown duration, in [unit].
 * @param isEnabled false when the event can be detected again right away. The value and unit can't be edited.
 */
data class CooldownUiState(
    val isEnabled: Boolean,
    val value: String,
    val unit: TimeUnitDropdownItem,
)

/** The units the cooldown can be configured with. */
internal val cooldownTimeUnits: List<TimeUnitDropdownItem> =
    listOf(
        TimeUnitDropdownItem.Milliseconds,
        TimeUnitDropdownItem.Seconds,
        TimeUnitDropdownItem.Minutes,
    )
