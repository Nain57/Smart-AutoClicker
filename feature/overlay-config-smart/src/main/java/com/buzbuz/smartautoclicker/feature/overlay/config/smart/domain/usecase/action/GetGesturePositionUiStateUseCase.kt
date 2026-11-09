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
package com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.action

import com.buzbuz.smartautoclicker.core.domain.model.AND
import com.buzbuz.smartautoclicker.core.domain.model.action.position.CoordinatesValue
import com.buzbuz.smartautoclicker.core.domain.model.action.position.Position
import com.buzbuz.smartautoclicker.core.domain.model.condition.ScreenCondition
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.usecase.condition.GetScreenConditionUiItemUseCase
import com.buzbuz.smartautoclicker.feature.overlay.config.smart.domain.model.position.GesturePositionUiState

import javax.inject.Inject

/** Creates the [GesturePositionUiState] displaying the position of a click or of a gesture motion. */
class GetGesturePositionUiStateUseCase @Inject constructor(
    private val getScreenConditionUiItem: GetScreenConditionUiItemUseCase,
) {

    /**
     * @param position the position to display. A missing one is displayed as an empty pair of coordinates.
     * @param conditionOperator the condition operator of the parent event.
     * @param eventConditions the screen conditions of the parent event.
     */
    operator fun invoke(
        position: Position?,
        conditionOperator: Int?,
        eventConditions: List<ScreenCondition>,
    ): GesturePositionUiState =
        when (position) {
            null -> GesturePositionUiState.Coordinates(x = "", y = "")

            is Position.Coordinates -> GesturePositionUiState.Coordinates(
                x = position.x.toDisplayString(),
                y = position.y.toDisplayString(),
            )

            is Position.Condition -> {
                val isAnd = conditionOperator == AND
                val condition =
                    if (isAnd) position.conditionId?.let { id -> eventConditions.find { it.id == id } }
                    else null

                GesturePositionUiState.OnCondition(
                    condition = condition?.let { getScreenConditionUiItem(it) },
                    isConditionSelectable = isAnd,
                    inError = eventConditions.isEmpty() || (isAnd && condition == null),
                )
            }
        }
}

/** @return the value as displayed in a coordinate field: the number, or the counter reference as `{name}`. */
internal fun CoordinatesValue.toDisplayString(): String =
    when (this) {
        is CoordinatesValue.Literal -> value.toString()
        is CoordinatesValue.Counter -> "{$counterName}"
    }
